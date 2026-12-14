# Testing PastelPetal 2.1.0

The test build uses the same PastelPetal JAR as the release. Test fixtures live in separate source sets and run in disposable folders under `build`. They must never be installed in a player instance.

## Build and basic checks

Use JDK 25 with `JAVA_HOME` set and the Gradle wrapper in this directory. Examples use Windows PowerShell. For command-line Gradle tasks on other systems, substitute `./gradlew`. Omit `--offline` on the first build if dependencies have yet to be cached.

```powershell
.\gradlew.bat --offline --no-configuration-cache build restartVerify
python -X utf8 tools/verify_release.py
python -X utf8 tools/check_audio.py
```

- `build` includes `regressionChecks`. This creates temporary profiles, deliberately tries damaged data, simulates a conflicting save, checks an independent recovery snapshot and tests reward limits, visits and festival puzzles. Expect a log entry for the simulated conflict. A second pass creates 16 populated journals, fills the letter, photo, shared album, wardrobe, cookbook and score limits, and checks every saved field after two reloads with an edit between them. This pass uses synthetic journal records. The game tests cover actual items, print creation and delivery.
- `restartVerify` runs the server suite twice with the same test identity and world in separate JVMs. `runArchiveTest` runs a single pass. The packaged test launch strips the loose production classes from the classpath. The fixture checks where Fabric loaded the mod.
- `verify_release.py` compares the JAR, source JAR, repository resources, models, texture references, JSON, drops, recipes, sounds, translation keys and content catalogs.
- `check_audio.py` decodes every registered Ogg stream and checks duration, energy, peaks, mono format and subtitles without playing it aloud.

The Python tools use Python 3.10 or newer. Install Pillow for the archive checks, NumPy and SoundFile for audio, pywin32 for the private Windows client runs and nbtlib to generate fresh copies of the sample worlds. Use a normal Python interpreter with assertions enabled.

## Test worlds and dependencies

```powershell
.\gradlew.bat --offline --no-configuration-cache prepareArchiveTests
python -X utf8 tools/release_tests.py essential --list
python -X utf8 tools/release_tests.py essential firstday fashion photo originflight
```

This client harness requires Windows and a working graphics driver. The launcher creates a separate non-interactive desktop, directs OpenAL to the null backend, mutes the test instance and launches with hidden startup settings. The Java guard verifies the desktop before starting Minecraft. If it refuses to start, fix the test environment. Keep the guards in place. A normal Gradle client launch opens a visible game and does not run these protected tests.

The five cottage cases need `build/dist/Honeybell-Cottage-2.1.0.zip`. The four station visits and the two-player café need `build/dist/Starling-Station-2.1.0.zip`. Copy the two release ZIPs there to test the distributed copies. To make new exports instead, run these commands in order. Each packaging command replaces the corresponding local export.

```powershell
python -X utf8 tools/visual_check.py cottagebuild --jar
python -X utf8 tools/package_cottage.py
python -X utf8 tools/visual_check.py stationbuild --jar
python -X utf8 tools/package_cottage.py --station
```

For the complete checks, stage clean copies of the following files under `build/dist`. Use a new build directory for a previous release. Never point these tools at a live instance. Local packaging uses the available dependencies without downloading replacements.

| Folder | Input |
| --- | --- |
| `client-staging` | Essential Fabric API JAR |
| `client-pack/mods` | The Full client’s 41 supporting JARs |
| `client-pack/config` | The five release settings files |
| `server-mods` | The Full server’s 35 supporting JARs |

Each staged folder may already include the current PastelPetal JAR. Keep older versions separately. Essential uses Fabric API `0.169.3+26.4`. Full uses the bundled `0.169.3+26.4.1`. Both test Minecraft 26.4 with Fabric Loader 0.20.1. The Full client and server have different mod lists. The release audit checks common dependencies byte for byte.

## Exercise both editions

Use trusted local copies of 1.0.1 and 2.0.0 for the upgrade rehearsals. Run scenarios sequentially. Each paired case starts the two clients it needs.

