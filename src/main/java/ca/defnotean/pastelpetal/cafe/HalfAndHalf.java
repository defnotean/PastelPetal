package ca.defnotean.pastelpetal.cafe;

import ca.defnotean.pastelpetal.cafe.Blend.Finish;
import ca.defnotean.pastelpetal.cafe.Blend.Flavor;
import ca.defnotean.pastelpetal.cafe.Recipes.Design;
import ca.defnotean.pastelpetal.gameplay.Celebration;
import ca.defnotean.pastelpetal.gameplay.Supplies;
import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.journal.PetalSounds;
import ca.defnotean.pastelpetal.social.Invitations;
import ca.defnotean.pastelpetal.social.Social;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** Two paid, single-flavor servings become two half-and-half glasses on acceptance. */
public final class HalfAndHalf {
    private HalfAndHalf(){}

    record Glass(int slot,Design drink){
        static Glass held(ServerPlayer p){
            if(p==null || p.isUsingItem() || p.containerMenu!=p.inventoryMenu)return null;
            var stack=p.getMainHandItem();
            if(!stack.is(Recipes.DRINK))return null;
            var design=Design.read(stack);
            // Leave named stacks and other mods' custom components untouched.
            if(design==null || design.blend()!=null || !ItemStack.isSameItemSameComponents(stack,design.create("")))return null;
            return new Glass(p.getInventory().getSelectedSlot(),design);
        }
        Flavor flavor(){return Flavor.find(drink.keys().getFirst());}
        Design share(Glass partner,Finish finish){
            return new Blend(flavor(),partner.flavor(),2,finish).design(drink.keys().get(1),drink.keys().get(2),drink.keys().get(3));
        }
    }

    private static boolean together(ServerPlayer a,ServerPlayer b){
        return Social.near(a,b,6) && Social.invitable(a,b) && Social.permitsGift(a,b) && Social.permitsGift(b,a)
            && !b.isInvisibleTo(a) && !a.isInvisibleTo(b);
    }
    private static boolean room(ServerPlayer p,ItemStack output){
        return p.getMainHandItem().getCount()==1 || Supplies.fits(p,output);
    }
    private static void replace(ServerPlayer p,ItemStack output){
        if(p.getMainHandItem().getCount()==1)p.setItemInHand(InteractionHand.MAIN_HAND,output);
        else {
            p.getMainHandItem().shrink(1);
            Desk.give(p,output);
        }
        p.getInventory().setChanged();
    }
    private static void remember(ServerPlayer p,ServerPlayer other,Design result){
        TastingBook.record(p,result);
        var diary=Social.diary(p);
        diary.increment("shared_blends");
        diary.remember("Mixed "+result.name()+" with "+other.getPlainTextName()+".");
        if(!diary.silent)Celebration.personal(p).sound(PetalSounds.get("mix_stir").value(),.5f,1.1f);
    }

    private static String check(ServerPlayer a,ServerPlayer b,Glass one,Glass two){
        if(!together(a,b))return "Both players must be nearby and allow sharing";
        if(one==null || two==null || one.flavor()==two.flavor())return "Hold two different single flavors";
        if(!one.equals(Glass.held(a)) || !two.equals(Glass.held(b)))return "One of the drinks changed";
        return null;
    }

