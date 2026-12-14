package ca.defnotean.pastelpetal.social;

import java.util.*;

/** Private, world-local address book. A birthday is a chosen festival-calendar day, never a date of birth. */
public final class FriendBook {
    public static final int EVERYONE=0, FRIENDS=1, NOBODY=2;
    public int invitations=EVERYONE, letters=FRIENDS, gifts=EVERYONE, visits=EVERYONE, profiles=EVERYONE, emotes=EVERYONE;
    public int birthday=-1;
    public int frame;
    public boolean quiet;
    public Set<String> muted=new LinkedHashSet<>();
    public Map<String,Bond> friends=new LinkedHashMap<>();

    public static final class Bond {
        public long since;
        public int points;
        public long lastReward=-1, lastParty=-1;
        public Map<String,Long> firsts=new LinkedHashMap<>();
        public Set<String> rewards=new LinkedHashSet<>();
        public List<ca.defnotean.pastelpetal.photo.Prints.Photo> album=new ArrayList<>();
        public String goal="";
        public int myProgress,theirProgress;
        public String rank() {
            return points>=80 ? "Kindred spirits":points>=40 ? "Best friends":points>=15 ? "Close friends":"New friends";
        }
        public Bond(long day){since=day;}
        public Bond(){}
    }
    public boolean valid() {
        if(friends==null || muted==null || friends.containsValue(null) || muted.contains(null))return false;
        for(var entry:friends.entrySet()) {
            var b=entry.getValue();
            if(b.firsts==null || b.firsts.size()>32 || b.firsts.containsKey(null) ||
                b.firsts.values().stream().anyMatch(day->day==null || day<0))return false;
            if(b.rewards==null || b.goal==null || entry.getKey()==null)return false;
            if(b.album==null || b.album.size()>24 || b.album.stream().anyMatch(p -> p==null || !p.valid()))return false;
            try {UUID.fromString(entry.getKey());} catch(IllegalArgumentException bad){return false;}
        }
        return true;
    }
    public boolean allows(int policy,String sender) {
        return !muted.contains(sender) && (policy==EVERYONE || (policy==FRIENDS && friends.containsKey(sender)));
    }
}
