package ca.defnotean.pastelpetal.social;

import ca.defnotean.pastelpetal.gameplay.CozyProfile;
import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.journal.Journal;
import ca.defnotean.pastelpetal.social.FriendBook.Bond;
import java.util.List;

/** Firsts on the shared world calendar. No messages, coordinates, photos or real dates are copied. */
public final class FriendshipQuilt implements Desk.Page {
    public enum Patch {
        HELLO("hello","Two hearts","You added each other to your circles. This is where your quilt began."),
        LETTER("mail","Little envelope","Send a letter through Mailbox. A note on its own is enough."),
        GIFT("gift","Tied with ribbon","Hand over one gift from a friend's card. Hold it and choose Give a gift."),
        FIVE("high_five","Up high","Stand close, choose Together, and offer a high five."),
        TEA("tea_party","Pull up a chair","Sit near one another on two chairs or sofas. Leave tea parties on and wait for tea."),
        PICNIC("picnic","Picnic for two","Share food from a picnic basket while you're close together."),
        MOVIE("movie","Late showing","Finish the same film at a TV console. Stay nearby until the credits."),
        PHOTO("photo","Camera club","Accept an invitation to add a print to Our album. The patch stays if you remove the print."),
        FAIR("festival","Off to the fair","Take at least one successful turn each in a festival game and finish it together."),
        WISH("beacons","Wish upon a star","Catch the same world event light together. Look under Calendar for the next event."),
        DANCE("dance","In step","Choose Together on a friend's card and invite them to dance."),
        MATCH("match","Perfect pair","Ask to match profile frames on a friend's card. Both profiles must be visible to one another."),
        BAKERY("team:BAKERY","Fresh from the oven","Finish Tea party. Each of you can make two drinks, cakes or bakes in the same kitchen."),
        STUDIO("team:STUDIO","Under one roof","Finish Apartment swap. Place five decorations each within twenty blocks of your friend."),
        RESCUE("team:RESCUE","Paw prints","Finish Little paws. Cuddles, sparkle tricks and successful games of fetch all count."),
        SLEEPOVER("team:SLEEPOVER","Goodnight","Finish Sleepover. Fall asleep in separate beds within ten blocks of each other.");

        final String key,title,hint;
        Patch(String key,String title,String hint){this.key=key;this.title=title;this.hint=hint;}
        long date(Bond bond){
            return this==HELLO?bond.since:bond.firsts.getOrDefault(key,-1L);
        }
        String art(){return "patch/"+ordinal();}
    }
    public static final List<Patch> PATCHES=List.of(Patch.values());
    private final String partner;
    private int style;
    private FriendshipQuilt(String partner,Bond bond){
        this.partner=partner;
        style=Math.floorMod(bond.since,Journal.THEMES.length);
    }
    static void record(CozyProfile a,CozyProfile b,String key,long today){
        if(!Social.mutual(a,b))return;
        var left=a.diary.social.friends.get(b.uuid);
        var right=b.diary.social.friends.get(a.uuid);
        for(var p:PATCHES)if(p!=Patch.HELLO && p.key.equals(key)){
            long day=left.firsts.getOrDefault(key,right.firsts.getOrDefault(key,today));
            boolean added=left.firsts.putIfAbsent(key,day)==null;
            boolean otherAdded=right.firsts.putIfAbsent(key,day)==null;
            if(added || otherAdded)CozyProfileManager.markDirty();
            return;
        }
    }
    static int mask(Bond bond){
        int mask=0;
        for(var p:PATCHES)if(p.date(bond)>=0)mask|=1<<p.ordinal();
        return mask;
    }
    static void link(Desk d,String id,Bond bond){
        d.link("friends","Our quilt",Integer.bitCount(mask(bond))+" / 16 patches",new FriendshipQuilt(id,bond));
    }
    private Bond current(Desk d){
        var person=CozyProfileManager.existing(partner);
        if(Social.mutual(d.profile(),person))return d.diary().social.friends.get(partner);
        Friends.unavailable(d);return null;
    }
    private static String date(long day){return "Year "+(day/32+1)+"  ·  Day "+(day%32+1);}
    @Override public void draw(Desk d){
        var bond=current(d);
        if(bond==null)return;
        int bits=mask(bond),count=Integer.bitCount(bits);
        String name=CozyProfileManager.existing(partner).name;
        d.page("Our quilt","quilt",name+"  ·  "+count+" / 16",count==16?
            "Every square has a story. Frame a copy for your home.":
            "A patch for each first. Turn your quilt into a picture at any time.","Stitched together");
        d.preview(bits+"/"+style);
        d.link("star","Our firsts",count==1?"1 dated patch":count+" dated patches",a->list(a,true));
        if(count<16)d.link("quests","Find a patch",(16-count)+" still to discover",a->list(a,false));
        d.button("wardrobe","Change colors",Journal.THEMES[style],()->style=(style+1)%Journal.THEMES.length);
        d.quilt();
        d.link("flower","Our friendship",bond.rank(),this::score);
        d.link("camera","Our album",bond.album.size()==1?"1 print":bond.album.size()+" prints",a->ca.defnotean.pastelpetal.photo.Albums.shared(a,partner));
    }
    private void score(Desk d){
        var bond=current(d);
        if(bond==null)return;
        long today=Social.day(d.player());
        int done=today>bond.lastReward?0:bond.rewards.size();
        d.page("Our friendship","friends",bond.rank(),"Each new activity gives 5 points, up to four activities per world day. You can always earn new patches.","Growing closer");
        d.note("date","We met",date(bond.since));
        d.row("star","Today",done+" / 4 activities",25*done,null);
        int next=bond.points<15?15:bond.points<40?40:80;
        d.row("friends",bond.points+" points",bond.points>=80?"Kindred spirits":next+" for the next frame",Math.clamp(bond.points*100/next,0,100),null);
        d.link("wardrobe","Profile frames","Try a new border",Friends::frames);
        d.link("quests","Shared adventure","Choose a story",a->Adventures.page(a,partner));
    }
    private void list(Desk d,boolean earned){
        var bond=current(d);
        if(bond==null)return;
        d.page(earned?"Our firsts":"Find a patch","quilt",CozyProfileManager.existing(partner).name,
            earned?"The first day you did each of these together.":"Choose an empty square for a clue.",earned?"Our patches":"To try together");
        d.preview(mask(bond)+"/"+style);
        for(var patch:PATCHES)if((patch.date(bond)>=0)==earned){
            int n=patch.ordinal();
            d.link(earned?"star":"note",patch.title,earned?date(patch.date(bond)):"Row "+(n/4+1)+"  ·  Square "+(n%4+1),a->info(a,patch));
        }
    }
    private void info(Desk d,Patch patch){
        var bond=current(d);
        if(bond==null)return;
        long when=patch.date(bond);
        d.page(patch.title,patch.art(),when<0?"A new patch":date(when),patch.hint,"Thread and needle");
        if(patch.key.startsWith("team:"))d.link("quests","Shared adventure","Open your story",a->Adventures.page(a,partner));
        else if(patch==Patch.FAIR || patch==Patch.WISH)d.link("date","Calendar","See what's on",ca.defnotean.pastelpetal.season.Almanac::open);
        else if(patch==Patch.PHOTO)d.link("camera","My prints","Choose a print to offer",Journal::memories);
        else if(patch==Patch.LETTER)d.link("note","Write a letter","Open the post office",a->Mail.compose(a,partner));
        d.link("friends","Friend's card","More activities",a->Friends.card(a,partner));
        d.link("flower","Our quilt","See the whole pattern",this);
    }
}
