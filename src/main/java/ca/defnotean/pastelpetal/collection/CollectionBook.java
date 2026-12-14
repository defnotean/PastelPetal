package ca.defnotean.pastelpetal.collection;

import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.season.*;
import ca.defnotean.pastelpetal.studio.*;
import static ca.defnotean.pastelpetal.journal.Desk.*;

/** Things to notice, keep, and share with friends. */
public final class CollectionBook {
    private CollectionBook(){}
    public static void progress(Desk d,String art,String name,int n,int total,Desk.Page next) {
        d.row(art,name,n+" / "+total+(n==total?"  ★":""),Math.clamp(100*n/Math.max(1,total),0,100),()->d.go(next));
    }
    public static void open(Desk d) {
        var diary=d.diary();
        d.page("Collections","meadow","My keepsakes","Follow a collection to see what you have found and how to discover the rest.","Little treasures");
        int cards=Long.bitCount(CardBook.mask(diary));
        progress(d,"cards/0","Keepsake cards",cards,CardBook.COUNT,CardBook::open);
        d.link("stickers/27","Stickers",cards+" new designs for letters and photos",CardBook::stickers);
        progress(d,"gift","Secret drawer",ca.defnotean.pastelpetal.fashion.Treasures.unlocked(diary),
            ca.defnotean.pastelpetal.fashion.Treasures.ALL.size(),ca.defnotean.pastelpetal.fashion.Treasures::open);
        progress(d,icon(Plushies.all().getFirst().item()),"Plushie shelf",diary.count("toys"),Plushies.all().size(),Plushies::open);
        progress(d,"flora/ribbon_primrose","Herbarium",diary.count("flowers"),24,ca.defnotean.pastelpetal.nature.Garden::open);
        progress(d,"field/rose","Insect guide",diary.count("insects"),8,ca.defnotean.pastelpetal.nature.FieldGuide::bugs);
        progress(d,"field/squirrel","Woodland friends",diary.count("woodland"),4,ca.defnotean.pastelpetal.nature.FieldGuide::woods);
        progress(d,icon(Workshop.get("aquarium").item()),"Lagoon friends",diary.count("fish"),Lagoon.ALL.size(),Lagoon::open);
        progress(d,icon(Workshop.get("music_box").item()),"Music boxes",diary.count("premieres"),3,MusicBox::collection);
        progress(d,icon(Blueprints.SHEET),"Blueprints",diary.count("plans"),Workshop.all().size(),Blueprints::open);
        progress(d,"fragrance/12","Perfumery",diary.count("scents"),32,ca.defnotean.pastelpetal.nature.Perfumery::open);
        progress(d,"date","Festival stamps",diary.count("festivals"),8,Almanac::year);
        d.link("gift","Capsule prizes","Track each set",Journal::capsules);
        d.link("camera","Memories","Photographs and little moments",Journal::memories);
    }
}
