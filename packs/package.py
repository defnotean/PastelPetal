"""Assemble the public .mrpack files from the pinned manifests and a local build."""
import json
from pathlib import Path
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED, ZIP_STORED


HERE = Path(__file__).resolve().parent
BUILD = HERE.parent / "build"


def add(archive, name, data):
    entry = ZipInfo(name)
    entry.create_system = 3
    entry.external_attr = 0o100644 << 16
    compression = ZIP_STORED if name.endswith(".jar") else ZIP_DEFLATED
    archive.writestr(entry, data, compress_type=compression, compresslevel=9)


def package(edition):
    folder = HERE / edition
    index = (folder / "modrinth.index.json").read_bytes()
    meta = json.loads(index)
    version = meta["versionId"]
    jar = BUILD / "libs" / f"pastelpetal-{version}.jar"
    with ZipFile(jar) as mod:
        fabric = json.loads(mod.read("fabric.mod.json"))
        if fabric["id"] != "pastelpetal" or fabric["version"] != version:
            raise ValueError("Build a matching version of PastelPetal first.")

    dest = BUILD / "public" / f"PastelPetal-{edition}-{version.split('+')[0]}.mrpack"
    dest.parent.mkdir(exist_ok=True, parents=True)
    with ZipFile(dest, "w") as pack:
        add(pack, "modrinth.index.json", index)
        add(pack, "overrides/mods/" + jar.name, jar.read_bytes())
        configs = folder / "client-overrides" / "config"
        for path in sorted(configs.glob("*")):
            if path.is_file() and not path.is_symlink() and path.suffix in {".toml", ".properties", ".json"}:
                add(pack, path.relative_to(folder).as_posix(), path.read_bytes())
    print(dest.name)


if __name__ == "__main__":
    for edition in ("Essential", "Full"):
        package(edition)