```powershell
$previous = 'path/to/pastelpetal-1.0.1+26.4.jar'
$petalborn = 'path/to/pastelpetal-2.0.0+26.4.jar'
python -X utf8 tools/restart_check.py essential
python -X utf8 tools/restart_check.py full
python -X utf8 tools/upgrade_check.py $previous
python -X utf8 tools/upgrade_check.py $previous --full
python -X utf8 tools/upgrade_check.py $petalborn
python -X utf8 tools/upgrade_check.py $petalborn --full
python -X utf8 tools/tasting_flight.py essential
python -X utf8 tools/tasting_flight.py full
python -X utf8 tools/busy_house.py essential
python -X utf8 tools/busy_house.py full
python -X utf8 tools/release_tests.py essential
python -X utf8 tools/release_tests.py full
```

Each upgrade test creates a world with the old binary and then opens it in two new JVMs. The 1.0.1 path checks profile values, quest progress, saved items, pet data, new journal entries and a named outfit. The 2.0.0 path checks origin progress, single-flavor drinks, a decorated cake, recipe names and a new blend across a second restart. Each cold restart checks the current release with the staged dependencies, including all sixteen origin paths, stored items, death, reconnects and a one-time basket claim.

The separate room check creates groups of two and sixteen connected test players. After 30 warm-up rounds it times 120 batches of room reports per group, with players moving one block and then repeating their requests in place. It also adds a light, checks the same cached result at tick 39, checks the updated count at tick 40 and verifies that the roster clears after disconnect. Timings cover only calls to the room report method. A host’s hardware, background activity and JVM warm-up affect these numbers.

Each edition runs 93 single-client scenarios and two paired sessions. Full also runs a separate server pass. Split the suite into batches by listing scenario names. Use `pair` for the friendship checks and `stationpair` for a shift on the train. The `cottagehomecoming` case uses the same account to visit two different local worlds, then returns to the first save. It checks the starter basket, outfit, origin, chosen ritual, story progress, guide bookmark and temporary transformation. Rerun a failed case after the cause has been addressed. Any production JAR change starts a new set of results.

The `cottagetiming` case records 200 integrated-server ticks at Honeybell before and after summoning a Dreamweaver’s butterfly. The outfit, time, position and third-person camera are held comparable. The log separates wall time between the start and end tick events, current-thread CPU time when available, and the gap between ticks. The test engine coordinates rendering and scripted actions with the server. Long gaps in this environment can trigger lag warnings. Treat these as diagnostic samples, not measurements of normal gameplay frame rate.

| Area | Example checks |
| --- | --- |
| First evening | Claim a basket, complete day trips, change themes, read longer labels and check key conflicts |
| Wardrobe and rooms | Turn in the mirror, save an outfit, inspect furniture previews, place and rotate pieces, serve treats at a table |
| Drinks | Mix a recipe from scratch, sip one from a stack, check shortages and bag space, try gestures and keys, serve a usual, earn all 15 cards and verify 270 variants in eight display contexts |
| Kitchen and animals | Prepare recipes, take orders, visit regulars, dress companions, play fetch, sketch insects and use aquariums |
| Memories and calendar | Take a timed selfie, decorate prints, draw, make a scrapbook, play festival games, watch films, trace stars and trigger cues through a muted client |
| Petalborn | Try on a form, perform a ritual, switch paths, earn stages, test gifts and weaknesses, finish camera challenges and inspect each form in the world |
| Two clients | Exchange drinks with private recipe checks, exchange invitations, test shared activities and private data, take turns on three lilies, match friendship bands, release lanterns and finish a sleepover |
| Honeybell Cottage | Import the exported world in a new folder, inspect furniture, make Meadow Kiss from the mint fridge supplies, follow the morning route and load a fresh copy for each test |
| Starling Station | Check the lecterns and supplies, make the four tickets, release the song, find the picnic, serve regulars and take both counters with two clients |

The server fetch checks follow the dog through departure, pickup, return and cooldown. They also cover a closed pen, retrying after opening the gate and a sit command during the return. The `companions` scenario checks the live client’s view of the same game, including the flowering twig.

