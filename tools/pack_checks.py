"""Exercise the pack update and rollback paths using local, disposable fixtures."""
from hashlib import sha512
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import patch

import build_modpack as builder
import pack_outputs as outputs


class PackChecks(unittest.TestCase):
    def setUp(self):
        self.temp = TemporaryDirectory(prefix="petal-pack-")
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name).resolve()
        self.dist = self.root / "dist"
        self.dist.mkdir()
        self.cache = self.root / "cache"

    @staticmethod
    def create(folder, names, tag):
        for name in names:
            path = folder / name
            if not name.endswith(".zip"):
                path.mkdir()
                path = path / "edition"
            path.write_text(tag, encoding="utf8")

    @staticmethod
    def snapshot(folder):
        return {f.relative_to(folder).as_posix(): f.read_bytes() for f in folder.rglob("*") if f.is_file()}

    def test_complete(self):
        draft = outputs.prepare(self.dist)
        self.create(self.dist, outputs.LOCAL, "before")
        self.create(draft, outputs.LOCAL, "after")
        other = self.dist / "world.zip"
        other.write_bytes(b"keep")
        expected = self.snapshot(draft)
        outputs.activate(draft, outputs.LOCAL, self.dist)
        self.assertEqual(self.snapshot(self.dist), {**expected, "world.zip": b"keep"})
        previous, = self.root.glob("pack-previous-*")
        self.assertEqual(self.snapshot(previous), {n: b"before" for n in expected})

    def test_interrupted_swap(self):
        draft = outputs.prepare(self.dist)
        self.create(self.dist, outputs.FULL, "original")
        self.create(draft, outputs.FULL, "replacement")
        before, proposed = self.snapshot(self.dist), self.snapshot(draft)
        rename = Path.rename
        def interrupt(p, to):
            if p == draft / outputs.CLIENT_ZIP.name:
                raise PermissionError("Simulated locked archive")
            return rename(p, to)
        with patch.object(Path, "rename", interrupt), self.assertRaises(PermissionError):
            outputs.activate(draft, outputs.FULL, self.dist)
        self.assertEqual(self.snapshot(self.dist), before)
        self.assertEqual(self.snapshot(draft), proposed)

    def test_incomplete(self):
        draft = outputs.prepare(self.dist)
        self.create(self.dist, outputs.FULL, "original")
        self.create(draft, outputs.FULL[:-1], "missing a file")
        before = self.snapshot(self.dist)
        with self.assertRaises(ValueError):
            outputs.activate(draft, outputs.FULL, self.dist)
        self.assertEqual(self.snapshot(self.dist), before)

    def test_cache(self):
        entry = {"filename": "one.jar", "primary": True, "size": 4,
                 "hashes": {"sha512":sha512(b"good").hexdigest()}, "url": "offline"}
        self.cache.mkdir()
        target = self.cache / "one.jar"
        target.write_bytes(b"past")
        with patch.object(builder, "CACHE_DIR", self.cache), \
             patch.object(builder, "http_json", return_value=[{"files": [entry]}]), \
             patch.object(builder, "download_file") as fetch:
            fetch.side_effect = lambda url, path: path.write_bytes(b"bad!")
            with self.assertRaises(ValueError):
                builder.resolve_and_cache("test")
            self.assertEqual(target.read_bytes(), b"past")
            fetch.side_effect = lambda url, path: path.write_bytes(b"good")
            self.assertEqual(builder.resolve_and_cache("test").read_bytes(), b"good")
            self.assertEqual(builder.resolve_and_cache("test"), target)
            self.assertEqual(fetch.call_count, 2)
            self.assertEqual(list(self.cache.iterdir()), [target])
            entry["filename"] = "../one.jar"
            with self.assertRaises(ValueError):
                builder.resolve_and_cache("test")


if __name__ == "__main__":
    unittest.main()
