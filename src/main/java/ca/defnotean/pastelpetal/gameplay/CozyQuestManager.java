package ca.defnotean.pastelpetal.gameplay;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

/**
 * Manages rotating Cozy Quests, progress tracking, celebratory rewards, and quest refreshes.
 */
public final class CozyQuestManager {
    private static final int SAKURA_PINK = 0xFFB7D5;
    private static final int LAVENDER = 0xD4B5FF;
    private static final int MINT = 0xB5F0D8;
    private static final int BUTTERCREAM = 0xFFF2B2;
    private static final int ACTIVE_QUEST_COUNT = 3;
    public static final int EARLY_REFRESH_COST = 20;
    private static final String SHARING="Share two gifts by hand or mail, feed woodland visitors or serve café orders. Two credits per UTC day.";

    public record QuestTemplate(
        String id,
        String type,
        String title,
        String description,
        int target,
        int rewardPetals
    ) {
        CozyProfile.QuestProgress toProgress() {
            CozyProfile.QuestProgress qp = new CozyProfile.QuestProgress();
            qp.id = id;
            qp.type = type;
            qp.title = title;
            qp.description = description;
            qp.target = target;
            qp.progress = 0;
            qp.rewardPetals = rewardPetals;
            qp.completed = false;
            return qp;
        }
    }

    private static final List<QuestTemplate> QUEST_POOL = List.of(
        new QuestTemplate(
            "pastel_decorator",
            "decor",
            "Pastel Decorator",
            "Place 6 pastel decor blocks, plushies, or fairy lights",
            6,
            30
        ),
        new QuestTemplate(
            "cafe_connoisseur",
            "treat",
            "Café Connoisseur",
            "Enjoy 3 café treats or cozy drinks",
            3,
            25
        ),
        new QuestTemplate(
            "berry_picker",
            "harvest",
            "Berry Picker",
            "Harvest 4 ripe strawberries from bushes",
            4,
            25
        ),
        new QuestTemplate(
            "companion_cuddles",
            "cuddle",
            "Companion Cuddles",
            "Pet a companion, show it a sparkle trick or squeeze a plushie three times. Allow a little rest between turns.",
            3,
            30
        ),
        new QuestTemplate(
            "sweetest_bestie",
            "gift",
            "Sweetest Bestie",
            SHARING,
            2,
            35
        ),
        new QuestTemplate(
            "sparkle_stylist",
            "bloom",
            "Sparkle Stylist",
            "Style 4 blocks with the Sparkle Wand or catch event blooms",
            4,
            30
        ),
        new QuestTemplate(
            "tea_party_host",
            "treat",
            "Tea Party Host",
            "Savor 4 boba teas, lattes, macarons, or cake slices",
            4,
            35
        ),
        new QuestTemplate(
            "plushie_curator",
            "decor",
            "Plushie Curator",
            "Arrange 4 cozy seats, plushies, or flower boxes",
            4,
            30
        ),
        new QuestTemplate(
            "sanctuary_gardener",
            "harvest",
            "Sanctuary Gardener",
            "Gather 6 sweet strawberries in your garden",
            6,
            35
        ),
        new QuestTemplate(
            "starlight_charmer",
            "bloom",
            "Starlight Charmer",
            "Spread pastel magic 5 times with your wand or wishes",
            5,
            35
        ),
        new QuestTemplate("festival_fan","festival","Ticket for Two",
            "Finish two festival games. You can play solo or invite a friend. Any game counts, even a replay.",2,30),
        new QuestTemplate("tea_kitchen","kitchen","Tea for Three",
            "Prepare three drinks, cakes or bakes at your café stations.",3,35),
        new QuestTemplate("paper_petals","flowers","Paper Petals",
            "Press two flowers with paper at a Flower Press. Try poppies or dandelions.",2,30),
        new QuestTemplate("my_patch","garden","A Tiny Garden",
            "Pick a ripe Seasonal Window Box twice. Bright light, rain and bone meal help.",2,30),
        new QuestTemplate("take_wing","release","Take Wing",
            "Catch and release two insects with a Butterfly Net. Look at the field guide for clues.",2,35),
        new QuestTemplate("little_bottle","perfume","Bottled Breeze",
            "Blend a perfume. Visit the Perfumery to choose your flower and its second note.",1,25)
    );
    private static final List<QuestTemplate> WELCOME=List.of(
        new QuestTemplate("first_place","decor","A Little Corner","Put down two pieces you love. The sofa and Bunny Plushie in your Starter Basket will do.",2,15),
        new QuestTemplate("first_cuddle","cuddle","Someone to Hug","Use a placed plushie or sneak and pet a tamed companion with an empty hand.",1,10),
        new QuestTemplate("first_fair","festival","Out to the Fair","Finish any game in the Calendar. Cherry Picnic is a good first stop. Hints are free.",1,20));

