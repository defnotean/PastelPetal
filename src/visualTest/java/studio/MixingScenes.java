package studio;

import ca.defnotean.pastelpetal.cafe.*;
import ca.defnotean.pastelpetal.cafe.Blend.*;
import ca.defnotean.pastelpetal.cafe.Recipes.Design;
import ca.defnotean.pastelpetal.client.journal.JournalScreen;
import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.gameplay.Supplies;
import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.studio.FurnitureEntity;
import ca.defnotean.pastelpetal.studio.Workshop;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import static studio.VisualChecks.*;

final class MixingScenes {
    private final ClientGameTestContext ctx;
    private final TestSingleplayerContext game;
    MixingScenes(ClientGameTestContext ctx,TestSingleplayerContext game){this.ctx=ctx;this.game=game;}
    private void pick(String text){choose(ctx,text);}
    private void server(Consumer<ServerPlayer> action){
        game.getServer().runOnServer(s->action.accept(game.getConnection().getServerPlayer()));
    }
    private void shot(String name){ctx.waitTicks(3);ctx.takeScreenshot(name);}
    private static void need(boolean ok,String clue){if(!ok)throw new AssertionError(clue);}
    private static void setup(ServerPlayer p){
        p.setGameMode(GameType.SURVIVAL);
        gallery(p,1);
        p.getInventory().clearContent();
        p.getInventory().setItem(1,new ItemStack(Items.GLASS_BOTTLE,3));
        p.getInventory().setItem(2,new ItemStack(Items.SUGAR,3));
        p.getInventory().setItem(3,new ItemStack(Items.COCOA_BEANS,3));
        p.getInventory().setItem(4,new ItemStack(Items.GLOW_BERRIES,3));
        p.getInventory().setItem(5,new ItemStack(ca.defnotean.pastelpetal.item.ModItems.STRAWBERRY,3));
    }
    private void key(int key){ctx.getInput().pressKey(key);ctx.waitTicks(4);}
    private static Button button(Screen s,String label){
        return s.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
            .filter(b->b.getMessage().getString().equals(label)).findFirst().orElseThrow(()->new AssertionError("Missing "+label));
    }
    private void active(String button,boolean value){
        ctx.runOnClient(mc->need(button(mc.gui.screen(),button).active==value,"Button state "+button));
    }
    private static MouseButtonEvent at(double x,double y){return new MouseButtonEvent(x,y,new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,0));}
    private double[] glass(Screen s){
        var back=button(s,"< Back");
        var clear=button(s,"Clear");
        return new double[]{(back.getX()+clear.getX()+clear.getWidth())/2.,
            (button(s,"Pour").getY()+back.getY()-29)/2.};
    }
    private void drag(String label,boolean drop){
        ctx.runOnClient(mc->{
            Screen s=mc.gui.screen();
            Button b=button(s,label);
            var glass=glass(s);
            int x=b.getX()+b.getWidth()/2,y=b.getY()+b.getHeight()/2;
            need(s.mouseClicked(at(x,y),false),"Lift syrup");
            double ex=drop?glass[0]:3,ey=drop?glass[1]:3;
            need(s.mouseDragged(at(ex,ey),ex-x,ey-y),"Drag syrup");
            need(s.mouseReleased(at(ex,ey)),"Drop syrup");
        });
        ctx.waitTicks(6);
    }
    private void gesture(int type){
        ctx.runOnClient(mc->{
            var screen=mc.gui.screen();
            var center=glass(screen);
            double cx=center[0],cy=center[1],px=cx+21,py=cy;
            need(screen.mouseClicked(at(px,py),false),"Press glass");
            if(type!=0)for(int i=1;i<=24;i++){
                double x=cx+21*Math.cos(Math.PI*i/(type==1?12:4));
                double y=type==1?cy+21*Math.sin(Math.PI*i/12):cy;
                need(screen.mouseDragged(at(x,y),x-px,y-py),"Stroke");
                px=x;py=y;
            }
            need(screen.mouseReleased(at(px,py)),"Release glass");
        });
        ctx.waitTicks(4);
    }
    private void recipe(Design expected){
        ctx.runOnClient(mc->{
            var bag=mc.player.getInventory().getNonEquipmentItems();
            var found=bag.stream().filter(s->s.is(Recipes.DRINK)).findFirst().orElseThrow();
            need(ItemStack.isSameItemSameComponents(found,expected.create("")),"Wrong mixed drink "+Design.read(found)+" vs "+expected);
        });
    }
    private void sales(Design target){
        ctx.waitTicks(6);
        server(p->{
            need(p.getInventory().countItem(Recipes.DRINK)==1,"Make one");
            need(CozyProfileManager.get(p).diary.discoveries.contains("first-blend:"+target.code()),"Stamp the first glass");
        });
        recipe(target);
    }

    void survival(){
        server(MixingScenes::setup);
        pick("Cookbook");pick("Mixing counter");
        active("Review",false);active("Undo",false);
        shot("mixempty");
        drag("Strawberry",false);
        active("Undo",false);
        drag("Strawberry",true);
        active("Undo",true);shot("mixstream");
        key(InputConstants.KEY_6);
        key(InputConstants.KEY_3);
        active("Review",false);
        key(InputConstants.KEY_1);key(InputConstants.KEY_6);
        active("Review",true);
        shot("mixbalanced");
        key(InputConstants.KEY_U);active("Review",false);
        pick("Twilight");
        pick("Base");pick("Soda");shot("mixsoda");
        pick("Mix");pick("Swirl");shot("mixspoon");
        pick("Shake");shot("mixshake");
        pick("Top");pick("Boba pearls");
        pick("Cup");pick("Moon cup");shot("mixmoon");
        pick("Review");shot("mixreview");
        pick("Edit blend");active("Review",true);
        gesture(0);gesture(0);
        key(InputConstants.KEY_R);
        pick("3D view");pick("Turn >");shot("mixinspect");pick("Done");
        pick("Name recipe");caption(ctx,"Berry meteor");pick("Save name");
        var expected=Pair.RAIN.recipe();
        server(p->{
            var d=CozyProfileManager.get(p).diary;
            need(p.getInventory().countItem(Recipes.DRINK)==0 && Supplies.count(p,Items.SUGAR)==3 &&
                Supplies.count(p,Items.GLASS_BOTTLE)==3,"Preview is free");
            need("Berry meteor".equals(d.recipeNames.get(expected.code())) && d.recipes.contains(expected.code()),"Saved split, flavor and finish");
        });
        pick("Make blend");shot("mixmade");
        sales(expected);
        server(p->need(Supplies.count(p,Items.COCOA_BEANS)==2 && Supplies.count(p,Items.GLASS_BOTTLE)==2 &&
            Supplies.count(p,Items.GLOW_BERRIES)==2 && Supplies.count(p,Items.SUGAR)==2,"Each ingredient once"));
        pick("Tasting book");shot("mixtasting");pick("★ Rain Dance");shot("mixcard");pick("My first glass");
        pick("Edit blend");active("Review",true);key(InputConstants.KEY_R);
        pick("Index");pick("Cookbook");pick("My favorites");pick("Berry meteor");pick("Make blend");
        server(p->need(p.getInventory().countItem(Recipes.DRINK)==2 && CozyProfileManager.get(p).diary.count("brew_made")==2,
            "Reproduce saved drink"));
        pick("Recipe swap");pick("Berry meteor");pick("Try a variation");pick("Edit blend");pick("Mix");
        pick("Layer");pick("Review");pick("Make blend");
        server(p->need(p.getInventory().countItem(Recipes.DRINK)==3 && CozyProfileManager.get(p).diary.discoveries.stream()
            .filter(v->v.startsWith("first-blend:")).count()==1,"One permanent tasting card per pair"));
        key(InputConstants.KEY_ESCAPE);
        ctx.runOnClient(mc->{
            need(mc.gui.screen()==null,"Return to the kitchen");
            mc.player.setXRot(-23);
            var bag=mc.player.getInventory();
            for(int i=0;i<9;i++)if(bag.getItem(i).getCount()==2 && expected.equals(Design.read(bag.getItem(i)))){
                bag.setSelectedSlot(i);return;
            }
            throw new AssertionError("Missing stacked Rain Dance");
        });
        ctx.waitTicks(7);
        ctx.getInput().holdKey(o->o.keyUse);
        try{ctx.waitTicks(40);}finally{ctx.getInput().releaseKey(o->o.keyUse);}
        ctx.waitTicks(5);
        server(p->{
            need(p.getInventory().countItem(Recipes.DRINK)==2 && p.getInventory().countItem(Items.GLASS_BOTTLE)==1 &&
                expected.equals(Design.read(p.getMainHandItem())) && p.getMainHandItem().getCount()==1,"Just one sip and one bottle");
            need(p.hasEffect(Flavor.BERRY.effect) && p.hasEffect(Flavor.TWILIGHT.effect) &&
                CozyProfileManager.get(p).diary.count("tasted")==1,"Both flavors after a sip");
        });
        shot("mixsip");
        tightBag();
        System.out.println("Mixed and reproduced Rain Dance from the private cookbook, sipped one from a stack");
    }

    private void tightBag(){
        server(p->{
            var inv=p.getInventory();
            for(int i=0;i<36;i++)inv.setItem(i,new ItemStack(Items.DIRT,64));
            inv.setItem(1,new ItemStack(Items.GLASS_BOTTLE,2));
            inv.setItem(2,new ItemStack(Items.COCOA_BEANS,2));
            inv.setItem(3,new ItemStack(Items.APPLE,3));
        });
        key(InputConstants.KEY_J);ctx.waitForScreen(JournalScreen.class);
        pick("Cookbook");pick("Mixing counter");
        for(var option:List.of("Mocha","Mocha","Apple","Apple","Base","Coffee","Top","Boba pearls","Review"))
            pick(option);
        shot("mixshort");
        pick("Make blend");
        server(p->{
            need(p.getInventory().countItem(Items.COCOA_BEANS)==2 && p.getInventory().countItem(Items.GLASS_BOTTLE)==2,
                "No charge for missing cocoa");
            p.getInventory().setItem(2,new ItemStack(Items.COCOA_BEANS,5));
        });
        pick("Make blend");shot("mixfull");
        server(p->{
            need(p.getInventory().countItem(Items.COCOA_BEANS)==5 && p.getInventory().countItem(Items.GLASS_BOTTLE)==2 &&
                p.getInventory().countItem(Items.APPLE)==3 && p.getInventory().countItem(Recipes.DRINK)==0,"No charge for a full bag");
            p.getInventory().setItem(2,new ItemStack(Items.COCOA_BEANS,3));
        });
        pick("Make blend");
        var expected=new Blend(Flavor.MOCHA,Flavor.ORCHARD,2,Finish.LAYER).design("coffee","pearls","glass");
        recipe(expected);
        server(p->need(expected.equals(Design.read(p.getInventory().getItem(2))) && p.getInventory().countItem(Items.APPLE)==2 &&
            p.getInventory().countItem(Items.GLASS_BOTTLE)==1 && p.getInventory().countItem(Items.COCOA_BEANS)==0,
            "The drink uses the slot the cocoa freed"));
        System.out.println("Rechecked changing supplies and a full bag at checkout");
    }

    private void resize(int w,int h){
        ctx.runOnClient(mc->{
            var screen=mc.gui.screen();
            screen.resize(w,h);
            for(var child:screen.children())if(child instanceof Button b)need(b.getWidth()>0 && b.getHeight()>0 && b.getX()>=0 &&
                b.getY()>=0 && b.getX()+b.getWidth()<=w && b.getY()+b.getHeight()<=h,"Offscreen "+b.getMessage());
        });
        ctx.waitTicks(4);
    }
    private void restore(){ctx.runOnClient(mc->mc.gui.screen().resize(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight()));}
    void gestures(){
        server(p->{
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
            var d=CozyProfileManager.get(p).diary;
            d.simple=d.silent=d.contrast=true;
            d.theme=2;
        });
        pick("Cookbook");pick("Drink studio");pick("Mixing counter");shot("mixplan");
        key(InputConstants.KEY_1);key(InputConstants.KEY_1);key(InputConstants.KEY_1);
        key(InputConstants.KEY_1);active("Review",false);shot("mixlimit");
        pick("Clear");active("Undo",false);
        resize(320,200);shot("mixtiny");
        drag("Matcha",true);drag("Strawberry",true);drag("Matcha",true);drag("Matcha",true);
        active("Review",true);shot("mixtinyfull");
        key(InputConstants.KEY_H);
        for(int i=0;i<6;i++){
            shot("mixtip"+i);
            if(i<5)pick("Next tip");
        }
        pick("Done");active("Review",true);
        pick("?");key(InputConstants.KEY_Q);key(InputConstants.KEY_E);
        key(InputConstants.KEY_ESCAPE);active("Review",true);
        key(InputConstants.KEY_E);pick("Milk");key(InputConstants.KEY_E);shot("mixtinymix");
        gesture(1);shot("mixgesture");
        key(InputConstants.KEY_E);pick("Fresh berries");shot("mixtinytop");
        key(InputConstants.KEY_E);pick("Matcha mug");shot("mixtinycup");
        restore();
        key(InputConstants.KEY_Q);key(InputConstants.KEY_Q);shot("mixdark");
        key(InputConstants.KEY_R);shot("mixplanreview");
        need(!has(ctx,"Make blend") && has(ctx,"Find equipment"),"Planning away from the machine");
        pick("Save favorite");
        server(p->need(CozyProfileManager.get(p).diary.recipes.contains("d/matcha/milk/fruit/leaf/berry/swirl3"),
            "Circular gesture swirled the drink"));
        pick("Edit blend");gesture(2);gesture(0);shot("mixflip");
        key(InputConstants.KEY_R);pick("Save favorite");
        server(p->need(CozyProfileManager.get(p).diary.recipes.contains("d/berry/milk/fruit/leaf/matcha/shake1"),
            "Zigzag shakes and a tap flips the glass"));
        pick("Edit blend");key(InputConstants.KEY_BACKSPACE);
        need(has(ctx,"Mixing counter"),"Back to drink studio");
        pick("Mixing counter");key(InputConstants.KEY_2);key(InputConstants.KEY_ESCAPE);
        ctx.runOnClient(mc->need(mc.gui.screen()==null,"Closed the counter"));
        server(p->need(p.getInventory().isEmpty() && CozyProfileManager.get(p).diary.count("brew_made")==0,
            "Planning never creates items"));
        System.out.println("Checked drag, cancel, undo, keyboard, compact layout, reduced motion and both gestures");
    }
    void orders(){
        server(p->{
            setup(p);
            p.setGameMode(GameType.CREATIVE);
            var at=p.blockPosition().offset(1,0,2);
            p.level().setBlockAndUpdate(at,Workshop.get("cafe_register").block().defaultBlockState());
            var f=(FurnitureEntity)p.level().getBlockEntity(at);
            f.counter().owner=p.getStringUUID();
            f.setChanged();
        });
        pick("Cookbook");pick("Run a café");pick("Open till");pick("Guest menu");
        pick("Butter Croissant");pick("Berry Waffle");pick("< Back");pick("Ring the bell");
        int guest=game.getServer().computeOnServer(s->{
            var p=game.getConnection().getServerPlayer();
            return Math.floorMod(p.getUUID().hashCode(),6);
        });
        var pair=TastingBook.USUALS.get(guest);
        shot("mixrequest");
        pick("Mix by hand");shot("mixask");
        resize(320,200);
        pick(pair.house.first().label());pick(pair.house.second().label());
        shot("mixasktiny");
        pick(pair.house.first().label());pick(pair.house.second().label());
        pick("Base");pick(pair.recipe().choice(1).label());shot("mixtargettiny");
        restore();shot("mixtarget");
        pick("< Back");
        pick("Mix their usual");shot("mixusual");
        pick("Review");pick("Make blend");sales(pair.recipe());
        pick(Visitor.NAMES.get(guest)+"'s order");shot("mixserve");pick("Serve "+pair.title);
        need(has(ctx,"Mix their usual") && has(ctx,"Tasting book"),"Show the first note right away");shot("mixthanks");
        server(p->{
            var profile=CozyProfileManager.get(p);
            need(profile.diary.discoveries.contains("usual:"+guest) && profile.diary.count("served")==1 && profile.petals>=65,
                "Usual recorded and bonus credited");
            need(p.getInventory().countItem(Recipes.DRINK)==0,"Guest took a glass");
        });
        pick("Index");pick("Cookbook");pick("Tasting book");pick("The usuals");shot("mixregulars");
        pick("★ "+Visitor.NAMES.get(guest));shot("mixreply");
        pick("Mix their usual");pick("Review");
        server(p->{
            var bar=Cookbook.near(p,"brew");
            while(bar!=null){
                p.level().setBlockAndUpdate(bar.pos(),Blocks.AIR.defaultBlockState());
                bar=Cookbook.near(p,"brew");
            }
        });
        pick("Make blend");shot("mixgone");
        server(p->need(p.getInventory().countItem(Recipes.DRINK)==0 && CozyProfileManager.get(p).diary.count("brew_made")==1,
            "Recheck missing machine"));
        System.out.println("Served "+Visitor.NAMES.get(guest)+" their usual and checked the visit note");
    }

    private void tastingBook(){
        server(p->{
            setup(p);
            p.setGameMode(GameType.CREATIVE);
            p.getInventory().clearContent();
        });
        pick("Cookbook");pick("Tasting book");
        shot("mixalbum");
        for(var pair:Pair.values()){
            pick(pair.flavors());
            if(pair.ordinal()==0)shot("mixhint");
            pick("Try this pairing");
            active("Review",true);
            if(pair.ordinal()==0)key(InputConstants.KEY_F);
            pick("Review");pick("Make blend");
            server(p->{
                var profile=CozyProfileManager.get(p);
                var stamps=profile.diary.discoveries.stream().filter(s->s.startsWith("first-blend:")).count();
                need(stamps==1+pair.ordinal() && p.getInventory().countItem(Recipes.DRINK)==stamps,"Stamp "+pair.title);
                need(profile.unlockedTitles.contains("blend_artist")==(stamps==15),"Wait until last glass for Blend Artist");
                need(profile.diary.recipes.isEmpty(),"Collecting leaves private slots free");
            });
            pick("Tasting book");
        }
        shot("mixcomplete");
        for(var pair:Pair.values()){
            pick("★ "+pair.title);
            shot("mixstory"+pair.ordinal());
            need(has(ctx,"My first glass") && has(ctx,"Remix") &&
                has(ctx,"House recipe")==(pair.ordinal()==0),"House and personal versions of "+pair.title);
            if(pair.ordinal()==0){
                resize(320,200);shot("mixstorytiny");restore();
                pick("House recipe");pick("Edit blend");shot("mixoriginal");
                pick("< Back");pick("< Back");
                pick("Remix");shot("mixremix");
                pick("< Back");
            }
            pick("< Back");
        }
        System.out.println("Opened all 15 illustrated tasting cards and earned Blend Artist");
    }

    void run(String name){
        switch(name){
            case "mixing" -> survival();
            case "mixplay" -> gestures();
            case "mixorders" -> orders();
            case "mixbook" -> tastingBook();
            case "mixitems" -> TablewareChecks.exercise(ctx,game);
            default -> throw new AssertionError(name);
        }
    }
}
