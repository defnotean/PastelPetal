"""Produce a portable test report after both edition suites, cold starts and upgrades.

Checks the saved traces, world export, actual runtime JARs and the delivered archives.
Does not publish client logs, filesystem paths, player names, IDs or world files.
"""
from collections import Counter
from functools import cache
from hashlib import sha256
import json
from pathlib import Path
import re
from xml.etree import ElementTree
from zipfile import ZipFile

from release_tests import BUILD, CASES, ORIGINS, ERRORS, PAIR, PAIRED, trace_file, report
from verify_release import ROOT, JAR, DIST, VERSION, PROPS, check, verify
from package_cottage import ARCHIVE, STATION_ARCHIVE


def digest(path):
    result = sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(512 * 1024), b""):
            result.update(chunk)
    return result.hexdigest()


def read(path):
    return json.loads(path.read_text(encoding="utf8"))


def fixture(name):
    base = BUILD.resolve()
    path = (base / name).resolve(strict=True)
    check(path.is_relative_to(base) and path.is_dir(), "Expected a local test fixture")
    return path


def inventory(folder):
    return {f.name: digest(f) for f in sorted(folder.glob("*.jar"))}


@cache
def expected(edition, server):
    folder = DIST / ("client-staging" if edition == "essential" else "server-mods" if server else "client-pack/mods")
    jars = inventory(folder)
    api, = folder.glob("fabric-api-*.jar")
    with ZipFile(api) as archive:
        version = json.loads(archive.read("fabric.mod.json"))["version"]
    check(jars.get(JAR.name) == digest(JAR), "Package the release before auditing dependencies")
    return jars, version


def confirm_dependencies(folder, edition, server, migration=False):
    jars, _ = expected(edition, server)
    wanted = dict(jars)
    if migration:
        wanted.pop(JAR.name)
    check(inventory(folder / "mods") == wanted, "Dependency mismatch in " + folder.name)


def known_diagnostic(line):
    # Retain a count of environmental messages. All other errors need investigation.
    for phrase, label in (
        ("Mod Menu/Fabric Update Checker", "Offline loader update check"),
        ("Mod Menu/Update Checker", "Offline mod update check"),
        ("Illegal option value 0 for Anisotropic Filtering", "Renderer option default"),
        ("loader_get_json: Failed to open JSON file", "External graphics overlay manifest"),
        ("No rules matched mixin 'perf.dynamic_resources'", "ModernFix optional rule"),
    ):
        if phrase in line:
            return label
    return None


def inspect_log(file, edition, server, diagnostics, old=False):
    text = file.read_text(encoding="utf8", errors="replace")
    desired = old if isinstance(old,str) else "1.0.1+26.4" if old else VERSION
    check("Loading Minecraft " + PROPS["minecraft_version"] + " with Fabric Loader " + PROPS["loader_version"] in text,
          "Unexpected game runtime in " + file.name)
    check("- fabric-api " + expected(edition, server)[1] + "\n" in text, "Unexpected Fabric API in " + file.name)
    check("- pastelpetal " + desired + "\n" in text, "Wrong mod version in " + file.name)
    check(not any(message in text for message in ERRORS), "Failure recorded in " + file.name)
    for line in text.splitlines():
        if "/ERROR]" in line:
            known = known_diagnostic(line)
            check(known is not None, "New error in " + file.name + " • " + line[:155])
            diagnostics[known] += 1
        if "/WARN]" in line and "pastelpetal" in line.lower():
            raise ValueError("PastelPetal warning in " + file.name + " • " + line[:155])
    return text


def check_xml(xml, text):
    suite = ElementTree.parse(xml)
    members = [entry.get("name") for entry in suite.iter("testcase")]
    check(members and not any(list(suite.iter(k)) for k in ("failure", "error", "skipped")),
          "Invalid results in " + xml.name)
    check(len(members) == len(set(members)) and f"All {len(members)} required tests passed" in text,
          "Test count mismatch in " + xml.name)
    return sorted(members)


