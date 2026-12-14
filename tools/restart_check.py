"""Run two server JVMs against one disposable world with the actual staged mod dependencies."""
import argparse
from hashlib import sha256
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
from uuid import uuid4
from xml.etree import ElementTree

from pack_setup import stage
from verify_release import ROOT, DIST, JAR, VERSION, check

BUILD = ROOT / "build"


def digest(path):
    return sha256(path.read_bytes()).hexdigest()


def verify(edition):
    packed = edition == "full"
    base = BUILD / "pack-tests"
    base.mkdir(exist_ok=True)
    target = Path(tempfile.mkdtemp(dir=base, prefix="server-cold-"))
    print("Cold restart", edition, target.name, flush=True)
    jars = stage(target, DIST / ("server-mods" if packed else "client-staging"), client=False)
    check(len(jars) == (36 if packed else 2), "Unexpected mod set")
    archive = target / "mods" / JAR.name
    identity = str(uuid4())
    java = Path(os.environ["JAVA_HOME"]) / "bin" / ("java.exe" if os.name == "nt" else "java")
    flags = (subprocess.CREATE_NO_WINDOW | subprocess.BELOW_NORMAL_PRIORITY_CLASS) if os.name == "nt" else 0
    receipt = {"edition":edition, "version":VERSION, "sha256":digest(JAR), "local_jars":len(jars),
               "fixture":target.relative_to(BUILD).as_posix(), "traces":{}, "tests":{}}
    suites = []
    for phase in ("seed", "verify"):
        check(digest(archive) == receipt["sha256"], "Wrong staged archive")
        report = target / "reports/results.xml"
        check(not report.exists(), "Old test report still present")
        log = target / (phase + ".log")
        with log.open("wb") as stream:
            proc = subprocess.run([java, "-Dpetal.restart=" + phase, "-Dpetal.identity=" + identity,
                                   "@archive.args"], cwd=target, stdout=stream, stderr=subprocess.STDOUT,
                                  stdin=subprocess.DEVNULL, timeout=300, creationflags=flags)
        trace = log.read_text(encoding="utf8", errors="replace")
        passed = re.search(r"All (\d+) required tests passed", trace)
        for line in trace.splitlines():
            if any(s in line for s in ("restart checks completed", "Verified packaged", "required tests",
                                       "AssertionError", "has failed", "Incompatible mod set")):
                print(line[:210].encode("ascii", errors="replace").decode(), flush=True)
        check(proc.returncode == 0 and passed and "java.lang.AssertionError:" not in trace and
              "Cozy restart checks completed: " + phase in trace and
              "Verified packaged server origin " + JAR.name in trace, "Incomplete " + phase)
        xml = ElementTree.parse(report)
        names = {entry.get("name") for entry in xml.iter("testcase")}
        check(not list(xml.iter("failure")) and not list(xml.iter("error")) and
              not list(xml.iter("skipped")) and len(names) == int(passed[1]), "Invalid XML for " + phase)
        receipt["tests"][phase] = len(names)
        receipt["traces"][phase] = digest(log)
        suites.append(names)
        report.replace(target / "reports" / (phase + ".xml"))
        profiles = list(target.glob("*/pastelpetal_profiles.json"))
        check(len(profiles) == 1 and identity in json.loads(profiles[0].read_text(encoding="utf8")),
              "The same player must be saved after " + phase)
        shutil.copyfile(profiles[0], target / (phase + ".json"))
    check(suites[0] == suites[1], "Test names changed between runs")
    check(digest(JAR) == receipt["sha256"], "Build changed during the test")
    output = BUILD / "reports/playtests" / receipt["sha256"] / edition
    output.mkdir(parents=True, exist_ok=True)
    (output / "restart.json").write_text(json.dumps(receipt, indent=2) + "\n", encoding="utf8")
    print("Verified cold restart with", len(jars), "mods and", len(suites[0]), "tests per process.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("edition", choices=("essential", "full"))
    verify(parser.parse_args().edition)
