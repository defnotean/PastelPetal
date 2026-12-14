package ca.defnotean.pastelpetal.cafe;

import ca.defnotean.pastelpetal.cafe.Recipes.Choice;
import ca.defnotean.pastelpetal.cafe.Recipes.Design;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** A full glass has four measures, with one to three measures of the first syrup. */
public record Blend(Flavor first,Flavor second,int parts,Finish finish) {
    public static final int MEASURES=4;

    public enum Flavor {
        BERRY(0xeb547b,"Regen",MobEffects.REGENERATION,3),
        MATCHA(0x7bb751,"Haste",MobEffects.HASTE,20),
        MOCHA(0x9a523f,"Speed",MobEffects.SPEED,20),
        HONEY(0xf1a52b,"Luck",MobEffects.LUCK,20),
        ORCHARD(0xfa8050,"Jump",MobEffects.JUMP_BOOST,20),
        TWILIGHT(0x8d6cda,"Night vision",MobEffects.NIGHT_VISION,20);

        public final int rgb;
        public final String effectName;
        public final Holder<MobEffect> effect;
        public final int seconds;
        private final String key;
        Flavor(int rgb,String effectName,Holder<MobEffect> effect,int seconds){
            this.rgb=rgb;
            this.effectName=effectName;
            this.effect=effect;
            this.seconds=seconds;
            this.key=name().toLowerCase(Locale.ROOT);
        }
        public String key(){return key;}
        public Choice choice(){return Recipes.DRINKS.getFirst().choice(key);}
        public String label(){return choice().label();}
        public String dose(int n){return effectName+" "+(n*seconds)+"s";}
        private void sip(ServerPlayer p,int n){p.addEffect(new MobEffectInstance(effect,20*n*seconds,0));}
        public static Flavor find(String key){
            for(var f:values())if(f.key.equals(key))return f;
            return null;
        }
    }

    public enum Finish {
        LAYER("Layer","Layered","Two ribbons of color"),
        SWIRL("Swirl","Swirled","A twist of both syrups"),
        SHAKE("Shake","Shaken","Frothy and smooth");

        public final String action,label,hint;
        private final String key;
        Finish(String action,String label,String hint){
            this.action=action;
            this.label=label;
            this.hint=hint;
            this.key=name().toLowerCase(Locale.ROOT);
        }
        String code(int parts){return key+parts;}
    }

    public Blend {
        Objects.requireNonNull(first);
        Objects.requireNonNull(second);
        Objects.requireNonNull(finish);
        if(first==second || parts<1 || parts>=MEASURES)throw new IllegalArgumentException("Choose two different syrups");
    }

    /** Legacy drinks have four strings. The last two on a mixed drink are the second syrup and finish/split. */
    static Blend decode(List<String> keys) {
        if(keys.size()!=6)return null;
        Flavor a=Flavor.find(keys.get(0)),b=Flavor.find(keys.get(4));
        if(a==null || b==null || a==b)return null;
        String end=keys.get(5);
        if(end==null || end.length()<2)return null;
        int parts=end.charAt(end.length()-1)-'0';
        if(parts<1 || parts>=MEASURES)return null;
        for(Finish finish:Finish.values())if(finish.code(parts).equals(end))return new Blend(a,b,parts,finish);
        return null;
    }
    public Design design(String base,String topping,String cup){
        return new Design(true,List.of(first.key(),base,topping,cup,second.key(),finish.code(parts)));
    }
    public Pair pair(){return Pair.of(first,second);}
    public int remaining(){return MEASURES-parts;}
    public String measures(){return parts+" "+first.label()+" + "+remaining()+" "+second.label();}
    public String benefits(){return first.dose(parts)+" · "+second.dose(remaining());}
    public void drink(ServerPlayer p){
        first.sip(p,parts);
        second.sip(p,remaining());
    }

    /** Both the counter and the baked item models use these exact five RGB tints. */
    public static int mix(int a,int b,double t) {
        int out=0;
        for(int bit=0;bit<=16;bit+=8){
            int v=(a>>bit)&255, w=(b>>bit)&255;
            out|=((int)Math.round(v+(w-v)*t))<<bit;
        }
        return out;
    }
    public static int tint(Flavor f,String base) {
        return tint(f.rgb,base);
    }
    private static int tint(int color,String base){
        return switch(base) {
            case "milk" -> mix(color,0xfff4e4,.26);
            case "tea" -> mix(color,0xffc452,.10);
            case "coffee" -> mix(color,0x773833,.19);
            default -> mix(color,0xfffeff,.06);
        };
    }
    /** A house shade at equal strength. A third pour pulls it toward that syrup. */
    public int shakenTint(String base){
        int center=switch(pair()){
            case MEADOW->0xffa486;
            case TRUFFLE->0xc45263;
            case SUNDAE->0xff805c;
            case PICNIC->0xfb6658;
            case RAIN->0xc163bd;
            case FERN->0xa9ab49;
            case APIARY->0xc3c34c;
            case GROVE->0xc8c65b;
            case WISH->0x5fc3b3;
            case BOOK->0xd68a34;
            case TART->0xd26a39;
            case DUSK->0x88549e;
            case SUN->0xff982e;
            case FIREFLY->0xdc84a0;
            case TRAIN->0xd66e90;
        };
        return tint(parts==2?center:mix(center,parts==3?first.rgb:second.rgb,.49),base);
    }
    public List<Integer> colors(String base){
        int a=tint(first,base),b=tint(second,base);
        int blended=finish==Finish.SHAKE?shakenTint(base):mix(a,b,remaining()/(double)MEASURES);
        int top=finish==Finish.SHAKE?blended:b;
        int bottom=finish==Finish.SHAKE?blended:a;
        return List.of(bottom,top,blended,mix(top,0xfff8e5,.52),mix(bottom,0x602a42,.21));
    }

