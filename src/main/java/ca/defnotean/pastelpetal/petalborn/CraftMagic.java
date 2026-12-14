package ca.defnotean.pastelpetal.petalborn;

import ca.defnotean.pastelpetal.cafe.*;
import ca.defnotean.pastelpetal.gameplay.Supplies;
import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.studio.*;
import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import static ca.defnotean.pastelpetal.petalborn.Petalborn.*;
import static ca.defnotean.pastelpetal.petalborn.Origin.*;
import static ca.defnotean.pastelpetal.petalborn.OriginItems.*;
import static ca.defnotean.pastelpetal.journal.Desk.icon;

public final class CraftMagic {
    private CraftMagic(){}
    public record Design(Origin maker,int chapter,Item result,String station,String note,List<Item> needs,int wool){}
    static List<Design> recipes(Origin maker){
        return switch(maker){
            case SUGAR -> List.of(
                new Design(SUGAR,0,MERINGUE,"bake","Airy sugar clouds. Float gently after a fall.",List.of(Items.SUGAR,Items.EGG),0),
                new Design(SUGAR,1,SODA,"brew","Stir the berries until the bubbles shine. Take a sip for a faster swim.",
                    List.of(Items.GLASS_BOTTLE,Items.GLOW_BERRIES,Items.SUGAR),0),
                new Design(SUGAR,3,PARFAIT,"cake","Stack the meringue, berries and cream. Each spoonful gives you a little extra heart.",
                    List.of(MERINGUE,Items.SWEET_BERRIES,Items.MILK_BUCKET),0));
            case WITCH -> List.of(
                new Design(WITCH,0,TONIC,"","A garden drink that clears poison and helps you recover.",
                    List.of(Items.GLASS_BOTTLE,Items.DANDELION,Items.SWEET_BERRIES),0),
                new Design(WITCH,0,TEA,"","Thaw out and rest with a little extra protection.",
                    List.of(Items.GLASS_BOTTLE,Items.FERN,Items.HONEY_BOTTLE),0),
                new Design(WITCH,2,KNOT,"","Set it down at home. Tap with an empty hand for its protective light.",
                    List.of(Items.STRING,Items.STRING,Items.OXEYE_DAISY,Items.TORCH),0));
            case HUMAN -> List.of(
                new Design(HUMAN,1,Workshop.get("bean_bag").item(),"","Sew a new cushion from two pieces of wool and a little thread.",
                    List.of(Items.STRING),2),
                new Design(HUMAN,1,Workshop.get("pet_bed").item(),"","Use two pieces of wool and a feather. A place for someone smaller than you.",
                    List.of(Items.FEATHER),2),
                new Design(HUMAN,1,Workshop.get("gingham_rug").item(),"","Stitch two pieces of wool into a checkered rug with two lengths of string.",
                    List.of(Items.STRING,Items.STRING),2),
                new Design(HUMAN,1,Workshop.get("linen_drapes").item(),"","Hang three pieces of wool from a wooden rod.",
                    List.of(Items.STICK,Items.STICK),3));
            default -> List.of();
        };
    }
    static String act(ServerPlayer p,Journey j,boolean alt){
        if(j.origin==SUGAR && alt)return enchant(p,j);
        if(j.origin==WITCH && alt)return GreenMagic.tend(p,j,true);
        if(j.origin==HUMAN && !alt)return workbench(p,j);
        Desk.open(p,CraftMagic::open);
        return null;
    }
    static String workbench(ServerPlayer p,Journey j){
        if(current(p)!=HUMAN || p.containerMenu!=p.inventoryMenu || !ready(p))return "Close your other work first";
        if(book(p).path().weakness && !Passage.grounded(p))return "Find steady ground first";
        var dimension=p.level();
        var pos=p.blockPosition();
        var opened=p.openMenu(new SimpleMenuProvider((id,bag,by)->new CraftingMenu(id,bag,ContainerLevelAccess.create(dimension,pos)){
            @Override public boolean stillValid(Player player){
                return player==p && p.level()==dimension && p.isAlive() && !p.isRemoved() && !p.isSpectator() && current(p)==HUMAN;
            }
        },Component.literal("Traveling workbench")));
        if(opened.isEmpty())return "Make room for the workbench";
        j.pause(p,false,14);moment(p,HUMAN,0);
        return null;
    }
    static String enchant(ServerPlayer p,Journey j){
        var held=p.getMainHandItem();
        if(!ready(p)||current(p)!=SUGAR || held.isEmpty()
                || Recipes.BOOK.values().stream().noneMatch(r->Supplies.plain(held,r.item())))
            return "Hold a plain pastry from the Sugar Oven";
        var bun=new ItemStack(FROSTED);
        if(!Supplies.fits(p,bun) && (p.isCreative() || held.getCount()>1))return "Make space for your Winking Bun";
        held.consume(1,p);
        Supplies.deliver(p,bun);
        p.getInventory().setChanged();
        j.pause(p,true,50);
        moment(p,SUGAR,2);
        Spirit.scene(p,Spirit.Scene.SHIMMER,SUGAR.ordinal(),p.position(),34);
        return "Winking Bun  ·  A spring in your step";
    }
    static List<Item> ingredients(ServerPlayer p,Design recipe){
        var result=new ArrayList<>(recipe.needs());
        int n=recipe.wool();
        for(var stack:p.getInventory().getNonEquipmentItems()){
            if(n<=0)break;
            if(!stack.is(ItemTags.WOOL)||!Supplies.plain(stack,stack.getItem()))continue;
            int used=Math.min(n,stack.getCount());
            for(int i=0;i<used;i++)result.add(stack.getItem());
            n-=used;
        }
        for(int i=0;i<n;i++)result.add(Items.WOOL.white());
        return result;
    }
    private static String cool(ServerPlayer p,Workshop.Site near){
        if(!book(p).path().weakness || !near.piece().kind().equals("bake"))return null;
        var w=p.level();
        for(var pos:net.minecraft.core.BlockPos.betweenClosed(near.pos().offset(-3,-2,-3),near.pos().offset(3,2,3))){
            if(!Surroundings.loaded(p,pos))continue;
            var block=w.getBlockState(pos).getBlock();
            if(block==Workshop.get("fridge").block() || block==Workshop.get("kitchen_sink").block() || block==Blocks.WATER
                || block==Blocks.ICE)return null;
        }
        return "Place a fridge, water or sink within three blocks of the oven";
    }
    static String make(ServerPlayer p,Design recipe){
        if(!ready(p)||current(p)!=recipe.maker() || !recipes(recipe.maker()).contains(recipe))return "Return to this origin first";
        Workshop.Site near=null;
        if(!recipe.station().isEmpty()){
            near=Cookbook.near(p,recipe.station());
            if(near==null||!near.available(p))return "Move closer to the kitchen equipment";
            var issue=cool(p,near);
            if(issue!=null)return issue;
        }
        ItemStack serving=new ItemStack(recipe.result());
        if(!Supplies.fits(p,serving))return "Leave room for your creation";
        if(!Supplies.take(p,ingredients(p,recipe)))return "Check the supplies in your bag";
        if(near!=null)Cookbook.finish(p,serving,near);
        else Supplies.deliver(p,serving);
        moment(p,recipe.maker(),recipe.chapter());
        MagicNotes.gift(p,active(p));
        Spirit.scene(p,Spirit.Scene.SHIMMER,recipe.maker().ordinal(),p.position(),34);
        return "Made "+Labels.item(new ItemStack(recipe.result()));
    }
    public static void open(Desk d){
        var maker=current(d.player());
        if(maker!=HUMAN && maker!=WITCH && maker!=SUGAR){OriginBook.open(d);return;}
        String label=maker==HUMAN?"Sewing basket":maker==WITCH?"Herb basket":"Sugar kitchen";
        d.page(label,maker.art(),maker.title,maker==HUMAN?"Mix wool colors and use the supplies already in your bag.":
            maker==WITCH?"Gather ingredients and prepare everything by hand. You can share a remedy.":
            "Prepare a new sweet with a little magic. Sell it at your café, box it at the oven or take it on a picnic.","What to make");
        for(var item:recipes(maker))d.link(icon(item.result()),Labels.item(new ItemStack(item.result())),item.note(),a->detail(a,item));
        if(maker==SUGAR){
            d.link(icon(FROSTED),"Winking Bun","Enchant a plain pastry",a->{
                a.page("Winking Bun",icon(FROSTED),"A little spring","Hold a plain baked treat from your Sugar Oven. The enchantment turns one into a Winking Bun.","Kitchen magic");
                a.button("star","Enchant one","Use the pastry in my hand",()->{
                    var p=a.player();
                    if(current(p)!=SUGAR){a.say("Return to the sugar kitchen");return;}
                    var j=active(p);
                    if(Journey.waiting(j.now(p),j.secondAt)){a.say("Let the frosting set");return;}
                    a.say(enchant(p,j));
                });
                a.link("coffee","Cookbook","Find a bake",Cookbook::open);
            });
            d.link("coffee","Gift wrapping","Pack up treats at an oven",Cookbook::open);
        }
        if(maker==HUMAN)d.link("house","Room ideas","Try your designs at home",ca.defnotean.pastelpetal.journal.RoomIdeas::open);
        if(maker==WITCH)d.link("flower","Herbarium","Collect a flower",ca.defnotean.pastelpetal.nature.Garden::open);
    }
    private static void detail(Desk d,Design recipe){
        if(current(d.player())!=recipe.maker()){OriginBook.open(d);return;}
        var id=switch(recipe.station()){
            case "bake" -> "baking_station";
            case "brew" -> "espresso_machine";
            case "cake" -> "cake_station";
            default -> "";
        };
        var tool=id.isEmpty()?null:Workshop.get(id);
        var needs=ingredients(d.player(),recipe);
        var near=tool==null?null:Cookbook.near(d.player(),recipe.station());
        d.page(Labels.item(new ItemStack(recipe.result())),icon(recipe.result()),tool==null?"Made by hand":tool.name(),
            recipe.note(),"Ingredients");
        if(tool!=null && near==null)d.link(icon(tool.item()),tool.name(),"Place this nearby",a->Catalogue.detail(a,tool));
        else d.button("star","Make one",Supplies.enough(d.player(),needs)?"Use the ingredients below":"Still gathering",()->d.say(make(d.player(),recipe)));
        if(near!=null && cool(d.player(),near)!=null)d.note("lock","Hot oven",cool(d.player(),near));
        if(recipe.wool()>0){
            int have=0;
            for(var stack:d.player().getInventory().getNonEquipmentItems())
                if(stack.is(ItemTags.WOOL)&&Supplies.plain(stack,stack.getItem()))have+=stack.getCount();
            d.note(icon(Items.WOOL.pink()),"Any wool color",have+" in bag  ·  "+recipe.wool()+" needed");
        }
        Supplies.list(d,recipe.needs());
        d.button("note","Check again","Refresh the list",()->{});
    }
}