The clients use real Fabric test input, rendering and network traffic with synthetic players. Tests prepare landmarks, ingredients, dates and selected progress directly where needed. The visual checks use captured frames. A successful scripted test does not measure how easy a clue is to discover unaided, live network latency, frame rate on another device or a player’s listening experience.

### Focused drink checks

To visit the train, run `python -X utf8 tools/release_tests.py essential station stationcards stationorders stationtour stationpair`. The first three cases each start with a fresh copy. They check the tickets, all 15 house recipes and each regular’s usual respectively, then reopen the save. The tour takes day and night photos. The paired test waits for the host before launching the guest. Both players take ingredients from the train, make their own drinks and agree to mix them.

The separate `tasting_flight.py` test starts the packaged server three times. It fills all 32 favorite slots, stores 30 stacks, records 15 first glasses and six regulars’ notes, then checks both titles and every drink component after restarting. It edits a name and replaces one favorite before the final restart. A four-player check covers competing invitations, a changed base, a disconnect and the last space in a stack.

Each run also compares the inventory calculation with an independent count of free slots and available stack space. It tries 600 combinations of ordered syrups, base and topping in seven bag layouts. These 4,200 trials include keepsakes, shortages, exact supplies, excess ingredients, different stack sizes and personalized drinks. These tests run separately from the 100 regular server checks.

`mixing`, `mixplay`, `mixorders`, `mixbook` and `mixitems` cover the counter and its player-facing screens. Run `pair` to exercise a live invitation and `cottage` to repeat the lesson from the lectern. The dedicated server suite checks 21,600 valid recipe codes, rejects malformed codes, checks container returns, tries all six menu sizes, serves each usual, and checks trading and canceled exchanges. To repeat a smaller group after preparing the test classpath, run `python -X utf8 tools/release_tests.py essential mixing mixplay mixorders mixbook mixitems`. Substitute `full` for the other edition.

## Assemble and verify

```powershell
python -X utf8 tools/release_tests.py essential --report
python -X utf8 tools/release_tests.py full --report
python -X utf8 tools/pack_checks.py
python -X utf8 tools/package_local.py
python -X utf8 tools/verify_release.py --dist
python -X utf8 tools/test_report.py
```

`package_local.py` builds a candidate from the staged files. It checks guides, version consistency, every archive member and the dependency lists before replacing the release under `build/dist`. Previous outputs remain in a separate `build/pack-previous-*` directory. A failed swap restores the preceding output. Keep the staging directories dedicated to this build.

`pack_checks.py` uses throwaway files to simulate a failed download, a locked file during a swap, an incomplete set and a successful replacement. It runs entirely offline.

The separate `build_modpack.py` refreshes the Full pack using the current matching versions on Modrinth. It checks download sizes and SHA-512 hashes, then stages the Full client and server together. Use it only when deliberately refreshing dependencies. After a refresh, rerun the Full tests and the local packaging checks with the new files.

A test result requires the packaged archive check, scenario completion marker, a successful exit and matching trace hashes. Each paired scenario requires both players to finish. The test report checks runtime versions, hashes the staged Full mods against the release files, reads server XML and checks both upgrade histories. Keep the temporary test fixtures until it finishes.

| Output | Purpose |
| --- | --- |
| `build/reports/playtests/<jar hash>/<edition>` | Per-case receipts, text traces and launcher output |
| `build/reports/release-check.json` | Archive and resource counts with SHA-256 digests |
| `build/reports/playtest-report.json` | Portable results including scenario names, server tests and counts of known environment diagnostics |

Keep raw test directories local. They may contain machine paths, debug logs and disposable player data. The project archive excludes these directories, build caches and instance settings.

### Reading the logs

In an offline fixture, updater and session requests may fail. Some graphics drivers report a default filtering value or an unavailable overlay manifest. The supplied Full pack can also report an inactive ModernFix rule. Inspect new messages and any failed assertions. The release report counts known diagnostics, rejects unrecognized errors and treats PastelPetal resource or game warnings as failures.

For a release candidate, build once more from an extracted project ZIP in a clean folder. Compare its JAR with the delivered archive and repeat the standard checks. Keep distinct backups of the previous build and any worlds before trying the release in an existing installation.
