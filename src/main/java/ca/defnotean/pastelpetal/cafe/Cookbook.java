package ca.defnotean.pastelpetal.cafe;

import ca.defnotean.pastelpetal.cafe.Recipes.*;
import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.studio.*;
import ca.defnotean.pastelpetal.studio.Workshop.Site;
import static ca.defnotean.pastelpetal.journal.Desk.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;

public final class Cookbook {
    private Cookbook() {}
    public static void register() {
        Workshop.station("brew",(d,s)->design(d,new Design(true),s));
        Workshop.station("cake",(d,s)->design(d,new Design(false),s));
        Workshop.station("bake",Cookbook::oven);
    }
    public static void open(Desk d) {
        int baked=0;
        for(String id:Recipes.BOOK.keySet())if(d.diary().discoveries.contains("bake:"+id))baked++;
        d.page("Cookbook","coffee","A little treat","Design your own special, save it here and find the right workstation when you are ready.", "Recipe box");
        d.row(icon(Workshop.get("baking_station").item()),"Sugar Oven",baked+" of "+Recipes.BOOK.size()+" baked",
            baked*100/Recipes.BOOK.size(),() -> d.go(page -> oven(page,near(page.player(),"bake"))));
        d.link(new Design(true).icon(),"Drink studio","Mix a house special",a -> design(a,new Design(true),near(a.player(),"brew")));
        d.link("coffee","Mixing counter","Pour two flavors",new MixingCounter());
        d.link(new Design(false).icon(),"Cake studio","Decorate and dedicate",a -> design(a,new Design(false),near(a.player(),"cake")));
        d.link("star","My favorites",d.diary().recipes.size()+" saved designs",Cookbook::favorites);
        d.link("friends","Recipe swap","Learn from a treat in your bag",RecipeSwap::open);
        d.link("star","Tasting book",TastingBook.cards(d.diary()).size()+" of 15 blends",TastingBook::open);
        d.link("mixing/swirl","Mix together","Two drinks · Two players",HalfAndHalf::open);
        d.link("gift","Gift wrapping","Box a treat at an oven",b -> pack(b,near(b.player(),"bake")));
        d.link("house","Run a café","Choose a menu and serve guests",Cafe::guide);
        d.link("flower","Picnic","Eat together outdoors",Picnic::guide);
        d.link("coffee","Tea for two","Share a serving",Cookbook::classics);
        d.link("boutique","Kitchen equipment","Furniture plans",b -> Catalogue.rooms(b));
        if(d.diary().origins.current()==ca.defnotean.pastelpetal.petalborn.Origin.SUGAR)
            d.link("origins/sugar_seal","Sugar kitchen","Magic for the café",ca.defnotean.pastelpetal.petalborn.CraftMagic::open);
    }
    private static void classics(Desk d) {
        d.page("Tea for two","coffee","Share a table","Place these treats like blocks to share several servings. Use them in the air for one snack.", "Classics");
        for(var item:List.of(ModItems.MATCHA_LATTE,ModItems.MACARON_BOX,ModItems.BOBA_TEA,ModItems.STRAWBERRY_CAKE))
            d.link(icon(item),Labels.item(new ItemStack(item)),"Serve or eat  ·  Recipe",b->CraftGuide.plan(b,item));
    }
    public static Site near(ServerPlayer p,String kind) {
        var origin=p.blockPosition();
        var level=p.level();
        double best=36;
        Site result=null;
        for(BlockPos pos:BlockPos.betweenClosed(origin.offset(-6,-5,-6),origin.offset(6,5,6))) {
            double dist=Vec3.atCenterOf(pos).distanceToSqr(p.position());
            if(dist>best||!level.isLoaded(pos))continue;
            var piece=Workshop.piece(level.getBlockState(pos).getBlock());
            if(piece!=null && piece.kind().equals(kind)) {
                best=dist;
                result=new Site(level.dimension(),pos.immutable(),piece);
            }
        }
        return result;
    }
    static void equipment(Desk d,String id) {
        var piece=Workshop.get(id);
        d.link(icon(piece.item()),"Find equipment",piece.name(),a -> Catalogue.detail(a,piece));
    }
    private static void oven(Desk d,Site site) {
        d.page("Sugar Oven",icon(Workshop.get("baking_station").item()),site==null?"Planning at home":"Ready to bake",
            "Select a recipe to see what you need. A star marks your first successful batch.", "Bakery");
        d.link("date","Seasonal specials","Eight treats from the calendar",a -> list(a,site,true));
        d.link("gift","Wrap a treat","Bring paper for the box",a -> pack(a,site));
        if(site==null)equipment(d,"baking_station");
        entries(d,site,false);
    }
    private static void list(Desk d,Site site,boolean seasonal) {
        d.page("Specials","date","Festival recipes","Celebrate the festival once or master six different bakes. Unlocked recipes stay in your book.", "Seasonal");
        entries(d,site,seasonal);
    }
    static boolean known(Diary diary,Recipe r) {
        return r.festival()<0 || diary.discoveries.contains("festival:"+r.festival()) || diary.count("different_bakes")>=6;
    }
    private static void entries(Desk d,Site site,boolean seasonal) {
        for(Recipe dish:Recipes.BOOK.values()) {
            if((dish.festival()>=0)!=seasonal)continue;
            boolean ready=known(d.diary(),dish);
            boolean found=d.diary().discoveries.contains("bake:"+dish.id());
            d.link(icon(dish.item()),dish.name(),!ready?"Locked  ·  "+d.diary().count("different_bakes")+"/6 bakes":
                (found?"★  ":"")+(Supplies.enough(d.player(),dish.needs())?"Ingredients ready":"View ingredients"),a -> dish(a,dish,site));
        }
    }
    public static void special(Desk d,Recipe recipe) {dish(d,recipe,near(d.player(),"bake"));}
    static void dish(Desk d,Recipe r,Site site) {
        d.page(r.name(),icon(r.item()),"Sugar Oven",r.note(),"Ingredients");
        if(!known(d.diary(),r))d.note("lock","Festival recipe","Master six different bakes to unlock");
        else if(site==null)equipment(d,"baking_station");
        else d.button("coffee","Bake one",Supplies.enough(d.player(),r.needs())?"Use the ingredients below":"Still gathering supplies",() -> {
            if(!site.check(d))return;
            if(!bake(d.player(),r,site)){d.say("Check your ingredients");return;}
            d.say("Fresh from the oven!");
        });
        Supplies.list(d,r.needs());
    }
    public static boolean bake(ServerPlayer p,Recipe r,Site site) {
        var diary=CozyProfileManager.get(p).diary;
        if(site==null || !site.piece().kind().equals("bake") || !site.available(p) || !known(diary,r) || !Supplies.take(p,r.needs()))return false;
        if(diary.collect("bake:"+r.id()))diary.increment("different_bakes");
        finish(p,new ItemStack(r.item()),site);
        return true;
    }
    private static void design(Desk d,Design recipe,Site site) {
        if(recipe.blend()!=null){MixingCounter.review(d,recipe);return;}
        String appliance=recipe.drink()?"espresso_machine":"cake_station";
        d.page(recipe.drink()?"Drink studio":"Cake studio",recipe.icon(),RecipeSwap.name(d.diary(),recipe),
            RecipeSwap.description(d.diary(),recipe), "Make it yours");
        d.link("coffee","Ingredients",site==null?"Plan ahead":"Review and make",a -> review(a,recipe,site));
        if(recipe.drink())d.link("coffee","Mixing counter","Layer, swirl or shake",new MixingCounter(recipe));
        if(recipe.drink())d.link("mixing/swirl","Mix together","Trade half the syrup",HalfAndHalf::open);
        for(int i=0;i<4;i++) {
            int index=i;
            d.link(recipe.icon(),recipe.layers().get(i).label(),recipe.choice(i).label(),a -> variants(a,recipe,index,site));
        }
        if(site==null)equipment(d,appliance);
        RecipeSwap.favorite(d,recipe);
        d.link("note","My favorites","Open your recipe cards",Cookbook::favorites);
        if(recipe.drink())d.link("star","Tasting book","Pairings and regulars",TastingBook::open);
    }
    private static void variants(Desk d,Design design,int index,Site site) {
        Layer layer=design.layers().get(index);
        d.page(layer.label(),design.icon(),design.name(),"Select any option to try it on your recipe. Ingredients are only used when you make it.", "Taste test");
        for(var c:layer.options()) {
            var next=design.change(index,c.key());
            d.button(next.icon(),c.label(),next.equals(design)?"Selected":c.item()==Items.AIR?"Included":
                Labels.item(new ItemStack(c.item())), () -> {d.back();d.replace(a -> design(a,next,site));});
        }
    }
    static void studio(Desk d,Design design){design(d,design,near(d.player(),design.kind()));}
    static void favorites(Desk d) {
        d.page("Favorites","star","Recipe cards","Select a saved recipe to make it or try a variation. Dedications stay with the individual cake.", "Specials");
        if(d.diary().recipes.isEmpty())d.note("note","No recipes saved","Use Save favorite in a studio");
        for(String key:d.diary().recipes) {
            Design design=Design.parse(key);
            if(design!=null)d.link(design.icon(),RecipeSwap.name(d.diary(),design),
                design.blend()!=null?design.cardHint():RecipeSwap.description(d.diary(),design),
                a -> studio(a,design));
        }
        d.link("friends","Recipe swap","Learn a friend's special",RecipeSwap::open);
    }
    private static void review(Desk d,Design design,Site site) {
        String id=design.drink()?"espresso_machine":"cake_station";
        d.page(design.name(),design.icon(),Workshop.get(id).name(),
            design.drink()?"Sip it, set it on a tray or serve it to a visitor. Your glass bottle comes back after the last sip.":
                "Add a short dedication to the cake. Find it on the finished cake's tooltip.", "Ingredients");
        if(!design.drink())d.field("Dedication (optional)",44,"");
        if(site==null)equipment(d,id);
        else d.button("coffee",design.drink()?"Mix drink":"Ice cake",Supplies.enough(d.player(),design.needs())?"Use the ingredients below":"Still gathering supplies",() -> {
            if(!site.check(d))return;
            if(!prepare(d.player(),design,site,d.input())){d.say("Check your ingredients");return;}
            d.say("Made "+design.name());
        });
        Supplies.list(d,design.needs());
        if(design.drink())d.link("mixing/swirl","Mix together","Hold one each to start",HalfAndHalf::open);
    }
    public static boolean prepare(ServerPlayer player,Design recipe,Site site,String words) {
        if(site==null || !site.piece().kind().equals(recipe.kind()) || !site.available(player))return false;
        var output=recipe.create(words);
        var needs=recipe.needs();
        if(recipe.blend()!=null && !Supplies.fitsRecipe(player,needs,output))return false;
        if(!Supplies.take(player,needs))return false;
        var diary=CozyProfileManager.get(player).diary;
        diary.collect(recipe.kind()+":"+recipe.keys().getFirst());
        if(recipe.blend()!=null){
            diary.collect("brew:"+recipe.blend().second().key());
            TastingBook.record(player,recipe);
        }
        finish(player,output,site);
        return true;
    }
    public static void finish(ServerPlayer p,ItemStack food,Site site) {
        Desk.give(p,food);
        var diary=CozyProfileManager.get(p).diary;
        diary.increment("cooked");
        ca.defnotean.pastelpetal.gameplay.CozyQuestManager.recordProgress(p,"kitchen",1);
        ca.defnotean.pastelpetal.social.Adventures.progress(p,"cook");
        diary.increment(site.piece().kind()+"_made");
        var b=site.pos();
        WorldEffects.particles(p.level(), ParticleTypes.HAPPY_VILLAGER,b.getX()+.5,b.getY()+1,b.getZ()+.5,6,.23,.12,.23,.01);
        WorldEffects.home(p.level(), b, PetalSounds.get("tea"),SoundSource.BLOCKS,.55f,1f);
    }
    private static void pack(Desk d,Site site) {
        d.page("Gift wrapping",icon(Recipes.BOX),"Sugar Oven","Select one treat and a sheet of paper. Open a bakery box by using it in your hand.", "From your bag");
        if(site==null) { equipment(d,"baking_station"); return; }
        d.field("Gift label (optional)",44,"");
        int shown=0;
        var contents=d.player().getInventory().getNonEquipmentItems();
        for(int i=0;i<contents.size();i++) {
            var stack=contents.get(i);
            if(!Recipes.treat(stack))continue;
            int slot=i;
            var sample=stack.copyWithCount(1);
            shown++;
            d.button(Recipes.icon(sample),Labels.item(sample),"Wrap one  ·  1 paper",() -> {
                if(!site.check(d))return;
                var current=d.player().getInventory().getItem(slot);
                if(current.isEmpty() || !ItemStack.isSameItemSameComponents(current,sample)){d.say("The treat moved");return;}
                var gift=Recipes.wrap(sample,d.input());
                if(gift.isEmpty() || !Supplies.take(d.player(),List.of(Items.PAPER))){d.say("Bring a sheet of paper");return;}
                current.consume(1,d.player());
                Desk.give(d.player(),gift);
                d.say("Wrapped with a bow");
            });
        }
        if(shown==0)d.note("bag","No treats yet","Bake something first");
    }
}