    /** A recipe card remembers the pairing regardless of pour order or strength. */
    public enum Pair {
        MEADOW("Meadow Kiss",Flavor.BERRY,Flavor.MATCHA,"milk","fruit","leaf",Finish.LAYER,2,
            "Mallow used to race the morning bell. Now the first glass waits on the gatepost, pink beneath the green."),
        TRUFFLE("Velvet Truffle",Flavor.BERRY,Flavor.MOCHA,"coffee","cream","glass",Finish.SWIRL,1,
            "The pastry cook dipped one last strawberry in cocoa. A pink curl on the spoon gave the whole idea away."),
        SUNDAE("Sunday Jam",Flavor.BERRY,Flavor.HONEY,"milk","cream","picnic",Finish.SHAKE,3,
            "Shake until the foam turns the color of jam on toast. Set out a second glass for whoever follows the smell."),
        PICNIC("Picnic Punch",Flavor.BERRY,Flavor.ORCHARD,"soda","fruit","picnic",Finish.LAYER,2,
            "A picnic blanket, a bowl of ripe apples and one berry-stained thumbprint on the recipe card."),
        RAIN("Rain Dance",Flavor.BERRY,Flavor.TWILIGHT,"soda","pearls","moon",Finish.SHAKE,2,
            "Pip's frogs have a new percussion section. Listen closely to the pearls when you tip the glass."),
        FERN("Fern & Fudge",Flavor.MATCHA,Flavor.MOCHA,"milk","pearls","leaf",Finish.SWIRL,2,
            "The two colors curl around each other like a fern unrolling from the forest floor."),
        APIARY("Clover Nectar",Flavor.MATCHA,Flavor.HONEY,"tea","plain","leaf",Finish.LAYER,3,
            "The beekeeper pours this one under the clover tree. The last sip is always the sweetest."),
        GROVE("Green Lantern",Flavor.MATCHA,Flavor.ORCHARD,"soda","fruit","leaf",Finish.SHAKE,1,
            "For the walk home from the orchard. Hold it up to the sun and count the tiny sparks caught in the fizz."),
        WISH("Violet Wish",Flavor.MATCHA,Flavor.TWILIGHT,"tea","starlight","moon",Finish.SWIRL,2,
            "Clover divided a wish between two teacups. Both sprouted a little star where the spoon touched the rim."),
        BOOK("Dog-Eared Page",Flavor.MOCHA,Flavor.HONEY,"coffee","cream","picnic",Finish.SWIRL,3,
            "Maple's copy falls open here. A ring of coffee circles the words ‘one more chapter’."),
        TART("Orchard Crumb",Flavor.MOCHA,Flavor.ORCHARD,"milk","cream","glass",Finish.SHAKE,1,
            "A slice of apple tart would feel right at home here. The baker insists that two slices would feel even better."),
        DUSK("Midnight Malt",Flavor.MOCHA,Flavor.TWILIGHT,"milk","pearls","moon",Finish.LAYER,2,
            "The night shift gathers by the window to see which rises first, the moon or the last little pearl."),
        SUN("Window Seat",Flavor.HONEY,Flavor.ORCHARD,"soda","plain","glass",Finish.LAYER,1,
            "Nori slides the glass into a patch of light. A tiny amber sun appears on the wall across the room."),
        FIREFLY("Firefly Float",Flavor.HONEY,Flavor.TWILIGHT,"milk","starlight","moon",Finish.SHAKE,2,
            "The fireflies gather on the sill for a better look. Someone has put the night sky in a glass."),
        TRAIN("Last Stop",Flavor.ORCHARD,Flavor.TWILIGHT,"tea","starlight","moon",Finish.LAYER,3,
            "Juniper keeps a pot warm for the last train. On clear nights the apples float like lanterns among the stars.");

        public final String title,base,topping,cup,story;
        public final Blend house;
        Pair(String title,Flavor first,Flavor second,String base,String topping,String cup,Finish finish,int parts,String story){
            this.title=title;
            this.base=base;
            this.topping=topping;
            this.cup=cup;
            this.house=new Blend(first,second,parts,finish);
            this.story=story;
        }
        public Design recipe(){return house.design(base,topping,cup);}
        public String flavors(){return house.first.label()+" + "+house.second.label();}
        public static Pair of(Flavor a,Flavor b){
            for(var p:values()){
                var blend=p.house;
                if((a==blend.first && b==blend.second) || (b==blend.first && a==blend.second))return p;
            }
            throw new IllegalArgumentException("No tasting card for "+a+" and "+b);
        }
    }
}
