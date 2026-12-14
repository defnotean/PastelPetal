package ca.defnotean.pastelpetal.gameplay;

import ca.defnotean.pastelpetal.PastelPetalMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.nio.file.StandardCopyOption;
import java.nio.channels.FileChannel;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Manages persistent CozyProfile instances, Petal currency, milestone titles, and player join greetings.
 */
public final class CozyProfileManager {
    private static final int SAKURA_PINK = 0xFFB7D5;
    private static final int LAVENDER = 0xD4B5FF;
    private static final int MINT = 0xB5F0D8;
    private static final int BUTTERCREAM = 0xFFF2B2;
    private static final int AUTOSAVE_INTERVAL_TICKS = 1200;
    private static final int STARTER_PETALS = 50;

    private static final Gson GSON = new GsonBuilder().setStrictness(com.google.gson.Strictness.STRICT).create();
    private static final Type PROFILE_MAP_TYPE = new TypeToken<Map<String, CozyProfile>>() {}.getType();
    private static final Map<String, CozyProfile> PROFILES = new ConcurrentHashMap<>();

    private static final Map<String, TitleInfo> TITLES = new LinkedHashMap<>();

    static {
        TITLES.put("pastel_dreamer", new TitleInfo("Pastel Dreamer", "Unlocked by default on your cozy journey"));
        TITLES.put("boba_queen", new TitleInfo("Boba Queen", "Complete 3 Cozy Quests"));
        TITLES.put("sakura_sweetheart", new TitleInfo("Sakura Sweetheart", "Hold 200 or more Petals"));
        TITLES.put("cozy_architect", new TitleInfo("Cozy Architect", "Reach a Sanctuary Room Score of 50"));
        TITLES.put("bestie_magnet", new TitleInfo("Bestie Magnet", "Earn 50 Bestie Points with friends"));
        TITLES.put("lagoon", new TitleInfo("Lagoon Keeper", "Welcome six kinds of aquatic friends"));
        TITLES.put("drafts", new TitleInfo("Drafting Club", "Learn twelve furniture blueprints"));
        TITLES.put("wings", new TitleInfo("On Gentle Wings", "Release eight different insects"));
        TITLES.put("field_guide", new TitleInfo("Forest Whisperer", "Sketch all twelve wild visitors"));
        TITLES.put("botanist", new TitleInfo("Paper Botanist", "Collect all 24 pressed flowers"));
        TITLES.put("perfumer", new TitleInfo("Perfumer", "Learn eight fragrances"));
        TITLES.put("blend_artist", new TitleInfo("Blend Artist", "Mix all 15 syrup pairings"));
        TITLES.put("house_barista", new TitleInfo("House Barista", "Serve all six regulars their usual drinks"));
        TITLES.put("collector", new TitleInfo("Keeper of Tales", "Collect the first 42 keepsake cards"));
        TITLES.put("wishkeeper", new TitleInfo("Wishkeeper", "Catch a beacon in all four world events"));
        TITLES.put("quilt_club", new TitleInfo("Quilt Club", "Hug all twelve plushies"));
        TITLES.put("starlight_collector", new TitleInfo("Starlight Collector", "Open 5 Pastel Gacha Capsules"));
    }

    private static volatile Path savePath;
    // Only rotate a backup from the exact document validated at load or last save.
    private static byte[] lastVerified;
    private static Path recoveryPath;
    private static boolean ready;
    private static volatile boolean dirty = false;
    private static int autosaveTicks = 0;

    private record TitleInfo(String displayName, String unlockHint) {
    }

    private CozyProfileManager() {
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(CozyProfileManager::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPING.register(CozyProfileManager::onServerStopping);
        ServerTickEvents.END_SERVER_TICK.register(CozyProfileManager::onServerTick);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
            onPlayerJoin(handler.getPlayer())
        );
    }

    private static void onServerStarted(MinecraftServer server) {
        PROFILES.clear();
        dirty = false;
        autosaveTicks = 0;
        savePath = server.getWorldPath(LevelResource.ROOT).resolve("pastelpetal_profiles.json");
        loadFromDisk();
    }

    private static void onServerStopping(MinecraftServer server) {
        checkpoint();
        ready = false;
        lastVerified=null;
        recoveryPath=null;
        savePath = null;
    }