    /** Recheck both players and both results before touching either hand. */
    static String exchange(ServerPlayer a,ServerPlayer b,Glass one,Glass two,Finish style){
        String error=check(a,b,one,two);
        if(error!=null)return error;
        var mine=one.share(two,style);
        var theirs=two.share(one,style);
        var left=mine.create("");
        var right=theirs.create("");
        if(!room(a,left) || !room(b,right))return "Make room in both bags first";
        replace(a,left);
        replace(b,right);
        remember(a,b,mine);
        remember(b,a,theirs);
        Social.activity(a,b,"blend");
        var pos=a.position().add(b.position()).scale(.5);
        Celebration.pair(a,b).sendParticles(ParticleTypes.HEART,pos.x,pos.y+1.3,pos.z,5,.22,.12,.22,.015);
        return null;
    }
    public static void open(Desk d){
        var player=d.player();
        var mine=Glass.held(player);
        d.page("Mix together",mine==null?"mixing/swirl":mine.drink.icon(),
            mine==null?"Half and half":mine.drink.name(),
            "Hold different single-flavor drinks from Drink studio. Stand within six blocks. With both players' approval, you each trade half the syrup in one drink.","Nearby");
        int count=0;
        if(mine!=null)for(var other:d.server().getPlayerList().getPlayers()){
            if(!together(player,other))continue;
            var theirs=Glass.held(other);
            if(theirs==null || mine.flavor()==theirs.flavor())continue;
            count++;
            UUID friend=other.getUUID();
            d.link(theirs.drink.icon(),other.getPlainTextName(),theirs.drink.name(),a->style(a,friend,mine,theirs));
        }
        if(mine==null)d.note("bag","Hold a house drink","One flavor · No renamed items");
        else if(count==0)d.note("friends","Waiting for a partner","Check flavors and gift settings");
        d.button("coffee","Check again","Look for nearby drinks",()->{});
        d.link("note","Invitations","Accept, decline or cancel",Invitations::list);
        d.link("coffee","Drink studio","Make a single-flavor drink",a->Cookbook.studio(a,new Design(true)));
        d.link("star","Tasting book","Collect the pairing together",TastingBook::open);
    }
    private static void style(Desk d,UUID friend,Glass mine,Glass theirs){
        var other=d.server().getPlayerList().getPlayer(friend);
        String error=check(d.player(),other,mine,theirs);
        if(error!=null){
            d.page("Mix together","friends","Check your drinks",error,"Try again");
            d.button("home","< Return","Back to the counter",d::back);
            return;
        }
        String name=other.getPlainTextName();
        d.page("Mix together",theirs.drink.icon(),"With "+name,
            mine.drink.name()+" + "+theirs.drink.name()+". You each keep your own base, topping and cup. Choose a finish to see your glass before inviting.","Both glasses");
        for(var finish:Finish.values()){
            var result=mine.share(theirs,finish);
            d.link(result.icon(),finish.action,finish.hint,a->{
                a.page(result.name(),result.icon(),"With "+name,
                    result.detail()+". Each of you will use one held drink. Keep both drinks in hand until the invitation is answered.","Your glass");
                a.button("friends","Ask to mix","One held drink each",()->invite(a,friend,mine,theirs,finish));
                a.button("home","Choose again","Try another finish",a::back);
            });
        }
    }

    private static void invite(Desk d,UUID friend,Glass mine,Glass theirs,Finish finish){
        var other=d.server().getPlayerList().getPlayer(friend);
        String problem=check(d.player(),other,mine,theirs);
        if(problem!=null){d.say(problem);return;}
        var result=mine.share(theirs,finish);
        var partner=theirs.share(mine,finish);
        var status=new Round(result);
        String error=Invitations.send(d.player(),other,"Mix together",
            "Use one held "+theirs.drink.name()+" to make "+partner.name()+". Half "+theirs.flavor().label()+
            ", half "+mine.flavor().label()+". "+finish.label+". You keep your base, topping and cup.",
            (a,b)->{
                String issue=exchange(a,b,mine,theirs,finish);
                status.made=issue==null;
                return issue;
            });
        if(error!=null){d.say(error);return;}
        var invite=Invitations.outgoing(d.player());
        d.replace(new Desk.Waiting(status::waiting,()->Invitations.outgoing(d.player())==invite,status::result));
    }
    private static final class Round {
        final Design recipe;
        boolean made;
        Round(Design recipe){this.recipe=recipe;}
        void waiting(Desk d){
            d.page("Mix together",recipe.icon(),"Invitation sent",
                "Keep your drink in hand. Your partner has one minute to answer in Invitations. You can cancel there too.","Half and half");
            d.link("friends","Invitations","Manage this request",Invitations::list);
        }
        void result(Desk d){
            if(!made){
                d.page("Mix together","coffee","Invitation ended","Both original drinks stayed where they were.","Try again");
                d.link("friends","Mix together","Look for a partner",HalfAndHalf::open);
                return;
            }
            d.page(recipe.name(),recipe.icon(),"Cheers!",recipe.detail(),"Your shared recipe");
            RecipeSwap.favorite(d,recipe);
            d.link("star","Tasting book","Your new pairing",TastingBook::open);
        }
    }
}
