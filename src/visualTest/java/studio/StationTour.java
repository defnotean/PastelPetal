package studio;

import ca.defnotean.pastelpetal.cafe.Blend;
import ca.defnotean.pastelpetal.cafe.Recipes;
import ca.defnotean.pastelpetal.cafe.TastingBook;
import ca.defnotean.pastelpetal.cafe.Visitor;
import net.minecraft.network.chat.Component;
import ca.defnotean.pastelpetal.client.journal.JournalScreen;
import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.petalborn.Petalborn;
import ca.defnotean.pastelpetal.season.Showground;
import ca.defnotean.pastelpetal.studio.FurnitureEntity;
import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.impl.client.gametest.world.TestWorldSaveImpl;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.phys.*;
import static studio.VisualChecks.choose;
import static studio.Starling.*;

/** Reload a sanitized export. Use normal player interactions to take supplies, mix and play. */
final class StationTour {
    private final ClientGameTestContext ctx;
    private final TestSingleplayerContext game;
    private StationTour(ClientGameTestContext ctx,TestSingleplayerContext game){this.ctx=ctx;this.game=game;}
    private ServerPlayer player(){return game.getConnection().getServerPlayer();}
    static TestWorldSaveImpl fresh(ClientGameTestContext ctx){
        String folder=System.getenv("PETAL_QA_WORLD");
        need(System.getenv("PETAL_QA_DESKTOP")!=null && folder!=null && folder.matches("StarlingQA[a-f0-9]{32}"),
            "A new copy of the station export is required");
        var dir=Path.of("saves").resolve(folder).toAbsolutePath().normalize();
        need(Files.isRegularFile(dir.resolve("level.dat")) && !Files.exists(dir.resolve("players"))
            && !Files.exists(dir.resolve("pastelpetal_profiles.json")),"Not a fresh export");
        return new TestWorldSaveImpl(ctx,dir);
    }
    static void run(ClientGameTestContext ctx,String test){
        var save=fresh(ctx);
        try(var world=save.open()){
            world.getConnection().waitForChunksDownload();
            ctx.waitTicks(32);
            var visit=new StationTour(ctx,world);
            world.getServer().runOnServer(s->{
                var p=visit.player();
                need(p.blockPosition().distSqr(LANDING)<=1 && p.gameMode.getGameModeForPlayer()==GameType.SURVIVAL &&
                    p.getInventory().isEmpty() && !CozyProfileManager.get(p).kitClaimed,"Fresh Survival start");
                new Starling(p).verify();
            });
            world.getConnection().waitForChunksRender();
            visit.readability();
            switch(test){
                case "stationtour" -> visit.gallery();
                case "station" -> visit.route();
                case "stationcards" -> visit.menu();
                case "stationorders" -> visit.guests();
                default -> throw new IllegalArgumentException(test);
            }
        }
        if(!test.equals("stationtour"))try(var game=save.open()){
            game.getConnection().waitForChunksDownload();
            ctx.waitTicks(20);
            game.getServer().runOnServer(s->verifySave(game.getConnection().getServerPlayer(),test));
        }
        System.out.println("Verified exported Starling Station for "+test);
    }
    private record Photo(String code,double x,double y,double z,double tx,double ty,double tz,int lens,int time){}
    private void gallery(){
        var old=ctx.computeOnClient(mc->mc.options.fov().get());
        var hidden=ctx.computeOnClient(mc->mc.gui.hud.isHidden());
        try{
            ctx.runOnClient(mc->{if(!mc.gui.hud.isHidden())mc.gui.hud.toggle();});
            game.getServer().runOnServer(s->player().setGameMode(GameType.SPECTATOR));
            for(var shot:List.of(
                new Photo("arrival",-2,0,-14,-2,3.6,5,70,2400),
                new Photo("clock",3,1,-15,-10,5,0,66,2000),
                new Photo("front",27,5,-6,8,3,7,58,3000),
                new Photo("tracks",25,1,2,9,3,7,64,6600),
                new Photo("above",16,24,-27,-1,2,1,63,3200),
                new Photo("cabin",-11,2,8,-1,3.3,8,72,3300),
                new Photo("driver",8,2,8,13,3,8,72,3900),
                new Photo("home",-9,0,-3.6,-13,1.5,-5,75,4500),
                new Photo("counter",-6,2,6.25,-6,3.3,10,75,5200),
                new Photo("deck",4,1,2,-3,2.2,4,75,5100),
                new Photo("lake",1,0,-5,10,1,-7,67,7000),
                new Photo("evening",10,1,-13,0,4,3,66,12100),
                new Photo("sunset",24,5,-7,5,3,6,57,12400),
                new Photo("lasttrain",-2,0,-13,-2,4.2,4,67,13000),
                new Photo("dinner",11,2,7,0,3.1,9,69,15500),
                new Photo("midnight",12,16,-20,1,3,2,71,16100)
            )){
                double dx=shot.tx-shot.x,dy=shot.ty-shot.y-1.62,dz=shot.tz-shot.z;
                float yaw=(float)Math.toDegrees(Math.atan2(-dx,dz));
                float tilt=(float)-Math.toDegrees(Math.atan2(dy,Math.hypot(dx,dz)));
                game.getServer().runOnServer(s->{
                    Showground.setTime(player(),0,shot.time);
                    move(player(),shot.x,shot.z,shot.y,yaw,tilt);
                });
                ctx.runOnClient(mc->mc.options.fov().set(shot.lens));
                ctx.waitTicks(15);
                game.getConnection().waitForChunksRender();
                ctx.waitTicks(7);ctx.takeScreenshot("rail"+shot.code);
            }
        }finally{
            ctx.runOnClient(mc->{
                if(hidden!=mc.gui.hud.isHidden())mc.gui.hud.toggle();
                mc.options.fov().set(old);
            });
        }
    }

