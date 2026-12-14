package ca.defnotean.pastelpetal.social;

import ca.defnotean.pastelpetal.journal.Labels;
import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.journal.Journal;
import ca.defnotean.pastelpetal.social.FriendBook.Bond;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class Friends {
    private Friends() {}
    public static final String[] FRAMES={"Plain","Cherry petals","Blue lagoon","Velvet stars","Golden Ticket"};
    private static final String[] AUDIENCE={"Everyone","Friends","Nobody"};
    public static void open(Desk d) {
        var circle=d.diary().social;
        int pending=Invitations.waiting(d.player());
        d.page("Friends","friends",circle.friends.size()+" in your circle","Invite someone to join you. Paired gestures start only after they accept. Sneak to stop at any time.","Together");
        if(Gestures.pose(d.player()).active())d.button("home","Stop gesture","End it now",() -> Gestures.stop(d.player()));
        d.link("note","Invitations",pending==0?"Check requests and visits":pending+" waiting",Invitations::list);
        d.link("profile","Players here","Invite someone online",Friends::online);
        d.link("star","My circle","Friendship stories and quests",Friends::circle);
        d.link("gift","Mailbox",Mail.unread(d.diary())+" unread letters",Mail::open);
        d.link("friends","Emotes","Wave, twirl and cheer",Journal::emotes);
        d.link("date","Celebrations","Birthdays and anniversaries",Friends::celebrations);
        d.link("wardrobe","Profile frames","Match a friend",Friends::frames);
        d.link("settings","Privacy","Who can contact me",Friends::privacy);
    }
    public static void privacy(Desk d) {
        FriendBook b=d.diary().social;
        d.page("Privacy","lock","Your space","Choose who can reach you. Tap a setting to cycle through Everyone, Friends and Nobody.", "Permissions");
        d.button("friends","Invitations",audience(b.invitations),() -> {
            b.invitations=next(b.invitations);Invitations.privacyChanged(d.player());d.changed();
        });
        d.button("note","Mail",audience(b.letters),()->{b.letters=next(b.letters);d.changed();});
        d.button("gift","Gifts",audience(b.gifts),()->{b.gifts=next(b.gifts);d.changed();});
        d.button("house","Visit requests",audience(b.visits),()->{
            b.visits=next(b.visits);ca.defnotean.pastelpetal.item.VisitRequests.privacyChanged(d.player());d.changed();
        });
        d.button("profile","View my profile",audience(b.profiles),()->{b.profiles=next(b.profiles);d.changed();});
        d.button("flower","Nearby emotes",audience(b.emotes),()->{b.emotes=next(b.emotes);d.changed();});
        d.button("star","Quiet notifications",Journal.yes(b.quiet),()->{b.quiet=!b.quiet;d.changed();});
        d.link("lock","Blocked players",b.muted.size()+" blocked",Friends::muted);
    }
    private static String audience(int n) {return AUDIENCE[Math.floorMod(n,3)];}
    private static int next(int n){return Math.floorMod(n+1,3);}
    private static void muted(Desk d) {
        var ignored=d.diary().social.muted;
        d.page("Blocked","lock","Quiet space","Blocking stops gifts, letters, invitations and visits through PastelPetal.", "Tap to unblock");
        if(ignored.isEmpty())d.note("flower","No blocks","Manage from a player's card");
        for(String id:ignored.stream().limit(100).toList()){
            var p=CozyProfileManager.existing(id);
            d.button("friends",p==null?"Unknown player":p.name,"Unblock",()->{ignored.remove(id);d.changed();d.say("Unblocked");});
        }
    }
    private static void online(Desk d) {
        d.page("Players","friends","In this world","Choose a player to see available activities. Nearby players are listed first.", "Here now");
        var p=d.player();
        var active=d.server().getPlayerList().getPlayers().stream().filter(t -> t!=p && !t.isSpectator() && !t.isRemoved()
            && !d.diary().social.muted.contains(t.getStringUUID()))
            .sorted(Comparator.comparingDouble(other -> other.level()==p.level()?other.distanceToSqr(p):Double.MAX_VALUE))
            .limit(100).toList();
        if(active.isEmpty())d.note("flower","A day to yourself","Others will appear when they join");
        for(var other:active) {
            String key=other.getStringUUID();
            boolean near=Social.near(p,other,6);
            d.link(Social.mutual(p,other)?"star":"friends",other.getPlainTextName(),near?"Nearby":"Online",a -> card(a,key));
        }
    }
    public static void circle(Desk d) {
        var friends=d.diary().social.friends;
        d.page("My circle","friends",friends.size()+" friends","Earn friendship points together through different activities. Each activity counts once a day, up to four.", "Address book");
        if(friends.isEmpty())d.link("flower","Make a friend","Invite someone online",Friends::online);
        friends.entrySet().stream().sorted((x,y)->Integer.compare(y.getValue().points,x.getValue().points)).forEach(e -> {
            var profile=CozyProfileManager.existing(e.getKey());
            if(profile==null)return;
            var bond=e.getValue();
            d.row("star",profile.name,bond.rank()+"  ·  "+bond.points,Math.clamp(bond.points*100/80,0,100),()->d.go(a->card(a,e.getKey())));
        });
    }
    static void unavailable(Desk d) {
        d.page("Friends","friends","Unavailable","This activity is no longer available. Check your circle or choose someone nearby.","Your circle");
        d.link("star","Refresh players","Who is here",Friends::online);
    }
    public static void card(Desk d,String id) {
        var contact=CozyProfileManager.existing(id);
        if(contact==null || d.diary().social.muted.contains(id)){unavailable(d);return;}
        var book=contact.diary.social;
        var p=d.player();
        var uuid=UUID.fromString(id);
        ServerPlayer other=d.server().getPlayerList().getPlayer(uuid);
        boolean together=Social.mutual(d.profile(),contact);
        boolean visible=book.allows(book.profiles,p.getStringUUID());
        Bond bond=d.diary().social.friends.get(id);
        boolean online=other!=null && !other.isSpectator();
        String bio=visible?CozyProfileManager.getTitleDisplay(contact.title):"Private profile";
        if(together)bio+="\nFriends for "+Math.max(0,Social.day(p)-bond.since)+" days";
        d.page(contact.name,visible && online && Social.near(p,other,35)?"avatar":"friends",online?"Here now":"Offline",bio,"Spend time");
        if(visible && online)d.preview("friend:"+other.getId());
        d.frame(visible?book.frame:0);
        if(together)d.row("star",bond.rank(),bond.points+" friendship points",Math.clamp(bond.points*100/80,0,100),null);
        else if(online)d.button("friends","Add friend","Ask to join your circle",() -> Invitations.ask(d,uuid,
            "Become friends","Share an address book entry and unlock activities. You can remove each other later.",Social::befriend));
        if(online) {
            d.link("friends","Together","Hug, hold hands, dance",a -> gestures(a,id));
            d.button("gift","Give a gift","One item from your hand",() -> gift(d,id));
        }
        if(book.allows(book.letters,p.getStringUUID()))
            d.link("note","Write a letter","Add a gift or note",a -> Mail.compose(a,id));
        if(together) {
            var current=Adventures.current(bond);
            d.link("quests","Shared adventure",current==null?"Choose a story":current.label,a -> Adventures.page(a,id));
            FriendshipQuilt.link(d,id,bond);
            if(online)ca.defnotean.pastelpetal.petalborn.Harmony.link(d,other);
            d.link("camera","Our album",bond.album.size()==1?"1 print":bond.album.size()+" prints",a -> ca.defnotean.pastelpetal.photo.Albums.shared(a,id));
            if(online) {
                d.button("wardrobe","Match frames",frame(d.diary().social.frame),()->match(d,uuid));
                if(Social.birthday(p)||Social.birthday(other)||Social.anniversary(p,bond))
                    d.button("date","Celebrate","Invite to a party",()->Invitations.ask(d,uuid,"Celebrate",
                        "Share a little party nearby with petals and cheers.",Social::celebrate));
            }
            d.button("home","Remove friend","End the friendship",()->d.confirm("home","Remove friend?",
                "This removes your shared progress, quilt and album for both players. Saved pictures and prints stay.","Remove",()->{
                    Social.remove(p,id);d.back();d.say("Friend removed");
                }));
        }
        d.button("lock","Block player","Stop contact through the mod",()->d.confirm("lock","Block player?",
            "This ends any friendship. No more mail, gifts, invitations or visits through PastelPetal.","Block",()->{
                if(d.diary().social.muted.size()>=100){d.say("Block list full");return;}
                Social.remove(p,id);d.diary().social.muted.add(id);d.changed();d.back();d.say("Blocked");
            }));
    }
    private static void gift(Desk d,String id) {
        var p=d.player();
        ItemStack held=p.getMainHandItem();
        if(held.isEmpty()){d.say("Hold a gift in your main hand");return;}
        var sample=held.copyWithCount(1);
        var other=CozyProfileManager.existing(id);
        if(other==null)return;
        d.confirm(Desk.icon(held.getItem()),"Send a gift?","Send one "+Labels.item(sample)+" to "+other.name+"?", "Give gift",() -> {
            var recipient=d.server().getPlayerList().getPlayer(UUID.fromString(id));
            if(recipient==null||!ItemStack.isSameItemSameComponents(p.getMainHandItem(),sample)){d.say("Check the gift and recipient");return;}
            d.say(BestieSocialSystem.sendGift(p,recipient)?"Gift delivered":"Gift not sent");
        });
    }
    static void gestures(Desk d,String id) {
        var uuid=UUID.fromString(id);
        var other=d.server().getPlayerList().getPlayer(uuid);
        if(other==null){unavailable(d);return;}
        d.page("Together","friends",other.getPlainTextName(),"Stand close to each other, then ask. You can both sneak to stop. The invitation expires in one minute.", "Invite");
        for(var pair:Gestures.Pair.values())d.button("friends",pair.label,pair.note,() -> {
            if(!Social.near(d.player(),other,pair.range)){d.say("Move a little closer");return;}
            Invitations.ask(d,uuid,pair.label,pair.note+". Either player can sneak to stop.",(a,b) -> Gestures.begin(a,b,pair));
        });
    }
    public static String frame(int value) {return FRAMES[Math.floorMod(value,FRAMES.length)];}
    private static void match(Desk d,UUID id) {
        int style=d.diary().social.frame;
        Invitations.ask(d,id,"Matching frames","Wear the "+frame(style)+" profile frame together. Change it anytime.",(a,b)->{
            if(!Social.mutual(a,b) || !Social.visible(a,b) || !Social.visible(b,a) || Social.book(a).frame!=style)
                return "Check both profiles first";
            if(style==4 && !Social.diary(b).discoveries.contains("frame:4"))return "Both card albums need to be complete";
            Social.book(b).frame=style;
            Social.diary(b).collect("frame:"+style);
            Social.activity(a,b,"match");
            CozyProfileManager.markDirty();
            return null;
        });
    }
    public static void frames(Desk d) {
        var group=d.diary().social;
        d.page("Frames","avatar",frame(group.frame),"Wear a frame that matches a friend. Unlock more by spending time together.", "Profile");
        int[] points={0,15,40,80};
        for(int i=0;i<FRAMES.length;i++) {
            int style=i;
            if(i!=0 && !d.diary().discoveries.contains("frame:"+i))
                d.note("lock",frame(i),i==4?"Fill the card album":points[i]+" points with a friend");
            else d.button(i==4?"cards/34":"theme"+(i*2),frame(i),i==group.frame?"Wearing":"Wear this frame",()->{group.frame=style;d.changed();});
        }
    }
    public static void celebrations(Desk d) {
        var me=d.diary().social;
        int today=(int)(Social.day(d.player())%32);
        d.page("Celebrations","date","Day "+(today+1)+" of 32","A birthday here is a day you choose in this world. Friends celebrate once each calendar cycle.", "Dates");
        d.link("gift","My birthday",me.birthday<0?"Choose an in-game day":"Day "+(me.birthday+1),Friends::birthday);
        if(me.birthday==today)d.note("star","Happy birthday!","Invite a friend from their card");
        for(var e:me.friends.entrySet()) {
            var friend=CozyProfileManager.existing(e.getKey());
            if(friend==null)continue;
            var preferences=friend.diary.social;
            int anniversary=(int)(e.getValue().since%32)+1;
            String dates=preferences.birthday>=0&&preferences.allows(preferences.profiles,d.player().getStringUUID())?
                "Birthday "+(preferences.birthday+1)+"  ·  ":"";
            d.link("friends",friend.name,dates+"Met on day "+anniversary,a -> card(a,e.getKey()));
        }
    }
    private static void birthday(Desk d) {
        var group=d.diary().social;
        d.page("Birthday","gift","In-game calendar","Pick a day from 1 to 32. Friends who can see your profile can celebrate with you.", "Choose a date");
        d.field("In-game day",2,group.birthday<0?"":Integer.toString(group.birthday+1));
        d.button("date","Save date","A day in this world",()->{
            try {
                int n=Integer.parseInt(d.input());
                if(n<1||n>32)throw new NumberFormatException();
                group.birthday=n-1;d.changed();d.back();d.say("Birthday saved");
            } catch(NumberFormatException bad){d.say("Enter a day from 1 to 32");}
        });
        d.button("home","Clear birthday","Remove my date",()->{group.birthday=-1;d.changed();d.back();});
    }
}
