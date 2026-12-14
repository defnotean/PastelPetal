"""Load a full tasting book twice and exercise competing invitations and tight bags offline."""
import argparse
import json
import os
from pathlib import Path
import subprocess
import tempfile
from uuid import uuid4

from busy_house import BASE, BIN, BUILD, FLAGS, SUPPORT, args_file
from pack_setup import stage
from restart_check import digest
from verify_release import ROOT, DIST, JAR, VERSION, check

SOURCE = ROOT / "src/gametest/java/ca/defnotean/pastelpetal"
CASES = [SOURCE / "tests/Players.java", SOURCE / "cafe/TastingFlight.java"]
PHASES = ("first", "restore", "reopen")


def arguments(path):
    return [line.strip('"') for line in path.read_text(encoding="utf8").splitlines()]


def remove_other_tests(values):
    paths = values[values.index("-cp")+1].split(os.pathsep)
    libs = [x for x in paths if Path(x) not in SUPPORT]
    check(len(paths) - len(libs) == len(SUPPORT), "Expected the regular GameTest class and resource paths")
    return libs


def prepare(target):
    profile = BUILD / "archive-tests/server/archive.args"
    libs = remove_other_tests(arguments(profile))
    check(JAR in map(Path, libs), "Prepare the archive tests for this version first")
    classes = target / "classes"
    classes.mkdir()
    options = ["--release", "25", "-proc:none", "-encoding", "UTF-8", "-cp", os.pathsep.join(libs),
               "-d", classes, *CASES]
    subprocess.run([BIN / "javac", args_file(target / "compile.args", options)], cwd=target,
                   stdin=subprocess.DEVNULL, timeout=100, creationflags=FLAGS, check=True)
    entry = "ca.defnotean.pastelpetal.cafe.TastingFlight"
    metadata = {"schemaVersion": 1, "id": "pastelpetal_tests", "version": "1.0", "environment": "server",
                "entrypoints": {"fabric-gametest": [entry]}}
    (classes / "fabric.mod.json").write_text(json.dumps(metadata), encoding="utf8")
    (target / "isolated").touch()
    (target / "server.properties").write_text("view-distance=3\nsimulation-distance=3\n", encoding="ascii")
    config = target / "launch.cfg"
    lines = (BUILD / "archive-tests/launch.cfg").read_text(encoding="utf8").splitlines()
    config.write_text("".join(s+"\n" for s in lines if not s.strip().startswith("fabric.classPathGroups=")), encoding="utf8")
    args = arguments(target / "archive.args")
    args = ["-Dfabric.dli.config=" + config.as_posix() if s.startswith("-Dfabric.dli.config=") else s for s in args]
    args[args.index("-cp")+1] = os.pathsep.join([classes.as_posix(), *remove_other_tests(args)])
    return args_file(target / "flight.args", args)


def run(edition):
    from test_report import check_xml, confirm_dependencies
    BASE.mkdir(exist_ok=True)
    target = Path(tempfile.mkdtemp(dir=BASE, prefix="server-flight-"))
    print("Tasting flight", edition, target.name, flush=True)
    key = digest(JAR)
    identity = str(uuid4())
    source = DIST / ("server-mods" if edition == "full" else "client-staging")
    mods = stage(target, source, client=False)
    check(len(mods) == (36 if edition == "full" else 2), "Unexpected size of the local mod set")
    confirm_dependencies(target, edition, True)
    launch = prepare(target)
    report = dict(edition=edition, version=VERSION, sha256=key, fixture=target.relative_to(BUILD).as_posix(),
                  sources={path.name: digest(path) for path in CASES}, traces={}, results={})
    for phase in PHASES:
        log = target / (phase + ".log")
        xml = target / "reports/results.xml"
        check(not xml.exists() and not log.exists(), "Expected a fresh test output")
        check(key == digest(target / "mods" / JAR.name), "Incorrect local JAR")
        with log.open("wb") as out:
            proc = subprocess.run([BIN / "java", "-Dflight.phase=" + phase, "-Dflight.identity=" + identity, launch],
                                  stdin=subprocess.DEVNULL, stdout=out, stderr=subprocess.STDOUT, cwd=target,
                                  timeout=300, creationflags=FLAGS)
        text = log.read_text(encoding="utf8", errors="replace")
        for line in text.splitlines():
            if any(s in line for s in ("Tasting flight", "required tests", "AssertionError", "has failed", "Caused by:")):
                print(line[:205].encode("ascii", "replace").decode(), flush=True)
        check(proc.returncode == 0, "The " + phase + " process failed")
        names = check_xml(xml, text)
        check(len(names) == 4 and "Tasting flight verified staged JAR and completed " + phase in text and
              "Tasting flight protected both players" in text and "Tasting flight inventory checks" in text,
              "Incomplete tests during " + phase)
        profiles = list(target.glob("*/pastelpetal_profiles.json"))
        check(len(profiles) == 1 and identity in json.loads(profiles[0].read_text(encoding="utf8")),
              "The same player must be saved after " + phase)
        report["traces"][phase] = digest(log)
        report["results"][phase] = names
        xml.rename(xml.with_name(phase + ".xml"))
    check(digest(JAR) == key, "Mod changed while testing")
    output = BUILD / "reports/playtests" / key / edition
    output.mkdir(parents=True, exist_ok=True)
    (output / "tasting-flight.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf8")
    print("Checked a full tasting book on three starts with", len(mods), "mods.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("edition", choices=("essential", "full"))
    run(parser.parse_args().edition)