    private void readability(){
        var locations=new ArrayList<>(TICKETS);locations.add(at(-2,2,10));
        var pages=game.getServer().computeOnServer(s->{
            List<String> text=new ArrayList<>();
            for(var pos:locations){
                var lectern=(LecternBlockEntity)player().level().getBlockEntity(pos);
                var book=lectern.getBook().get(DataComponents.WRITTEN_BOOK_CONTENT);
                for(var page:book.pages())text.add(page.raw().getString());
            }
            return text;
        });
        ctx.runOnClient(mc->{
            int n=0;
            for(var page:pages){
                int rows=mc.font.split(Component.literal(page),114).size();
                if(rows>14)System.out.println("Page "+n+" needs "+rows+" lines: "+page.replace("\n"," | "));
                n++;
            }
            need(pages.size()==22,"All ticket pages and directions");
            need(pages.stream().allMatch(p->mc.font.split(Component.literal(p),114).size()<=14),"Printed page overflow");
        });
    }
    private void go(double x,int y,double z,float turn){
        game.getServer().runOnServer(s->move(player(),x,z,y,turn,10));
        ctx.waitTicks(8);
    }
    private void use(BlockPos pos,Direction face){
        ctx.runOnClient(mc->{
            var point=Vec3.atCenterOf(pos).relative(face,.48);
            need(mc.player.position().distanceToSqr(point)<22,"Reach "+pos.subtract(BASE));
            mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,new BlockHitResult(point,face,pos,false));
        });
        ctx.waitTicks(7);
    }
    private void close(){
        ctx.runOnClient(mc->mc.gui.screen().onClose());
        ctx.waitFor(mc->mc.gui.screen()==null,60);
        ctx.waitTicks(3);
    }
    private void pick(String... labels){for(String label:labels)choose(ctx,label);}
    private void read(int n,Direction face){
        var book=TICKETS.get(n);
        use(book,face);
        ctx.waitFor(mc->mc.gui.screen()!=null,60);
        int count=switch(n){case 0->6;case 3->4;default->3;};
        for(int i=0;i<count;i++){
            if(i>0){ctx.getInput().pressKey(InputConstants.KEY_PAGEDOWN);ctx.waitTicks(4);}
            ctx.takeScreenshot("ticket"+n+"page"+i);
        }
        close();
    }
    private void transfer(int slot,Item expected){
        ctx.runOnClient(mc->{
            var menu=mc.player.containerMenu;
            need(menu.getSlot(slot).getItem().is(expected),"Missing "+expected+" in slot "+slot);
            mc.gameMode.handleContainerInput(menu.containerId,slot,0,ContainerInput.QUICK_MOVE,mc.player);
        });
        ctx.waitTicks(3);
    }
    private void supplies(int side,int milk){
        go(AISLE+side*3,2,8,0);
        use(at(AISLE+side*2,2,10),Direction.NORTH);
        ctx.waitFor(mc->mc.player.containerMenu instanceof ChestMenu,60);
        ctx.takeScreenshot("stationfridge");
        var stock=List.of(Items.GLASS_BOTTLE,ModItems.STRAWBERRY,Items.FERN,Items.COCOA_BEANS,
            Items.HONEY_BOTTLE,Items.APPLE,Items.GLOW_BERRIES,Items.SUGAR_CANE,Items.SUGAR,Items.SWEET_BERRIES);
        for(int i=0;i<stock.size();i++)transfer(i,stock.get(i));
        close();
        use(at(AISLE+side*4,2,10),Direction.NORTH);
        ctx.waitFor(mc->mc.player.containerMenu instanceof ChestMenu,60);
        for(int i=0;i<milk;i++)transfer(i,Items.MILK_BUCKET);
        close();
        game.getServer().runOnServer(s->{
            var bag=player().getInventory();
            need(bag.countItem(Items.GLASS_BOTTLE)==32 && bag.countItem(Items.MILK_BUCKET)==milk,
                "Transfer from the two fridges");
        });
    }
    private void machine(int side){
        use(at(AISLE+side*3,3,10),Direction.NORTH);
        ctx.waitForScreen(JournalScreen.class);
    }
    private void mix(int card){
        go(-5,2,8,0);
        machine(-1);
        pick("Mixing counter");
        var pair=POSTCARDS.get(card);
        var mix=pair.house;
        for(int measure=0;measure<4;measure++)pick(measure<mix.parts()?mix.first().label():mix.second().label());
        pick("Base",pair.recipe().choice(1).label(),"Mix",mix.finish().action);
        if(card>=2)pick("Top",pair.recipe().choice(2).label());
        ctx.waitTicks(10);
        ctx.takeScreenshot("orderticket"+card);
        pick("Review","Make blend");
        ctx.takeScreenshot("solvedticket"+card);
        close();
        game.getServer().runOnServer(s->{
            var recipe=mix.design(pair.base,card>=2?pair.topping:"plain","glass");
            need(player().getInventory().getNonEquipmentItems().stream().anyMatch(stack->recipe.equals(Recipes.Design.read(stack))) &&
                CozyProfileManager.get(player()).diary.discoveries.contains("first-blend:"+recipe.code()),
                "Expected to make "+pair.title);
        });
    }
    private void route(){
        go(AISLE,0,-12,0);
        read(0,Direction.NORTH);
        ctx.getInput().holdKey(o->o.keyUp);
        try{ctx.waitFor(mc->mc.player.getZ()>=BASE.getZ()+7,150);}
        finally{ctx.getInput().releaseKey(o->o.keyUp);}
        ctx.waitTicks(4);
        ctx.runOnClient(mc->need(mc.player.blockPosition().getY()==BASE.getY()+2,"Walk via both flights of steps"));
        supplies(-1,1);mix(0);
        go(-6,0,-4,90);
        ctx.getInput().holdKey(o->o.keyUp);
        try{ctx.waitTicks(16);}finally{ctx.getInput().releaseKey(o->o.keyUp);}
        ctx.waitTicks(3);
        ctx.runOnClient(mc->need(mc.player.blockPosition().getX()<=BASE.getX()-9,"Enter the clock house"));
        read(1,Direction.EAST);mix(1);
        go(10,2,8,-90);read(2,Direction.WEST);mix(2);
        go(4,0,-6,-90);read(3,Direction.WEST);mix(3);
        go(8,0,-4,180);
        ctx.runOnClient(mc->{
            for(int i=0;i<9;i++)if(mc.player.getInventory().getItem(i).isEmpty()){
                mc.player.getInventory().setSelectedSlot(i);return;
            }
            // Move the selected item to the first empty main slot before using the pool.
            var inv=mc.player.inventoryMenu;
            for(int i=9;i<36;i++)if(!inv.getSlot(i).hasItem()){
                mc.gameMode.handleContainerInput(inv.containerId,i,0,ContainerInput.SWAP,mc.player);
                mc.player.getInventory().setSelectedSlot(0);return;
            }
            throw new AssertionError("Expected a spare slot to free one hand");
        });
        ctx.waitTicks(7);
        use(at(8,0,-7),Direction.SOUTH);ctx.waitForScreen(JournalScreen.class);
        pick("Wish lanterns");
        for(var note:SONG)pick(note);
        pick("Release lanterns");
        ctx.waitFor(mc->mc.gui.screen()==null,60);
        ctx.runOnClient(mc->{mc.player.setXRot(-4);if(!mc.gui.hud.isHidden())mc.gui.hud.toggle();});
        ctx.waitTicks(74);
        ctx.takeScreenshot("stationwhistle");
        ctx.runOnClient(mc->{if(mc.gui.hud.isHidden())mc.gui.hud.toggle();});
        go(13,0,-4,0);
        use(at(13,0,-2),Direction.NORTH);
        ctx.waitFor(mc->mc.player.containerMenu instanceof ChestMenu,60);
        ctx.takeScreenshot("stationpicnic");
        transfer(0,ModItems.STAR_COOKIE);close();
        game.getServer().runOnServer(s->verifySave(player(),"station"));
        System.out.println("Tasted all four ticket recipes, released the whistle song and opened the picnic");
    }

    private void menu(){
        int milk=0;
        for(var pair:Blend.Pair.values())milk+=Collections.frequency(pair.recipe().needs(),Items.MILK_BUCKET);
        supplies(1,milk);
        ctx.getInput().pressKey(InputConstants.KEY_J);
        ctx.waitForScreen(JournalScreen.class);
        pick("Cookbook","Tasting book");
        for(var pair:Blend.Pair.values()){
            pick(pair.flavors(),"Try this pairing","Review","Make blend");
            game.getServer().runOnServer(s->{
                var profile=CozyProfileManager.get(player());
                need(profile.diary.discoveries.contains("first-blend:"+pair.recipe().code()) &&
                    player().getInventory().countItem(Recipes.DRINK)==pair.ordinal()+1,"House glass "+pair.title);
            });
            pick("Tasting book");
        }
        ctx.takeScreenshot("stationflight");close();
        game.getServer().runOnServer(s->verifySave(player(),"stationcards"));
        System.out.println("Tasted the entire menu with ingredients from one counter in Survival");
    }
    private void guests(){
        supplies(-1,5);
        go(-7,2,8,0);
        int guest=game.getServer().computeOnServer(s->Math.floorMod(player().getUUID().hashCode(),6));
        for(int i=0;i<6;i++){
            use(at(-8,2,10),Direction.NORTH);
            ctx.waitForScreen(JournalScreen.class);
            if(i==0)pick("Start café");
            var pair=TastingBook.USUALS.get(guest);
            pick("Ring the bell","Mix their usual","Review","Make blend",Visitor.NAMES.get(guest)+"'s order","Serve "+pair.title);
            if(i==0 || i==5)ctx.takeScreenshot("stationorder"+i);
            close();
            int who=guest;
            game.getServer().runOnServer(s->need(CozyProfileManager.get(player()).diary.discoveries.contains("usual:"+who),
                "Serve the right guest "+Visitor.NAMES.get(who)));
            guest=(guest+1)%6;
        }
        game.getServer().runOnServer(s->verifySave(player(),"stationorders"));
        System.out.println("Tasted all six guest orders from a newly claimed drinks-only till");
    }
    private static void verifySave(ServerPlayer p,String test){
        var profile=CozyProfileManager.get(p);
        var inv=p.getInventory();
        var stamps=profile.diary.discoveries.stream().filter(text->text.startsWith("first-blend:")).count();
        need(p.gameMode.getGameModeForPlayer()==GameType.SURVIVAL && !profile.kitClaimed,"No free kits or mode change");
        need(((FurnitureEntity)container(p,4,2,10)).counter().owner.isEmpty(),"Second till still free");
        switch(test){
            case "station" -> {
                need(stamps==4 && inv.countItem(Recipes.DRINK)==4 && inv.countItem(Items.BUCKET)==1 &&
                     inv.countItem(ModItems.STAR_COOKIE)==4 && Petalborn.book(p).lanternSong==216,
                     "All four ticket drinks, returned bucket, picnic and song");
                need(container(p,13,0,-2).getItem(0).isEmpty(),"The four cookies stay with the player");
            }
            case "stationcards" -> {
                need(stamps==15 && profile.unlockedTitles.contains("blend_artist") &&
                     inv.countItem(Recipes.DRINK)==15 && profile.diary.recipes.isEmpty(),"Full tasting book");
                int milk=0,honey=0;
                for(var pair:Blend.Pair.values()){
                    var recipe=pair.recipe();
                    milk+=Collections.frequency(recipe.needs(),Items.MILK_BUCKET);
                    honey+=Collections.frequency(recipe.needs(),Items.HONEY_BOTTLE);
                    need(inv.getNonEquipmentItems().stream().anyMatch(s->recipe.equals(Recipes.Design.read(s))),
                        "Saved drink "+pair.title);
                }
                need(inv.countItem(Items.MILK_BUCKET)==0 && inv.countItem(Items.BUCKET)==milk &&
                    inv.countItem(Items.GLASS_BOTTLE)==32-15+honey,"All containers returned");
                need(container(p,-4,2,10).getItem(0).getCount()==32 && container(p,-6,2,10).getItem(0).is(Items.MILK_BUCKET),
                    "Other counter still stocked");
            }
            case "stationorders" -> {
                need(stamps==6 && profile.unlockedTitles.contains("house_barista") &&
                    profile.diary.count("served")==6 && inv.countItem(Recipes.DRINK)==0,
                    "All regulars served");
                need(((FurnitureEntity)container(p,-8,2,10)).counter().owner.equals(p.getStringUUID()),"Till ownership");
            }
            default -> throw new AssertionError(test);
        }
        System.out.println("Verified Survival station save "+test);
    }

    /** Each client claims a different till and pays for a distinct glass from their own supplies. */
    static void prepareForTwo(ClientGameTestContext ctx,boolean host){
        var visit=new StationTour(ctx,null);
        int side=host?-1:1;
        ctx.waitFor(mc->mc.player.blockPosition().equals(at(AISLE+3*side,2,8)) &&
            mc.level.getBlockEntity(at(AISLE+6*side,2,10)) instanceof FurnitureEntity,180);
        ctx.waitTicks(12);
        visit.use(at(AISLE+6*side,2,10),Direction.NORTH);
        ctx.waitForScreen(JournalScreen.class);
        visit.pick("Start café");
        ctx.takeScreenshot("stationown");visit.close();
        visit.use(at(AISLE+2*side,2,10),Direction.NORTH);
        ctx.waitFor(mc->mc.player.containerMenu instanceof ChestMenu,120);
        visit.transfer(0,Items.GLASS_BOTTLE);
        if(host){
            visit.transfer(4,Items.HONEY_BOTTLE);
            visit.transfer(7,Items.SUGAR_CANE);
            visit.transfer(6,Items.GLOW_BERRIES);
        }else visit.transfer(3,Items.COCOA_BEANS);
        visit.close();
        visit.machine(side);
        if(host)visit.pick("Flavor","Honey","Base","Tea","Topping","Star sugar","Cup","Matcha mug");
        else visit.pick("Flavor","Mocha","Base","Coffee","Cup","Moon cup");
        visit.pick("Ingredients","Mix drink");
        ctx.takeScreenshot("stationpartner");
        visit.close();
        ctx.waitFor(mc->mc.player.getInventory().countItem(Recipes.DRINK)==1,160);
        ctx.runOnClient(mc->{
            for(int i=0;i<9;i++)if(mc.player.getInventory().getItem(i).is(Recipes.DRINK)){
                mc.player.getInventory().setSelectedSlot(i);return;
            }
            throw new AssertionError("Expected the glass in a free hotbar slot");
        });
        ctx.waitTicks(10);
    }
    static void verifyTwo(TestServerContext server){
        server.runOnServer(s->{
            for(String name:List.of("Fern","Poppy")){
                int side=name.equals("Fern")?-1:1;
                var p=Objects.requireNonNull(s.getPlayerList().getPlayerByName(name));
                var till=(FurnitureEntity)container(p,AISLE+6*side,2,10);
                need(till.counter().owner.equals(p.getStringUUID()),"Claim separate counters "+name);
                need(p.gameMode.getGameModeForPlayer()==GameType.SURVIVAL &&
                    p.getInventory().countItem(Items.GLASS_BOTTLE)==(side<0?32:31) &&
                    p.getInventory().countItem(Recipes.DRINK)==1 &&
                    CozyProfileManager.get(p).diary.count("cooked")==1,"Payment and shared serving for "+name);
                if(side<0)need(p.getInventory().countItem(Items.HONEY_BOTTLE)==15 &&
                    p.getInventory().countItem(Items.GLOW_BERRIES)==23 &&
                    p.getInventory().countItem(Items.SUGAR_CANE)==19,"Honey, berries and tea");
                else need(p.getInventory().countItem(Items.COCOA_BEANS)==30,"Two cocoa beans");
            }
        });
    }
}