    private CozyQuestManager() {
    }

    private static boolean canOfferSharing(CozyProfile profile) {
        return profile.giftQuestCredits<=0 || profile.giftDay<java.time.LocalDate.now(java.time.ZoneOffset.UTC).toEpochDay();
    }

    /** One player-picked substitute per set. Preserve all other quests, including completed ones. */
    public static List<QuestTemplate> alternatives(CozyProfile profile,CozyProfile.QuestProgress from) {
        if(profile.usedQuestSwap || from==null || from.completed || !profile.quests.contains(from))return List.of();
        var types=new HashSet<String>();
        for(var q:profile.quests)types.add(q.type);
        if(!canOfferSharing(profile))types.add("gift");
        List<QuestTemplate> offered=new ArrayList<>();
        for(var candidate:QUEST_POOL)if(types.add(candidate.type()))offered.add(candidate);
        return List.copyOf(offered);
    }

    public static boolean swapQuest(ServerPlayer player,CozyProfile.QuestProgress from,int shownProgress,String choice) {
        var profile=CozyProfileManager.get(player);
        for(var next:alternatives(profile,from)) {
            if(!next.id().equals(choice) || from.progress!=shownProgress)continue;
            profile.quests.set(profile.quests.indexOf(from),next.toProgress());
            profile.usedQuestSwap=true;
            CozyProfileManager.markDirty();
            playGentleChime(player,1.1f);
            return true;
        }
        return false;
    }

    public static void ensureQuests(ServerPlayer player) {
        if (player == null) {
            return;
        }
        CozyProfile profile = CozyProfileManager.get(player);
        if (profile.quests == null) {
            profile.quests = new ArrayList<>();
        }

        boolean changed = false;
        Set<String> seenIds = new HashSet<>();
        List<CozyProfile.QuestProgress> cleaned = new ArrayList<>();
        for (CozyProfile.QuestProgress qp : profile.quests) {
            if (qp != null && qp.id != null && qp.type != null && seenIds.add(qp.id)) {
                if ("sweetest_bestie".equals(qp.id) && !SHARING.equals(qp.description)) {
                    qp.description=SHARING;
                    changed=true;
                }
                cleaned.add(qp);
                if (cleaned.size() >= ACTIVE_QUEST_COUNT) {
                    break;
                }
            } else {
                changed = true;
            }
        }
        if (cleaned.size() != profile.quests.size()) {
            profile.quests = cleaned;
            changed = true;
        }

        if(profile.quests.isEmpty() && profile.questsCompleted==0 && !profile.kitClaimed) {
            for(var quest:WELCOME)profile.quests.add(quest.toProgress());
            changed=true;
        } else if (profile.quests.size() < ACTIVE_QUEST_COUNT) {
            fillMissingQuests(profile);
            changed = true;
        }

        if (changed) {
            CozyProfileManager.markDirty();
        }
    }

    /** Player gifts, NPC orders, woodland treats and parcels share the same daily quest budget. */
    public static void sharing(ServerPlayer player){
        var profile=CozyProfileManager.get(player);
        profile.refreshGifts(java.time.LocalDate.now(java.time.ZoneOffset.UTC).toEpochDay());
        if(profile.giftQuestCredits<2 && profile.quests.stream().anyMatch(q->"gift".equals(q.type) && !q.completed)){
            profile.giftQuestCredits++;
            recordProgress(player,"gift",1);
        }
    }

