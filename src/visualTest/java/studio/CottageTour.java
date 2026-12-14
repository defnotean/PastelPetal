package studio;

import ca.defnotean.pastelpetal.cafe.Recipes;
import ca.defnotean.pastelpetal.cafe.Blend;
import ca.defnotean.pastelpetal.client.journal.JournalScreen;
import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.season.Showground;
import ca.defnotean.pastelpetal.petalborn.Petalborn;
import ca.defnotean.pastelpetal.studio.FurnitureEntity;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.impl.client.gametest.world.TestWorldSaveImpl;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.*;
import static studio.VisualChecks.*;
import static studio.Honeybell.*;

final class CottageTour {
    private static void need(boolean ok,String error){if(!ok)throw new AssertionError(error);}
    private record Shot(String name,double x,double y,double z,float angle,float tilt,int hour,int lens){}
    private final ClientGameTestContext ctx;
    private final TestSingleplayerContext game;
    private CottageTour(ClientGameTestContext ctx,TestSingleplayerContext game){this.ctx=ctx;this.game=game;}
    private ServerPlayer player(){return game.getConnection().getServerPlayer();}
    static TestWorldSaveImpl freshSave(ClientGameTestContext ctx){
        String folder=System.getenv("PETAL_QA_WORLD");
        need(System.getenv("PETAL_QA_DESKTOP")!=null && folder!=null && folder.matches("HoneybellQA[a-f0-9]{32}"),
            "A disposable copy of the exported archive is required");
        var dir=Path.of("saves").resolve(folder).toAbsolutePath().normalize();
        need(Files.isRegularFile(dir.resolve("level.dat")) && !Files.exists(dir.resolve("players"))
            && !Files.exists(dir.resolve("pastelpetal_profiles.json")),"Not a fresh export");
        return new TestWorldSaveImpl(ctx,dir);
    }
    static void run(ClientGameTestContext ctx,boolean tour){
        var save=freshSave(ctx);
        try(var world=save.open()){
            world.getConnection().waitForChunksDownload();
            var visit=new CottageTour(ctx,world);
            ctx.waitTicks(35);
            world.getServer().runOnServer(server->{
                var p=visit.player();
                System.out.println("Fresh cottage guest on "+p.blockPosition()+" / empty "+p.getInventory().isEmpty());
                need(p.blockPosition().distSqr(LANDING)<=1 && p.gameMode.getGameModeForPlayer()==GameType.SURVIVAL &&
                    p.getInventory().isEmpty() && !CozyProfileManager.get(p).kitClaimed,"Fresh survival welcome");
                new Honeybell(p).verify();
            });
            world.getConnection().waitForChunksRender();
            ctx.takeScreenshot("arrival");
            if("cottagestyle".equals(System.getProperty("petal.test")))new CottageLooks(ctx,world).run();
            else if(tour)visit.gallery();else visit.test();
        }
        if(!tour)try(var next=save.open()){
            next.getConnection().waitForChunksDownload();
            ctx.waitTicks(15);
            next.getServer().runOnServer(s->{
                var p=next.getConnection().getServerPlayer();
                var till=(FurnitureEntity)p.level().getBlockEntity(BASE.offset(-5,0,14));
                need(Petalborn.book(p).lanternSong==156 && Petalborn.current(p)==null,"Song lost or unexpected awakening on reload");
                need(till!=null && till.counter().owner.equals(p.getStringUUID()),"Café ownership did not persist");
                need(p.getInventory().countItem(Recipes.BOOK.get("butter_croissant").item())==1,"Breakfast did not persist");
                verifyPorch(p);
            });
        }
        System.out.println("Honeybell Cottage "+(tour?"tour":"survival and reload")+" passed");
    }
    private void gallery(){
        var oldFov=ctx.computeOnClient(mc->mc.options.fov().get());
        var hidden=ctx.computeOnClient(mc->mc.gui.hud.isHidden());
        try{
            ctx.runOnClient(mc->{if(!mc.gui.hud.isHidden())mc.gui.hud.toggle();});
            game.getServer().runOnServer(s->player().setGameMode(GameType.SPECTATOR));
            for(var pose:List.of(
                new Shot("cottagepath",-2,0,-13,7,-4,2400,67),
                new Shot("cottagefront",-.8,0,-5.2f,8,-9,2800,68),
                new Shot("cottagehigh",2,16,-21,9,32,3000,77),
                new Shot("cottagecafe",-5.1,0,9.67,21,6,5200,80),
                new Shot("cottagetill",-6.4,0,11,-11,7,5700,63),
                new Shot("cottageloft",-4.3,5,10.7,19,13,6000,77),
                new Shot("cottagevanity",-4.1,5,14.1,149,11,6200,75),
                new Shot("cottagewishes",-11,0,-6.45,0,10,12100,63),
                new Shot("cottagepond",-5.1,0,-1.5,127,0,6700,65),
                new Shot("cottagestudio",-12.1,0,-8.25f,179,10,6900,78),
                new Shot("cottagegarden",6,0,-5,179,17,7800,68),
                new Shot("cottageswing",4.4,0,-1.2,-10,3,8200,66),
                new Shot("cottagetwilight",6,0,10.35f,0,-7,12290,67),
                new Shot("cottagemovie",6.1,0,13,-1,10,13200,74),
                new Shot("cottagedusk",1,0,-6.6,13,-7,12590,65),
                new Shot("cottagenight",1,0,-6.6,13,-15,17100,69)
            )){
                game.getServer().runOnServer(s->{
                    var p=player();Showground.setTime(p,0,pose.hour);
                    move(p,pose.x,pose.z,pose.y,pose.angle,pose.tilt);
                });
                ctx.runOnClient(mc->mc.options.fov().set(pose.lens));
                ctx.waitTicks(13);game.getConnection().waitForChunksRender();
                ctx.waitTicks(6);ctx.takeScreenshot(pose.name);
            }
        }finally{
            ctx.runOnClient(mc->{
                if(hidden!=mc.gui.hud.isHidden())mc.gui.hud.toggle();
                mc.options.fov().set(oldFov);
            });
        }
    }
    private void go(double x,int y,double z,float turn){
        game.getServer().runOnServer(s->move(player(),x,z,y,turn,18));
        ctx.waitTicks(8);
    }
    private void use(int x,int y,int z,Direction face){
        var pos=BASE.offset(x,y,z);
        ctx.runOnClient(mc->{
            mc.player.getInventory().setSelectedSlot(0);
            var point=Vec3.atCenterOf(pos).relative(face,.48);
            need(mc.player.position().distanceToSqr(point)<22,"Out of reach of "+pos);
            mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,new BlockHitResult(point,face,pos,false));
        });
        ctx.waitTicks(7);
    }
    private void close(){
        ctx.runOnClient(mc->mc.gui.screen().onClose());
        ctx.waitFor(mc->mc.gui.screen()==null,60);
        ctx.waitTicks(3);
    }
    private static void verifyPorch(ServerPlayer p){
        var recipe=Blend.Pair.MEADOW.house.design("milk","plain","glass");
        var inventory=p.getInventory();
        need(inventory.getNonEquipmentItems().stream().anyMatch(stack->recipe.equals(Recipes.Design.read(stack)))
            && inventory.countItem(Recipes.DRINK)==1 && inventory.countItem(Items.BUCKET)==1 &&
            inventory.countItem(ModItems.STRAWBERRY)==7 && inventory.countItem(Items.FERN)==2 &&
            inventory.countItem(Items.GLASS_BOTTLE)==7,"Meadow Kiss with the porch supplies");
        need(CozyProfileManager.get(p).diary.discoveries.contains("first-blend:"+recipe.code()),"A first tasting card");
    }
    private void test(){
        use(-4,1,-10,Direction.NORTH);
        ctx.waitFor(mc->mc.gui.screen()!=null,60);
        ctx.takeScreenshot("guestbook");
        for(int i=2;i<=7;i++){
            ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_PAGEDOWN);
            ctx.waitTicks(4);ctx.takeScreenshot("guestpage"+i);
        }
        close();
        go(-11,0,-6.8,0);
        use(-11,0,-4,Direction.NORTH);
        ctx.waitForScreen(JournalScreen.class);
        for(var title:List.of("Wish lanterns","Blossom","Heart","Butterfly","Star","Release lanterns"))choose(ctx,title);
        ctx.waitFor(mc->mc.gui.screen()==null,60);
        ctx.runOnClient(mc->{
            mc.player.setXRot(6);
            if(!mc.gui.hud.isHidden())mc.gui.hud.toggle();
        });
        ctx.waitTicks(76);ctx.takeScreenshot("cottagefirstwish");
        ctx.runOnClient(mc->{if(mc.gui.hud.isHidden())mc.gui.hud.toggle();});
        // A real client climbs the full stairway. Test no obstruction at the landing.
        go(-2,0,10,0);
        ctx.takeScreenshot("firststep");
        ctx.getInput().holdKey(o->o.keyUp);
        try{ctx.waitTicks(37);}finally{ctx.getInput().releaseKey(o->o.keyUp);}
        ctx.waitTicks(4);
        ctx.takeScreenshot("landing");
        ctx.runOnClient(mc->{
            var where=mc.player.blockPosition().subtract(BASE);
            need(where.getY()==5 && where.getZ()>=14,"Could not reach beds via stairs "+where);
        });
        go(-4,5,13,0);
        use(-4,5,15,Direction.NORTH);
        ctx.waitFor(mc->mc.player.containerMenu instanceof ChestMenu,60);
        ctx.runOnClient(mc->need(mc.player.containerMenu.getSlot(0).getItem().is(ModItems.PASTEL_BUNNY_SPAWN_EGG),"No bedside guest"));
        ctx.takeScreenshot("bedside");close();
        go(-6,5,13,0);
        use(-6,5,14,Direction.NORTH);
        game.getServer().runOnServer(s->need(player().getRespawnConfig()!=null,"Bed could not set respawn"));
        go(-8,0,12.5,0);
        use(-9,0,14,Direction.NORTH);
        ctx.waitFor(mc->mc.player.containerMenu instanceof ChestMenu,60);ctx.takeScreenshot("firstfridge");
        var groceries=Map.of(0,Items.WHEAT,1,Items.EGG,4,ModItems.STRAWBERRY,9,Items.GLASS_BOTTLE,10,Items.MILK_BUCKET,14,Items.FERN);
        for(int slot:List.of(0,1,4,9,10,14)){
            ctx.runOnClient(mc->{
                var menu=mc.player.containerMenu;
                need(menu.getSlot(slot).getItem().is(groceries.get(slot)),"No pantry supplies");
                mc.gameMode.handleContainerInput(menu.containerId,slot,0,ContainerInput.QUICK_MOVE,mc.player);
            });
            ctx.waitTicks(4);
        }
        close();
        use(-8,0,14,Direction.NORTH);ctx.waitForScreen(JournalScreen.class);
        choose(ctx,"Butter Croissant");choose(ctx,"Bake one");ctx.waitTicks(5);ctx.takeScreenshot("firstbatch");
        close();
        game.getServer().runOnServer(s->{
            var inventory=player().getInventory();
            need(inventory.countItem(Recipes.BOOK.get("butter_croissant").item())==1 &&
                inventory.countItem(Items.WHEAT)==6 && inventory.countItem(Items.EGG)==7,"Breakfast order not filled");
        });
        go(-5,0,12,0);
        use(-5,0,14,Direction.NORTH);
        ctx.waitForScreen(JournalScreen.class);
        choose(ctx,"Start café");ctx.takeScreenshot("mycafe");close();
        go(-1,0,5.1,0);
        ctx.runOnClient(mc->mc.player.setXRot(2));
        ctx.waitTicks(8);
        ctx.takeScreenshot("porchbar");
        use(-1,1,8,Direction.NORTH);ctx.waitForScreen(JournalScreen.class);
        choose(ctx,"Mixing counter");
        for(var pick:List.of("Strawberry","Matcha","Strawberry","Matcha"))choose(ctx,pick);
        ctx.waitTicks(15);ctx.takeScreenshot("porchdrink");
        choose(ctx,"Review");choose(ctx,"Make blend");ctx.takeScreenshot("porchcard");
        close();
        game.getServer().runOnServer(s->verifyPorch(player()));
        System.out.println("Made Meadow Kiss at the porch bar with ingredients from the mint fridge");
        go(-11.5,0,-12,180);
        use(-11,1,-14,Direction.SOUTH);
        ctx.waitForScreen(JournalScreen.class);ctx.takeScreenshot("mystudio");close();
        go(6,0,16,0);
        use(6,0,18,Direction.NORTH);
        ctx.waitForScreen(JournalScreen.class);ctx.takeScreenshot("mycinema");close();
        System.out.println("Checked the lectern, Wishing Pool, stairs, supplies, pastry, till, press and movie console");
    }
}
