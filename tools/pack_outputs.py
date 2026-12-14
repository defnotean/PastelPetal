"""Prepare releases beside the existing packs. Roll back a failed directory swap."""
from pathlib import Path
from tempfile import mkdtemp
import stat

from verify_release import CLIENT_ZIP, SERVER_ZIP, ESSENTIAL_ZIP, PROJECT_ZIP, DIST, check

FULL = ("client-pack", "server-mods", CLIENT_ZIP.name, SERVER_ZIP.name)
LOCAL = FULL + ("client-staging", ESSENTIAL_ZIP.name, PROJECT_ZIP.name)


def direct(path, parent):
    check(path.parent == parent and path.resolve() == parent.resolve() / path.name and not path.is_symlink(),
          "Expected a direct child of the build directory")
    if path.exists():
        check(not getattr(path.stat(), "st_file_attributes", 0) & getattr(stat, "FILE_ATTRIBUTE_REPARSE_POINT", 1024),
              "Keep linked directories out of the release")
    return path


def prepare(folder=DIST):
    base = folder.parent
    direct(base, base.parent)
    base.mkdir(parents=True, exist_ok=True)
    direct(folder, base)
    return Path(mkdtemp(dir=base, prefix="pack-candidate-"))


def activate(candidate, names, folder=DIST):
    """Install only the audited files. Keep the previous ones together for recovery."""
    base = folder.parent
    direct(base, base.parent)
    direct(candidate, base)
    direct(folder, base)
    check(candidate.name.startswith("pack-candidate-") and candidate != folder, "Unexpected candidate")
    check(tuple(names) in (FULL, LOCAL), "Unknown output set")
    for name in names:
        source = direct(candidate / name, candidate)
        check(source.is_dir() if "." not in name else source.is_file(), "Missing output " + name)
        direct(folder / name, folder)
    folder.mkdir(exist_ok=True)
    backup = Path(mkdtemp(dir=base, prefix="pack-previous-"))
    previous, installed = [], []
    try:
        for name in names:
            dest = folder / name
            if dest.exists():
                dest.rename(backup / name)
                previous.append(name)
            (candidate / name).rename(dest)
            installed.append(name)
    except BaseException:
        for name in reversed(installed):
            (folder / name).rename(candidate / name)
        for name in reversed(previous):
            (backup / name).rename(folder / name)
        raise
    if previous:
        print("Prior pack files retained in", backup.name)
    else:
        backup.rmdir()
    if not any(candidate.iterdir()):
        candidate.rmdir()
