package ca.defnotean.pastelpetal.petalborn;

import ca.defnotean.pastelpetal.entity.AbstractPastelPetEntity;
import ca.defnotean.pastelpetal.entity.SakuraKittyEntity;
import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.social.Social;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.feline.Cat;

import static ca.defnotean.pastelpetal.petalborn.Origin.*;
import static ca.defnotean.pastelpetal.petalborn.Petalborn.*;

/**
 * An optional last scene for each book. Credit is given whenever it happens, even
 * before Radiant. An epilogue never gates a chapter, a transformation or a gift.
 */
public final class Epilogue {
    private Epilogue(){}
    public static final int FIRST_FRAME=14;
    public record Page(String frame,String hint,String ending,List<String> parts){
        private int required(){return (1<<Math.max(1,parts.size()))-1;}
    }
    private static Page page(String frame,String hint,String ending,String... parts){
        return new Page(frame,hint,ending,List.of(parts));
    }
    private static Page write(Origin o){
        return switch(o){
            case FAIRY -> page("Daisy chain",
                "Grow all eight wildflowers with your second gift. Pick each one in Garden colors.",
                "The dandelion makes eight friends. By autumn their children have crossed the entire valley.",
                "Poppy","Oxeye Daisy","Cornflower","Pink Tulip","Allium","Azure Bluet","Blue Orchid","Orange Tulip");
            case FELINE -> page("Moon paws",
                "Sing under the stars within six blocks of a cat or a Sakura Kitty. A village cat can join in too.",
                "A second voice picks up the harmony. Down the street, every pair of ears turns to listen.");
            case SIREN -> page("Sea foam",
                "Find a sandy, clay or gravel bed. Sing underwater with a live fish swimming within eight blocks.",
                "Between the waves, a school of silver fish arranges itself into a question mark. You sing again.");
            case SPRITE -> page("Fern walk",
                "Tend a young plant while your woodland friend is walking with you. Stay within six blocks of each other.",
                "Behind you, a trail of tiny footprints ends at the tallest bean. There are two cups waiting there.");
            case CELESTIAL -> page("Star atlas",
                "Trace all eight bearings with your first gift. Turn an eighth of a circle between signs.",
                "The last line joins the first. The seal on the envelope is a tiny drawing of your own night sky.",
                "South","Southwest","West","Northwest","North","Northeast","East","Southeast");
            case DREAM -> page("Paper boats",
                "Deliver a butterfly letter through each door in Last dream. A new dream can come half a minute after delivery.",
                "The vine has grown across the stream. Paper boats carry flower seeds to the other bank.",
                "The flower door","The water door");
            case SUGAR -> page("Tea for two",
                "Taste all three signature recipes as a Sugarwitch. You can make them yourself or share a friend's baking.",
                "Three crumbs land on the invisible page. The new line reads, 'Best shared while still warm.'",
                "Cloud Meringue","Moon Soda","Starlace Parfait");
            case KITSUNE -> page("Foxfire",
                "Leave two doubles. Pounce away from them, run at least four blocks out and return before the flames vanish.",
                "Both doubles bow before leaving. For the rest of the walk, your shadow has three tails.");
            case HONEY -> page("Honeycomb",
                "Gather three kinds of nectar, then pollinate a plant before bottling the honey.",
                "Your bee dances a little triangle. Next spring, three colors of flower appear beneath the hive.");
            case CRYSTAL -> page("Cut glass",
                "Place each kind of crystal ornament as a Crystalborn. Tap them to hear four different notes.",
                "In the light of the fourth crystal, the humming stops. It was waiting for you to play the next note.",
                "Amethyst Bell","Jade Fern","Tideglass Spire","Apricot Prism");
            case CLOUD -> page("Cloud parade",
                "Call all three kinds of Little weather outside. The weather stays in your patch of sky.",
                "A sunbeam dries the rain. A single snowflake lands on the tip of your nose and refuses to melt.",
                "Shower","Sunbreak","Flurry");
            case WITCH -> page("Hearth herbs",
                "Rest at a Hearth Knot. Within one minute, bless a young plant within five blocks of the same knot.",
                "A warm draft winds through the herb bed. For the first time all week, the house doesn't sneeze.");
            case HUMAN -> page("Welcome mat",
                "Place a piece from Interiors within six blocks of your own PastelPetal companion.",
                "Before you can settle in, somebody has claimed your seat. You sit together on the rug instead.");
            case MOTH -> page("Lantern road",
                "Light the trail at least 24 blocks from your marker, then come home along it after dark.",
                "At the edge of the light, a traveler waves. You leave the lantern burning a little longer.");
            case OTTER -> page("Five rings",
                "Make five skips in one throw. Stand just above a long, still pool and aim close to level.",
                "Five rings roll up the river. Five more come skipping back. The otter wants another turn.");
            case STAG -> page("Night orchard",
                "Raise your arch over a sapling, then bound through that arch at night before its light fades.",
                "One branch, two antlers and a thousand lights. From this side of the arch you can see the whole orchard.");
        };
    }