    private static void onServerTick(MinecraftServer server) {
        autosaveTicks++;
        if (autosaveTicks >= AUTOSAVE_INTERVAL_TICKS) {
            autosaveTicks = 0;
            checkpoint();
        }
    }

    private static void onPlayerJoin(ServerPlayer player) {
        CozyProfile profile = get(player);
        if (!profile.firstJoined) {
            profile.firstJoined = true;
            profile.petals += STARTER_PETALS;
            markDirty();

            player.connection.send(new ClientboundSetTitleTextPacket(
                Component.literal("PastelPetal").withColor(SAKURA_PINK)
            ));
            player.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.literal("Open your Cozy Journal").withColor(LAVENDER)
            ));
            Celebration.personal(player).sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 1.25f);
            player.sendSystemMessage(
                Component.literal("✿ You have " + STARTER_PETALS + " Petals. Press ")
                    .append(Component.keybind("key.pastelpetal.journal"))
                    .append(" or use /cozy journal to find your Starter Basket under Profile.")
                    .withColor(SAKURA_PINK)
            );
            CozyQuestManager.ensureQuests(player);
            checkMilestoneTitles(player);
            return;
        }

        CozyQuestManager.ensureQuests(player);
        checkMilestoneTitles(player);
        markDirty();

        player.sendOverlayMessage(
            Component.literal(
                "✿ Welcome back, " + profile.name + "! • " + profile.petals + " Petals • [" + getTitleDisplay(profile.title) + "]"
            ).withColor(SAKURA_PINK)
        );
    }

    public static CozyProfile get(ServerPlayer player) {
        if (!ready) throw new IllegalStateException("PastelPetal profiles unavailable");
        String key = player.getStringUUID();
        String name=player.getPlainTextName();
        CozyProfile profile=PROFILES.get(key);
        if(profile==null) {
            profile=createDefaultProfile(key,name);
            PROFILES.put(key,profile);
        } else if(!name.equals(profile.name)) {
            profile.name=name;
            markDirty();
        }
        return profile;
    }

    public static CozyProfile existing(String id) {
        return ready ? PROFILES.get(id) : null;
    }

    public static void addPetals(ServerPlayer player, int amount, String reason) {
        if (player == null || amount <= 0) {
            return;
        }
        CozyProfile profile = get(player);
        profile.petals = (int)Math.min(Integer.MAX_VALUE, (long)profile.petals + amount);
        markDirty();
        checkMilestoneTitles(player);

        if (reason != null && !reason.isBlank()) {
            player.sendOverlayMessage(
                Component.literal("✿ +" + amount + " Petals (" + reason + ") • Total: " + profile.petals)
                    .withColor(MINT)
            );
        }
    }

    public static boolean spendPetals(ServerPlayer player, int amount) {
        if (player == null || amount < 0) {
            return false;
        }
        if (amount == 0) {
            return true;
        }
        CozyProfile profile = get(player);
        if (profile.petals < amount) {
            return false;
        }
        profile.petals -= amount;
        markDirty();
        return true;
    }

    public static void markDirty() {
        dirty = true;
    }

    // Take an independent snapshot only at a stable save point. Inventory actions
    // that call saveDirty() directly must finish rolling back before this runs.
    static synchronized void checkpoint() {
        if(!ready || savePath==null || saveDirty())return;
        try {
            String json=GSON.toJson(new LinkedHashMap<>(PROFILES),PROFILE_MAP_TYPE);
            validate(json);
            if(recoveryPath==null)recoveryPath=savePath.resolveSibling("pastelpetal-recovery-"+UUID.randomUUID()+".json");
            replace(recoveryPath,json.getBytes(StandardCharsets.UTF_8));
            PastelPetalMod.LOGGER.warn("Wrote a separate recovery snapshot at {}. Check the server log before restoring.",recoveryPath);
        } catch(IOException | RuntimeException failed) {
            PastelPetalMod.LOGGER.error("Could not save a recovery snapshot for {}",savePath,failed);
        }
    }

    public static synchronized boolean saveDirty() {
        if (!ready || savePath == null) return false;
        if (!dirty) return true;
        try {
            Files.createDirectories(savePath.toAbsolutePath().getParent());
            byte[] previous=Files.notExists(savePath)?null:Files.readAllBytes(savePath);
            if(!Arrays.equals(lastVerified,digest(previous)))
                throw new IOException("The profile document changed outside this server. Preserve both versions and reconcile the files.");
            String json=GSON.toJson(new LinkedHashMap<>(PROFILES),PROFILE_MAP_TYPE);
            byte[] next=json.getBytes(StandardCharsets.UTF_8);
            if(!Arrays.equals(previous,next)) {
                validate(json);
                if(previous!=null)replace(savePath.resolveSibling(savePath.getFileName()+".bak"),previous);
                replace(savePath,next);
                lastVerified=digest(next);
            }
            dirty = false;
            return true;
        } catch (IOException | RuntimeException ex) {
            PastelPetalMod.LOGGER.error("Profile save failed. Preserving the previous file at {}", savePath, ex);
            return false;
        }
    }

    private static byte[] digest(byte[] data) {
        if(data==null)return null;
        try{return MessageDigest.getInstance("SHA-256").digest(data);}
        catch(NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }

    private static void replace(Path target, byte[] bytes) throws IOException {
        Path tmp = Files.createTempFile(target.toAbsolutePath().getParent(), "pastelpetal-", ".tmp");
        try {
            Files.write(tmp,bytes);
            try (FileChannel channel = FileChannel.open(tmp, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            if(!Arrays.equals(bytes,Files.readAllBytes(tmp)))throw new IOException("Profile readback failed");
            Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    public static List<String> getAllTitleKeys() {
        return List.copyOf(TITLES.keySet());
    }

    public static String getTitleDisplay(String key) {
        if (key == null) {
            return "Pastel Dreamer";
        }
        TitleInfo info = TITLES.get(key);
        return info != null ? info.displayName() : "Pastel Dreamer";
    }

    public static String getTitleUnlockHint(String key) {
        if (key == null) {
            return "";
        }
        TitleInfo info = TITLES.get(key);
        return info != null ? info.unlockHint() : "";
    }

    public static void unlockTitle(ServerPlayer player, String key) {
        if (player == null || key == null || !TITLES.containsKey(key)) {
            return;
        }
        CozyProfile profile = get(player);
        boolean added = false;
        if (!profile.unlockedTitles.contains(key)) {
            profile.unlockedTitles.add(key);
            added = true;
            markDirty();
        }
        if (added) {
            player.sendSystemMessage(
                Component.literal("✦ " + getTitleDisplay(key) + " unlocked! Choose it in ")
                    .append(Component.keybind("key.pastelpetal.journal")).append(" → Profile.")
                    .withColor(BUTTERCREAM)
            );
            Celebration.personal(player).sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.85f, 1.4f);
        }
    }

    public static boolean setTitle(ServerPlayer player, String key) {
        if (player == null || key == null || !TITLES.containsKey(key)) {
            if (player != null) {
                player.sendSystemMessage(
                    Component.literal("♡ Unknown title key. Available: " + String.join(", ", getAllTitleKeys()))
                        .withColor(SAKURA_PINK)
                );
            }
            return false;
        }
        CozyProfile profile = get(player);
        checkMilestoneTitles(player);

        if (!profile.unlockedTitles.contains(key)) {
            player.sendSystemMessage(
                Component.literal(
                    "♡ Title \"" + getTitleDisplay(key) + "\" is still locked! Unlock requirement: " + getTitleUnlockHint(key) + "."
                ).withColor(LAVENDER)
            );
            return false;
        }

        profile.title = key;
        markDirty();
        Celebration.personal(player).sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.3f);
        player.sendSystemMessage(
            Component.literal("✿ Active title set to [" + getTitleDisplay(key) + "]!").withColor(SAKURA_PINK)
        );
        return true;
    }

    /**
     * Checks all milestone title thresholds on the player's profile and unlocks any newly qualified titles.
     */
    public static void checkMilestoneTitles(ServerPlayer player) {
        if (player == null) {
            return;
        }
        CozyProfile profile = get(player);
        if (!profile.unlockedTitles.contains("pastel_dreamer")) {
            profile.unlockedTitles.add("pastel_dreamer");
            markDirty();
        }
        if (profile.questsCompleted >= 3) {
            unlockTitle(player, "boba_queen");
        }
        if (profile.petals >= 200) {
            unlockTitle(player, "sakura_sweetheart");
        }
        if (profile.roomScore >= 50) {
            unlockTitle(player, "cozy_architect");
        }
        if (profile.bestiePoints >= 50) {
            unlockTitle(player, "bestie_magnet");
        }
        if (profile.gachaPulls >= 5) {
            unlockTitle(player, "starlight_collector");
        }
    }

    private static Map<String, CozyProfile> validate(String json) throws IOException {
        if (!json.stripLeading().startsWith("{")) throw new IOException("Expected a profile object");
        Map<String, CozyProfile> loaded = GSON.fromJson(json, PROFILE_MAP_TYPE);
        if (loaded == null) throw new IOException("Blank or null profile document");
        for (var entry : loaded.entrySet()) {
            String key = entry.getKey();
            CozyProfile p = entry.getValue();
            if (!UUID.fromString(key).toString().equals(key) || p == null
                    || (p.uuid != null && !p.uuid.isBlank() && !key.equals(p.uuid))
                    || p.diary == null || !p.diary.valid()
                    || p.rewardedPartners == null || p.rewardedPartners.contains(null)
                    || (p.quests != null && p.quests.stream().anyMatch(q -> q == null || q.id == null || q.type == null))) {
                throw new IOException("Invalid profile for " + key);
            }
            normalizeProfile(p, key, p.name);
        }
        return loaded;
    }

    private static synchronized void loadFromDisk() {
        ready = false;
        lastVerified=null;
        recoveryPath=null;
        try {
            if (Files.notExists(savePath)) {
                if (!Files.notExists(savePath.resolveSibling(savePath.getFileName() + ".bak")))
                    throw new IOException("Primary file missing but a backup exists");
            } else {
                String json=Files.readString(savePath);
                PROFILES.putAll(validate(json));
                lastVerified=digest(json.getBytes(StandardCharsets.UTF_8));
            }
            ready = true;
            PastelPetalMod.LOGGER.info("Loaded {} PastelPetal cozy profiles.", PROFILES.size());
        } catch (IOException | RuntimeException ex) {
            throw new IllegalStateException("Cannot load " + savePath
                + ". Preserve the file and restore a verified backup before restarting.", ex);
        }
    }

    private static CozyProfile createDefaultProfile(String uuid, String name) {
        CozyProfile profile = new CozyProfile();
        profile.uuid = uuid;
        profile.name = name != null ? name : "Dreamer";
        profile.petals = 0;
        profile.bestiePoints = 0;
        profile.roomScore = 0;
        profile.title = "pastel_dreamer";
        profile.gachaPulls = 0;
        profile.pityCounter = 0;
        profile.questsCompleted = 0;
        profile.totalGiftsGiven = 0;
        profile.totalGiftsReceived = 0;
        profile.favoriteBestie = "";
        profile.firstJoined = false;
        profile.quests = new ArrayList<>();
        profile.unlockedTitles = new ArrayList<>(List.of("pastel_dreamer"));
        dirty = true;
        return profile;
    }

    private static void normalizeProfile(CozyProfile profile, String uuid, String playerName) {
        if (profile.uuid == null || profile.uuid.isBlank()) {
            profile.uuid = uuid;
        }
        if (playerName != null && !playerName.isBlank()) {
            profile.name = playerName;
        } else if (profile.name == null) {
            profile.name = "Dreamer";
        }
        if (profile.quests == null) {
            profile.quests = new ArrayList<>();
        }
        if (profile.unlockedTitles == null) {
            profile.unlockedTitles = new ArrayList<>();
        }
        if (!profile.unlockedTitles.contains("pastel_dreamer")) {
            profile.unlockedTitles.add("pastel_dreamer");
        }
        if (profile.title == null || !TITLES.containsKey(profile.title)) {
            profile.title = "pastel_dreamer";
        }
        if (profile.favoriteBestie == null) {
            profile.favoriteBestie = "";
        }
        profile.diary.bestRoom=Math.clamp(Math.max(profile.diary.bestRoom,profile.roomScore),0,120);
    }
}
