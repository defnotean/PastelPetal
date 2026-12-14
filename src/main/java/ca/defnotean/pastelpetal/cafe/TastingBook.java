package ca.defnotean.pastelpetal.cafe;

import ca.defnotean.pastelpetal.cafe.Blend.Pair;
import ca.defnotean.pastelpetal.cafe.Recipes.Design;
import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.journal.Diary;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;

/** The first glass of each pairing fits on one card, separate from the player's 32 named favorites. */
public final class TastingBook {
    private TastingBook(){}
    private static final String FIRST="first-blend:";
    private static final String SPECIAL="usual:";
    public static final List<Pair> USUALS=List.of(Pair.MEADOW,Pair.BOOK,Pair.SUN,Pair.WISH,Pair.RAIN,Pair.TRAIN);
    private static final List<String> REPLIES=List.of(
        "My brother wants to know how you got a strawberry patch into a glass.",
        "I saved you a window seat in the bookshop. Bring one of these and I'll read you the good part.",
        "When I put this in the sunlight, I can take my favorite spot with me.",
        "I asked for a wish to share. Look, it made two little stars!",
        "We wrote a song about your soda. The chorus goes pop, pop, pop!",
        "I kept a sip for the ride home. Even the moths leaned out to wave."
    );

    static EnumMap<Pair,Design> cards(Diary diary){
        var result=new EnumMap<Pair,Design>(Pair.class);
        for(String id:diary.discoveries)if(id.startsWith(FIRST)){
            var drink=Design.parse(id.substring(FIRST.length()));
            if(drink!=null && drink.blend()!=null)result.putIfAbsent(drink.blend().pair(),drink);
        }
        return result;
    }
    static boolean record(ServerPlayer p,Design recipe){
        var mix=recipe.blend();
        if(mix==null)return false;
        var diary=CozyProfileManager.get(p).diary;
        var known=cards(diary);
        if(known.containsKey(mix.pair()) || !diary.collect(FIRST+recipe.code()))return false;
        if(known.size()+1==Pair.values().length)CozyProfileManager.unlockTitle(p,"blend_artist");
        return true;
    }
    static boolean thanked(Diary diary,int guest){return diary.discoveries.contains(SPECIAL+guest);}
    static int regulars(Diary diary){
        int n=0;
        for(int i=0;i<USUALS.size();i++)if(thanked(diary,i))n++;
        return n;
    }
    public static boolean matches(int guest,Design recipe){
        if(guest<0 || guest>=USUALS.size() || recipe==null || recipe.blend()==null)return false;
        Pair usual=USUALS.get(guest);
        return recipe.blend().pair()==usual && recipe.keys().get(1).equals(usual.base);
    }
    /** Called only after the register has validated the real serving and its owner. */
    static int bonus(ServerPlayer p,int guest,Design served){
        if(!matches(guest,served))return 0;
        Diary diary=CozyProfileManager.get(p).diary;
        if(!diary.collect(SPECIAL+guest))return 0;
        diary.remember("Made "+Visitor.NAMES.get(guest)+"'s usual, "+served.name()+".");
        if(regulars(diary)==USUALS.size())CozyProfileManager.unlockTitle(p,"house_barista");
        return 5;
    }

    public static void open(Desk d){
        var cards=cards(d.diary());
        int total=Pair.values().length;
        d.page("Tasting book","mixing/tastes/sampler",cards.size()+" of "+total+" pairings",
            "Make a drink with each pair of syrups to earn Blend Artist. Each card keeps the first glass you made, even if your favorites fill up.","Recipe cards");
        d.link("pets","The usuals",regulars(d.diary())+" of 6 thank-you notes",TastingBook::regularsPage);
        d.link("coffee","Mixing counter","Start a fresh glass",MixingCounter::open);
        d.link("mixing/swirl","Mix together","Each bring a drink",HalfAndHalf::open);
        for(Pair pair:Pair.values()){
            var glass=cards.get(pair);
            d.link(glass==null?"note":glass.icon(),glass==null?pair.flavors():"★ "+pair.title,
                glass==null?"Try this pairing":pair.flavors(),a->card(a,pair,glass));
        }
    }
    /** Point out what changed, even on two equally sweet drinks with the layers flipped. */
    static String versionHint(Design glass,Design other){
        if(glass.equals(other))return glass.cardHint();
        if(!glass.blend().measures().equals(other.blend().measures()))return glass.blend().measures();
        if(!glass.cardHint().equals(other.cardHint()))return glass.cardHint();
        return glass.choice(2).label()+" · "+glass.choice(3).label();
    }
    static void card(Desk d,Pair pair,Design glass){
        var recipe=pair.recipe();
        if(glass==null){
            d.page("Try a pairing",recipe.icon(),pair.flavors(),
                "Try "+recipe.choice(1).label()+" with these two syrups. Any base, split and finish will earn the card. The name and story appear after your first batch.","On the house");
            d.link("coffee","Try this pairing","Start with the house recipe",new MixingCounter(recipe));
        }else{
            d.page(pair.title,"mixing/tastes/"+pair.name().toLowerCase(java.util.Locale.ROOT),pair.flavors(),pair.story,"Tasting card");
            d.link(glass.icon(),"My first glass",versionHint(glass,recipe),a->MixingCounter.review(a,glass));
            if(!glass.equals(recipe))d.link(recipe.icon(),"House recipe",versionHint(recipe,glass),a->MixingCounter.review(a,recipe));
            d.link("coffee","Remix","Edit my first glass",new MixingCounter(glass));
        }
    }
    public static void regularsPage(Desk d){
        d.page("The usuals","pets",regulars(d.diary())+" of 6 notes",
            "Any house drink fills a drink order. Match a regular's two syrups and base once for 5 extra Petals and a note. Earn House Barista with all six.","At the till");
        for(int i=0;i<USUALS.size();i++){
            int guest=i;
            Pair pair=USUALS.get(i);
            d.link("guests/"+i,(thanked(d.diary(),i)?"★ ":"")+Visitor.NAMES.get(i),pair.flavors(),a->usual(a,guest));
        }
        d.link("house","Run a café","Put House Drink on your menu",Cafe::guide);
    }
    static void usual(Desk d,int guest){
        Pair pair=USUALS.get(guest);
        var recipe=pair.recipe();
        boolean done=thanked(d.diary(),guest);
        d.page(Visitor.NAMES.get(guest), "guests/"+guest,done?"A thank-you note":"My usual",
            (done?REPLIES.get(guest)+"\n":"")+pair.flavors()+" with "+recipe.choice(1).label()+". Choose your own proportions, finish, topping and cup.","Counter");
        d.link(recipe.icon(),"Mix their usual",pair.title,new MixingCounter(recipe));
        d.link("coffee","Tasting book","My recipe cards",TastingBook::open);
    }
}