def lifecycle(directory, key, label, edition, diagnostics):
    receipt = read(directory / (label + ".json"))
    check(receipt["sha256"] == key and receipt["version"] == VERSION and receipt["edition"] == edition,
          "Stale " + label + " test")
    root = fixture(receipt["fixture"])
    restart = label == "restart"
    prior = "2.0.0+26.4" if label=="upgrade2" else "1.0.1+26.4"
    if not restart:
        check(receipt["from"]==prior, "Wrong upgrade source")
    if restart or edition == "full":
        confirm_dependencies(root, edition, True, not restart)
    phases = ("seed", "verify") if restart else ("seed", "update", "reload")
    counts = {}
    tests = []
    for phase in phases:
        log = root / (phase + ".log")
        check(receipt["traces"][phase] == digest(log), "Changed trace for " + phase)
        text = inspect_log(log, edition, True, diagnostics, prior if not restart and phase=="seed" else False)
        names = check_xml(root / "reports" / (phase + ".xml"), text)
        if tests:
            check(tests == names, "Different tests between consecutive starts")
        tests = names
        counts[phase] = len(names)
        if restart:
            check("Cozy restart checks completed: " + phase in text and "Verified packaged server origin " + JAR.name in text,
                  "Missing restart verification")
        else:
            check("Upgrade passed " + phase + " with " in text, "Missing upgrade verification")
    return counts, tests


def room_batches(directory, key, edition, diagnostics):
    receipt = read(directory / "room-times.json")
    check(receipt["sha256"] == key and receipt["edition"] == edition and receipt["version"] == VERSION,
          "Stale room test")
    where = fixture(receipt["fixture"])
    confirm_dependencies(where, edition, True)
    log = where / "trace.txt"
    check(receipt["trace"] == digest(log), "Changed room trace")
    text = inspect_log(log, edition, True, diagnostics)
    check("Verified room caching, movement, expiry and player separation" in text and
          "Failed to deliver packet" not in text, "Room simulation did not finish cleanly")
    check_xml(where / "reports/results.xml", text)
    data = receipt["batches"]
    check(len(data) == 4 and {(b["players"], b["mode"]) for b in data} ==
          {(n, metric) for n in (2, 16) for metric in ("moved", "repeat")}, "Missing batch")
    for b in data:
        expected_line = ("ROOM_SAMPLE players={players} mode={mode} samples={samples} "
                         "median_ns={median_ns} p95_ns={p95_ns} max_ns={max_ns}").format(**b)
        check(b["samples"] == 120 and expected_line in text, "Room timings differ from the trace")
    return data


def tasting_flight(directory, key, edition, diagnostics):
    receipt = read(directory / "tasting-flight.json")
    check(receipt["sha256"] == key and receipt["edition"] == edition and receipt["version"] == VERSION,
          "Stale tasting book test")
    where = fixture(receipt["fixture"])
    confirm_dependencies(where, edition, True)
    source = ROOT / "src/gametest/java/ca/defnotean/pastelpetal"
    files = [source / "tests/Players.java", source / "cafe/TastingFlight.java"]
    check(receipt["sources"] == {f.name: digest(f) for f in files}, "Tasting test source changed")
    expected_names = {"minecraft:always_pass", "pastelpetal_tests:tasting_flight_carry_over",
                      "pastelpetal_tests:tasting_flight_close_calls", "pastelpetal_tests:tasting_flight_supplies"}
    phases = ("first", "restore", "reopen")
    totals = None
    for phase in phases:
        trace = where / (phase + ".log")
        check(receipt["traces"][phase] == digest(trace), "Tasting trace changed")
        text = inspect_log(trace, edition, True, diagnostics)
        names = check_xml(where / "reports" / (phase + ".xml"), text)
        check(set(names) == expected_names and receipt["results"][phase] == names,
              "Incomplete tasting book checks")
        check("Tasting flight verified staged JAR and completed " + phase +
              " with 30 different stacks, 32 favorites, 15 cards and 6 notes" in text and
              "Tasting flight protected both players through changed drinks, competing invitations, disconnects and full stacks"
              in text, "Missing tasting book or invitation checks")
        samples = re.findall(r"Tasting flight inventory checks (\d+) with (\d+) deliveries and (\d+) refusals", text)
        check(len(samples) == 1, "Missing drink inventory results")
        count, accepted, declined = map(int, samples[0])
        check(count == accepted + declined == 4200 and min(accepted, declined) > 0, "Incomplete bag checks")
        summary = dict(cases=count, deliveries=accepted, refusals=declined)
        check(totals is None or totals == summary, "Inventory changed across restarts")
        totals = summary
    return dict(phases=list(phases), inventory_per_phase=totals, drink_stacks=30, favorites=32, cards=15, notes=6)


