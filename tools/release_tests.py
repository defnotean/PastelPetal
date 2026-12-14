"""Run the player scenarios on the built archive, sequentially, in disposable test worlds.

Windows only. All clients go through visual_check.py's private desktop and audio guards.
The Full configuration uses the local, offline build/dist dependencies. No launchers.
"""
from __future__ import annotations

import argparse
from hashlib import sha256
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import time

from verify_release import DIST, JAR, ROOT, VERSION, check
from package_cottage import ARCHIVE, STATION_ARCHIVE

BUILD = ROOT / "build"
SINGLE = BUILD / "visual-test"
GENERAL = """
core fashion pets rooms cafe social photo movie music
mixing mixplay mixorders mixitems mixbook
sky stars festivals plush lagoon drafts wild garden perfume
cards treasures mirror companions outings recipes home bookmarks creative
album palettes backpack events finder lookbook interiors close swap
salon regulars sketch firstday scrapbook viewfinder table quilt controls
reading meadow tableware preview walks wildstart cottage cottagetour cottagestyle cottagehomecoming cottagetiming
""".split()
ORIGINS = """
origins originforms originanimals originflight originclimb originweather
originfox originocean originriver originstars originlantern originwoods
originhoney origincrystal origindream originsugar originherbs originhuman
originmusic originfitting originornaments originrain originshore originshelter
origindim originframes originpool originguide
""".split()
STATION = ["station", "stationcards", "stationorders", "stationtour"]
CASES = GENERAL + ORIGINS + STATION
PAIRED = ["pair", "stationpair"]
ERRORS = ("Client gametests failed with an exception", "java.lang.AssertionError:",
          "Minecraft has crashed!", "Uncaught exception in thread", "NoSuchMethodError:",
          "Failed to load registries", "Could not load required mod")
PAIR = ["pairhost", "pairguest"]


def trace_file(folder, name, role):
    return folder / (("station_" if name == "stationpair" else "") + role + ".txt")


def digest(file: Path) -> str:
    return sha256(file.read_bytes()).hexdigest()


def run(name: str, edition: str, folder: Path, expected: str) -> dict:
    full = edition == "full"
    folder.mkdir(parents=True, exist_ok=True)
    launcher = folder / (name + ".log")
    mods = DIST / "client-pack" / "mods"
    if name in PAIRED:
        call = ["tools/paired_check.py"] + (["--mods", str(mods)] if full else [])
        if name == "stationpair":
            call.append("--station")
    elif name == "server":
        call = ["tools/compatibility.py", "server", str(DIST / "server-mods")]
    elif full:
        call = ["tools/compatibility.py", "client", str(mods), "--scenario", name]
    else:
        call = ["tools/visual_check.py", name, "--jar"]
    print(edition, "starting", name, flush=True)
    started = time.monotonic()
    result = {"case":name, "edition":edition, "sha256":expected, "version":VERSION, "pass":False}
    try:
        check(digest(JAR)==expected, "Archive changed during the test run")
        if name.startswith("cottage"):
            result["cottage"]=digest(ARCHIVE)
        if name.startswith("station"):
            result["station"]=digest(STATION_ARCHIVE)
        with launcher.open("wb") as log:
            process = subprocess.run([sys.executable, "-X", "utf8", *call], cwd=ROOT, stdout=log,
                stderr=subprocess.STDOUT, stdin=subprocess.DEVNULL, creationflags=subprocess.CREATE_NO_WINDOW)
        output = launcher.read_text(encoding="utf8", errors="replace")
        roots = {name:SINGLE}
        if name in PAIRED:
            key=re.search(r"Local two-client check (duet-[a-z0-9_-]+)",output)
            check(key, "Missing two-client results")
            group=SINGLE/"pairs"/key[1]
            roots={role:group/role for role in PAIR}
        elif full:
            key=re.search(r"Isolated pack: ((?:client|server)-[a-z0-9_-]+)",output)
            check(key, "Missing compatibility results")
            roots={name:BUILD/"pack-tests"/key[1]}
        result["fixtures"]=[root.relative_to(BUILD).as_posix() for root in roots.values()]
        result["traces"]={}
        result["code"]=process.returncode
        for role, root in roots.items():
            data=(root/"trace.txt").read_bytes()
            trace_file(folder,name,role).write_bytes(data)
            result["traces"][role]=sha256(data).hexdigest()
            trace=data.decode("utf8",errors="replace")
            if full:
                check(digest(root/"mods"/JAR.name)==expected, "Wrong archive in Full edition")
                result["local_jars"]=len(list((root/"mods").glob("*.jar")))
                check(result["local_jars"]==(36 if name=="server" else 42),"Unexpected mod count")
            failure=next((line for line in trace.splitlines() if any(e in line for e in ERRORS)),None)
            check(failure is None, failure)
            if name=="server":
                check("Verified packaged server origin "+JAR.name in trace, "Server jar not verified")
                match=re.search(r"All (\d+) required tests passed",trace)
                check(match is not None, "Incomplete server tests")
                result["tests"]=int(match[1])
            else:
                check("Verified packaged client origin "+JAR.name in trace, "Client jar not verified")
                check(f"Completed client scenario [{role}]" in trace, f"{role} did not finish")
                if name in PAIRED:
                    check("Duet complete" in trace, f"{role} disconnected early")
                    check("Both halves served with their own toppings" in trace, f"{role} missed the shared drink")
        if name.startswith("station"):
            check(result["station"] == digest(STATION_ARCHIVE), "Station changed during a test")
            check(result["station"] in output, "The test did not open the selected station archive")
        check(process.returncode==0, f"Exit code {process.returncode}. Check {launcher.name}")
        check(digest(JAR)==expected, "Archive changed during a scenario")
        result["pass"]=True
    except (ValueError, OSError) as error:
        result["error"]=str(error)
    result["seconds"]=round(time.monotonic()-started,1)
    print(edition, name, "PASS" if result["pass"] else "FAIL",result["seconds"],result.get("error",""), flush=True)
    (folder/(name+".json")).write_text(json.dumps(result,indent=2)+"\n",encoding="utf8")
    return result


