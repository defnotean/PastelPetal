package ca.defnotean.pastelpetal.fashion;

import ca.defnotean.pastelpetal.collection.*;
import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.nature.*;
import ca.defnotean.pastelpetal.season.Stargazing;
import ca.defnotean.pastelpetal.studio.MusicBox;
import java.util.*;
import static ca.defnotean.pastelpetal.fashion.Look.Slot.*;

/** A reason to try different pastimes. All nine can be found alone and on a player's own schedule. */
public final class Treasures {
    private Treasures(){}
    public record Find(String name,String art,String hint,String key,int goal,Desk.Page source,Map<Look.Slot,Integer> pieces){
        public int progress(Diary diary){
            return key.equals("stars")?Stargazing.count(diary):diary.count(key);
        }
        public boolean earned(Diary diary){
            return key.equals("stars")?diary.discoveries.contains("secret:stars"):progress(diary)>=goal;
        }
        public Look apply(Look outfit){
            for(var entry:pieces.entrySet())outfit=outfit.change(entry.getKey(),entry.getValue());
            return outfit;
        }
    }
    public static final List<Find> ALL=List.of(
        new Find("Glasswing","stickers/8","Sketch all eight insects.","insects",8,FieldGuide::bugs,Map.of(BACK,3)),
        new Find("Siren fins","stickers/35","Meet all six lagoon friends.","fish",6,Lagoon::open,Map.of(EARS,5)),
        new Find("Acorn keeper","field/squirrel","Meet the four woodland friends.","woodland",4,FieldGuide::woods,Map.of(HAT,18,BACK,4)),
        new Find("Wildflower veil","stickers/37","Press twelve kinds of flowers.","flowers",12,Garden::open,Map.of(BACK,5)),
        new Find("Patchwork overalls","stickers/34","Meet all twelve plushies.","toys",12,Plushies::open,Map.of(TOP,17)),
        new Find("Dew pendant","stickers/38","Learn eight perfume blends.","scents",8,Perfumery::open,Map.of(NECK,5)),
        new Find("Sketch satchel","stickers/39","Learn twelve blueprints.","plans",12,Blueprints::open,Map.of(BACK,6)),
        new Find("Waltz scarf","stickers/36","Watch all three short films.","premieres",3,MusicBox::collection,Map.of(BACK,7)),
        new Find("Wish crown","stickers/33","Trace all eight constellations.","stars",8,Stargazing::open,Map.of(HAT,10))
    );
    private static final int[] HATS={11,12,13,14,15,9,16,17};
    private static final int[] TOPS={10,11,12,13,14,9,15,16};
    static Look festive(Look look,int id){
        return look.change(HAT,HATS[id]).change(TOP,TOPS[id]);
    }
    public static boolean available(Diary diary,Look.Slot slot,int id){
        if(slot==HAT || slot==TOP) {
            int[] list=slot==HAT?HATS:TOPS;
            for(int i=0;i<list.length;i++)if(list[i]==id)return diary.discoveries.contains("festival:"+i);
        }
        for(var reward:ALL)if(reward.pieces.getOrDefault(slot,-1)==id)return reward.earned(diary);
        return true;
    }
    public static Look allowed(Diary diary,Look look){
        for(var slot:Look.Slot.values())if(!slot.color() && !available(diary,slot,look.get(slot)))look=look.change(slot,0);
        return look;
    }
    public static int unlocked(Diary diary){
        int n=0;
        for(var find:ALL)if(find.earned(diary))n++;
        return n;
    }
    public static void open(Desk d){
        var diary=d.diary();
        int n=unlocked(diary);
        d.page("Secret drawer","avatar",n+" / "+ALL.size()+" discovered",
            "Tap a clue to see where to go. Each discovery adds a permanent piece to Mix & match.","Hidden treasures");
        for(var find:ALL){
            boolean unlocked=find.earned(diary);
            String name=unlocked?find.name:"Secret "+(ALL.indexOf(find)+1);
            if(unlocked)d.button(find.art,name,diary.discoveries.contains("tried:"+find.key)?"Wear again":"Try it on",()->{
                if(!find.earned(d.diary()))return;
                Salon.wear(d.player(),find.apply(Look.read(d.diary().outfit)));
                if(d.diary().collect("tried:"+find.key))d.diary().remember("Opened the secret drawer and tried on "+find.name+".");
                d.say(find.name+"  ·  Drag to turn");
            });
            else d.row(find.art,name,find.hint,100*find.progress(diary)/find.goal,()->d.go(a->{
                a.page("A little clue",find.art,find.progress(a.diary())+" / "+find.goal,find.hint,"Follow the trail");
                a.link(find.art,"Take me there","Open the guide",find.source);
            }));
        }
        d.link("wardrobe","Seasonal pieces","Eight festive looks",Salon::seasonal);
        d.link("bag","Saved outfits","Save the pieces together",Salon::saved);
    }
}