def cottage_timings(text):
    rows = []
    for line in text.splitlines():
        if "COTTAGE_SAMPLE " not in line:
            continue
        groups = re.fullmatch(
            r"scene=(arrival|butterfly) mode=(inside|between|cpu) samples=(\d+) "
            r"median_ns=(\d+) p95_ns=(\d+) max_ns=(\d+) over50ms=(\d+)",
            line.split("COTTAGE_SAMPLE ", 1)[1].strip())
        check(groups is not None, "Malformed cottage timing")
        scene, mode = groups[1], groups[2]
        n, median, p95, worst, slow = map(int, groups.groups()[2:])
        check(n == 200 and 0 <= median <= p95 <= worst and 0 <= slow <= n, "Invalid timing data")
        rows.append(dict(scene=scene, mode=mode, samples=n, median_ns=median, p95_ns=p95,
                         max_ns=worst, over50ms=slow))
    metrics = {"inside", "between"}
    if any(row["mode"] == "cpu" for row in rows):
        metrics.add("cpu")
    check(len(rows) == 2 * len(metrics) and {(row["scene"], row["mode"]) for row in rows} ==
          {(area, key) for area in ("arrival", "butterfly") for key in metrics}, "Missing samples")
    return rows


MIXING_CHECKS = {
    "mixing": "Mixed and reproduced Rain Dance from the private cookbook, sipped one from a stack",
    "mixplay": "Checked drag, cancel, undo, keyboard, compact layout, reduced motion and both gestures",
    "mixorders": "their usual and checked the visit note",
    "mixitems": "Verified 2160 mixed drink render states",
    "mixbook": "Opened all 15 illustrated tasting cards and earned Blend Artist",
    "cottage": "Made Meadow Kiss at the porch bar with ingredients from the mint fridge",
    "pair": "Both halves served with their own toppings",
    "station": "Tasted all four ticket recipes, released the whistle song and opened the picnic",
    "stationcards": "Tasted the entire menu with ingredients from one counter in Survival",
    "stationorders": "Tasted all six guest orders from a newly claimed drinks-only till",
    "stationtour": "Verified exported Starling Station for stationtour",
    "stationpair": "Both players mixed at Starling Station",
}


