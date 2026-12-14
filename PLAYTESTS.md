# PastelPetal 2.1.0 playtest notes

14 December 2026 UTC. Minecraft Java Edition 26.4 with Fabric Loader 0.20.1 and Java 25. The runs used disposable worlds and private clients with the same release binary. The [test instructions](TESTING.md) explain how to reproduce the checks. Generated reports can contain story spoilers.

## What passed

| Check | Essential | Full |
| --- | --- | --- |
| Client mod JARs | 2 | 42 |
| Server mod JARs | 2 | 36 |
| Single-client scenarios | 93 of 93 | 93 of 93 |
| Two-player sessions | 2 of 2 | 2 of 2 |
| Origin stories with final rewards | 16 of 16 | 16 of 16 |
| Dedicated tests on each side of a cold restart | 103 of 103 twice | 103 of 103 twice |
| Upgrade from 1.0.1 | Created, upgraded, reopened | Created, upgraded, reopened |
| Upgrade from 2.0.0 | Created, upgraded, reopened | Created, upgraded, reopened |

The 103 server tests include Minecraft’s built-in control. Full also completed a separate 103-test server launch. Each upgrade rehearsal used an earlier PastelPetal JAR and two new processes running 2.1.0. For the 2.0.0 rehearsal, the tests checked existing drink components, a cake dedication, personal recipe names and origin progress. They added a new mixed drink and checked it again after reopening the save.

## Drink mixing

| Scenario | What the test exercised in each edition |
| --- | --- |
| `mixing` | Pour Strawberry and Twilight, undo a pour, switch finishes, add Boba pearls and use a Moon cup. Save a private name, reproduce the recipe, try a variation and sip from a stack. Check both effects and the empty bottle. |
| `mixplay` | Use the counter away from a bar. Drag a bottle, cancel a drag, use number keys, flip the glass, stir in a circle and shake side to side. Open all six tips at 320 x 200 with high contrast, quiet page sounds and reduced motion. |
| `mixorders` | Follow the stars on a ticket and load a house recipe. Serve the order and verify the 5-Petal bonus, immediate note and saved note. Remove the bar after review and confirm that a stale request produces nothing. |
| `mixitems` | Resolve 270 mixed drinks in eight item display contexts, giving 2,160 render states. Capture selected drinks in hand and on tables. |
| `mixbook` | Make all 15 pairs. Check the last-card title and open every illustrated card. Keep a personal first glass with reversed layers alongside the suggested version. |
| `pair` | Send and accept a half-and-half invitation between two local players. Verify that each kept their base, garnish and cup. Check that a private favorite stayed personal. |
| `cottage` | Open a fresh copy of Honeybell Cottage. Follow the welcome book, get ingredients from the mint fridge and use the porch espresso bar. Check the drink, bucket, remaining supplies and first card again after reloading. |
| `station` | Read the four tickets, make the drinks on the train from its supplies, play the lantern song and open the picnic. Reopen the exported world and check its progress. |
| `stationcards` | Use the ingredients from one counter for all 15 house recipes. Verify the second counter’s stock and the tasting book again on reload. |
| `stationorders` | Claim an available till, serve all six regulars and check the first thank-you notes and House Barista title across a save. |
| `stationtour` | Open the world, check the station and capture the train, fridges, lights and clock house in daylight and at night. |
| `stationpair` | Start two real clients. Make drinks at opposite counters and complete a shared mix while preserving each player’s cup, topping, base and private name. |

**Payment and progress.** In Survival, Mocha, Coffee and Boba pearls require three cocoa beans in total. The client tried to buy the drink with only two, with five in a full bag and finally with exactly three. Only the last purchase succeeded. It used the slot freed by the cocoa.

The server checked all 21,600 valid combinations of syrup order, proportions, finish, base, topping and cup. This count covers saved recipe choices. Several shaken drinks can look the same. Tests also covered malformed recipes, ingredient stacks with custom names, container returns, stale orders, traded drinks, privacy, movement and canceled or replayed invitations.

**A full cookbook.** A separate four-player check tried three overlapping invitations, a changed base, a disconnect and the last space in a stack. One player’s save kept 30 drink stacks, 32 private favorites, all 15 first glasses, six thank-you notes and both new titles across two cold restarts. The test also renamed one favorite and replaced another between loads.

**Bag space.** On every start, an independent count of free slots and stack space agreed with the game for all 4,200 inventory setups. The checks covered 600 ordered syrup, base and topping combinations in seven layouts. Of these, 2,190 allowed a delivery and 2,010 required a refusal. The results matched in both editions.

**Guest rotation.** A six-person guest list and three-item menu used to repeat the same pairings. Each regular now advances to the next dish. Tests checked all menu sizes from one to six and served 18 orders on the original menu. All six regulars ordered a drink and House Barista unlocked with both pastries still on the menu.

The nine drink server cases were a_round_for_everyone, admission, entire_menu, first_sips, half_and_half, half_and_half_cancellation, pantry_and_empties, traded_and_displayed, usual_orders.

## Other activities

**Fetching a twig.** A pup on a small platform could miss a random destination or earn a gift without moving. An extra tick could also reward one return twice. Three server tests now check the entire trip, an enclosed pen that opens for a retry and a sit command that ends a game. The client follows the pup as it runs out, dips its head and carries a flowering twig back. A second click during cooldown earns no extra gift.

