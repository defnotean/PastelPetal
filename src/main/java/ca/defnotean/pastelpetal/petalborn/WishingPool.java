package ca.defnotean.pastelpetal.petalborn;

import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.studio.FurnitureEntity;
import ca.defnotean.pastelpetal.studio.Workshop;
import net.minecraft.server.level.ServerPlayer;

/** A public display and a private keepsake. The four choices never require an origin. */
public final class WishingPool {
    private WishingPool(){}
    public static final int BEAT=16,DURATION=152;
    private static final int LEAD=8;
    private static final Origin[] SEALS={Origin.FAIRY,Origin.DREAM,Origin.CELESTIAL,Origin.SUGAR};
    private static final String[] NAMES={"Blossom","Butterfly","Star","Heart"};
    private static final String[] INTENT={"New beginnings  ·  Pink","Sweet dreams  ·  Lilac","Adventure  ·  Sky","Friendship  ·  Honey"};
    public static int wish(int song,int slot){return (song>>(2*slot))&3;}
    private static String describe(int song,int count){
        var text=new java.util.StringJoiner("  ·  ");
        for(int i=0;i<count;i++)text.add(NAMES[wish(song,i)]);
        return text.toString();
    }
    private static boolean here(Desk d,Workshop.Site site){
        if(site.available(d.player()))return true;
        d.page("Wishing Pool","origins/pool","Away from the water",
            "Return to the pool to light a lantern. You can still visit your stories from here.","On the path");
        d.link("star","Petalborn","Visit the awakening pool",OriginBook::open);
        d.button("home","Leave","Close the journal",d::close);
        return false;
    }
    public static void open(Desk d,Workshop.Site site){
        if(!here(d,site))return;
        var c=d.diary().origins;
        var origin=c.current();
        d.page("Wishing Pool","origins/pool",origin==null?"A glimmer on the water":origin.title,
            "Float a little song into the night. The crystal shows your own colors. Everyone nearby can see the lanterns.","By the water");
        d.link("star","Wish lanterns","Choose four lights",new Pattern(site));
        if(c.lanternSong>=0)d.button("note","Replay my wish","Play your last song",()->send(d,site,c.lanternSong));
        d.link(origin==null?Origin.FAIRY.seal():origin.seal(),"Petalborn",origin==null?"The awakening ceremony":"Your story and gifts",OriginBook::open);
        d.link("origins/blossom_seal",origin==null?"Choose an origin":"Change origin","Free  ·  Keep your stories",OriginBook::selection);
        d.button("home","Leave","Close the journal",d::close);
    }
    private static final class Pattern implements Desk.Page {
        final Workshop.Site site;
        int song,count;
        Pattern(Workshop.Site site){this.site=site;}
        @Override public void draw(Desk d){
            if(!here(d,site))return;
            String hint=count==0?"Give each light a wish. Repeat favorites if you like. The pool remembers your last song.":describe(song,count);
            d.page("Wish lanterns","origins/pool",count==4?"Ready to float":"Light "+(count+1)+" of 4",hint,count==4?"Above the water":"Your wishes");
            if(count<4)for(int i=0;i<4;i++){
                int tone=i;
                d.button(SEALS[i].seal(),NAMES[i],INTENT[i],()->{
                    song|=tone<<(2*count);
                    count++;
                });
            }else d.button("star","Release lanterns","An 8-second song",()->send(d,site,song));
            if(count>0)d.button("note","Undo","Take back the last wish",()->{
                count--;
                song&=(1<<(2*count))-1;
            });
            if(count==4)d.button("origins/blossom_seal","Start over","Make a new song",()->{count=0;song=0;});
        }
    }
    private static void send(Desk d,Workshop.Site site,int song){
        String why=release(d.player(),site,song);
        if(why==null)d.close();else d.say(why);
    }
    static String release(ServerPlayer p,Workshop.Site site,int song){
        if(!Petalborn.ready(p) || song<0 || song>255 || site.piece()!=Workshop.get("wishing_pool")
            || !site.available(p) || !(p.level().getBlockEntity(site.pos()) instanceof FurnitureEntity f))
            return "Come back to the Wishing Pool";
        for(int i=1;i<=3;i++)if(!p.level().isInWorldBounds(site.pos().above(i)) || !p.level().isEmptyBlock(site.pos().above(i)))
            return "Leave three air blocks above the pool";
        long now=p.level().getGameTime();
        var diary=Social.diary(p);
        var c=diary.origins;
        if(Journey.waiting(now,c.lanternAfter) || f.selection()>=0 && Journey.waiting(now,f.started()+DURATION))
            return "Wait for the last lights to fade";
        c.lanternSong=song;
        c.lanternAfter=now+LEAD+DURATION;
        if(diary.collect("wish_lanterns"))diary.remember("Sent four wishes into the sky. "+describe(song,4)+".");
        CozyProfileManager.markDirty();
        f.play(song,now+LEAD);
        return null;
    }
}
