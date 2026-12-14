package ca.defnotean.pastelpetal.cafe;

import ca.defnotean.pastelpetal.cafe.Recipes.Design;
import ca.defnotean.pastelpetal.gameplay.Supplies;
import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.journal.Labels;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A desk-local draft. No item or reward changes until the server's separate confirmation page. */
public final class MixingCounter implements Desk.Page {
    private Design draft;
    public MixingCounter(){}
    public MixingCounter(Design recipe){draft=recipe;}

    public static void open(Desk d){
        var counter=new MixingCounter();
        d.replace(counter);
        counter.draw(d);
    }

    public static String key(Item item){return BuiltInRegistries.ITEM.getKey(item).toString();}
    static Map<String,Integer> pantry(ServerPlayer p){
        var supply=new LinkedHashMap<String,Integer>();
        supply.put(key(Items.GLASS_BOTTLE),Supplies.count(p,Items.GLASS_BOTTLE));
        for(var layer:Recipes.DRINKS)for(var choice:layer.options()){
            var item=choice.item();
            if(item!=Items.AIR)supply.computeIfAbsent(key(item),k->Supplies.count(p,item));
        }
        return supply;
    }
    static Design submitted(String code){
        var recipe=Design.parse(code);
        return recipe!=null && recipe.blend()!=null?recipe:null;
    }
    @Override public void draw(Desk d){
        var order=Cafe.drinkOrder(d.player());
        d.page("Mixing counter","coffee","Try a blend","Four pours, two flavors.","Make a drink");
        d.mixer(draft==null?"":draft.code(),pantry(d.player()),Cookbook.near(d.player(),"brew")!=null,
            order==null?-1:order.guest().style(),TastingBook.cards(d.diary()).size(),()->{
                Design recipe=submitted(d.input());
                if(recipe==null){d.say("Choose two syrups and four pours");return;}
                draft=recipe;
                d.go(a->review(a,recipe,true));
            });
    }

    static void review(Desk d,Design recipe){review(d,recipe,false);}
    private static void review(Desk d,Design recipe,boolean fromCounter){
        var mix=recipe.blend();
        var needs=recipe.needs();
        var site=Cookbook.near(d.player(),"brew");
        var player=d.player();
        var diary=d.diary();
        String prompt=site==null?"":checkout(player,recipe);
        boolean first=!TastingBook.cards(diary).containsKey(mix.pair());
        String details=recipe.detail()+"\n"+mix.benefits();
        var order=Cafe.drinkOrder(player);
        if(order!=null && TastingBook.matches(order.guest().style(),recipe))
            details+="\n★ "+Visitor.NAMES.get(order.guest().style())+"'s usual";
        d.page(RecipeSwap.name(diary,recipe),recipe.icon(),first?"New pairing":recipe.name(),details,"Your blend");
        if(site==null)Cookbook.equipment(d,"espresso_machine");
        else d.button("coffee","Make blend",prompt,()->{
            if(!site.check(d))return;
            if(!Supplies.enough(player,needs)){d.say(shortage(player,needs));return;}
            if(!Cookbook.prepare(player,recipe,site,"")){d.say("Make room for the drink and empties");return;}
            d.replace(a->finished(a,recipe,first));
        });
        d.button("note","Edit blend","Adjust pours or finish",()->{
            if(fromCounter)d.back();else d.go(new MixingCounter(recipe));
        });
        Supplies.list(d,needs);
        RecipeSwap.favorite(d,recipe);
        d.link("star","Tasting book","All fifteen pairings",TastingBook::open);
        d.link("coffee","My favorites","My recipe cards",Cookbook::favorites);
    }

    static String checkout(ServerPlayer p,Design recipe){
        var needs=recipe.needs();
        if(!Supplies.enough(p,needs))return shortage(p,needs);
        if(!Supplies.fitsRecipe(p,needs,recipe.create("")))return "Make space in your bag";
        return p.isCreative()?"Creative · Free":"Use the ingredients below";
    }
    private static String shortage(ServerPlayer player,List<Item> needs){
        for(var e:Supplies.total(needs).entrySet()){
            int missing=e.getValue()-Supplies.count(player,e.getKey());
            if(missing>0)return "Need "+missing+" more · "+Labels.item(new ItemStack(e.getKey()));
        }
        return "Check your ingredients";
    }

    private static void finished(Desk d,Design recipe,boolean first){
        var pair=recipe.blend().pair();
        d.page(recipe.name(),recipe.icon(),first?"New tasting card!":"Ready to sip",
            first?pair.story:"Your drink is in your bag. Share it with a friend, serve it at the till or put it on a Tea Tray.","Freshly made");
        Cafe.orderLink(d);
        d.link(recipe.icon(),"Make another","Check supplies first",a->review(a,recipe));
        d.link("coffee","New glass","Start another pairing",new MixingCounter());
        d.link("star","Tasting book",TastingBook.cards(d.diary()).size()+" of 15 pairings",TastingBook::open);
        RecipeSwap.favorite(d,recipe);
        d.link("friends","Recipe swap","Study and share drinks",RecipeSwap::open);
    }
}
