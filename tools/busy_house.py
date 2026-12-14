"""Measure room reports using packaged code and real player data in a disposable GameTest."""
import argparse
from hashlib import sha256
import json
import os
from pathlib import Path
import re
import subprocess
import tempfile

from pack_setup import stage
from verify_release import ROOT, DIST, JAR, VERSION, check

BUILD = ROOT / "build"
BASE = BUILD / "pack-tests"
BIN = Path(os.environ["JAVA_HOME"]) / "bin"
FLAGS = subprocess.CREATE_NO_WINDOW | subprocess.BELOW_NORMAL_PRIORITY_CLASS if os.name == "nt" else 0
SUPPORT = {BUILD/"classes/java/gametest", BUILD/"resources/gametest"}


def args_file(file, values):
    check(all('"' not in str(v) and '\n' not in str(v) and '\r' not in str(v) for v in values),
          "Unexpected quoting in arguments")
    file.write_text("".join('"'+str(v).replace("\\","/")+'"\n' for v in values),encoding="utf8")
    return "@" + file.name


def compile_case(target):
    args = [s.strip('"') for s in (BUILD/"archive-tests/server/archive.args").read_text(encoding="utf8").splitlines()]
    base = ROOT / "src/gametest/java/ca/defnotean/pastelpetal"
    classes = target/"classes"
    classes.mkdir()
    libs = [p for p in args[args.index("-cp")+1].split(os.pathsep) if Path(p) not in SUPPORT]
    check(JAR in map(Path, libs), "Regenerate the archive test launch profile")
    sources = [base/"tests/Players.java", base/"petalborn/BusyHouseChecks.java"]
    options = ["--release", "25", "-proc:none", "-encoding", "UTF-8", "-cp", os.pathsep.join(libs),
               "-d", classes, *sources]
    subprocess.run([BIN/"javac", args_file(target/"compile.args", options)], cwd=target, check=True,
                   creationflags=FLAGS, stdin=subprocess.DEVNULL, timeout=100)
    entry = "ca.defnotean.pastelpetal.petalborn.BusyHouseChecks"
    metadata = {"schemaVersion":1, "id":"pastelpetal_tests", "version":"1.0", "environment":"server",
                "entrypoints":{"fabric-gametest":[entry]}}
    (classes/"fabric.mod.json").write_text(json.dumps(metadata),encoding="utf8")
    return classes


def run(edition, compile_only):
    BASE.mkdir(exist_ok=True)
    target = Path(tempfile.mkdtemp(dir=BASE,prefix="server-house-"))
    print("Room test", edition, target.name, flush=True)
    if not compile_only:
        folder = DIST / ("server-mods" if edition=="full" else "client-staging")
        ids = stage(target,folder,client=False)
        check(len(ids)==(36 if edition=="full" else 2),"Unexpected server mod count")
    classes = compile_case(target)
    if compile_only:
        return
    (target/"isolated").touch()
    (target/"server.properties").write_text("view-distance=3\nsimulation-distance=3\n",encoding="ascii")
    config = target/"launch.cfg"
    lines = (BUILD/"archive-tests/launch.cfg").read_text(encoding="utf8").splitlines()
    config.write_text("".join(s+"\n" for s in lines if not s.strip().startswith("fabric.classPathGroups=")),encoding="utf8")
    args = [s.strip('"') for s in (target/"archive.args").read_text(encoding="utf8").splitlines()]
    args = [s if not s.startswith("-Dfabric.dli.config=") else "-Dfabric.dli.config="+config.as_posix() for s in args]
    at = args.index("-cp")+1
    parts = args[at].split(os.pathsep)
    kept = [p for p in parts if Path(p) not in SUPPORT]
    check(len(parts)-len(kept)==2,"Remove the other GameTest fixtures before using this world")
    args[at] = os.pathsep.join([classes.as_posix(), *kept])
    trace = target/"trace.txt"
    with trace.open("wb") as stream:
        proc = subprocess.run([BIN/"java", args_file(target/"house.args",args)],cwd=target,timeout=240,
                              creationflags=FLAGS,stdin=subprocess.DEVNULL,stdout=stream,stderr=subprocess.STDOUT)
    text = trace.read_text(encoding="utf8",errors="replace")
    for line in text.splitlines():
        if any(k in line for k in ("ROOM_SAMPLE", "required tests", "Verified room", "AssertionError",
                                   "Test failed", "Caused by:", "has failed", "Exception in thread")):
            print(line[:220].encode("ascii","replace").decode(), flush=True)
    pattern = r"ROOM_SAMPLE players=(\d+) mode=(moved|repeat) samples=(\d+) median_ns=(\d+) p95_ns=(\d+) max_ns=(\d+)"
    runs = re.findall(pattern, text)
    check(proc.returncode==0 and "Verified room caching" in text and "required tests passed" in text,
          "Unfinished room test. Inspect the trace in " + target.name)
    check(len(runs)==4 and {(r[0],r[1]) for r in runs}=={(n,m) for n in ("2","16") for m in ("moved","repeat")},
          "Missing room measurements")
    results = []
    for players, mode, n, med, p95, high in runs:
        check(int(n)==120 and 0<int(med)<=int(p95)<=int(high),"Incorrect timing statistics")
        results.append(dict(players=int(players),mode=mode,samples=int(n),median_ns=int(med),p95_ns=int(p95),max_ns=int(high)))
    archive = sha256((target/"mods"/JAR.name).read_bytes()).hexdigest()
    check(archive==sha256(JAR.read_bytes()).hexdigest(), "Archive changed during the run")
    receipt = dict(edition=edition,version=VERSION,sha256=archive,fixture=target.relative_to(BUILD).as_posix(),
                   trace=sha256(trace.read_bytes()).hexdigest(),batches=results)
    output = BUILD/"reports/playtests"/archive/edition
    output.mkdir(parents=True,exist_ok=True)
    (output/"room-times.json").write_text(json.dumps(receipt,indent=2)+"\n",encoding="utf8")


if __name__=="__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("edition",choices=("essential","full"))
    parser.add_argument("--compile-only",action="store_true")
    opts = parser.parse_args()
    run(opts.edition,opts.compile_only)
