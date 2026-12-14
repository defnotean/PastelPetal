# PastelPetal

**Minecraft Java 26.4** · **Fabric 0.20.1** · **Java 25** · [Download 2.1.0](https://github.com/defnotean/PastelPetal/releases/tag/v2.1.0)

Open a café in a pink railway carriage, take your corgi on a photo walk or follow a trail of stars to a wishing pool. PastelPetal brings new things to do at home and out in the world, solo or with friends.

[Your first evening](GUIDE.md) · [Mix a drink](MIXING.md) · [Petalborn handbook](PETALBORN.md) · [Release notes](RELEASE-2.1.0.md)

![The pink café carriage, lanterns, lily pond and clock tower in the optional Starling Station Survival world](docs/Starling-Station.png)

## Choose a download

Get the files from [Drinks on the porch](https://github.com/defnotean/PastelPetal/releases/tag/v2.1.0). Choose one way to install the mod.

| If you want to… | Download | How to install |
| --- | --- | --- |
| Start a new game with the essentials | `PastelPetal-Essential-2.1.0.mrpack` | Import into a new profile using a launcher that supports Modrinth packs. Includes PastelPetal and fetches Fabric API. |
| Add extra cooking, gardening and performance mods | `PastelPetal-Full-2.1.0.mrpack` | Import into a separate profile. See the [full mod list and server setup](packs/README.md). |
| Add PastelPetal to a Fabric instance | `pastelpetal-2.1.0+26.4.jar` | Put it and [Fabric API](https://modrinth.com/mod/fabric-api/version/QTMtwM7B) in `mods` on the client and server. |

Both packs contain the same PastelPetal activities, items, recipes and origins. Use the same edition and PastelPetal version on both sides of a multiplayer connection. The packs download dependencies from their publishers on first install. The field guide's folder instructions apply to extracted files.

**Upgrading a world** · Stop the game and server, take a complete backup, keep the other mods the world needs and try the upgrade on a copy. Back up your local `screenshots/PastelPetal` folder too. See the [save notes](RELEASE-2.1.0.md#worlds-and-backups) before moving a world or reverting versions.

## Your first evening

Press **J** to open the Cozy Journal. Choose **Profile** and claim your **Starter Basket**. Set out the sofa and plushie, then choose **Day trips**. The **Settings** page has privacy, reduced motion, high contrast and sound controls.

| Mix a drink | Keep a tasting card |
| --- | --- |
| ![The mixing counter with six syrup bottles and a preview of Rain Dance](docs/Mixing-Counter.png) | ![The journal remembers the player's first blend of Strawberry and Twilight](docs/Tasting-Card.png) |
| Open **Cookbook → Mixing counter**. Choose two syrups, pour four times and draw a swirl. | Save a new blend, learn a regular’s usual or [mix together](MIXING.md#mix-together) with a friend. |

### Choose your own magic

Press **V** or open **Petalborn** in the journal. Try wings, ears and markings in the mirror. Choose one of 13 starting origins and follow clues to three hidden paths. Each has five stages and a personal story. Play without an origin, switch for free or return to a favorite. Try meeting a Pearl Siren by a pond as a Blossom Fairy.

### Two places to settle in

Both [Survival worlds](https://github.com/defnotean/PastelPetal/releases/tag/v2.1.0) are optional. Extract each world folder into `saves` under a unique name. Check that `level.dat` sits one folder below `saves`.

- **Honeybell Cottage** has a porch bar, a furnished kitchen and a garden cinema. Read the lectern by the front path and visit the pond at dusk.
- **Starling Station** has two café counters in a retired train. Follow [four handwritten tickets](MIXING.md#the-last-train-at-starling-station) to a lantern song or take a shift with a friend.
- **PastelPetal Field Guide** is a 44-page PDF with a tasting checklist and space for the ticket clues. Download it from the same release.

![A corgi returning a flowering twig during a game of fetch](docs/Corgi-Fetch.png)

## Build the mod

Use JDK 25. Run `./gradlew build` from the project root on macOS or Linux, or `.\gradlew.bat build` on Windows. The first build needs the Gradle and Fabric dependencies. The installable archive is `build/libs/pastelpetal-2.1.0+26.4.jar`. Keep the separate sources JAR for development.

- `src/main` contains game rules, persistence, networking, data and original mod resources.
- `src/client` contains rendering, animation, journal screens, camera controls and the local album.
- `src/regression`, `src/gametest` and `src/visualTest` contain the isolated test fixtures. They stay out of the player JAR.
- `tools` includes the release audit, archive checks and local packaging scripts. The normal build uses the committed resources directly.

See [TESTING.md](TESTING.md) for the test harness, [playtest notes](PLAYTESTS.md) for results and limits, and [packaging instructions](packs/README.md#rebuilding-the-packs) to rebuild both launcher packs.

## Credits

PastelPetal is a project by defnotean. Generative AI produced much of the code, art and writing and helped prepare this release. People directed and playtested the mod. Gameplay runs without an AI service.

The mod uses the [MIT license](LICENSE). Minecraft, the Gradle wrapper and third-party mods belong to their respective owners and have their own licenses. This is an unofficial Minecraft mod, independent of Mojang and Microsoft.
