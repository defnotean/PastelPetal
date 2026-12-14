package ca.defnotean.pastelpetal.journal;

import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** World-local journal. Store identifiers and small records only, never a client payload. */
public final class Diary {
    public ca.defnotean.pastelpetal.petalborn.Chronicle origins = new ca.defnotean.pastelpetal.petalborn.Chronicle();
    public ca.defnotean.pastelpetal.social.FriendBook social = new ca.defnotean.pastelpetal.social.FriendBook();
    public List<ca.defnotean.pastelpetal.social.Mail.Letter> letters = new ArrayList<>();
    public List<ca.defnotean.pastelpetal.photo.Prints.Photo> prints = new ArrayList<>();
    public int theme,comfort,perfume,roomIdea;
    public long nextCuddle;
    public int bestRoom,teaEarned;
    public long teaDay=-1,nextTea;
    public boolean noTea;
    public transient long nextMagicBell,nextSqueak,nextWild,nextFeed,nextEmote;
    public transient long lastStickers=-1;
    public boolean noWildlife;
    public List<ca.defnotean.pastelpetal.studio.MusicBox.Song> songs=new ArrayList<>();
    public boolean simple, contrast, silent, quietEvents;
    public String aura = "off";
    public String outfit = "";
    public Map<String,ca.defnotean.pastelpetal.entity.PetJournal.Card> pets = new LinkedHashMap<>();
    public Map<String,String> savedLooks = new LinkedHashMap<>();
    public List<String> recipes = new ArrayList<>();
    public Map<String,String> recipeNames = new LinkedHashMap<>();
    public long cafeDay;
    public long merchantDay=-1, orderDay=-1;
    public boolean noVisitors,guideStars;
    public long[] lastFestivalCycle=new long[8];
    public int dailyTips;
    public Set<String> discoveries = new LinkedHashSet<>();
    public Map<String, Integer> counts = new LinkedHashMap<>();
    public List<String> memories = new ArrayList<>();

    public void remember(String line) {
        if (!memories.isEmpty() && memories.getFirst().equals(line)) return;
        memories.addFirst(line);
        while (memories.size() > 40) memories.removeLast();
        CozyProfileManager.markDirty();
    }

    public boolean collect(String id) {
        if (!discoveries.add(id)) return false;
        CozyProfileManager.markDirty();
        return true;
    }

    public int count(String id) { return counts.getOrDefault(id, 0); }

    public int increment(String id) {
        CozyProfileManager.markDirty();
        return counts.merge(id, 1, Integer::sum);
    }

    public boolean valid() {
        return origins!=null && origins.valid() && lastFestivalCycle!=null && lastFestivalCycle.length==8 && songs!=null && songs.size()<=12 && songs.stream().allMatch(s -> s!=null && s.valid())
            && social != null && social.valid() && discoveries != null && counts != null && memories != null && outfit != null && savedLooks != null
            && letters!=null && letters.size()<=48 && letters.stream().allMatch(l -> l!=null && l.valid())
            && prints!=null && prints.size()<=40 && prints.stream().allMatch(p -> p!=null && p.valid())
            && pets!=null && pets.entrySet().stream().allMatch(e->e.getValue()!=null && e.getValue().valid(e.getKey()))
            && recipes != null && !recipes.contains(null)
            && recipeNames!=null && recipeNames.size()<=32 && recipeNames.entrySet().stream().allMatch(e->
                e.getKey()!=null && recipes.contains(e.getKey()) && e.getValue()!=null && !e.getValue().isBlank()
                && e.getValue().codePointCount(0,e.getValue().length())<=30)
            && !memories.contains(null) && !discoveries.contains(null) && !counts.containsValue(null);
    }
}
