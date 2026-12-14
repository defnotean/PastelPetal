package ca.defnotean.pastelpetal.social;

import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.journal.Diary;
import ca.defnotean.pastelpetal.social.FriendBook.Bond;
import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class Social {
    private Social() {}
    public static void register() {
        Gestures.register();
        Invitations.register();
        Mail.register();
        Adventures.register();
    }
    public static Diary diary(ServerPlayer p){return CozyProfileManager.get(p).diary;}
    public static FriendBook book(ServerPlayer p){return diary(p).social;}
    public static long day(ServerPlayer p) {
        return Math.max(0,p.level().getServer().overworld().getOverworldClockTime()/24000L);
    }
    public static boolean near(ServerPlayer a,ServerPlayer b,double range) {
        return a!=null && b!=null && a!=b && a.level()==b.level() && a.distanceToSqr(b)<=range*range;
    }
    static boolean active(ServerPlayer p) {
        return p!=null && p.isAlive() && !p.isRemoved() && !p.isSpectator();
    }
    /** Shared places stay usable, even if two visitors have opted out of contact. */
    public static boolean canShare(ServerPlayer a,ServerPlayer b) {
        return active(a) && active(b) && a!=b && !book(a).muted.contains(b.getStringUUID())
            && !book(b).muted.contains(a.getStringUUID());
    }
    public static boolean invitable(ServerPlayer a,ServerPlayer b) {
        if(!active(a) || !active(b) || a.getUUID().equals(b.getUUID()))return false;
        var target=book(b);
        return !book(a).muted.contains(b.getStringUUID()) && target.allows(target.invitations,a.getStringUUID());
    }
    public static boolean permitsGift(ServerPlayer a,ServerPlayer b) {
        var target=book(b);
        return !book(a).muted.contains(b.getStringUUID()) && target.allows(target.gifts,a.getStringUUID());
    }
    public static boolean permitsVisit(ServerPlayer a,ServerPlayer b) {
        if(!active(a)||!active(b)||a.getUUID().equals(b.getUUID()))return false;
        var target=book(b);
        return !book(a).muted.contains(b.getStringUUID()) && target.allows(target.visits,a.getStringUUID());
    }
    public static boolean visible(ServerPlayer viewer,ServerPlayer target) {
        if(viewer==target)return true;
        var settings=book(target);
        return !book(viewer).muted.contains(target.getStringUUID()) && settings.allows(settings.profiles,viewer.getStringUUID());
    }
    public static void journalTip(ServerPlayer p,String text,String path) {
        p.sendOverlayMessage(Component.literal(text).append(Component.keybind("key.pastelpetal.journal"))
            .append(" → "+path).withColor(0xffdae5));
    }
    public static void notify(ServerPlayer p,String line) {
        p.sendOverlayMessage(Component.literal(line).withColor(0xffdae5));
    }
    public static boolean mutual(ServerPlayer a,ServerPlayer b) {
        if(a==null||b==null||a==b)return false;
        return mutual(CozyProfileManager.get(a),CozyProfileManager.get(b));
    }
    public static boolean mutual(CozyProfile a,CozyProfile b) {
        if(a==null || b==null || a==b)return false;
        var x=a.diary.social;var y=b.diary.social;
        return x.friends.containsKey(b.uuid) && y.friends.containsKey(a.uuid)
            && !x.muted.contains(b.uuid) && !y.muted.contains(a.uuid);
    }
    static String befriend(ServerPlayer a,ServerPlayer b) {
        FriendBook x=book(a),y=book(b);
        if(!invitable(a,b))return "Invitations paused";
        if(mutual(a,b))return "Already friends";
        if(x.friends.size()>=64 || y.friends.size()>=64)return "Friend list full";
        long since=day(a);
        x.friends.put(b.getStringUUID(),new Bond(since));
        y.friends.put(a.getStringUUID(),new Bond(since));
        diary(a).remember("Became friends with "+b.getPlainTextName()+".");
        diary(b).remember("Became friends with "+a.getPlainTextName()+".");
        CozyProfileManager.markDirty();
        return null;
    }
    static void remove(ServerPlayer p,String id) {
        var other=CozyProfileManager.existing(id);
        book(p).friends.remove(id);
        if(other!=null)other.diary.social.friends.remove(p.getStringUUID());
        Invitations.cancelBetween(p,id);
        ca.defnotean.pastelpetal.item.VisitRequests.cancel(p,id);
        if(Gestures.busy(p))Gestures.stop(p);
        CozyProfileManager.markDirty();
    }
    /** Unique activities give at most four bond stamps a day to the pair, in either direction. */
    public static void activity(ServerPlayer a,ServerPlayer b,String key) {
        if(!mutual(a,b))return;
        var x=book(a).friends.get(b.getStringUUID());
        var y=book(b).friends.get(a.getStringUUID());
        long today=day(a);
        FriendshipQuilt.record(CozyProfileManager.get(a),CozyProfileManager.get(b),key,today);
        if(today>x.lastReward && today>y.lastReward) {
            x.lastReward=y.lastReward=today;
            x.rewards.clear();y.rewards.clear();
        }
        if(x.rewards.size()>=4 || y.rewards.size()>=4 || x.rewards.contains(key) || y.rewards.contains(key))return;
        x.rewards.add(key);y.rewards.add(key);
        String before=x.rank();
        boolean host=ca.defnotean.pastelpetal.petalborn.Petalborn.current(a)==ca.defnotean.pastelpetal.petalborn.Origin.HUMAN
            || ca.defnotean.pastelpetal.petalborn.Petalborn.current(b)==ca.defnotean.pastelpetal.petalborn.Origin.HUMAN;
        x.points=y.points=Math.min(9999,Math.min(x.points,y.points)+(host?6:5));
        if(host){ca.defnotean.pastelpetal.petalborn.Petalborn.hospitality(a);ca.defnotean.pastelpetal.petalborn.Petalborn.hospitality(b);}
        for(var player:List.of(a,b)) {
            var profile=CozyProfileManager.get(player);
            profile.bestiePoints=(int)Math.min(Integer.MAX_VALUE,(long)profile.bestiePoints+2);
            profile.favoriteBestie=(player==a?b:a).getPlainTextName();
            profile.diary.increment("friend_moments");
            BestieSocialSystem.checkBestieMagnetUnlock(player,profile);
            if(!before.equals(x.rank())) {
                profile.diary.remember(profile.favoriteBestie+" and I are now "+x.rank().toLowerCase(Locale.ROOT)+".");
                notify(player,x.rank()+"  ·  A new frame is yours");
            }
            if(x.points>=15)profile.diary.collect("frame:1");
            if(x.points>=40)profile.diary.collect("frame:2");
            if(x.points>=80)profile.diary.collect("frame:3");
        }
    }
    public static boolean birthday(ServerPlayer p) {return book(p).birthday==day(p)%32;}
    public static boolean anniversary(ServerPlayer p,Bond b) {
        long days=day(p)-b.since;
        return days>0 && days%32==0;
    }
    static String celebrate(ServerPlayer a,ServerPlayer b) {
        if(!mutual(a,b)||!near(a,b,7))return "Meet a friend nearby";
        Bond x=book(a).friends.get(b.getStringUUID()),y=book(b).friends.get(a.getStringUUID());
        boolean yearly=anniversary(a,x);
        if(!yearly && !birthday(a) && !birthday(b))return "Choose a birthday or anniversary";
        long today=day(a);
        if(x.lastParty>=today || y.lastParty>=today)return "Already celebrated today";
        x.lastParty=y.lastParty=today;
        for(ServerPlayer who:List.of(a,b)) {
            var friend=who==a?b:a;
            diary(who).remember("A "+(yearly?"friendship anniversary":"birthday party")+" with "+friend.getPlainTextName()+"!");
            diary(who).collect("party");
            Celebration.pair(who,friend).sendParticles(ParticleTypes.CHERRY_LEAVES,who.getX(),who.getY()+2.6,who.getZ(),28,.7,.48,.7,.02);
            Gestures.solo(who,"cheer",80);
        }
        activity(a,b,"party");
        return null;
    }
}