def report(edition, folder, names, expected):
    passed=[]
    failed=[]
    missing=[]
    for name in names:
        file=folder/(name+".json")
        if not file.is_file():
            missing.append(name)
            continue
        result=json.loads(file.read_text(encoding="utf8"))
        valid=(result["case"]==name and result["pass"] and result["edition"]==edition
               and result["sha256"]==expected and result["version"]==VERSION)
        if valid and name.startswith("station"):
            valid=STATION_ARCHIVE.is_file() and result.get("station")==digest(STATION_ARCHIVE)
        if valid and "cottage" in result:
            valid=ARCHIVE.exists() and result["cottage"]==digest(ARCHIVE)
        if valid:
            roles=PAIR if name in PAIRED else [name]
            valid=all(trace_file(folder,name,role).is_file() and
                      result["traces"].get(role)==digest(trace_file(folder,name,role)) for role in roles)
        (passed if valid else failed).append(name)
    print(edition,len(passed),"of",len(names),"passed for",expected)
    if failed: print("Failed or obsolete:",*failed)
    if missing: print("No results:",*missing)
    return 1 if failed or missing else 0


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("edition",choices=["essential","full"])
    parser.add_argument("cases",nargs="*",help="Scenario names. Omit to run the entire edition.")
    parser.add_argument("--report",action="store_true",help="Only verify receipts and saved test traces.")
    parser.add_argument("--list",action="store_true",help="Show scenario names and exit.")
    args=parser.parse_args()
    suite=(["server"] if args.edition=="full" else [])+CASES+PAIRED
    check(len(set(suite))==len(suite), "Duplicate scenario")
    if args.list:
        print(*suite)
        return 0
    check(os.name=="nt","Private desktop tests require Windows")
    chosen=args.cases or suite
    check(len(chosen)==len(set(chosen)) and all(n in suite for n in chosen),"Unknown or repeated case")
    identifier=digest(JAR)
    folder=BUILD/"reports"/"playtests"/identifier/args.edition
    if not args.report:
        check((SINGLE/"archive.args").exists(),"Run gradlew prepareArchiveTests first")
        for name in chosen:
            run(name,args.edition,folder,identifier)
    return report(args.edition,folder,chosen,identifier)


if __name__=="__main__":
    sys.exit(main())