    public static void recordProgress(ServerPlayer player, String questKey, int amount) {
        if (player == null || questKey == null || amount <= 0) {
            return;
        }
        ensureQuests(player);
        CozyProfile profile = CozyProfileManager.get(player);

        if("cuddle".equals(questKey))ca.defnotean.pastelpetal.petalborn.Petalborn.hospitality(player);
        if("decor".equals(questKey)){
            if(profile.diary.count("decorations")<2)profile.diary.increment("decorations");
            // Both the original furniture and the Interiors catalogue use this placement hook.
            ca.defnotean.pastelpetal.social.Adventures.progress(player,"decor");
        }
        boolean anyProgressed = false;
        for (CozyProfile.QuestProgress quest : profile.quests) {
            if (quest.completed || !questKey.equalsIgnoreCase(quest.type)) {
                continue;
            }
            anyProgressed = true;
            quest.progress = Math.min(quest.target, quest.progress + amount);
            CozyProfileManager.markDirty();

            if (quest.progress >= quest.target) {
                completeQuest(player, profile, quest);
            } else {
                player.sendOverlayMessage(
                    Component.literal(
                        "✿ Quest Progress: " + quest.title + " (" + quest.progress + "/" + quest.target + ")"
                    ).withColor(LAVENDER)
                );
            }
        }

        if (anyProgressed && allQuestsCompleted(profile)) {
            rotateQuests(profile);
            CozyProfileManager.markDirty();
            player.sendSystemMessage(
                Component.literal(
                    "✦ Three quests complete! Find your next adventures in the Cozy Journal."
                ).withColor(BUTTERCREAM)
            );
        }
    }

    public static void sendQuestsSummary(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ensureQuests(player);
        CozyProfile profile = CozyProfileManager.get(player);

        player.sendSystemMessage(
            Component.literal("✿ Cozy Quests (" + profile.questsCompleted + " completed) ✿")
                .withColor(SAKURA_PINK)
        );
        for (CozyProfile.QuestProgress quest : profile.quests) {
            String badge = quest.completed ? "✔" : "♡";
            int color = quest.completed ? MINT : LAVENDER;
            player.sendSystemMessage(
                Component.literal(
                    badge + " " + quest.title + " [" + quest.progress + "/" + quest.target + "] (+"
                        + quest.rewardPetals + " Petals) — " + quest.description
                ).withColor(color)
            );
        }
        boolean freeRefresh = allQuestsCompleted(profile);
        player.sendSystemMessage(
            Component.literal(
                freeRefresh
                    ? "• All done! Run /cozy quest refresh for a free new set."
                    : "• Use /cozy quest refresh to cycle quests early (" + EARLY_REFRESH_COST + " Petals)."
            ).withColor(BUTTERCREAM)
        );
    }

    /**
     * Refreshes the player's active 3 quests.
     *
     * @return {@code 0} if free because all 3 quests were completed, {@code 1} if 20 Petals were paid,
     *         or {@code -1} if the player lacked enough Petals.
     */
    public static int refreshQuests(ServerPlayer player) {
        if (player == null) {
            return -1;
        }
        ensureQuests(player);
        CozyProfile profile = CozyProfileManager.get(player);

        if (allQuestsCompleted(profile)) {
            rotateQuests(profile);
            CozyProfileManager.markDirty();
            playGentleChime(player, 1.3f);
            player.sendSystemMessage(
                Component.literal("✿ Fresh cozy quests bloomed for free! Check /cozy quest.").withColor(MINT)
            );
            return 0;
        }

        if (!CozyProfileManager.spendPetals(player, EARLY_REFRESH_COST)) {
            player.sendSystemMessage(
                Component.literal(
                    "♡ Need " + EARLY_REFRESH_COST + " Petals to refresh quests early! (You have " + profile.petals + " Petals)"
                ).withColor(SAKURA_PINK)
            );
            return -1;
        }

        rotateQuests(profile);
        CozyProfileManager.markDirty();
        playGentleChime(player, 1.2f);
        player.sendSystemMessage(
            Component.literal("✿ Spent " + EARLY_REFRESH_COST + " Petals to refresh your cozy quests! Check /cozy quest.")
                .withColor(LAVENDER)
        );
        return 1;
    }

    private static void completeQuest(ServerPlayer player, CozyProfile profile, CozyProfile.QuestProgress quest) {
        quest.completed = true;
        profile.questsCompleted += 1;
        CozyProfileManager.markDirty();

        var burst = Celebration.personal(player);
        burst.sound(SoundEvents.PLAYER_LEVELUP, 0.7f, 1.35f);
        burst.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 1.3f);
        burst.sendParticles(
            ParticleTypes.HEART,
            player.getX(), player.getY() + 1.2, player.getZ(),
            10, 0.45, 0.35, 0.45, 0.02
        );
        burst.sendParticles(
            ParticleTypes.CHERRY_LEAVES,
            player.getX(), player.getY() + 1.4, player.getZ(),
            14, 0.55, 0.4, 0.55, 0.02
        );

