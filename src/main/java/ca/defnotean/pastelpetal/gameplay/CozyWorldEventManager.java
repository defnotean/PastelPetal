package ca.defnotean.pastelpetal.gameplay;

import ca.defnotean.pastelpetal.journal.Labels;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.item.SafeLanding;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.studio.Workshop;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.journal.Diary;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Manages rotating cozy world events, boss-bar timers, ambient particles,
 * and catchable Wish / Blossom Beacons for PastelPetal.
 */
public final class CozyWorldEventManager {
    public enum EventType {
        SAKURA_BREEZE("Sakura Breeze", "2x strawberry harvests & floating blossom beacons!", 0xFFB7D5),
        WISHING_STARFALL("Wishing Starfall", "Shimmering starlight beacons rain across the sky!", 0xD4B5FF),
        FIREFLY_FESTIVAL("Firefly Festival", "Warm firefly beacons drift through the air!", 0xFFF2B2),
        CAFE_RUSH("Café Rush", "2x treat buff duration, Tea Party aura & sweet beacons!", 0xFFD1B3);

        private final String displayName;
        private final String subtitle;
        private final int colorHex;

        EventType(String displayName, String subtitle, int colorHex) {
            this.displayName = displayName;
            this.subtitle = subtitle;
            this.colorHex = colorHex;
        }
    }

    record EventBeacon(ResourceKey<Level> dimension, Vec3 pos, int expiryTick, UUID targetPlayerUuid) {
    }

    private static final int AUTO_INTERVAL_TICKS = 14400; // 12 minutes
    private static final int EVENT_DURATION_TICKS = 3600; // 3 minutes
    private static final int BEACON_SPAWN_INTERVAL = 100;
    private static final int BEACON_LIFETIME_TICKS = 400;
    private static final double BEACON_CATCH_RADIUS_SQ = 2.5 * 2.5;
    private static final int MAX_BEACON_SPAWN_ATTEMPTS = 6;

