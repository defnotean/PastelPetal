# PastelPetal 1.0.1 for Fabric 26.4

Use Java 25, Fabric Loader 0.20.1 or later and Fabric API for Minecraft 26.4. Stop the game and server, back up the world and replace the previous PastelPetal JAR on both sides. Keep only one PastelPetal JAR per mods folder. The client pack includes all client dependencies. Preserve custom config changes when upgrading.

## Playing together

- Right-click a friend with the bracelet to remember their name. Use it in the air to request a visit. The host has 60 seconds to use `/cozy accept <player>` or `/cozy decline <player>`. After approval, use the bracelet again within 60 seconds. The host can still cancel with decline. Approval covers one successful visit and expires on disconnect.
- Visits require safe footing and space to stand. A waystone charm also checks that the shrine still exists. Blocked destinations cancel the trip.
- A gift awards both players a bonus once per pair each UTC day, up to five partners per player. Additional gifts still go through. Gift quests count up to two deliveries per day. Bracelet use no longer generates currency.
- Each world allows one `/cozy kit` claim per player. Older saves did not track claims, so returning players can claim one more basket after upgrading.
- Handheld café food now advances treat quests on completed consumption. Placed servings continue to count. Sparkle styling requires an actual recolor, and only a pet's owner can trigger its trick.
- Mystery Capsules charge at delivery. If funds are spent elsewhere before the reveal, the capsule cancels. Repeated home reports at the same position reuse the last scan for up to 40 ticks.

## Saves and privacy

The worn backpack keeps the existing persistent storage key. Other clients receive the plain backpack appearance only. Full storage stays on the server and is available through the owner's inventory menu.

Profile writes use a validated temporary file and atomic replacement. After a previous save exists, the preceding valid file is kept as `pastelpetal_profiles.json.bak` beside the world profile. If startup cannot load the profile, it stops to preserve the data. Keep a copy of the damaged file, verify the backup and restore it to `pastelpetal_profiles.json` before restarting. Keep independent world backups.

## Verification

Run `gradlew.bat build` with JDK 25. The build includes standalone profile, reward and visit checks. Before a public rollout, use a disposable multiplayer world to verify backpack appearance, contents after death and reconnect, blocked and cross-dimension travel, kit claims after restart, both forms of treat consumption and disconnects during capsule opening.