        player.sendSystemMessage(
            Component.literal("✿ Quest Complete: " + quest.title + "! +" + quest.rewardPetals + " Petals!")
                .withColor(MINT)
        );
        CozyProfileManager.addPetals(player, quest.rewardPetals, "Quest: " + quest.title);
        CozyProfileManager.checkMilestoneTitles(player);
    }

    private static boolean allQuestsCompleted(CozyProfile profile) {
        return profile.quests != null
            && !profile.quests.isEmpty()
            && profile.quests.stream().allMatch(q -> q.completed);
    }

    private static void rotateQuests(CozyProfile profile) {
        Set<String> previousIds = new HashSet<>();
        if (profile.quests != null) {
            for (CozyProfile.QuestProgress qp : profile.quests) {
                if (qp != null && qp.id != null) {
                    previousIds.add(qp.id);
                }
            }
        }
        profile.quests = pickDistinctQuests(profile, ACTIVE_QUEST_COUNT, previousIds);
        profile.usedQuestSwap=false;
    }

    private static void fillMissingQuests(CozyProfile profile) {
        Set<String> usedIds = new HashSet<>();
        Set<String> usedTypes = new HashSet<>();
        for (CozyProfile.QuestProgress qp : profile.quests) {
            usedIds.add(qp.id);
            usedTypes.add(qp.type);
        }

        List<QuestTemplate> shuffled = new ArrayList<>(QUEST_POOL);
        if (!canOfferSharing(profile)) {
            shuffled.removeIf(q -> q.type().equals("gift"));
        }
        Collections.shuffle(shuffled, ThreadLocalRandom.current());

        // First pass: prefer distinct quest types
        for (QuestTemplate candidate : shuffled) {
            if (profile.quests.size() >= ACTIVE_QUEST_COUNT) {
                break;
            }
            if (!usedIds.contains(candidate.id()) && !usedTypes.contains(candidate.type())) {
                profile.quests.add(candidate.toProgress());
                usedIds.add(candidate.id());
                usedTypes.add(candidate.type());
            }
        }

        // Second pass: fill any remaining slots with distinct IDs
        for (QuestTemplate candidate : shuffled) {
            if (profile.quests.size() >= ACTIVE_QUEST_COUNT) {
                break;
            }
            if (!usedIds.contains(candidate.id())) {
                profile.quests.add(candidate.toProgress());
                usedIds.add(candidate.id());
            }
        }
    }

    private static List<CozyProfile.QuestProgress> pickDistinctQuests(CozyProfile profile, int count, Set<String> avoidIds) {
        List<QuestTemplate> shuffled = new ArrayList<>(QUEST_POOL);
        if (!canOfferSharing(profile)) {
            shuffled.removeIf(q -> q.type().equals("gift"));
        }
        Collections.shuffle(shuffled, ThreadLocalRandom.current());

        List<CozyProfile.QuestProgress> picked = new ArrayList<>();
        Set<String> usedIds = new HashSet<>();
        Set<String> usedTypes = new HashSet<>();

        // Prefer quests not in previous rotation and with distinct types
        for (QuestTemplate candidate : shuffled) {
            if (picked.size() >= count) {
                break;
            }
            if (!avoidIds.contains(candidate.id()) && !usedTypes.contains(candidate.type())) {
                picked.add(candidate.toProgress());
                usedIds.add(candidate.id());
                usedTypes.add(candidate.type());
            }
        }

        // Fill remaining from distinct types even if previously seen
        for (QuestTemplate candidate : shuffled) {
            if (picked.size() >= count) {
                break;
            }
            if (!usedIds.contains(candidate.id()) && !usedTypes.contains(candidate.type())) {
                picked.add(candidate.toProgress());
                usedIds.add(candidate.id());
                usedTypes.add(candidate.type());
            }
        }

        // Fallback: any distinct quest ID
        for (QuestTemplate candidate : shuffled) {
            if (picked.size() >= count) {
                break;
            }
            if (!usedIds.contains(candidate.id())) {
                picked.add(candidate.toProgress());
                usedIds.add(candidate.id());
            }
        }
        return picked;
    }

    private static void playGentleChime(ServerPlayer player, float pitch) {
        Celebration.personal(player).sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.85f, pitch);
    }
}
