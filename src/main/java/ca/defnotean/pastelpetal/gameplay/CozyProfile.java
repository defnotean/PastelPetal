package ca.defnotean.pastelpetal.gameplay;

import java.util.ArrayList;
import java.util.List;

/**
 * Persistent player cozy progression profile saved per-world in pastelpetal_profiles.json.
 */
public class CozyProfile {
    public ca.defnotean.pastelpetal.journal.Diary diary = new ca.defnotean.pastelpetal.journal.Diary();
    public String uuid;
    public String name;
    public int petals;
    public int bestiePoints;
    public int roomScore;
    public String title;
    public int gachaPulls;
    public int pityCounter;
    public int questsCompleted;
    public int totalGiftsGiven;
    public int totalGiftsReceived;
    public String favoriteBestie;
    public boolean firstJoined;
    public boolean kitClaimed;
    public boolean usedQuestSwap;
    public long giftDay;
    public int giftQuestCredits;
    public List<String> rewardedPartners = new ArrayList<>();

    void refreshGifts(long day) {
        if (day > giftDay) {
            giftDay = day;
            giftQuestCredits = 0;
            rewardedPartners.clear();
        }
    }

    // Both directions share one daily reward. Transfers remain unlimited.
    static boolean rewardGift(CozyProfile a, CozyProfile b, long day) {
        a.refreshGifts(day);
        b.refreshGifts(day);
        if (a == b || a.rewardedPartners.size() >= 5 || b.rewardedPartners.size() >= 5
                || a.rewardedPartners.contains(b.uuid) || b.rewardedPartners.contains(a.uuid)) return false;
        a.rewardedPartners.add(b.uuid);
        b.rewardedPartners.add(a.uuid);
        return true;
    }
    public List<QuestProgress> quests = new ArrayList<>();
    public List<String> unlockedTitles = new ArrayList<>();

    public static class QuestProgress {
        public String id;
        public String type; // decor, treat, harvest, cuddle, gift, bloom
        public String title;
        public String description;
        public int target;
        public int progress;
        public int rewardPetals;
        public boolean completed;
    }
}