The runs also covered character looks, pets, furniture, solo and group activities, pictures, music, films, all sixteen origin paths and five visits to different copies of Honeybell Cottage. The same player visited two worlds with different origins and kept their original story on return. The test harness sets up items, days and landmarks in some cases. The porch drink uses the exported kitchen supplies.

## Timing notes

The following measurements use this machine and the test harness. They show how long the measured work took during these runs. They cannot predict frame rate on another machine.

**Room reports.** Each row shows milliseconds per group of sequential calls. Tests used 30 warm-up rounds and 120 measured rounds. Moving one block triggered a fresh calculation. A repeated request in place used the cache.

| Edition | Players | Request | Median | 95th percentile | Slowest |
| --- | ---: | --- | ---: | ---: | ---: |
| Essential | 2 | After moving | 0.5341 | 1.3878 | 1.6502 |
| Essential | 2 | Same spot | 0.0003 | 0.0023 | 0.0099 |
| Essential | 16 | After moving | 1.5698 | 1.9311 | 1.9837 |
| Essential | 16 | Same spot | 0.0021 | 0.0036 | 0.0087 |
| Full | 2 | After moving | 0.9663 | 2.3385 | 2.6195 |
| Full | 2 | Same spot | 0.0005 | 0.0019 | 0.0147 |
| Full | 16 | After moving | 1.3423 | 4.1229 | 5.5194 |
| Full | 16 | Same spot | 0.0022 | 0.0036 | 0.0052 |

**Honeybell Cottage.** The tests took 200 samples after 60 warm-up ticks in each scene. The first scene used a wardrobe outfit. The second included a Radiant Dreamweaver and a butterfly companion. The first row per scene measures the span between server tick events, the CPU row uses the current thread’s timer and the last row includes waits and scheduling. The CPU timer has limited precision. Values are in milliseconds.

| Edition | Scene | Interval | Median | 95th percentile | Slowest | Over 50 ms |
| --- | --- | --- | ---: | ---: | ---: | ---: |
| Essential | Wardrobe | Inside tick | 2.848 | 4.665 | 12.522 | 0 |
| Essential | Wardrobe | Between ticks | 31.556 | 64.553 | 78.257 | 99 |
| Essential | Wardrobe | Tick thread CPU | 0.000 | 15.625 | 15.625 | 0 |
| Essential | Dreamweaver | Inside tick | 2.531 | 3.102 | 8.394 | 0 |
| Essential | Dreamweaver | Between ticks | 31.461 | 64.602 | 65.342 | 100 |
| Essential | Dreamweaver | Tick thread CPU | 0.000 | 0.000 | 15.625 | 0 |
| Full | Wardrobe | Inside tick | 2.448 | 5.607 | 10.775 | 0 |
| Full | Wardrobe | Between ticks | 64.279 | 65.191 | 65.427 | 200 |
| Full | Wardrobe | Tick thread CPU | 0.000 | 15.625 | 15.625 | 0 |
| Full | Dreamweaver | Inside tick | 1.873 | 2.762 | 18.231 | 0 |
| Full | Dreamweaver | Between ticks | 64.815 | 65.463 | 65.781 | 199 |
| Full | Dreamweaver | Tick thread CPU | 0.000 | 15.625 | 15.625 | 0 |

**Scheduling warnings.** Essential recorded 6 warnings across 6 logs. Full recorded 163 warnings across 96 logs. These counts cover 97 Essential traces and 98 Full traces, including both participants in each pair and the extra Full server run. The client, synchronized test driver and integrated server shared the same machine. The portable report shows which runs logged delays.

## Package verification

- A fresh build from the source ZIP produced identical mod and source JARs, byte for byte. The standalone regressions passed and both additional test source sets compiled.
- The archive check covered 2,091 JSON files, 1,333 referenced models, 1,547 PNGs, 145 crafting recipes and 131 block loot tables. All 45 registered sounds decoded with matching subtitles. Format and level checks ran without audio playback.
- Both sample worlds open in Survival with commands off. All 3,151 populated entries in the region files decompressed. The checks found one lectern in Honeybell Cottage and five in Starling Station. Neither ZIP contains player saves, a test account name or an absolute path to the local user folder.
- ZIP members and common dependencies were checked against the release files. Four isolated packaging tests exercised success and failure handling.
- All 44 guide pages rendered. The navigation, 15 tasting checkboxes and four ticket notes passed save, reopen and reset checks.
- The PastelPetal JAR has SHA-256 `b4d1926723c4e3b340b694985f0d2e888dce82bafe190d6ae8e8b1a0928b2304`.

## Limits

The tests used scripted input and local players on a single machine. A preliminary two-player launch exited in the native Java runtime before entering the game. The station test now waits for the host before starting the guest. Both paired scenarios finished in both editions on the release build. Public network conditions, other mod combinations and graphics drivers may differ. No live world was used. The game was muted throughout, so the checks cannot assess the listening experience.

The log review rejects unexpected error lines and PastelPetal warnings. It recognized these environment and dependency messages.

- External graphics overlay manifest (202 lines)
- ModernFix optional rule (97 lines)
- Offline loader update check (97 lines)
- Offline mod update check (194 lines)
- Renderer option default (194 lines)
