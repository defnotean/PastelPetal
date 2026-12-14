package ca.defnotean.pastelpetal.social;

import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.social.FriendBook.Bond;
import java.util.*;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.minecraft.server.level.ServerPlayer;

public final class Adventures {
    private Adventures() {}
    public enum Task {
        BAKERY("Tea party","Make two treats each in the same kitchen.",2,"cook"),
        STUDIO("Apartment swap","Place five decorations each. The Starter Basket counts, too.",5,"decor"),
        RESCUE("Little paws","Each of you, cuddle a pet, do a sparkle trick or finish fetch twice.",2,"pet"),
        SLEEPOVER("Sleepover","Fall asleep in separate beds within ten blocks of each other.",1,"sleep");
        public final String label,description,event;
        public final int target;
        Task(String label,String description,int target,String event) {
            this.label=label;this.description=description;this.event=event;this.target=target;
        }
    }
    static void register() {
        EntitySleepEvents.START_SLEEPING.register((entity,pos) -> {
            if(entity instanceof ServerPlayer p)progress(p,"sleep");
        });
    }
    static Task current(Bond b) {
        for(Task t:Task.values())if(t.name().equals(b.goal))return t;
        return null;
    }
    static String start(ServerPlayer a,ServerPlayer b,Task task) {
        if(!Social.mutual(a,b))return "Become friends first";
        var x=Social.book(a).friends.get(b.getStringUUID());var y=Social.book(b).friends.get(a.getStringUUID());
        if(current(x)!=null || current(y)!=null)return "Finish or end the current adventure first";
        x.goal=y.goal=task.name();x.myProgress=y.myProgress=x.theirProgress=y.theirProgress=0;
        CozyProfileManager.markDirty();
        return null;
    }
    public static void progress(ServerPlayer p,String event) {
        if(!Social.active(p))return;
        var book=Social.book(p);
        if(book.friends.isEmpty())return;
        for(var entry:book.friends.entrySet()) {
            Bond x=entry.getValue();
            Task task=current(x);
            if(task==null || !task.event.equals(event))continue;
            var other=p.level().getServer().getPlayerList().getPlayer(UUID.fromString(entry.getKey()));
            if(!Social.active(other) || !Social.near(p,other,task==Task.SLEEPOVER?10:20) || !Social.mutual(p,other))continue;
            var y=Social.book(other).friends.get(p.getStringUUID());
            if(current(y)!=task)continue;
            if(task==Task.SLEEPOVER) {
                if(!other.isSleeping())continue;
                y.myProgress=x.theirProgress=1;
            }
            x.myProgress=y.theirProgress=Math.min(task.target,x.myProgress+1);
            CozyProfileManager.markDirty();
            if(x.myProgress<task.target || y.myProgress<task.target)continue;
            clear(x);clear(y);
            for(ServerPlayer who:List.of(p,other)) {
                var diary=Social.diary(who);
                diary.remember("Finished "+task.label+" with "+(who==p?other:p).getPlainTextName()+".");
                diary.increment("coquests");
                if(diary.collect("team:"+task.name()))CozyProfileManager.addPetals(who,20,task.label);
                Social.notify(who,"Adventure complete  ·  "+task.label);
            }
            FriendshipQuilt.record(CozyProfileManager.get(p),CozyProfileManager.get(other),"team:"+task.name(),Social.day(p));
            Social.activity(p,other,"quest");
        }
    }
    private static void clear(Bond bond) {bond.goal="";bond.theirProgress=bond.myProgress=0;}
    static void page(Desk d,String id) {
        var other=CozyProfileManager.existing(id);
        var bond=Social.book(d.player()).friends.get(id);
        if(bond==null || !Social.mutual(d.profile(),other)){Friends.unavailable(d);return;}
        Task task=current(bond);
        var uuid=UUID.fromString(id);
        if(task==null) {
            d.page("Adventures","quests",other.name,"Complete tasks within 20 blocks of each other. Earn 20 Petals the first time you finish each story.", "Invite a friend");
            for(Task pick:Task.values())d.button(bond.firsts.containsKey("team:"+pick.name())?"star":"quests",pick.label,pick.description,() -> Invitations.ask(d,uuid,pick.label,
                pick.description+" Progress lasts until you finish or end it.",(a,b) -> start(a,b,pick)));
            FriendshipQuilt.link(d,id,bond);
        } else {
            d.page(task.label,"friends",other.name,task.description,"Our progress");
            d.row("profile","You",bond.myProgress+" / "+task.target,bond.myProgress*100/task.target,null);
            d.row("friends",other.name,bond.theirProgress+" / "+task.target,bond.theirProgress*100/task.target,null);
            d.button("note","Refresh","Check our progress",()->{});
            d.button("home","End adventure","Stop for both of you",() -> d.confirm("home","End adventure?",
                "Current progress on this story will be lost for both of you.","End it",() -> {
                    if(!Social.mutual(d.profile(),other) || current(bond)!=task)return;
                    var theirs=other.diary.social.friends.get(d.player().getStringUUID());
                    clear(bond);clear(theirs);d.changed();
                }));
        }
    }
}
