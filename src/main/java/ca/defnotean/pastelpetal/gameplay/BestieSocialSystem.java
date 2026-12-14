package ca.defnotean.pastelpetal.gameplay;

import ca.defnotean.pastelpetal.journal.Labels;
import ca.defnotean.pastelpetal.entity.AbstractPastelPetEntity;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.social.Friends;
import ca.defnotean.pastelpetal.social.Social;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

/**
 * Handles player-to-player gifting, cozy emotes, and Bestie social/profile cards.
 */
public final class BestieSocialSystem {
    public static final List<String> EMOTE_KEYS = List.of(
        "heart",
        "twirl",
        "cheer",
        "blush",
        "star",
        "wave",
        "tea"
    );

    private static final int SAKURA_PINK = 0xFFB7D5;
    private static final int LAVENDER = 0xD4B5FF;
    private static final int MINT = 0xB5F0D8;
    private static final int PEACH = 0xFFD1B3;
    private static final int BUTTERCREAM = 0xFFF2B2;
    private static final int SKY = 0xB5E2FF;

    private static final double EMOTE_BROADCAST_RADIUS = 24.0;
    private static final int BESTIE_MAGNET_THRESHOLD = 50;

    private BestieSocialSystem() {
    }

    public static void register() {
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world instanceof ServerLevel
                && hand == InteractionHand.MAIN_HAND
                && player instanceof ServerPlayer sender
                && entity instanceof ServerPlayer target
                && sender.isShiftKeyDown()) {
                if (sender.getMainHandItem().isEmpty()) {
                    return InteractionResult.PASS;
                }
                sendGift(sender, target);
                return InteractionResult.SUCCESS;
            }

            if (world instanceof ServerLevel
                && player instanceof ServerPlayer serverPlayer
                && entity instanceof AbstractPastelPetEntity pet
                && player.getItemInHand(hand).is(ModItems.SPARKLE_WAND)) {
                pet.performSparkleTrick(serverPlayer);
                return InteractionResult.PASS;
            }