    private static final List<Page> BOOKS=ALL.stream().map(Epilogue::write).toList();
    public static Page of(Origin o){return BOOKS.get(o.ordinal());}

    private static boolean met(Chronicle.Path path,Origin o){
        int target=of(o).required();
        return (path.epilogue & target)==target;
    }
    public static boolean earned(Diary diary,Origin o){
        var path=diary.origins.path(o);
        return path!=null && path.stage()==5 && met(path,o);
    }
    public static int frames(Diary diary){
        int mask=0;
        for(var o:ALL)if(earned(diary,o))mask|=1<<o.ordinal();
        return mask;
    }
    static void mark(ServerPlayer p,Origin o){mark(p,o,0);}
    static void mark(ServerPlayer p,Origin o,int part){
        if(!ready(p) || current(p)!=o || part<0 || part>=8)return;
        int flag=1<<part;
        var path=book(p).path();
        if((flag&of(o).required())==0 || (path.epilogue&flag)!=0)return;
        path.epilogue|=flag;
        CozyProfileManager.markDirty();
        finish(p,o);
    }
    static void finish(ServerPlayer p,Origin o){
        var d=Social.diary(p);
        if(!earned(d,o) || !d.collect("epilogue:"+o.id))return;
        d.remember(o.title+"  ·  "+of(o).ending());
        Comfort.sync(p);
        Social.notify(p,of(o).frame()+" frame  ·  Pocket camera");
    }
    static void sing(ServerPlayer p){
        var area=p.getBoundingBox().inflate(6);
        if(!p.level().getEntitiesOfClass(Cat.class,area,c->c.isAlive() && p.distanceToSqr(c)<=36).isEmpty()
            || !p.level().getEntitiesOfClass(SakuraKittyEntity.class,area,c->c.isAlive() && p.distanceToSqr(c)<=36).isEmpty())
            mark(p,FELINE);
    }
    static void settle(ServerPlayer p){
        if(current(p)!=HUMAN || book(p).path().epilogue!=0)return;
        if(!p.level().getEntitiesOfClass(AbstractPastelPetEntity.class,p.getBoundingBox().inflate(6),
                pet->pet.isAlive() && pet.isOwnedBy(p) && pet.distanceToSqr(p)<=36).isEmpty())mark(p,HUMAN);
    }
    private static String subtitle(Diary d,Origin o){
        if(earned(d,o))return "★  "+of(o).frame();
        var path=d.origins.path(o);
        if(path!=null && met(path,o))return "Ready at Radiant";
        int n=of(o).parts().size();
        if(n==0 || path==null)return "An extra story and frame";
        return Integer.bitCount(path.epilogue&of(o).required())+" / "+n+" found";
    }
    static void link(Desk d,Origin o){
        if(d.diary().origins.path(o)!=null)
            d.link("camera","Epilogue",subtitle(d.diary(),o),a->open(a,o));
    }
    static void open(Desk d,Origin o){
        var path=d.diary().origins.path(o);
        if(path==null){OriginBook.open(d);return;}
        var page=of(o);
        boolean won=earned(d.diary(),o), goal=met(path,o);
        d.page(page.frame(),won?"frames/preview_"+(FIRST_FRAME+o.ordinal()):o.art(),o.title,
            won?page.ending():page.hint(),won?"Story frame":"Epilogue");
        if(won){
            d.link("camera","Use this frame","Take a photo, then Frame",Journal::memories);
            d.link(o.seal(),"How I found it","Read the clue again",a->{
                a.page(page.frame(),o.art(),o.title,page.hint(),"Field notes");
                a.button("note","Epilogue",page.frame(),a::back);
            });
        }else{
            d.note(path.stage()==5?"star":"note","Reach Radiant","Stage "+path.stage()+" / 5");
            d.note(goal?"star":"camera",goal?"Goal complete":"Optional goal",goal?"Keep this stamp":subtitle(d.diary(),o));
            if(current(d.player())==o){
                d.link(o.seal(),"My gifts","Practice this path",OriginBook::powers);
                OriginBook.extra(d,o);
            }else d.link(o.seal(),"Visit this path",o.title,a->OriginBook.preview(a,o));
        }
        d.button("note","Return to book",o.book,d::back);
        for(int i=0;i<page.parts.size();i++){
            boolean have=(path.epilogue&1<<i)!=0;
            d.note(have?"star":"note",page.parts.get(i),have?"Found":"Still to find");
        }
    }
}