def edition_summary(edition, key):
    print("Checking the", edition, "edition", flush=True)
    directory = BUILD / "reports/playtests" / key / edition
    full = edition == "full"
    names = (["server"] if full else []) + CASES + PAIRED
    check(report(edition, directory, names, key) == 0, "Run and verify the complete test suite first")
    diagnostics = Counter()
    origins = ROOT / "src/main/java/ca/defnotean/pastelpetal/petalborn"
    people = dict(re.findall(r'^    ([A-Z_]+)\("[a-z_]+","([^"]+)"',
                             (origins / "Origin.java").read_text(encoding="utf8"), re.M))
    frames = dict(re.findall(r'case ([A-Z_]+) -> page\("([^"]+)"',
                             (origins / "Epilogue.java").read_text(encoding="utf8")))
    check(people.keys() == frames.keys() and len(people) == 16, "Incomplete origin catalog")
    stories = {}
    delays = {}
    samples = []
    cold, tests = lifecycle(directory, key, "restart", edition, diagnostics)
    upgrade, _ = lifecycle(directory, key, "upgrade", edition, diagnostics)
    cafe, _ = lifecycle(directory, key, "upgrade2", edition, diagnostics)
    timings = room_batches(directory, key, edition, diagnostics)
    tasting = tasting_flight(directory, key, edition, diagnostics)
    for name in names:
        case = read(directory / (name + ".json"))
        is_server = name == "server"
        roles = PAIR if name in PAIRED else [name]
        check(case["code"] == 0 and len(roles) == len(case["fixtures"]), "Incomplete run for " + name)
        for role, where in zip(roles, case["fixtures"]):
            log = trace_file(directory, name, role)
            text = inspect_log(log, edition, is_server, diagnostics)
            gaps = [int(s) for s in re.findall(r"Can't keep up!.*?Running (\d+)ms", text)]
            if gaps:
                delays[log.stem] = dict(messages=len(gaps), largest_ms=max(gaps))
            if name == "cottagetiming":
                samples = cottage_timings(text)
            if name == "cottagehomecoming":
                check("Returned to an independent Kitsune story after visiting a second world as Cloudkin" in text,
                      "Incomplete world-switch check")
            side = "server" if is_server else "client"
            check("Verified packaged " + side + " origin " + JAR.name in text, "Wrong archive for " + role)
            if full:
                f = fixture(where)
                confirm_dependencies(f, edition, is_server)
                check(digest(f / "trace.txt") == digest(log), "Trace mismatch for " + role)
            if is_server:
                check(check_xml(f / "reports/results.xml", text) == tests, "Different suite in the Full pack")
            else:
                check("Completed client scenario [" + role + "]" in text, "Unfinished client " + role)
                for person, title in re.findall(r"Completed ([A-Z_]+) and received ([^\n\r]+)", text):
                    check(frames.get(person) == title and name in ORIGINS, "Unverified story prize " + title)
                    stories[people[person]] = {"scenario":name, "frame":title}
                if name == "mixing":
                    check("Rechecked changing supplies and a full bag at checkout" in text, "Missing stock checks")
                if name == "companions":
                    check("Corgi ran out, picked up a twig and brought it back for a single reward" in text,
                          "Missing fetch animation or return")
                if name in ("station", "stationcards", "stationorders"):
                    check(text.count("Verified Survival station save " + name) == 2, "Station reload not verified")
                if name in MIXING_CHECKS:
                    check(MIXING_CHECKS[name] in text, "Missing drink check for " + role)
                if name in PAIRED:
                    check("Duet complete" in text, "Incomplete two-player session")
    check(set(stories) == set(people.values()), "Missing story completions in " + edition)
    check(samples, "Missing cottage timing case")
    return dict(client_mods=len(expected(edition, False)[0]), server_mods=len(expected(edition, True)[0]),
                fabric_api=expected(edition, False)[1], scenarios_passed=names, cold_restart=cold,
                mixing_checks=MIXING_CHECKS, tasting_flight=tasting,
                stories_completed=stories, upgrade_from_1_0_1=upgrade, upgrade_from_2_0_0=cafe, room_report_batches=timings,
                diagnostics=dict(sorted(diagnostics.items())), behind_schedule=delays,
                cottage_timings=samples), tests


def main():
    result = verify(dist=True)
    key = result["jar_sha256"]
    check(result.get("cottage_sha256") == digest(ARCHIVE), "Missing cottage")
    check(result.get("station_sha256") == digest(STATION_ARCHIVE), "Missing station")
    result["scenarios_per_client"] = len(CASES)
    result["two_player_scenarios"] = len(PAIRED)
    result["petalborn_scenarios_per_client"] = len(ORIGINS)
    result["essential"], tests = edition_summary("essential", key)
    result["full"], other = edition_summary("full", key)
    check(tests == other, "Server tests differ by edition")
    check(result["essential"]["tasting_flight"] == result["full"]["tasting_flight"],
          "Different results for the drinks in each edition")
    result["server_tests"] = tests
    check(digest(JAR) == key, "Mod changed during verification")
    destination = BUILD / "reports" / "playtest-report.json"
    destination.write_text(json.dumps(result, indent=2, sort_keys=True) + "\n", encoding="utf8")
    print("Verified builds, client and server suites, two-player tests, restarts and upgrades.", flush=True)


if __name__ == "__main__":
    main()
