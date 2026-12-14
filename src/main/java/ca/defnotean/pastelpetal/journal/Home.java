package ca.defnotean.pastelpetal.journal;

import ca.defnotean.pastelpetal.gameplay.CozyHomeSystem;
import ca.defnotean.pastelpetal.gameplay.CozyHomeSystem.RoomScan;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.social.Friends;
import ca.defnotean.pastelpetal.studio.Catalogue;
import net.minecraft.world.item.Item;
import static ca.defnotean.pastelpetal.gameplay.CozyHomeSystem.getTierName;
import static ca.defnotean.pastelpetal.journal.Desk.*;

/** The illustrated room fills with one detail for every category nearby. */
final class Home {
    private Home(){}
    private static String picture(RoomScan room) {
        return "nook/"+((room.architecture()>0?1:0)|(room.lighting()>0?2:0)|(room.plushies()>0?4:0)
            |(room.florals()>0?8:0)|(room.cafeTreats()>0?16:0));
    }
    static void open(Desk d) {
        var room=CozyHomeSystem.report(d.player());
        int score=room.score();
        String target=score<85?getTierName(room.nextTier())+" in "+(room.nextTier()-score)+" points":
            score<120?"Highest tier  ·  "+(120-score)+" to a full score":"A perfect score!";
        d.page("My home",picture(room),getTierName(score),target,"Sanctuary");
        d.row("flower","Room score",score+" of 120  ·  Best "+d.diary().bestRoom,score*100/120,()->d.go(Home::details));
        RoomIdeas.link(d);
        d.link("house","Interiors","Furniture and crafting plans",Catalogue::rooms);
        CraftGuide.link(d);
        d.link("quests","Decorating tips","Make this room your own",Home::details);
        d.link("boutique","Find decor","Browse the shop",Journal::shop);
        d.link("friends","Tea parties","Sit with a friend",Home::tea);
    }
    private static void details(Desk d) {
        var r=CozyHomeSystem.report(d.player());
        d.page("Room report",picture(r),r.score()+" of 120",r.tip(),"Try a recipe");
        category(d,ModItems.BUNNY_PLUSHIE,"Plushies",r.plushies(),"Bunny Plushie");
        category(d,ModItems.FAIRY_LIGHTS,"Lighting",r.lighting(),"Fairy Lights");
        category(d,ModItems.BOBA_TEA,"Café",r.cafeTreats(),"Boba Tea");
        category(d,ModItems.FLOWER_BOX,"Plants",r.florals(),"Flower Box");
        category(d,ModItems.PASTEL_CHAIR,"Furnishings",r.architecture(),"Pastel Chair");
        d.link("note","How scoring works",r.variety()+" distinct designs",Home::scoring);
        d.button("star","Look again","Refresh after two seconds",()->d.say("Updated room report"));
        d.link("house","Placement guide","Displays, dyes and rotation",Catalogue::tips);
    }
    private static void category(Desk d,Item item,String name,int n,String hint) {
        d.link(icon(item),name+"  ·  "+n,(n==0?"Try ":"Recipe for ")+hint,b->CraftGuide.plan(b,item));
    }
    private static void scoring(Desk d) {
        d.page("Decorating","house","Around you","The journal counts decorations within nine blocks north, south, east and west, four down and five up.","Style notes");
        d.note("gift","Fill the picture","Each of five categories adds 3 points");
        d.note("quests","Choose a mix","Repeats add fewer points");
        d.note("flower","Variety bonus","1 per distinct PastelPetal design up to 15");
        d.note("star","Cozy Architect","Reach 50 for a profile title");
        for(int n:new int[]{15,35,60,85})d.note("house",getTierName(n),n+" points");
    }
    private static void tea(Desk d) {
        var diary=d.diary();
        int earned=diary.teaDay==java.time.LocalDate.now(java.time.ZoneOffset.UTC).toEpochDay()?diary.teaEarned:0;
        d.page("Tea parties","coffee","A moment together",
            "Take seats within eight blocks of a friend. Both of you can earn two Petals about every 15 seconds.","At the table");
        d.button("friends","Join tea parties",diary.noTea?"Off":"On  ·  Friends only",()->{
            diary.noTea=!diary.noTea;d.changed();
        });
        d.note("coin","Today's Petals",earned+" / "+CozyHomeSystem.TEA_PARTY_DAY_CAP+"  ·  Resets at 00:00 UTC");
        d.link(icon(ModItems.PASTEL_CHAIR),"Make a chair","Crafting plan",b->CraftGuide.plan(b,ModItems.PASTEL_CHAIR));
        d.link("friends","My circle","Friends and invitations",Friends::open);
    }
}