            return InteractionResult.PASS;
        });
    }

    /**
     * Transfers 1 item from the sender's main hand to the target player, with sparkles, Petals,
     * Bestie Points, and quest/title progression.
     */
    public static boolean sendGift(ServerPlayer sender, ServerPlayer target) {
        if(!ca.defnotean.pastelpetal.social.Social.permitsGift(sender,target)) {
            sender.sendOverlayMessage(Component.literal("This player is not taking gifts."));
            return false;
        }
        if (sender == target || sender.getUUID().equals(target.getUUID())) {
            sender.sendSystemMessage(
                Component.literal("♡ You can't gift yourself—share the love with a bestie!").withColor(SAKURA_PINK)
            );
            return false;
        }

        if (sender.isSpectator() || target.isSpectator() || !sender.isAlive() || !target.isAlive()) {
            sender.sendSystemMessage(Component.literal("Both players must be alive and out of spectator mode to exchange gifts."));
            return false;
        }
        ItemStack held = sender.getMainHandItem();
        if (held.isEmpty()) {
            sender.sendSystemMessage(
                Component.literal("♡ Hold an item in your main hand to send a cozy gift!").withColor(SAKURA_PINK)
            );
            return false;
        }

        if (!Supplies.fits(target,held.copyWithCount(1))) {
            sender.sendOverlayMessage(Component.literal("No room for this gift. Try the mailbox instead."));
            return false;
        }
        ItemStack gift = sender.hasInfiniteMaterials() ? held.copyWithCount(1) : held.split(1);
        String itemName = Labels.item(gift);
        String senderName = sender.getPlainTextName();
        String targetName = target.getPlainTextName();

        Supplies.deliver(target,gift);

        boolean remoteDelivery = sender.level() != target.level() || sender.distanceTo(target) > 6.0;
        var giftEffects = remoteDelivery ? Celebration.personal(target) : Celebration.pair(target,sender);
        spawnGiftBurst(giftEffects, target.getX(), target.getY() + 1.15, target.getZ());
        giftEffects.sound(SoundEvents.AMETHYST_BLOCK_CHIME, .95f, 1.25f);
        if (remoteDelivery) {
            var senderEffects=Celebration.personal(sender);
            spawnGiftBurst(senderEffects, sender.getX(), sender.getY() + 1.15, sender.getZ());
            senderEffects.sound(SoundEvents.AMETHYST_BLOCK_CHIME, .85f, 1.35f);
        }

        CozyProfile senderProfile = CozyProfileManager.get(sender);
        CozyProfile targetProfile = CozyProfileManager.get(target);

        senderProfile.totalGiftsGiven++;
        ca.defnotean.pastelpetal.social.Social.activity(sender,target,"gift");
        targetProfile.totalGiftsReceived++;
        boolean rewarded = CozyProfile.rewardGift(senderProfile, targetProfile,
            java.time.LocalDate.now(java.time.ZoneOffset.UTC).toEpochDay());
        CozyProfileManager.markDirty();
        if (rewarded) {
            senderProfile.bestiePoints += 10;
            targetProfile.bestiePoints += 5;
            senderProfile.favoriteBestie = targetName;
            targetProfile.favoriteBestie = senderName;
            CozyProfileManager.addPetals(sender, 10, "Bestie Gift");
            CozyProfileManager.addPetals(target, 5, "Received Gift");
            checkBestieMagnetUnlock(sender, senderProfile);
            checkBestieMagnetUnlock(target, targetProfile);
        }
        CozyQuestManager.sharing(sender);

        String deliveryNote = remoteDelivery ? " via sakura breeze" : "";
        sender.sendSystemMessage(
            Component.literal("✿ Gifted " + itemName + " to " + targetName + deliveryNote + (rewarded ? "! (+10 Bestie Pts, +10 Petals)" : "! Daily gift bonus already used."))
                .withColor(SAKURA_PINK)
        );
        target.sendSystemMessage(
            Component.literal("♡ " + senderName + " gifted you " + itemName + deliveryNote + (rewarded ? "! (+5 Bestie Pts, +5 Petals)" : "!"))
                .withColor(MINT)
        );
        return true;
    }

    /**
     * Triggers one of the 7 cozy emotes with themed particles, sound, and nearby pastel chat broadcast.
     */
    public static void triggerEmote(ServerPlayer player, String emoteKey) {
        String key = emoteKey == null ? "" : emoteKey.toLowerCase(Locale.ROOT);
        var diary=Social.diary(player);
        long now=player.level().getServer().getTickCount();
        if(!player.isAlive() || player.isRemoved() || player.isSpectator() || player.isSleeping())return;
        if(diary.nextEmote>now || ca.defnotean.pastelpetal.social.Gestures.busy(player)) {
            player.sendOverlayMessage(Component.literal("Finish your current gesture first"));
            return;
        }
        if(EMOTE_KEYS.contains(key)) {
            diary.nextEmote=now+56;
            ca.defnotean.pastelpetal.social.Gestures.solo(player,key,56);
        }
        var burst=Celebration.emote(player,EMOTE_BROADCAST_RADIUS);
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        String name = player.getPlainTextName();

        String message;
        int color;
        SoundEvent sound;
        float pitch;

        switch (key) {
            case "heart" -> {
                burst.sendParticles(ParticleTypes.HEART, x, y + 1.4, z, 10, 0.45, 0.35, 0.45, 0.02);
                burst.sendParticles(ParticleTypes.CHERRY_LEAVES, x, y + 1.5, z, 12, 0.55, 0.35, 0.55, 0.02);
                message = "♡ " + name + " sends sweet pastel hearts to everyone!";
                color = SAKURA_PINK;
                sound = SoundEvents.AMETHYST_BLOCK_CHIME;
                pitch = 1.35f;
            }
            case "twirl" -> {
                spawnEmoteRing(burst, x, y + 1.1, z, 0.75, 14, true);
                hopPlayer(player, 0.26);
                message = "✿ " + name + " does a dreamy sakura twirl!";
                color = LAVENDER;
                sound = SoundEvents.ALLAY_AMBIENT_WITH_ITEM;
                pitch = 1.25f;
            }
            case "cheer" -> {
                burst.sendParticles(ParticleTypes.FIREWORK, x, y + 1.6, z, 14, 0.5, 0.45, 0.5, 0.05);
                burst.sendParticles(ParticleTypes.NOTE, x, y + 1.8, z, 6, 0.45, 0.3, 0.45, 0.5);
                burst.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 1.2, z, 10, 0.5, 0.4, 0.5, 0.03);
                hopPlayer(player, 0.30);
                message = "✦ " + name + " cheers brightly! You've got this, bestie!";
                color = BUTTERCREAM;
                sound = SoundEvents.PLAYER_LEVELUP;
                pitch = 1.4f;
            }
            case "blush" -> {
                burst.sendParticles(ParticleTypes.HEART, x, y + 1.75, z, 5, 0.28, 0.15, 0.28, 0.01);
                burst.sendParticles(ParticleTypes.CHERRY_LEAVES, x, y + 1.65, z, 8, 0.32, 0.15, 0.32, 0.01);
                message = "♡ " + name + " blushes softly in pastel pink~";
                color = PEACH;
                sound = SoundEvents.AMETHYST_BLOCK_CHIME;
                pitch = 1.55f;
            }
            case "star" -> {
                spawnEmoteRing(burst, x, y + 2.15, z, 0.55, 12, false);
                burst.sendParticles(ParticleTypes.FIREWORK, x, y + 1.9, z, 8, 0.35, 0.3, 0.35, 0.04);
                message = "★ " + name + " shines with cozy starlight!";
                color = SKY;
                sound = SoundEvents.FIREWORK_ROCKET_TWINKLE;
                pitch = 1.25f;
            }
            case "wave" -> {
                burst.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 1.45, z, 8, 0.4, 0.3, 0.4, 0.02);
                burst.sendParticles(ParticleTypes.NOTE, x, y + 1.8, z, 4, 0.35, 0.2, 0.35, 0.4);
                burst.sendParticles(ParticleTypes.CHERRY_LEAVES, x, y + 1.4, z, 6, 0.4, 0.3, 0.4, 0.02);
                message = "✿ " + name + " waves warmly with a cozy smile!";
                color = MINT;
                sound = SoundEvents.ALLAY_ITEM_GIVEN;
                pitch = 1.2f;
            }
            case "tea" -> {
                burst.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 1.35, z, 7, 0.35, 0.25, 0.35, 0.02);
                burst.sendParticles(ParticleTypes.HEART, x, y + 1.55, z, 4, 0.25, 0.2, 0.25, 0.01);
                burst.sendParticles(ParticleTypes.CHERRY_LEAVES, x, y + 1.45, z, 8, 0.35, 0.25, 0.35, 0.015);
                message = "☕ " + name + " raises a warm cup of strawberry boba tea!";
                color = PEACH;
                sound = SoundEvents.AMETHYST_BLOCK_CHIME;
                pitch = 1.15f;
            }
            default -> {
                player.sendSystemMessage(
                    Component.literal("♡ Unknown emote! Try: " + String.join(", ", EMOTE_KEYS)).withColor(SAKURA_PINK)
                );
                return;
            }
        }

        burst.sound(sound,.85f,pitch);
        burst.announce(Component.literal(message).withColor(color));
    }

    /**
     * Sends a formatted pastel profile card of {@code target} to {@code viewer}.
     */
    public static void sendProfile(ServerPlayer viewer, ServerPlayer target) {
        if(!Social.visible(viewer,target)) {
            viewer.sendOverlayMessage(Component.literal("This profile is private."));
            return;
        }
        CozyProfile profile = CozyProfileManager.get(target);
        // Share the same public identity as the journal. Only the owner sees their ledger.
        if (!viewer.getUUID().equals(target.getUUID())) {
            viewer.sendSystemMessage(Component.literal("✿ "+target.getPlainTextName()).withColor(SAKURA_PINK)
                .append(Component.literal("  ·  "+CozyProfileManager.getTitleDisplay(profile.title)).withColor(BUTTERCREAM)));
            viewer.sendSystemMessage(Component.literal("Frame  ·  "+Friends.frame(profile.diary.social.frame)).withColor(MINT));
            Social.journalTip(viewer,"See their card with ","Friends");
            return;
        }
        int roomScore = Math.max(profile.roomScore, CozyHomeSystem.evaluateRoomScore(target));
        String roomTier = CozyHomeSystem.getTierName(roomScore);
        String titleDisplay = CozyProfileManager.getTitleDisplay(profile.title);
        String favBestie = (profile.favoriteBestie == null || profile.favoriteBestie.isBlank())
            ? "None yet"
            : profile.favoriteBestie;

        viewer.sendSystemMessage(
            Component.literal("✿ ═══ " + target.getPlainTextName() + "'s Cozy Profile ═══ ✿").withColor(SAKURA_PINK)
        );
        viewer.sendSystemMessage(
            Component.literal("  Title: ").withColor(LAVENDER)
                .append(Component.literal(titleDisplay).withColor(BUTTERCREAM))
        );
        viewer.sendSystemMessage(
            Component.literal("  Petals: ").withColor(LAVENDER)
                .append(Component.literal(profile.petals + " ✿").withColor(SAKURA_PINK))
                .append(Component.literal("  |  Bestie Pts: ").withColor(LAVENDER))
                .append(Component.literal(String.valueOf(profile.bestiePoints)).withColor(MINT))
        );
        viewer.sendSystemMessage(
            Component.literal("  Sanctuary Room: ").withColor(LAVENDER)
                .append(Component.literal(roomScore + " pts (" + roomTier + ")").withColor(PEACH))
        );
        viewer.sendSystemMessage(
            Component.literal("  Favorite Bestie: ").withColor(LAVENDER)
                .append(Component.literal(favBestie).withColor(SAKURA_PINK))
                .append(Component.literal("  |  Gifts: ").withColor(LAVENDER))
                .append(Component.literal(profile.totalGiftsGiven + " given / " + profile.totalGiftsReceived + " recv").withColor(SKY))
        );
        viewer.sendSystemMessage(
            Component.literal("  Quests Completed: ").withColor(LAVENDER)
                .append(Component.literal(String.valueOf(profile.questsCompleted)).withColor(MINT))
                .append(Component.literal("  |  Gacha: ").withColor(LAVENDER))
                .append(Component.literal(profile.gachaPulls + " pulls (Pity: " + profile.pityCounter + ")").withColor(BUTTERCREAM))
        );
    }

    /**
     * Sends the player's Bestie social overview and online besties list.
     */
    public static void sendBesties(ServerPlayer player) {
        CozyProfile profile = CozyProfileManager.get(player);
        String favBestie = (profile.favoriteBestie == null || profile.favoriteBestie.isBlank())
            ? "None yet"
            : profile.favoriteBestie;

        player.sendSystemMessage(
            Component.literal("♡ ═══ Cozy Bestie Circle ═══ ♡").withColor(SAKURA_PINK)
        );
        player.sendSystemMessage(
            Component.literal("  Bestie Points: ").withColor(LAVENDER)
                .append(Component.literal(String.valueOf(profile.bestiePoints)).withColor(MINT))
                .append(Component.literal("  |  Favorite Bestie: ").withColor(LAVENDER))
                .append(Component.literal(favBestie).withColor(SAKURA_PINK))
        );
        player.sendSystemMessage(
            Component.literal("  Gifts Given: ").withColor(LAVENDER)
                .append(Component.literal(String.valueOf(profile.totalGiftsGiven)).withColor(PEACH))
                .append(Component.literal("  |  Gifts Received: ").withColor(LAVENDER))
                .append(Component.literal(String.valueOf(profile.totalGiftsReceived)).withColor(SKY))
        );

        if (profile.unlockedTitles != null && profile.unlockedTitles.contains("bestie_magnet")) {
            player.sendSystemMessage(
                Component.literal("  ✦ Bestie Magnet title unlocked!").withColor(BUTTERCREAM)
            );
        } else {
            int remaining = Math.max(0, BESTIE_MAGNET_THRESHOLD - profile.bestiePoints);
            player.sendSystemMessage(
                Component.literal("  ✦ " + remaining + " more Bestie Pts to unlock Bestie Magnet title!").withColor(PEACH)
            );
        }

        List<String> onlineNames = new ArrayList<>();
        for (ServerPlayer other : player.level().getServer().getPlayerList().getPlayers()) {
            if (Social.mutual(player,other)) {
                onlineNames.add(other.getPlainTextName());
            }
        }

        if (onlineNames.isEmpty()) {
            player.sendSystemMessage(
                Component.literal("  No friends online. Find your circle in ")
                    .append(Component.keybind("key.pastelpetal.journal")).append(" → Friends").withColor(LAVENDER)
            );
        } else {
            player.sendSystemMessage(
                Component.literal("  Online Friends: ").withColor(LAVENDER)
                    .append(Component.literal(String.join(", ", onlineNames)).withColor(MINT))
            );
            player.sendSystemMessage(
                Component.literal("  Tip: Shift+Right-Click a friend with an item, or run /cozy gift <player>!")
                    .withColor(SKY)
            );
        }
    }

    public static void checkBestieMagnetUnlock(ServerPlayer player, CozyProfile profile) {
        if (profile.bestiePoints >= BESTIE_MAGNET_THRESHOLD) {
            CozyProfileManager.unlockTitle(player, "bestie_magnet");
        }
    }

    private static void spawnGiftBurst(Celebration burst, double x, double y, double z) {
        burst.sendParticles(ParticleTypes.HEART, x, y, z, 10, 0.45, 0.4, 0.45, 0.02);
        burst.sendParticles(ParticleTypes.CHERRY_LEAVES, x, y + 0.2, z, 12, 0.5, 0.4, 0.5, 0.02);
    }

    private static void spawnEmoteRing(
        Celebration burst,
        double cx,
        double cy,
        double cz,
        double radius,
        int points,
        boolean sakuraSwirl
    ) {
        for (int i = 0; i < points; i++) {
            double angle = (2.0 * Math.PI * i) / points;
            double px = cx + Math.cos(angle) * radius;
            double pz = cz + Math.sin(angle) * radius;
            if (sakuraSwirl) {
                burst.sendParticles(ParticleTypes.CHERRY_LEAVES, px, cy + (i % 3) * 0.15, pz, 1, 0.03, 0.03, 0.03, 0.0);
                if (i % 2 == 0) {
                    burst.sendParticles(ParticleTypes.END_ROD, px, cy + 0.2, pz, 1, 0.02, 0.02, 0.02, 0.0);
                }
            } else {
                burst.sendParticles(ParticleTypes.END_ROD, px, cy, pz, 1, 0.02, 0.02, 0.02, 0.0);
            }
        }
    }

    private static void hopPlayer(ServerPlayer player, double upwardVel) {
        if (player.onGround() && !player.isPassenger() && !Social.diary(player).simple) {
            player.push(0.0, upwardVel, 0.0);
            player.syncVelocity = true;
        }
    }
}