    // The Overworld owns one clock for all dimensions. Beacons themselves are ephemeral.
    private record Schedule(int next, int active, int ticks) {
        private static final Codec<Schedule> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, EventType.values().length - 1).fieldOf("next").forGetter(Schedule::next),
            Codec.intRange(-1, EventType.values().length - 1).fieldOf("active").forGetter(Schedule::active),
            Codec.intRange(1, AUTO_INTERVAL_TICKS).fieldOf("ticks").forGetter(Schedule::ticks)
        ).apply(instance, Schedule::new));
    }
    private static final AttachmentType<Schedule> SCHEDULE = AttachmentRegistry.create(
        Workshop.id("event_schedule"), settings -> settings.persistent(Schedule.CODEC));
    private static final List<EventBeacon> ACTIVE_BEACONS = new ArrayList<>();
    private static final Map<UUID,Integer> LAST_CATCH = new HashMap<>();
    private static final ServerBossEvent BOSS_BAR = new ServerBossEvent(
        UUID.randomUUID(),
        Component.literal("✦ Cozy Event"),
        BossEvent.BossBarColor.PINK,
        BossEvent.BossBarOverlay.PROGRESS
    );

    private static boolean registered = false;
    private static EventType activeEvent = null;
    private static int remainingTicks = 0;
    private static int cooldownTicks = AUTO_INTERVAL_TICKS;
    private static int rotationIndex = 0;

    static {
        BOSS_BAR.setVisible(false);
    }

    private CozyWorldEventManager() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        ServerLifecycleEvents.SERVER_STARTED.register(CozyWorldEventManager::restore);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> resetState());

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            syncVisibility(handler.getPlayer());
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            var p = handler.getPlayer();
            BOSS_BAR.removePlayer(p);
            ACTIVE_BEACONS.removeIf(b -> b.targetPlayerUuid().equals(p.getUUID()));
            LAST_CATCH.remove(p.getUUID());
        });

        ServerTickEvents.END_SERVER_TICK.register(CozyWorldEventManager::onServerTick);
    }

    public static void triggerEvent(MinecraftServer server, EventType type) {
        if (server == null || type == null) {
            return;
        }
        ACTIVE_BEACONS.clear();
        LAST_CATCH.clear();
        activeEvent = type;
        remainingTicks = EVENT_DURATION_TICKS;
        cooldownTicks = AUTO_INTERVAL_TICKS;
        rotationIndex = (type.ordinal() + 1) % EventType.values().length;
        checkpoint(server);

        BOSS_BAR.setName(buildBossBarTitle(type, remainingTicks));
        BOSS_BAR.setProgress(1.0f);
        BOSS_BAR.setVisible(true);
        syncBossBarPlayers(server);

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Comfort.sync(player);
            var settings=CozyProfileManager.get(player).diary;
            if(settings.quietEvents) continue;
            player.sendOverlayMessage(Component.literal(type.displayName+"  ·  Find glowing beacons for 15 Petals").withColor(type.colorHex));
            float volume=Comfort.Option.NATURE.strength(settings.comfort);
            if(volume>0)player.connection.send(new ClientboundSoundPacket(
                ca.defnotean.pastelpetal.journal.PetalSounds.get("shimmer"),SoundSource.AMBIENT,
                player.getX(),player.getY(),player.getZ(),volume,1f,player.getRandom().nextLong()));
        }
    }

    public static void stopEvent(MinecraftServer server) {
        EventType ended = activeEvent;
        ACTIVE_BEACONS.clear();
        LAST_CATCH.clear();
        activeEvent = null;
        remainingTicks = 0;
        cooldownTicks = AUTO_INTERVAL_TICKS;

        BOSS_BAR.setVisible(false);
        BOSS_BAR.removeAllPlayers();
        if (server != null) checkpoint(server);

        if (server != null && ended != null) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                Comfort.sync(player);
                if(!CozyProfileManager.get(player).diary.quietEvents)
                    player.sendOverlayMessage(Component.literal(ended.displayName+" has ended").withColor(ended.colorHex));
            }
        }
    }

    public static void syncVisibility(ServerPlayer player) {
        if(activeEvent!=null && !CozyProfileManager.get(player).diary.quietEvents)BOSS_BAR.addPlayer(player);
        else BOSS_BAR.removePlayer(player);
    }
    public static String eventTime() {return formatTime(activeEvent==null?cooldownTicks:remainingTicks);}
    public static EventType nextEvent() {return EventType.values()[rotationIndex];}

    public static boolean isEventActive(EventType type) {
        return type != null && activeEvent == type;
    }

    public static EventType getActiveEvent() {
        return activeEvent;
    }

    public static String getDisplayName(EventType type) {
        return type == null ? "None" : type.displayName;
    }

    public static void sendStatus(ServerPlayer player) {
        if (activeEvent != null) {
            player.sendSystemMessage(
                Component.literal("[PastelPetal] ✦ Active Event: ")
                    .withColor(0xFFB7D5)
                    .append(Component.literal(activeEvent.displayName).withColor(activeEvent.colorHex))
                    .append(Component.literal(" (" + formatTime(remainingTicks) + " left)").withColor(0xFFF2B2))
            );
            player.sendSystemMessage(
                Component.literal("  • Bonus: " + activeEvent.subtitle + " | Active beacons: " + ACTIVE_BEACONS.size())
                    .withColor(0xD4B5FF)
            );
        } else {
            player.sendSystemMessage(
                Component.literal("[PastelPetal] ✦ No world event is currently active.")
                    .withColor(0xD4B5FF)
                    .append(Component.literal(" Next cozy event in ~" + formatTime(cooldownTicks) + ".")
                        .withColor(0xB5E2FF))
            );
        }
    }

    private static void resetState() {
        ACTIVE_BEACONS.clear();
        LAST_CATCH.clear();
        rotationIndex = 0;
        activeEvent = null;
        remainingTicks = 0;
        cooldownTicks = AUTO_INTERVAL_TICKS;
        BOSS_BAR.setVisible(false);
        BOSS_BAR.removeAllPlayers();
    }

    private static void checkpoint(MinecraftServer server) {
        var saved = new Schedule(rotationIndex, activeEvent == null ? -1 : activeEvent.ordinal(),
            activeEvent == null ? cooldownTicks : remainingTicks);
        server.overworld().setAttached(SCHEDULE, saved);
    }

    private static void restore(MinecraftServer server) {
        resetState();
        var saved = server.overworld().getAttached(SCHEDULE);
        if (saved == null) return;
        rotationIndex = saved.next();
        if (saved.active() < 0) {
            cooldownTicks = saved.ticks();
            return;
        }
        activeEvent = EventType.values()[saved.active()];
        remainingTicks = Math.min(EVENT_DURATION_TICKS, saved.ticks());
        BOSS_BAR.setName(buildBossBarTitle(activeEvent, remainingTicks));
        BOSS_BAR.setProgress((float)remainingTicks / EVENT_DURATION_TICKS);
        BOSS_BAR.setVisible(true);
        syncBossBarPlayers(server);
    }

    private static void onServerTick(MinecraftServer server) {
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) return;
        if (activeEvent == null) {
            if (--cooldownTicks <= 0) triggerEvent(server, nextEvent());
            else if (cooldownTicks % 20 == 0) checkpoint(server);
            return;
        }

        remainingTicks--;
        if (remainingTicks <= 0) {
            stopEvent(server);
            return;
        }

        int serverTick = server.getTickCount();
        if (remainingTicks % 20 == 0) {
            checkpoint(server);
            BOSS_BAR.setProgress((float)remainingTicks / EVENT_DURATION_TICKS);
            BOSS_BAR.setName(buildBossBarTitle(activeEvent, remainingTicks));
            syncBossBarPlayers(server);
        }

        if (serverTick % BEACON_SPAWN_INTERVAL == 0) {
            spawnEventBeacons(players, serverTick);
        }

        tickActiveBeacons(server, serverTick);
    }

    private static void syncBossBarPlayers(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            syncVisibility(player);
        }
    }

    private static Component buildBossBarTitle(EventType type, int ticksLeft) {
        return Component.literal("✦ " + type.displayName + " • " + formatTime(ticksLeft) + " ✦")
            .withColor(type.colorHex);
    }

    // Ambient effects are local. Only transmit the gameplay beacon, at a distance-limited cadence.
    private static void spawnEventBeacons(List<ServerPlayer> players, int tick) {
        var targets = new java.util.HashSet<UUID>();
        for (var beacon : ACTIVE_BEACONS) targets.add(beacon.targetPlayerUuid());
        for (var player : players) {
            if (!available(player) || targets.contains(player.getUUID())) continue;
            var level = player.level();
            Vec3 pos = findSafeBeaconPos(level, player);
            if (pos != null) ACTIVE_BEACONS.add(new EventBeacon(level.dimension(), pos,
                tick + BEACON_LIFETIME_TICKS, player.getUUID()));
        }
    }

    private static boolean available(ServerPlayer player) {
        return player != null && player.isAlive() && !player.isRemoved() && !player.isSpectator();
    }

    static Vec3 findSafeBeaconPos(ServerLevel level, ServerPlayer player) {
        var random = level.getRandom();
        // Try close to the player's height first. Do not put a beacon on a roof,
        // in an unloaded chunk, in deep water, or on a damaging floor.
        int[] heights = {0, 1, -1, 2, -2};
        for (int attempt = 0; attempt < MAX_BEACON_SPAWN_ATTEMPTS; attempt++) {
            double angle = random.nextDouble() * (Math.PI * 2.0);
            double distance = 4.0 + random.nextDouble() * 4.0;
            int bx = Mth.floor(player.getX() + Math.cos(angle) * distance);
            int bz = Mth.floor(player.getZ() + Math.sin(angle) * distance);
            for (int dy : heights) {
                var feet = new BlockPos(bx, player.getBlockY() + dy, bz);
                if (SafeLanding.canStand(level, feet)) return Vec3.atBottomCenterOf(feet).add(0, .15, 0);
            }
        }
        return null;
    }

    private static void tickActiveBeacons(MinecraftServer server, int tick) {
        LAST_CATCH.values().removeIf(last -> tick-last >= BEACON_SPAWN_INTERVAL);
        Iterator<EventBeacon> iterator = ACTIVE_BEACONS.iterator();
        while (iterator.hasNext()) {
            EventBeacon beacon = iterator.next();
            var owner = server.getPlayerList().getPlayer(beacon.targetPlayerUuid());
            if (tick - beacon.expiryTick() >= 0 || !available(owner)
                    || owner.level().dimension() != beacon.dimension()
                    || owner.position().distanceToSqr(beacon.pos()) > 48*48) {
                iterator.remove();
                continue;
            }
            var level = owner.level();
            if (collect(level, beacon, tick)) iterator.remove();
            else renderBeaconFountain(level, beacon.pos(), tick);
        }
    }

    private static void renderBeaconFountain(ServerLevel level, Vec3 pos, int serverTick) {
        if(serverTick%5!=0)return;
        SimpleParticleType themed = switch (activeEvent) {
            case SAKURA_BREEZE -> ParticleTypes.CHERRY_LEAVES;
            case WISHING_STARFALL -> ParticleTypes.FIREWORK;
            case FIREFLY_FESTIVAL -> ParticleTypes.GLOW;
            case CAFE_RUSH -> ParticleTypes.HEART;
            case null -> ParticleTypes.END_ROD;
        };
        for(var player:level.players()) {
            if(player.position().distanceToSqr(pos)>24*24)continue;
            var profile=CozyProfileManager.existing(player.getStringUUID());
            if(profile==null)continue;
            Diary diary=profile.diary;
            boolean minimal=diary.simple || Comfort.Option.DRIFT.strength(diary.comfort)==0;
            if(minimal && serverTick%10!=0)continue;
            level.sendParticles(player,ParticleTypes.END_ROD,false,false,pos.x,pos.y+1.1,pos.z,minimal?1:3,.1,.65,.1,.012);
            if(!minimal)level.sendParticles(player,themed,false,false,pos.x,pos.y+.58,pos.z,2,.25,.45,.25,.014);
        }
    }

    // A step into the same light counts for both friends. A cluster of overlapping
    // beacons can never award one player more than once per spawn interval.
    static boolean collect(ServerLevel level, EventBeacon beacon, int tick) {
        if (activeEvent == null || level.dimension() != beacon.dimension()) return false;
        var pos = beacon.pos();
        ServerPlayer first = null;
        double best = Double.POSITIVE_INFINITY;
        for (var player : level.players()) {
            if (!available(player) || LAST_CATCH.containsKey(player.getUUID())) continue;
            double distance = player.position().distanceToSqr(pos);
            if (distance > BEACON_CATCH_RADIUS_SQ) continue;
            if (player.getUUID().equals(beacon.targetPlayerUuid())) {
                first = player;
                break;
            }
            if (distance < best) {
                first = player;
                best = distance;
            }
        }
        if (first == null) return false;
        LAST_CATCH.put(first.getUUID(), tick);
        boolean shared = false;
        for (var friend : level.players()) {
            if (!available(friend) || LAST_CATCH.containsKey(friend.getUUID()) ||
                    friend.position().distanceToSqr(pos) > BEACON_CATCH_RADIUS_SQ || !Social.mutual(first, friend)) continue;
            LAST_CATCH.put(friend.getUUID(), tick);
            Social.activity(first, friend, "beacons");
            onBeaconCaught(friend, level, pos, true);
            shared = true;
        }
        onBeaconCaught(first, level, pos, shared);
        return true;
    }

    private static void onBeaconCaught(ServerPlayer player, ServerLevel level, Vec3 pos, boolean shared) {
        var event = activeEvent;
        var diary = CozyProfileManager.get(player).diary;
        diary.increment("beacons");
        if (diary.collect("beacon:" + event.ordinal())) {
            diary.remember((shared ? "We caught a light together at " : "I caught my first light at ") + event.displayName + ".");
            if (java.util.Arrays.stream(EventType.values()).allMatch(e -> diary.discoveries.contains("beacon:" + e.ordinal())))
                CozyProfileManager.unlockTitle(player, "wishkeeper");
        }
        float volume=Comfort.Option.NATURE.strength(diary.comfort);
        if(volume>0) player.connection.send(new ClientboundSoundPacket(
            ca.defnotean.pastelpetal.journal.PetalSounds.get("stamp"),SoundSource.PLAYERS,
            player.getX(),player.getY(),player.getZ(),volume,1.25f,player.getRandom().nextLong()));
        if(!diary.simple && Comfort.Option.DRIFT.strength(diary.comfort)>0) {
            level.sendParticles(player,ParticleTypes.END_ROD,false,false,pos.x,pos.y+.27,pos.z,9,.57,.14,.57,.024);
            level.sendParticles(player,ParticleTypes.HEART,false,false,pos.x,pos.y+.44,pos.z,4,.68,.1,.68,.015);
        }
        CozyProfileManager.addPetals(player, 15, null);
        CozyQuestManager.recordProgress(player, "bloom", 1);

        ItemStack treat = rollThemedTreat(event, level.getRandom());
        String treatName = Labels.item(treat);
        Supplies.deliver(player,treat);

        player.sendOverlayMessage(
            Component.literal((shared ? "✦ Shared wish" : "✦ Beacon") + "  ·  +15 Petals & " + treatName).withColor(event.colorHex)
        );
    }

    private static ItemStack rollThemedTreat(EventType event, RandomSource random) {
        int roll = random.nextInt(100);
        return switch (event) {
            case SAKURA_BREEZE -> {
                if (roll < 55) {
                    yield new ItemStack(ModItems.STRAWBERRY, 2);
                } else if (roll < 85) {
                    yield new ItemStack(ModItems.STAR_COOKIE);
                }
                yield createPastelStarCharm();
            }
            case WISHING_STARFALL -> {
                if (roll < 55) {
                    yield new ItemStack(ModItems.STAR_COOKIE, 2);
                } else if (roll < 80) {
                    yield new ItemStack(ModItems.BOBA_TEA);
                }
                yield createPastelStarCharm();
            }
            case FIREFLY_FESTIVAL -> {
                if (roll < 50) {
                    yield new ItemStack(ModItems.STAR_COOKIE);
                } else if (roll < 85) {
                    yield new ItemStack(ModItems.STRAWBERRY, 2);
                }
                yield createPastelStarCharm();
            }
            case CAFE_RUSH -> {
                if (roll < 50) {
                    yield new ItemStack(ModItems.BOBA_TEA);
                } else if (roll < 85) {
                    yield new ItemStack(ModItems.STAR_COOKIE);
                }
                yield createPastelStarCharm();
            }
        };
    }

    private static ItemStack createPastelStarCharm() {
        ItemStack charm = new ItemStack(ModItems.SPARKLE_CHARM);
        charm.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        charm.set(DataComponents.CUSTOM_NAME, Component.literal("✦ Pastel Star Charm").withColor(0xFFF2B2));
        charm.set(DataComponents.LORE, new ItemLore(List.of(
            Component.literal("A radiant starlight charm caught from a cozy beacon!").withColor(0xD4B5FF)
        )));
        return charm;
    }

    private static String formatTime(int ticks) {
        int totalSeconds = Math.max(0, Math.ceilDiv(ticks,20));
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return String.format("%d:%02d", minutes, seconds);
    }
}
