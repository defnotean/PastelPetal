package studio;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import ca.defnotean.pastelpetal.client.journal.JournalScreen;
import ca.defnotean.pastelpetal.client.journal.AlbumChecks;
import ca.defnotean.pastelpetal.client.journal.SketchChecks;
import ca.defnotean.pastelpetal.client.journal.ScrapbookChecks;
import ca.defnotean.pastelpetal.client.journal.LensChecks;
import ca.defnotean.pastelpetal.client.journal.QuiltChecks;
import ca.defnotean.pastelpetal.client.journal.ControlChecks;
import net.minecraft.client.CameraType;
import com.mojang.blaze3d.platform.InputConstants;
import ca.defnotean.pastelpetal.journal.Journal;
import net.minecraft.client.gui.components.Button;
import ca.defnotean.pastelpetal.studio.*;
import ca.defnotean.pastelpetal.social.MockCircle;
import ca.defnotean.pastelpetal.season.*;
import ca.defnotean.pastelpetal.nature.*;
import ca.defnotean.pastelpetal.collection.CardBook;
import ca.defnotean.pastelpetal.fashion.*;
import ca.defnotean.pastelpetal.entity.CuddleChecks;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;

public class VisualChecks implements FabricClientGameTest {
    static void click(ClientGameTestContext ctx,String label) {
        ctx.clickScreenButton(label);
        ctx.waitTicks(7);
    }

    static boolean has(ClientGameTestContext ctx,String label) {
        return ctx.computeOnClient(mc -> mc.gui.screen().children().stream().anyMatch(
            child -> child instanceof Button b && b.getMessage().getString().equals(label)));
    }

    static void choose(ClientGameTestContext ctx,String label) {
        for(int i=0;i<25 && !has(ctx,label) && has(ctx,"<");i++) click(ctx,"<");
        for(int i=0;i<25 && !has(ctx,label) && has(ctx,">");i++) click(ctx,">");
        click(ctx,label);
    }

    static void caption(ClientGameTestContext ctx,String text){
        ctx.runOnClient(mc->mc.gui.screen().children().stream()
            .filter(net.minecraft.client.gui.components.EditBox.class::isInstance)
            .map(net.minecraft.client.gui.components.EditBox.class::cast)
            .findFirst().orElseThrow().setValue(text));
        ctx.waitTicks(3);
    }
    static void search(ClientGameTestContext ctx,String text){
        ctx.runOnClient(mc -> {
            var box=mc.gui.screen().children().stream()
                .filter(x->x instanceof net.minecraft.client.gui.components.EditBox)
                .map(x->(net.minecraft.client.gui.components.EditBox)x).findFirst().orElseThrow();
            if(!box.isFocused())throw new AssertionError("Search field did not receive focus");
            box.setValue(text);
        });
        ctx.getInput().pressKey(InputConstants.KEY_RETURN);ctx.waitTicks(8);
    }

    static void fashion(ClientGameTestContext ctx) {
        click(ctx,"Wardrobe");
        click(ctx,"Collections");
        for (int i=0; i<8; i++) {
            choose(ctx,Journal.THEMES[i]);
            ctx.takeScreenshot("fashion"+i);
        }
        click(ctx,"< Back");
        choose(ctx,"Saved outfits");
        ctx.runOnClient(mc -> mc.gui.screen().children().stream()
            .filter(x -> x instanceof net.minecraft.client.gui.components.EditBox).forEach(
                x -> ((net.minecraft.client.gui.components.EditBox)x).setValue("Afternoon tea")));
        click(ctx,"Save this outfit");
        if(!has(ctx,"Afternoon tea")) throw new AssertionError("Named outfit was not saved");
        ctx.takeScreenshot("hangers");
        ctx.runOnClient(mc -> mc.gui.screen().onClose());
        ctx.waitTicks(12);
        ctx.takeScreenshot("nails");
    }
    static void gallery(net.minecraft.server.level.ServerPlayer p,int room) {
        var level=p.level();
        var origin=p.blockPosition();
        var player=Vec3.atBottomCenterOf(origin);
        p.teleportTo(level,player.x,player.y,player.z,java.util.Set.of(),0f,13f,false);
        for(int x=-6;x<=6;x++)for(int z=-2;z<=9;z++) {
            level.setBlockAndUpdate(origin.offset(x,-1,z),Blocks.BIRCH_PLANKS.defaultBlockState());
            for(int y=0;y<5;y++)level.setBlockAndUpdate(origin.offset(x,y,z),z==9 ?
                Blocks.SMOOTH_QUARTZ.defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
        String[][] rooms={
            {"monstera","canopy_bed","reading_lamp","dresser","armoire","vanity_table","flower_basket"},
            {"fridge","kitchen_sink","baking_station","kitchen_counter","espresso_machine","display_case","cafe_register"},
            {"fireplace","sofa_left","sofa_middle","sofa_right","gaming_desk","aquarium","bookcase"},
            {"mailbox","garden_swing","rose_trellis","fountain","flower_arch","greenhouse","monstera"}
        };
        for(int i=0;i<7;i++) {
            var t=Workshop.get(rooms[room][i]);
            var state=t.block().defaultBlockState();
            if(state.hasProperty(ca.defnotean.pastelpetal.block.PastelColor.COLOR))state=state.setValue(ca.defnotean.pastelpetal.block.PastelColor.COLOR,ca.defnotean.pastelpetal.block.PastelColor.byIndex(room==1?2:room==2?1:room==3?3:0));
            if(state.hasProperty(BlockStateProperties.OPEN))state=state.setValue(BlockStateProperties.OPEN,true);
            var at=origin.offset(3-i,0,5);
            if(state.getBlock() instanceof net.minecraft.world.level.block.BedBlock) {
                state=state.setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH);
                level.setBlock(at,state,2);
                t.block().setPlacedBy(level,at,state,p,new ItemStack(t.item()));
            } else {
                if(t.id().equals("espresso_machine")||t.id().equals("display_case")){
                    level.setBlockAndUpdate(at,Workshop.get("kitchen_counter").block().defaultBlockState());at=at.above();
                }
                level.setBlockAndUpdate(at,state);
            }
        }
        for(var drop:level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(origin).inflate(8)))drop.discard();
        for(int x=-4;x<=4;x++)for(int y=0;y<4;y++)level.setBlockAndUpdate(origin.offset(x,y,8),
            Workshop.get(y==0?"wainscot":room==1?"ceramic_tile":"meadow_paper").block().defaultBlockState());
        if(room==0) {
            for(int i=0;i<3;i++)level.setBlockAndUpdate(origin.offset(-i,0,3),Workshop.get("gingham_rug").block().defaultBlockState());
            level.setBlockAndUpdate(origin.offset(1,0,3),Workshop.get("pet_bed").block().defaultBlockState());
        }
        if(room==1||room==2){
            var at=origin.offset(0,0,3);
            var table=Workshop.get(room==1?"dining_table":"coffee_table").block().defaultBlockState();
            level.setBlockAndUpdate(at,table);
            var decor=new net.minecraft.world.item.Item[]{Items.APPLE,Items.CAKE,Items.POPPY,Items.BOOK};
            for(int i=0;i<4;i++){
                var point=new Vec3(at.getX()+.25+(i%2)*.5,at.getY()+.8,at.getZ()+.25+(i/2)*.5);
                table.useItemOn(new ItemStack(decor[i]),level,p,net.minecraft.world.InteractionHand.MAIN_HAND,
                    new BlockHitResult(point,Direction.UP,at,false));
            }
            var entity=(FurnitureEntity)level.getBlockEntity(at);
            if(entity==null || entity.getItem(3).isEmpty())throw new AssertionError("Missing table items");
        }
    }
    public void runTest(ClientGameTestContext ctx) {
        scenario(ctx);
        System.out.println("Completed client scenario ["+System.getProperty("petal.test","core")+"]");
    }
    private void scenario(ClientGameTestContext ctx) {
        String archive=System.getProperty("petal.archive");
        if(archive!=null){
            var paths=net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("pastelpetal").orElseThrow().getOrigin().getPaths();
            if(paths.size()!=1 || !paths.getFirst().toAbsolutePath().equals(java.nio.file.Path.of(archive)))
                throw new AssertionError("Expected the packaged mod, got "+paths);
            System.out.println("Verified packaged client origin "+paths.getFirst().getFileName());
        }
        if ("pairhost".equals(System.getProperty("petal.test")) || "pairguest".equals(System.getProperty("petal.test"))) {
            PairedChecks.run(ctx);
            return;
        }
        if("cottagetiming".equals(System.getProperty("petal.test"))){CottageTiming.run(ctx);return;}
        if("cottagehomecoming".equals(System.getProperty("petal.test"))){HomecomingChecks.run(ctx);return;}
        if("cottagebuild".equals(System.getProperty("petal.test"))){Honeybell.generate(ctx);return;}
        if("stationbuild".equals(System.getProperty("petal.test"))){Starling.generate(ctx);return;}
        if(System.getProperty("petal.test","").startsWith("station")){
            StationTour.run(ctx,System.getProperty("petal.test"));return;
        }
        if(java.util.List.of("cottagestyle","cottagetour","cottage").contains(System.getProperty("petal.test",""))){
            CottageTour.run(ctx,!"cottage".equals(System.getProperty("petal.test")));return;
        }
        var builder=ctx.worldBuilder();
        boolean wild="wildstart".equals(System.getProperty("petal.test"));
        if(wild)builder.setUseConsistentSettings(false).adjustSettings(ca.defnotean.pastelpetal.client.journal.WildStart::settings);
        boolean survival="firstday".equals(System.getProperty("petal.test"));
        if(survival)builder.adjustSettings(state->state.setGameMode(
            net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode.SURVIVAL));
        try (var game = builder.create()) {
            game.getConnection().waitForChunksDownload();
            ctx.waitTicks(20);
            ctx.takeScreenshot("baseline");
            ctx.getInput().pressKey(InputConstants.KEY_J);
            ctx.waitForScreen(JournalScreen.class);
            ctx.waitTicks(8);
            ctx.takeScreenshot("index");
            ca.defnotean.pastelpetal.client.journal.PaletteChecks.check();
            if(System.getProperty("petal.test","").startsWith("mix")){
                new MixingScenes(ctx,game).run(System.getProperty("petal.test"));return;
            }
            if(System.getProperty("petal.test","").startsWith("origin")){
                new OriginScenes(ctx,game).run(System.getProperty("petal.test"));return;
            }
            if(survival){new FirstDayChecks(ctx,game).run();return;}
            if(wild){ca.defnotean.pastelpetal.client.journal.WildStart.run(ctx,game);return;}
            if("walks".equals(System.getProperty("petal.test"))){
                choose(ctx,"Memories");choose(ctx,"Photo walks");ctx.takeScreenshot("walkintro");
                choose(ctx,"Open camera");
                ca.defnotean.pastelpetal.client.journal.WalkChecks.run(ctx,game);
                return;
            }
            if("preview".equals(System.getProperty("petal.test"))){
                ctx.runOnClient(ca.defnotean.pastelpetal.client.journal.PreviewChecks::check);
                click(ctx,"Home");click(ctx,"Interiors");click(ctx,"Bedroom");choose(ctx,"Bedside Tea Lamp");
                ctx.takeScreenshot("lampmini");
                click(ctx,"3D view");ctx.takeScreenshot("lamp3d");
                click(ctx,"On");click(ctx,"Mint");ctx.takeScreenshot("lampon");
                click(ctx,"Tilt");click(ctx,"Turn >");ctx.takeScreenshot("lamptilt");
                ctx.runOnClient(mc->mc.gui.screen().resize(320,200));ctx.waitTicks(5);
                click(ctx,"Peach");ctx.takeScreenshot("tinyinspect");
                ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);ctx.waitTicks(4);
                if(!has(ctx,"3D view"))throw new AssertionError("Could not return from the preview");
                ctx.runOnClient(mc->mc.gui.screen().resize(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight()));
                click(ctx,"< Back");choose(ctx,"Rosewater Canopy");click(ctx,"3D view");
                ctx.takeScreenshot("bedpreview");
                if(has(ctx,"Sakura"))throw new AssertionError("Bed shows unavailable colors");
                click(ctx,"Done");
                for(String id:new String[]{"garden_swing","espresso_machine","gaming_desk","meadow_paper","neon_heart","kitchen_sink","sofa_left"}){
                    game.getServer().runOnServer(s->ca.defnotean.pastelpetal.journal.Desk.open(game.getConnection().getServerPlayer(),
                        d->Catalogue.detail(d,Workshop.get(id))));
                    ctx.waitTicks(5);click(ctx,"3D view");click(ctx,"Lavender");
                    if(has(ctx,"On"))click(ctx,"On");
                    ctx.takeScreenshot("view"+id);
                    for(int i=0;i<4;i++){ctx.getInput().pressKey(InputConstants.KEY_RIGHT);ctx.waitTicks(2);}
                    ctx.takeScreenshot("reverse"+id);click(ctx,"Done");
                }
                click(ctx,"Index");click(ctx,"Cookbook");choose(ctx,"Cake studio");
                choose(ctx,"Decoration");choose(ctx,"Birthday candles");choose(ctx,"Topping");choose(ctx,"Cherries");
                choose(ctx,"Icing");choose(ctx,"Violet");click(ctx,"3D view");
                ctx.takeScreenshot("cake3d");click(ctx,"Tilt");ctx.takeScreenshot("cakehigh");click(ctx,"Done");
                choose(ctx,"Ingredients");caption(ctx,"For Ada");click(ctx,"3D view");click(ctx,"Done");
                if(!ctx.computeOnClient(mc->mc.gui.screen().children().stream().anyMatch(x->x instanceof
                    net.minecraft.client.gui.components.EditBox b && b.getValue().equals("For Ada"))))throw new AssertionError("Lost dedication");
                click(ctx,"Index");click(ctx,"Cookbook");choose(ctx,"Drink studio");
                choose(ctx,"Topping");choose(ctx,"Boba pearls");click(ctx,"3D view");ctx.takeScreenshot("drink3d");click(ctx,"Done");
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    if(!p.getInventory().isEmpty() || ca.defnotean.pastelpetal.gameplay.CozyProfileManager.get(p).petals!=50)
                        throw new AssertionError("Preview charged player");
                    ca.defnotean.pastelpetal.journal.Desk.open(p,d->d.page("Test",Perfumery.art(23),"Perfume","Bottle","Try"));
                });
                ctx.waitTicks(6);click(ctx,"3D view");ctx.takeScreenshot("perfume3d");click(ctx,"Done");
                return;
            }
            if("tableware".equals(System.getProperty("petal.test"))){
                TablewareChecks.exercise(ctx,game);
                return;
            }
            if("meadow".equals(System.getProperty("petal.test"))){
                FieldScenes.check(ctx,game);
                return;
            }
            if("reading".equals(System.getProperty("petal.test"))){
                ReadingChecks.read(ctx,game);
                return;
            }
            if("controls".equals(System.getProperty("petal.test"))){
                choose(ctx,"Settings");choose(ctx,"Controls");
                ControlChecks.exercise(ctx);
                return;
            }
            if("table".equals(System.getProperty("petal.test"))){
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    gallery(p,0);
                    p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                });
                ctx.waitTicks(8);
                choose(ctx,"Calendar");choose(ctx,"All festivals");
                for(var f:Festival.ALL){
                    choose(ctx,f.title);
                    choose(ctx,"Play in journal");
                    if(f==Festival.BLOSSOM){
                        click(ctx,"End");ctx.takeScreenshot("tableconfirm");
                        click(ctx,"Keep playing");click(ctx,"Calendar");
                        choose(ctx,"Open game board");
                        click(ctx,"x");ctx.waitTicks(12);
                        if(ctx.computeOnClient(mc->mc.gui.screen()!=null))throw new AssertionError("Reopened a closed board");
                        ctx.getInput().pressKey(InputConstants.KEY_J);
                        ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(6);
                        choose(ctx,"Calendar");choose(ctx,"Open game board");
                    }
                    ca.defnotean.pastelpetal.client.journal.TableChecks.play(ctx,f);
                    if(f==Festival.BALL){
                        click(ctx,"Play solo again");click(ctx,"End");click(ctx,"End game");
                        if(has(ctx,"Open game board"))throw new AssertionError("Did not release game");
                        choose(ctx,"All festivals");
                    }else if(f==Festival.LANTERNS){
                        click(ctx,"Rewards");choose(ctx,"All festivals");
                    }else click(ctx,"All festivals");
                }
                ctx.takeScreenshot("allstamps");
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    if(FestivalGames.playing(p) || ca.defnotean.pastelpetal.social.Social.diary(p).count("festival_games")!=8)
                        throw new AssertionError("Finished all eight rounds");
                });
                return;
            }
            if("viewfinder".equals(System.getProperty("petal.test"))){
                var original=ctx.computeOnClient(mc->mc.options.getCameraType());
                var originalHud=ctx.computeOnClient(mc->mc.gui.hud.isHidden());
                try{
                    game.getServer().runOnServer(s->{
                        var p=game.getConnection().getServerPlayer();
                        new FurnishedRooms(p,p.blockPosition(),1).scene(1);
                    });
                    ctx.waitTicks(14);game.getConnection().waitForChunksRender();ctx.waitTicks(8);
                    int count=ctx.computeOnClient(SketchChecks::saved);
                    ctx.runOnClient(LensChecks::snapshot);
                    choose(ctx,"Memories");choose(ctx,"Open camera");click(ctx,"Viewfinder");
                    ctx.runOnClient(mc->{LensChecks.lens(mc,CameraType.FIRST_PERSON);LensChecks.aim(mc);});
                    ctx.waitTicks(10);ctx.takeScreenshot("lensscene");
                    ctx.runOnClient(LensChecks::wheel);ctx.waitTicks(4);ctx.runOnClient(mc->LensChecks.zoom(mc,2));
                    ctx.getInput().pressKey(InputConstants.KEY_EQUALS);ctx.waitTicks(4);ctx.runOnClient(mc->LensChecks.zoom(mc,3));
                    click(ctx,"Zoom 3x");ctx.runOnClient(mc->LensChecks.zoom(mc,4));ctx.takeScreenshot("closefocus");
                    click(ctx,"Zoom 4x");ctx.runOnClient(mc->LensChecks.zoom(mc,1));
                    click(ctx,"Selfie");ctx.runOnClient(mc->LensChecks.lens(mc,CameraType.THIRD_PERSON_FRONT));
                    ctx.takeScreenshot("lensselfie");
                    click(ctx,"Behind");ctx.runOnClient(mc->LensChecks.lens(mc,CameraType.THIRD_PERSON_BACK));
                    ctx.takeScreenshot("lensbehind");
                    ctx.runOnClient(mc->mc.gui.screen().resize(320,200));ctx.waitTicks(5);ctx.takeScreenshot("tinylens");
                    ctx.runOnClient(mc->mc.gui.screen().resize(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight()));
                    click(ctx,"Back");ctx.runOnClient(LensChecks::restored);
                    ctx.runOnClient(mc->{
                        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                        if(!mc.gui.hud.isHidden())mc.gui.hud.toggle();
                        LensChecks.snapshot(mc);
                    });
                    click(ctx,"Viewfinder");click(ctx,"Scene");click(ctx,"Timer off");click(ctx,"Take photo");
                    ctx.getInput().pressKey(ControlChecks.cameraKey());ctx.waitTicks(7);
                    ctx.runOnClient(mc->{
                        LensChecks.restored(mc);
                        if(mc.gui.screen()!=null || SketchChecks.saved(mc)!=count)throw new AssertionError("Timer cancellation");
                        mc.gui.hud.toggle();LensChecks.snapshot(mc);
                    });
                    ctx.getInput().pressKey(ControlChecks.cameraKey());ctx.waitTicks(9);
                    click(ctx,"Viewfinder");click(ctx,"Timer 3s");click(ctx,"Timer 5s");click(ctx,"Timer 10s");
                    ctx.runOnClient(LensChecks::aim);
                    click(ctx,"Zoom 1x");ctx.runOnClient(mc->LensChecks.zoom(mc,2));
                    ctx.waitTicks(8);ctx.takeScreenshot("throughlens");click(ctx,"Grid");ctx.takeScreenshot("withoutgrid");
                    click(ctx,"Grid");click(ctx,"Take photo");ctx.waitTicks(20);
                    ctx.waitForScreen(ca.defnotean.pastelpetal.client.journal.CameraScreen.class);
                    ctx.runOnClient(LensChecks::restored);ctx.takeScreenshot("lensprint");
                    click(ctx,"Keep privately");ctx.runOnClient(LensChecks::saved);
                }finally{
                    ctx.runOnClient(mc->{
                        mc.options.setCameraType(original);
                        if(mc.gui.hud.isHidden()!=originalHud)mc.gui.hud.toggle();
                    });
                }
                return;
            }
            if("scrapbook".equals(System.getProperty("petal.test"))){
                ctx.runOnClient(ScrapbookChecks::seed);
                choose(ctx,"Memories");choose(ctx,"My scrapbook");ctx.waitTicks(12);ctx.takeScreenshot("newbook");
                click(ctx,"New page");caption(ctx,"The last berry");
                ctx.runOnClient(mc->ScrapbookChecks.note(mc,ScrapbookChecks.NOTE));
                click(ctx,"Photo 1");ctx.waitTicks(14);ctx.takeScreenshot("scrapalbum");
                click(ctx,"Favorites");ctx.waitTicks(10);click(ctx,"Pick picture 1");
                click(ctx,"Photo 2");click(ctx,"Next");click(ctx,"Previous");ctx.waitTicks(15);
                click(ctx,"Pick picture 2");click(ctx,"Paper  ·  Strawberry Milk");click(ctx,"Sticker  ·  None");
                ctx.takeScreenshot("scrapstamps");click(ctx,"Daisy");ctx.takeScreenshot("scrapedit");
                click(ctx,"x");ctx.takeScreenshot("scrapexit");click(ctx,"Keep writing");
                click(ctx,"Save page");ctx.runOnClient(mc->ScrapbookChecks.inspect(mc,"The last berry",false));
                ctx.takeScreenshot("scrapread");
                click(ctx,"Edit");caption(ctx,"Pebble and the rain");
                ctx.runOnClient(mc->mc.gui.screen().keyPressed(new net.minecraft.client.input.KeyEvent(
                    InputConstants.KEY_S,0,InputConstants.MOD_CONTROL,false)));
                ctx.waitTicks(8);ctx.runOnClient(mc->ScrapbookChecks.inspect(mc,"Pebble and the rain",false));
                click(ctx,"Archive");ctx.runOnClient(mc->ScrapbookChecks.inspect(mc,"Pebble and the rain",true));
                click(ctx,"Pages");ctx.takeScreenshot("scraparchive");click(ctx,"Pebble and the rain");click(ctx,"Restore");
                ctx.runOnClient(mc->ScrapbookChecks.inspect(mc,"Pebble and the rain",false));
                click(ctx,"x");ctx.getInput().pressKey(ControlChecks.cameraKey());ctx.waitTicks(8);
                click(ctx,"My scrapbook");ctx.waitTicks(16);ctx.takeScreenshot("scrapreturn");
                click(ctx,"Edit");ctx.runOnClient(mc->mc.gui.screen().resize(320,200));ctx.waitTicks(7);
                ctx.takeScreenshot("tinypage");
                ctx.runOnClient(mc->mc.gui.screen().resize(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight()));
                caption(ctx,"Discard this edit");click(ctx,"Cancel");click(ctx,"Discard changes");
                ctx.runOnClient(mc->ScrapbookChecks.inspect(mc,"Pebble and the rain",false));
                click(ctx,"x");ctx.runOnClient(ScrapbookChecks::manyPages);
                ctx.getInput().pressKey(ControlChecks.cameraKey());ctx.waitTicks(8);
                click(ctx,"My scrapbook");ctx.waitTicks(10);click(ctx,"Pages");ctx.takeScreenshot("scraplist");
                click(ctx,"On the shelf");ctx.waitTicks(12);ctx.takeScreenshot("scrapmissing");
                click(ctx,"Pages");click(ctx,"Next");click(ctx,"Pebble and the rain");
                ctx.getInput().pressKey(InputConstants.KEY_PAGEDOWN);ctx.waitTicks(10);
                click(ctx,"x");ctx.getInput().pressKey(ControlChecks.cameraKey());ctx.waitTicks(8);
                click(ctx,"Private album");ctx.takeScreenshot("scrapfromphoto");click(ctx,"Start a page");ctx.waitTicks(14);
                if(!has(ctx,"Save page"))throw new AssertionError("Start a scrapbook page with a saved picture");
                ctx.takeScreenshot("scrapdraft");
                return;
            }
            if("sketch".equals(System.getProperty("petal.test"))){
                ctx.runOnClient(mc->SketchChecks.exercise());
                int before=ctx.computeOnClient(SketchChecks::saved);
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                    p.getInventory().setItem(0,new ItemStack(Items.PAPER));
                    p.getInventory().setItem(1,new ItemStack(Items.INK_SAC));
                });
                choose(ctx,"Memories");choose(ctx,"Pocket Sketchpad");choose(ctx,"Start drawing");
                ctx.takeScreenshot("blankcanvas");click(ctx,"Patterns");ctx.takeScreenshot("starters");
                click(ctx,"Frog");click(ctx,"Mirror");click(ctx,"Rose");
                ctx.runOnClient(mc->SketchChecks.stroke(mc,17,225,InputConstants.MOUSE_BUTTON_LEFT));
                click(ctx,"Undo");click(ctx,"Redo");click(ctx,"Fill");click(ctx,"Sky");
                ctx.runOnClient(mc->SketchChecks.stroke(mc,0,0,InputConstants.MOUSE_BUTTON_LEFT));
                click(ctx,"Pick");ctx.runOnClient(mc->SketchChecks.stroke(mc,17,17,InputConstants.MOUSE_BUTTON_LEFT));
                click(ctx,"Grid");ctx.takeScreenshot("frogsketch");
                click(ctx,"x");ctx.takeScreenshot("exitdrawing");click(ctx,"Keep drawing");
                click(ctx,"Patterns");click(ctx,"Moth");click(ctx,"Patterns");click(ctx,"Home");
                ctx.runOnClient(mc->mc.gui.screen().keyPressed(new net.minecraft.client.input.KeyEvent(
                    InputConstants.KEY_Z,0,InputConstants.MOD_CONTROL,false)));
                ctx.runOnClient(mc->mc.gui.screen().resize(320,200));
                ctx.waitTicks(5);ctx.takeScreenshot("tinysketch");
                ctx.runOnClient(mc->mc.gui.screen().resize(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight()));
                click(ctx,"Finish");ctx.takeScreenshot("drawnbook");click(ctx,"Back to drawing");
                click(ctx,"Finish");if(ctx.computeOnClient(SketchChecks::saved)!=before)throw new AssertionError("Preview saved without asking");
                caption(ctx,"Moth in the garden");
                click(ctx,"Keep privately");ctx.runOnClient(mc->SketchChecks.matches(mc,before,false));
                click(ctx,"Back to drawing");click(ctx,"Finish");
                if(!has(ctx,"Private album"))throw new AssertionError("Clean sketch marked dirty after preview");
                caption(ctx,"Moth study");
                if(!has(ctx,"Keep privately"))throw new AssertionError("Edited caption skipped save");
                caption(ctx,"Moth in the garden");
                if(!has(ctx,"Private album"))throw new AssertionError("Caption revert lost stored status");
                game.getServer().runOnServer(s->{
                    var inv=game.getConnection().getServerPlayer().getInventory();
                    if(inv.countItem(Items.FILLED_MAP)!=0 || inv.countItem(Items.PAPER)!=1 || inv.countItem(Items.INK_SAC)!=1)
                        throw new AssertionError("Private sketch printed");
                });
                click(ctx,"Print a postcard");ctx.takeScreenshot("sketchpermission");click(ctx,"Share & print");ctx.waitTicks(16);
                game.getServer().runOnServer(s->{
                    var inv=game.getConnection().getServerPlayer().getInventory();
                    if(inv.countItem(Items.FILLED_MAP)!=1 || inv.countItem(Items.PAPER)!=0 || inv.countItem(Items.INK_SAC)!=0)
                        throw new AssertionError("Printed sketch cost");
                });
                click(ctx,"Private album");ctx.takeScreenshot("sketchroll");click(ctx,"Sketch a copy");
                click(ctx,"Mirror");click(ctx,"Rose");
                ctx.runOnClient(mc->{
                    SketchChecks.stroke(mc,17,225,InputConstants.MOUSE_BUTTON_LEFT);
                    SketchChecks.stroke(mc,30,30,InputConstants.MOUSE_BUTTON_MIDDLE);
                    SketchChecks.stroke(mc,17,17,InputConstants.MOUSE_BUTTON_RIGHT);
                    mc.gui.screen().keyPressed(new net.minecraft.client.input.KeyEvent(InputConstants.KEY_RIGHT,0,0,false));
                    mc.gui.screen().keyPressed(new net.minecraft.client.input.KeyEvent(InputConstants.KEY_SPACE,0,0,false));
                });
                ctx.waitTicks(5);ctx.takeScreenshot("sketchcopy");
                click(ctx,"Finish");click(ctx,"Keep privately");ctx.runOnClient(mc->SketchChecks.matches(mc,before,true));
                return;
            }
            if("regulars".equals(System.getProperty("petal.test"))){
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    gallery(p,1);
                    p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                    var at=p.blockPosition();
                    var till=at.offset(-2,0,2);
                    p.level().setBlockAndUpdate(till,Workshop.get("cafe_register").block().defaultBlockState());
                    p.level().setBlockAndUpdate(at.offset(2,0,2),Workshop.get("music_box").block().defaultBlockState());
                    var f=(FurnitureEntity)p.level().getBlockEntity(till);
                    f.counter().owner=p.getStringUUID();
                    p.getInventory().setItem(0,new ItemStack(ca.defnotean.pastelpetal.cafe.Recipes.BOOK.get("butter_croissant").item()));
                    p.getInventory().setItem(1,new ItemStack(Items.PAPER,2));
                });
                choose(ctx,"Cookbook");choose(ctx,"Run a café");choose(ctx,"Open till");choose(ctx,"Ring the bell");
                choose(ctx,"Serve Butter Croissant");choose(ctx,"Regulars");
                ctx.takeScreenshot("firstregular");click(ctx,"< Back");
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    var d=ca.defnotean.pastelpetal.social.Social.diary(p);
                    if(d.count("served")!=1)throw new AssertionError("Missing first serving");
                    // Resume from visit totals recorded by earlier worlds, before replies existed.
                    for(int i=0;i<6;i++)d.counts.put("visitor:"+i,3);
                    d.counts.put("served",18);
                });
                choose(ctx,"Regulars");ctx.takeScreenshot("guestregister");
                choose(ctx,"Maple");ctx.takeScreenshot("maplechoice");
                choose(ctx,"Write the first line");ctx.takeScreenshot("maplemiddle");
                choose(ctx,"Next note");ctx.takeScreenshot("mapleending");choose(ctx,"Tuesday at Sea");
                ctx.takeScreenshot("mapletune");choose(ctx,"Play in the room");ctx.waitTicks(9);
                ctx.runOnClient(mc->{
                    var f=(FurnitureEntity)mc.level.getBlockEntity(mc.player.blockPosition().offset(2,0,2));
                    if(f.selection()!=MusicBox.CUSTOM || !f.melody().startsWith("A-E-AGFE"))throw new AssertionError("Guest tune not playing");
                });
                choose(ctx,"Copy onto paper");click(ctx,"< Back");choose(ctx,"Your reply");
                choose(ctx,"Leave a blank book");choose(ctx,"Next note");ctx.takeScreenshot("maplebear");
                choose(ctx,"Window Seat");choose(ctx,"Copy onto paper");
                ctx.runOnClient(mc->{
                    var inv=mc.player.getInventory();
                    if(inv.countItem(Items.PAPER)!=0 || inv.countItem(MusicBox.SCORE)!=2)throw new AssertionError("Expected two sheets");
                    var titles=inv.getNonEquipmentItems().stream().map(MusicBox.Song::read).filter(java.util.Objects::nonNull)
                        .map(MusicBox.Song::title).collect(java.util.stream.Collectors.toSet());
                    if(!titles.equals(java.util.Set.of("Window Seat","Tuesday at Sea")))throw new AssertionError("Copied scores changed");
                });
                click(ctx,"< Back");click(ctx,"< Back");choose(ctx,"Juniper");ctx.takeScreenshot("juniperchoice");
                return;
            }
            if("salon".equals(System.getProperty("petal.test"))){
                for(String station:new String[]{"vanity_mirror","makeup_kit","nail_bar"}){
                    ctx.runOnClient(mc->mc.gui.screen().onClose());ctx.waitTicks(6);
                    game.getServer().runOnServer(s->{
                        var p=game.getConnection().getServerPlayer();
                        if(station.equals("vanity_mirror")){
                            gallery(p,0);
                            Salon.wear(p,Look.SETS.get(1));
                        }
                        var at=p.blockPosition().offset(0,station.equals("vanity_mirror")?0:1,2);
                        var w=p.level();
                        var block=station.equals("vanity_mirror")?ca.defnotean.pastelpetal.block.ModBlocks.VANITY_MIRROR:Workshop.get(station).block();
                        if(!station.equals("vanity_mirror"))w.setBlockAndUpdate(at.below(),Workshop.get("wainscot").block().defaultBlockState());
                        w.setBlockAndUpdate(at,block.defaultBlockState());
                        var state=w.getBlockState(at);
                        state.useWithoutItem(w,p,new BlockHitResult(Vec3.atCenterOf(at),Direction.NORTH,at,false));
                    });
                    ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(11);
                    ctx.takeScreenshot("salon"+station);
                    if(station.equals("vanity_mirror")){
                        choose(ctx,"Choose a title");
                        while(has(ctx,">"))click(ctx,">");
                        if(!has(ctx,"Starlight Collector"))throw new AssertionError("Last title missing from vanity");
                        ctx.takeScreenshot("lasttitles");
                        click(ctx,"< Back");choose(ctx,"Aura");click(ctx,"< Back");
                    }else if(station.equals("makeup_kit")){
                        choose(ctx,"Cheek art");
                        for(int i=1;i<Look.Slot.CHEEKS.options.size();i++){
                            choose(ctx,Look.Slot.CHEEKS.options.get(i));ctx.takeScreenshot("paint"+i);
                        }
                        choose(ctx,"Hearts");click(ctx,"< Back");choose(ctx,"Cheek color");choose(ctx,"Rose");
                        click(ctx,"< Back");choose(ctx,"Glasses");choose(ctx,"None");click(ctx,"< Back");
                        choose(ctx,"Hair");choose(ctx,"Twin buns");click(ctx,"Mirror");ctx.takeScreenshot("paintlarge");
                        click(ctx,"Done");
                    }else {
                        choose(ctx,"Manicure");
                        for(int i=0;i<Look.Slot.NAILS.options.size();i++){
                            choose(ctx,Look.Slot.NAILS.options.get(i));ctx.takeScreenshot("polish"+i);
                        }
                        click(ctx,"< Back");choose(ctx,"Nail color");choose(ctx,"Lagoon");
                        ctx.takeScreenshot("polishlagoon");click(ctx,"< Back");
                        choose(ctx,"Outfit trim");choose(ctx,"Blush");click(ctx,"< Back");
                        choose(ctx,"Manicure");choose(ctx,"Alternating");click(ctx,"< Back");
                        ctx.runOnClient(mc->mc.gui.screen().resize(320,200));ctx.waitTicks(5);
                        ctx.takeScreenshot("tinypolish");
                        ctx.runOnClient(mc->mc.gui.screen().resize(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight()));
                        ctx.waitTicks(5);choose(ctx,"Wardrobe");choose(ctx,"Saved outfits");
                        ctx.runOnClient(mc -> mc.gui.screen().children().stream()
                            .filter(x -> x instanceof net.minecraft.client.gui.components.EditBox).forEach(
                                x -> ((net.minecraft.client.gui.components.EditBox)x).setValue("Carnival")));
                        click(ctx,"Save this outfit");click(ctx,"< Back");choose(ctx,"Original skin");choose(ctx,"Saved outfits");
                        choose(ctx,"Carnival");choose(ctx,"Wear this look");
                        ctx.runOnClient(mc->{
                            var l=Look.read(Salon.worn(mc.player));
                            if(l.get(Look.Slot.PIGMENT)!=2 || l.get(Look.Slot.CHEEKS)!=3 || l.get(Look.Slot.NAILS)!=3 || l.get(Look.Slot.POLISH)!=12)
                                throw new AssertionError("Reloading a look dropped cheek art or nail polish");
                        });
                    }
                }
                return;
            }
            if("swap".equals(System.getProperty("petal.test"))){
                choose(ctx,"Quests");choose(ctx,"Out to the Fair");choose(ctx,"Swap this quest");
                ctx.takeScreenshot("swaplist");choose(ctx,"A Tiny Garden");ctx.takeScreenshot("swappreview");
                click(ctx,"Keep my quest");
                if(!has(ctx,"Out to the Fair"))throw new AssertionError("Cancelled swap replaced a quest");
                choose(ctx,"Out to the Fair");choose(ctx,"Swap this quest");choose(ctx,"Berry Picker");
                click(ctx,"Confirm swap");ctx.takeScreenshot("swappedquest");
                if(has(ctx,"Out to the Fair") || !has(ctx,"A Little Corner") || !has(ctx,"Someone to Hug"))
                    throw new AssertionError("Unexpected quests after choosing an activity");
                choose(ctx,"Berry Picker");
                if(has(ctx,"Swap this quest"))throw new AssertionError("Swap used twice");
                return;
            }
            if("close".equals(System.getProperty("petal.test"))){
                for(String name:new String[]{"Home","Find","Profile"}){
                    ctx.runOnClient(mc->{
                        var screen=mc.gui.screen();
                        var button=screen.children().stream().filter(x->x instanceof Button b && b.getMessage().getString().equals(name))
                            .map(x->(Button)x).findFirst().orElseThrow();
                        button.onPress(new net.minecraft.client.input.KeyEvent(InputConstants.KEY_RETURN,0,0,false));
                        screen.onClose();
                    });
                    ctx.waitTicks(15);
                    if(ctx.computeOnClient(mc->mc.gui.screen()!=null))throw new AssertionError("Delayed "+name+" reply reopened a closed journal");
                    ctx.getInput().pressKey(InputConstants.KEY_J);
                    ctx.waitForScreen(JournalScreen.class);
                    ctx.waitTicks(5);
                }
                choose(ctx,"Home");choose(ctx,"Decorating tips");click(ctx,"Index");
                if(!has(ctx,"Home"))throw new AssertionError("Could not reopen the journal");
                return;
            }
            if("interiors".equals(System.getProperty("petal.test"))){
                choose(ctx,"Home");choose(ctx,"Room ideas");ctx.takeScreenshot("roomlist");
                choose(ctx,"Strawberry loft");ctx.takeScreenshot("loftnotes");
                click(ctx,"Full photo");ctx.takeScreenshot("loftlarge");click(ctx,"Smaller view");
                click(ctx,"Pin room");click(ctx,"Design list");ctx.takeScreenshot("loftlist");
                choose(ctx,"New to me");choose(ctx,"Rosewater Canopy");choose(ctx,"Crafting plan");ctx.takeScreenshot("loftplan");
                click(ctx,"Index");choose(ctx,"Home");ctx.takeScreenshot("loftpin");
                click(ctx,"Strawberry loft");click(ctx,"Unpin room");choose(ctx,"All room ideas");
                for(String name:new String[]{"Mint breakfast","Blueberry night","Powder room","Orchard path","Sugar & steam","Moonlit studio","Cloud spa"}){
                    choose(ctx,name);choose(ctx,"Color notes");
                    if(name.equals("Cloud spa")) {
                        ctx.runOnClient(mc->mc.gui.screen().resize(320,200));ctx.waitTicks(6);
                        ctx.takeScreenshot("smallspa");click(ctx,"Full photo");ctx.takeScreenshot("largespa");click(ctx,"Smaller view");
                        ctx.runOnClient(mc->mc.gui.screen().resize(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight()));
                        ctx.waitTicks(4);
                        choose(ctx,"Sparkle Wand");ctx.takeScreenshot("styleplan");click(ctx,"< Back");
                    }
                    click(ctx,"< Back");click(ctx,"< Back");
                }
                click(ctx,"Index");choose(ctx,"Home");
                if(has(ctx,"Strawberry loft"))throw new AssertionError("Stale room pin");
                return;
            }
            if("lookbook".equals(System.getProperty("petal.test"))){
                ctx.runOnClient(mc->mc.gui.screen().onClose());
                ctx.waitTicks(20);
                var fov=ctx.computeOnClient(mc->mc.options.fov().get());
                var gamma=ctx.computeOnClient(mc->mc.options.gamma().get());
                var hidden=ctx.computeOnClient(mc->mc.gui.hud.isHidden());
                ctx.runOnClient(mc->{
                    if(!mc.gui.hud.isHidden())mc.gui.hud.toggle();
                    mc.options.fov().set(55);mc.options.gamma().set(.8);
                });
                try {
                    var origin=game.getServer().computeOnServer(s->game.getConnection().getServerPlayer().blockPosition());
                    for(int i=0;i<8;i++){
                        int n=i;
                        game.getServer().runOnServer(s->new FurnishedRooms(game.getConnection().getServerPlayer(),origin,n).scene(n));
                        ctx.waitTicks(16);
                        game.getConnection().waitForChunksRender();
                        ctx.waitTicks(20);
                        ctx.takeScreenshot("lookbook"+n);
                    }
                } finally {
                    ctx.runOnClient(mc->{
                        if(mc.gui.hud.isHidden()!=hidden)mc.gui.hud.toggle();
                        mc.options.fov().set(fov);mc.options.gamma().set(gamma);
                    });
                }
                return;
            }
            if("finder".equals(System.getProperty("petal.test"))){
                click(ctx,"Find");ctx.takeScreenshot("directory");
                search(ctx,"bunny");ctx.takeScreenshot("rabbitresults");
                choose(ctx,"Bunny Plushie Backpack");ctx.takeScreenshot("rabbitplan");
                choose(ctx,"At the boutique");ctx.takeScreenshot("rabbitprice");
                click(ctx,"Go back");click(ctx,"< Back");
                ctx.runOnClient(mc->{
                    if(mc.gui.screen().children().stream().noneMatch(c->c instanceof net.minecraft.client.gui.components.EditBox b &&
                        b.getValue().equals("bunny")))throw new AssertionError("Search query lost");
                });
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    if(ca.defnotean.pastelpetal.gameplay.CozyProfileManager.get(p).petals!=50 ||
                        p.getInventory().countItem(ca.defnotean.pastelpetal.item.ModItems.BUNNY_BACKPACK)!=0)
                        throw new AssertionError("A preview should never charge or deliver");
                });
                search(ctx,"cafe");choose(ctx,"Running a café");ctx.takeScreenshot("directorycafe");
                ctx.runOnClient(mc->mc.gui.screen().keyPressed(new net.minecraft.client.input.KeyEvent(
                    InputConstants.KEY_F,InputConstants.KEYCODE_F,InputConstants.MOD_CONTROL,false)));
                ctx.waitTicks(8);
                if(!has(ctx,"Search"))throw new AssertionError("Ctrl+F from a guide");
                search(ctx,"zzzzz");ctx.takeScreenshot("blankresults");search(ctx,"Honeysuckle");
                choose(ctx,"Honeysuckle Swing");choose(ctx,"Design details");ctx.takeScreenshot("swingmatch");
                return;
            }
            if("backpack".equals(System.getProperty("petal.test"))){
                ctx.runOnClient(mc->mc.gui.screen().onClose());
                game.getServer().runOnServer(s->BackpackChecks.start(game.getConnection().getServerPlayer()));
                BackpackChecks.menus(ctx);
                game.getServer().runOnServer(s->BackpackChecks.verify(game.getConnection().getServerPlayer()));
                return;
            }
            if("palettes".equals(System.getProperty("petal.test"))){
                click(ctx,"Settings");click(ctx,"Journal theme");
                for(int pass=0;pass<2;pass++) {
                    for(int theme=0;theme<Journal.THEMES.length;theme++){
                        choose(ctx,Journal.THEMES[theme]);
                        ctx.takeScreenshot("palette"+pass+"t"+theme);
                    }
                    click(ctx,"< Back");click(ctx,"High contrast");click(ctx,"Journal theme");
                }
                click(ctx,"Index");choose(ctx,"Memories");choose(ctx,"Open camera");
                ctx.takeScreenshot("berrycamera");
                return;
            }
            if("outings".equals(System.getProperty("petal.test"))){
                click(ctx,"Day trips");ctx.takeScreenshot("triplist");
                choose(ctx,"A soft landing");ctx.takeScreenshot("freshtrip");
                if(has(ctx,"Open souvenir"))throw new AssertionError("Unfinished trip");
                choose(ctx,"Pick a look");choose(ctx,"Take me there");click(ctx,"Collections");choose(ctx,Journal.THEMES[4]);
                click(ctx,"Index");click(ctx,"Profile");choose(ctx,"Starter Basket");click(ctx,"Claim my basket");
                click(ctx,"Index");
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    gallery(p,3);
                    int x=0;
                    for(var b:java.util.List.of(ca.defnotean.pastelpetal.block.ModBlocks.PASTEL_SOFA,ca.defnotean.pastelpetal.block.ModBlocks.BUNNY_PLUSHIE)){
                        var held=p.getInventory().getNonEquipmentItems().stream().filter(t->t.is(b.asItem())).findFirst().orElseThrow();
                        var at=p.blockPosition().offset(x++,0,2);
                        var state=b.defaultBlockState();
                        var w=p.level();
                        w.setBlockAndUpdate(at,state);
                        b.setPlacedBy(w,at,state,p,held);held.shrink(1);
                        if(x==2)state.useWithoutItem(w,p,new BlockHitResult(Vec3.atCenterOf(at),Direction.NORTH,at,false));
                    }
                    if(ca.defnotean.pastelpetal.gameplay.CozyProfileManager.get(p).questsCompleted!=2)
                        throw new AssertionError("Decor and cuddle quest");
                });
                click(ctx,"Quests");ctx.takeScreenshot("starterquests");
                choose(ctx,"Out to the Fair");choose(ctx,"Choose a festival");click(ctx,"Index");
                click(ctx,"Day trips");choose(ctx,"A soft landing");ctx.takeScreenshot("stampedtrip");
                choose(ctx,"Open souvenir");ctx.takeScreenshot("tripfinale");
                choose(ctx,"Take a photo");choose(ctx,"Open camera");
                click(ctx,"Take photo");ctx.waitTicks(26);
                click(ctx,"Frame  ·  Bare");ctx.takeScreenshot("framepicker");
                if(has(ctx,"Paw parade"))throw new AssertionError("Locked frame");
                click(ctx,"Patchwork");ctx.takeScreenshot("patchwork");
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    var diary=ca.defnotean.pastelpetal.social.Social.diary(p);
                    for(var trip:ca.defnotean.pastelpetal.journal.DayTrips.ALL)diary.collect(trip.stamp());
                    ca.defnotean.pastelpetal.journal.Comfort.sync(p);
                });
                ctx.waitTicks(6);
                click(ctx,"Frame  ·  Patchwork");ctx.takeScreenshot("fullframes");click(ctx,"Lanterns");
                click(ctx,"Keep privately");click(ctx,"Private album");ctx.takeScreenshot("lanternframe");
                return;
            }
            if("companions".equals(System.getProperty("petal.test"))){
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    gallery(p,0);CuddleChecks.gather(p);
                });
                ctx.waitTicks(37);
                click(ctx,"Pets");
                for(var name:CuddleChecks.NAMES){
                    choose(ctx,name);ctx.takeScreenshot("pal"+name);
                    if(name.equals("Clover")){
                        game.getServer().runOnServer(s->CuddleChecks.pose(game.getConnection().getServerPlayer(),3));
                        ctx.waitTicks(8);ctx.takeScreenshot("cuddled");
                        game.getServer().runOnServer(s->CuddleChecks.pose(game.getConnection().getServerPlayer(),0));
                    }
                    click(ctx,"< Back");
                }
                ctx.runOnClient(mc->mc.gui.screen().onClose());ctx.waitTicks(8);
                ctx.takeScreenshot("lineup");
                game.getServer().runOnServer(s->CuddleChecks.pose(game.getConnection().getServerPlayer(),1));
                ctx.waitTicks(13);ctx.takeScreenshot("bedtime");
                CuddleChecks.fetch(ctx,game);
                return;
            }
            if("mirror".equals(System.getProperty("petal.test")) || "treasures".equals(System.getProperty("petal.test"))){
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    var d=ca.defnotean.pastelpetal.social.Social.diary(p);
                    for(var festival:Festival.ALL)d.collect(festival.stamp());
                    for(var find:Treasures.ALL)d.counts.put(find.key(),find.goal());
                    d.collect("secret:stars");
                    Salon.wear(p,Look.SETS.get(1).change(Look.Slot.HAIR,1));
                });
                click(ctx,"Wardrobe");
                if("mirror".equals(System.getProperty("petal.test"))){
                    click(ctx,"Collections");choose(ctx,"Seasonal pieces");
                    for(var festival:Festival.ALL) {
                        choose(ctx,festival.outfit);
                        ctx.takeScreenshot("seasonwardrobe"+festival.ordinal());
                        click(ctx,"Mirror");ctx.takeScreenshot("mirror"+festival.ordinal());
                        if(festival.ordinal()==3 || festival.ordinal()==7){
                            for(String view:new String[]{"Face","Clothes","Shoes"}){
                                click(ctx,view);ctx.takeScreenshot("mirror"+view+festival.ordinal());
                            }
                        }
                        click(ctx,"Done");
                    }
                }else{
                    choose(ctx,"Secret drawer");
                    for(var reward:Treasures.ALL){
                        game.getServer().runOnServer(s->Salon.wear(game.getConnection().getServerPlayer(),
                            Look.SETS.get(1).change(Look.Slot.HAIR,1).change(Look.Slot.HAT,0).change(Look.Slot.FACE,0)));
                        choose(ctx,reward.name());click(ctx,"Mirror");
                        if(reward.pieces().containsKey(Look.Slot.BACK))click(ctx,"Turn");
                        else if(!reward.pieces().containsKey(Look.Slot.TOP))click(ctx,reward.pieces().containsKey(Look.Slot.NECK)?"Clothes":"Face");
                        ctx.takeScreenshot("secret"+reward.key());
                        if(reward.pieces().containsKey(Look.Slot.BACK))click(ctx,"Turn");
                        click(ctx,"Done");
                    }
                }
                return;
            }
            if("cards".equals(System.getProperty("petal.test"))){
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    gallery(p,0);
                    var d=ca.defnotean.pastelpetal.social.Social.diary(p);
                    d.collect("wild:rose");d.collect("festival:0");
                    CardBook.refresh(p);
                    p.getInventory().setItem(2,new ItemStack(Items.PAPER,2));
                    p.getInventory().setItem(3,new ItemStack(Items.INK_SAC,2));
                });
                choose(ctx,"Collection");choose(ctx,"Keepsake cards");ctx.takeScreenshot("cardalbum");
                choose(ctx,"Field notes");choose(ctx,"Rose Swallowtail");ctx.takeScreenshot("carddetail");
                choose(ctx,"Print a copy");choose(ctx,"Print a card");
                ctx.runOnClient(mc->mc.gui.screen().onClose());ctx.waitTicks(8);
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    var card=p.getInventory().getNonEquipmentItems().stream().filter(i->i.is(CardBook.CARD)).findFirst().orElseThrow();
                    var pos=p.blockPosition().offset(0,1,2);
                    var frame=Workshop.get("photo_frame").block().defaultBlockState();
                    p.level().setBlockAndUpdate(pos,frame);
                    frame.useItemOn(card,p.level(),p,net.minecraft.world.InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false));
                });
                ctx.waitTicks(14);ctx.takeScreenshot("cardframe");
                ctx.runOnClient(mc->{
                    var frame=(FurnitureEntity)mc.level.getBlockEntity(mc.player.blockPosition().offset(0,1,2));
                    if(!"cards/8".equals(FurnitureEntity.frameArt(frame.getItem(0))))throw new AssertionError("Card sync");
                });
                ctx.getInput().pressKey(ControlChecks.cameraKey());ctx.waitTicks(7);
                click(ctx,"Take photo");ctx.waitTicks(26);
                click(ctx,"Sticker  ·  None");ctx.takeScreenshot("cardstickers");click(ctx,"Rose Swallowtail");
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    var d=ca.defnotean.pastelpetal.social.Social.diary(p);
                    for(var c:CardBook.cards())d.collect("card:"+c.id());
                    CardBook.refresh(p);
                });
                click(ctx,"Place  ·  Lower right");click(ctx,"Sticker  ·  None");ctx.takeScreenshot("fullsheet");
                // Last sheet holds the new story stickers. Check it, then the old final print.
                click(ctx,"Previous");ctx.takeScreenshot("storystickers");
                click(ctx,"Previous");click(ctx,"First print");ctx.takeScreenshot("cardedited");
                click(ctx,"Keep privately");click(ctx,"Private album");ctx.takeScreenshot("cardresult");
                return;
            }
            if ("perfume".equals(System.getProperty("petal.test"))) {
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();gallery(p,0);
                    Showground.setTime(p,1,6000);
                    var w=p.level();var base=p.blockPosition();
                    var at=base.offset(0,1,2);
                    w.setBlockAndUpdate(at.below(),Workshop.get("wainscot").block().defaultBlockState());
                    w.setBlockAndUpdate(at,Workshop.get("perfume_tray").block().defaultBlockState());
                    p.getInventory().setItem(2,new ItemStack(Garden.all().getFirst().item()));
                    p.getInventory().setItem(3,new ItemStack(Items.SUGAR));
                    p.getInventory().setItem(4,new ItemStack(Items.GLASS_BOTTLE));
                    p.teleportTo(w,p.getX(),p.getY(),p.getZ(),java.util.Set.of(),0,11,false);
                });
                ctx.runOnClient(mc->mc.gui.screen().onClose());ctx.waitTicks(10);
                ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(6);
                ctx.takeScreenshot("scentdesk");choose(ctx,"Blush");ctx.takeScreenshot("bottles");
                choose(ctx,"Blush Sugar");ctx.takeScreenshot("scentrecipe");choose(ctx,"Blend one");choose(ctx,"Wear this perfume");
                ctx.takeScreenshot("scentworn");
                ctx.runOnClient(mc->mc.gui.screen().onClose());ctx.waitTicks(7);
                ctx.getInput().pressKey(InputConstants.KEY_J);ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(7);
                choose(ctx,"Wardrobe");choose(ctx,"Aura");choose(ctx,"Pastel Halo");
                ctx.runOnClient(mc->mc.gui.screen().onClose());ctx.waitTicks(6);
                ctx.getInput().pressKey(InputConstants.KEY_F5);ctx.waitTicks(6);ctx.getInput().pressKey(InputConstants.KEY_F5);
                ctx.waitTicks(37);ctx.takeScreenshot("mist");
                ctx.runOnClient(mc->{
                    if(ca.defnotean.pastelpetal.magic.AuraManager.visible(mc.player)!=(5<<6|3))throw new AssertionError("Missing cosmetics");
                });
                return;
            }
            if ("garden".equals(System.getProperty("petal.test"))) {
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();gallery(p,3);
                    Showground.setTime(p,2,5000);
                    var w=p.level();var base=p.blockPosition();
                    var press=Workshop.get("flower_press").block().defaultBlockState();
                    var at=base.offset(0,1,2);
                    w.setBlockAndUpdate(at.below(),Workshop.get("wainscot").block().defaultBlockState());
                    w.setBlockAndUpdate(at,press);
                    p.getInventory().setItem(3,new ItemStack(Garden.all().getFirst().item()));
                    p.getInventory().setItem(4,new ItemStack(Items.PAPER));
                    p.teleportTo(w,p.getX(),p.getY(),p.getZ(),java.util.Set.of(),0,11,false);
                });
                choose(ctx,"Collection");choose(ctx,"Herbarium");ctx.takeScreenshot("herbarium");
                ctx.runOnClient(mc->mc.gui.screen().onClose());ctx.waitTicks(9);
                ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(5);
                choose(ctx,"In my bag");choose(ctx,"Ribbon Primrose");choose(ctx,"Press one");ctx.takeScreenshot("dried");
                ctx.runOnClient(mc->mc.gui.screen().onClose());ctx.waitTicks(6);
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();var w=p.level();var base=p.blockPosition();
                    var sample=p.getInventory().getNonEquipmentItems().stream().filter(i->i.is(Garden.PRESS)).findFirst().orElseThrow();
                    for(int i=0;i<8;i++){
                        var at=base.offset(3-i,0,4);
                        var box=Garden.BOX.defaultBlockState().setValue(WindowBox.AGE,3).setValue(WindowBox.BLOOM,i);
                        w.setBlockAndUpdate(at,box);
                        var shot=at.above(2);
                        w.setBlockAndUpdate(shot.south(),Workshop.get("meadow_paper").block().defaultBlockState());
                        var frame=Workshop.get("photo_frame").block().defaultBlockState();
                        w.setBlockAndUpdate(shot,frame);
                        if(i<7)frame.useItemOn(i==0?sample:Garden.create(java.util.List.of(Garden.all().get(i))),w,p,
                            net.minecraft.world.InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(shot),Direction.NORTH,shot,false));
                    }
                    for(int x=-1;x<=1;x++){
                        var at=base.offset(x,1,2);
                        w.setBlockAndUpdate(at.below(),Workshop.get("wainscot").block().defaultBlockState());
                        var vase=Workshop.get("bud_vase").block().defaultBlockState();
                        w.setBlockAndUpdate(at,vase);
                        var stem=Garden.create(Garden.all().subList((x+1)*3,3+(x+1)*3));
                        vase.useItemOn(stem,w,p,net.minecraft.world.InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at),Direction.NORTH,at,false));
                    }
                    p.teleportTo(w,p.getX(),p.getY(),p.getZ(),java.util.Set.of(),0,2,false);
                });
                ctx.getInput().pressKey(InputConstants.KEY_F1);ctx.waitTicks(18);ctx.takeScreenshot("gardenwall");
                ctx.getInput().pressKey(InputConstants.KEY_F1);ctx.waitTicks(6);
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    p.getInventory().setItem(0,new ItemStack(Items.PAPER));
                    p.teleportTo(p.level(),p.getX(),p.getY(),p.getZ(),java.util.Set.of(),0,9,false);
                });
                ctx.waitTicks(10);ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);ctx.waitTicks(14);ctx.takeScreenshot("flowersgift");
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    if(Garden.read(p.getMainHandItem()).size()!=3)throw new AssertionError("Bouquet missing");
                });
                return;
            }
            if ("wild".equals(System.getProperty("petal.test"))) {
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();gallery(p,3);
                    Showground.setTime(p,0,6000);
                    var origin=p.blockPosition();
                    for(int x=-5;x<=5;x++)for(int z=0;z<=5;z++)
                        p.level().setBlockAndUpdate(origin.offset(x,-1,z),Blocks.GRASS_BLOCK.defaultBlockState());
                    p.getInventory().setItem(0,new ItemStack(ButterflyNet.NET));p.getInventory().setItem(1,new ItemStack(Items.POPPY));
                    p.teleportTo(p.level(),p.getX(),p.getY(),p.getZ(),java.util.Set.of(),0,14,false);
                });
                choose(ctx,"Collection");choose(ctx,"Insect guide");ctx.takeScreenshot("fieldbook");
                choose(ctx,"Rose Swallowtail");ctx.takeScreenshot("fieldpage");
                choose(ctx,"Attract nearby");choose(ctx,"Leave an offering");ctx.waitTicks(6);ctx.takeScreenshot("firstbug");
                ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);ctx.waitTicks(8);ctx.takeScreenshot("caught");
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    if(ButterflyNet.guest(p.getMainHandItem())!=FieldKind.ROSE)throw new AssertionError("No swallowtail");
                });
                ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(8);
                ctx.takeScreenshot("letgo");choose(ctx,"Release nearby");ctx.waitTicks(18);
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    if(ButterflyNet.guest(p.getMainHandItem())!=null)throw new AssertionError("Did not release");
                    var world=p.level();var base=p.blockPosition();
                    for(var e:world.getEntitiesOfClass(Flutter.class,p.getBoundingBox().inflate(16)))e.discard();
                    p.getInventory().clearContent();
                    var house=Workshop.get("butterfly_house").block().defaultBlockState();
                    for(int i=0;i<8;i++){
                        var pos=base.offset(2-i%4,1+i/4,4);
                        if(i<4)world.setBlockAndUpdate(pos.below(),Workshop.get("wainscot").block().defaultBlockState());
                        world.setBlockAndUpdate(pos,house);
                        var stack=new ItemStack(ButterflyNet.NET);ButterflyNet.fill(stack,FieldKind.WINGS.get(i));
                        house.useItemOn(stack,world,p,net.minecraft.world.InteractionHand.MAIN_HAND,
                            new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false));
                    }
                    for(int i=0;i<4;i++){
                        var visitor=Woodlander.visit(world,FieldKind.WOODS.get(i),Vec3.atBottomCenterOf(base).add(1.54-i*1.03,0,2.17));
                        visitor.lookAt(p,180,90);visitor.setYRot(visitor.getYHeadRot());
                        visitor.yBodyRot=visitor.getYHeadRot();
                    }
                    p.teleportTo(world,p.getX(),p.getY(),p.getZ(),java.util.Set.of(),0,10,false);
                });
                ctx.waitTicks(19);ctx.takeScreenshot("forest");
                ctx.waitTicks(27);ctx.takeScreenshot("fieldcase");
                ctx.getInput().pressKey(InputConstants.KEY_F1);
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    p.teleportTo(p.level(),p.getX(),p.getY(),p.getZ(),java.util.Set.of(),0,28,false);
                });
                ctx.waitTicks(12);ctx.takeScreenshot("woodlanders");
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();p.teleportTo(p.level(),p.getX(),p.getY(),p.getZ()+1.44,java.util.Set.of(),0,-10,false);
                });
                ctx.waitTicks(11);ctx.takeScreenshot("casezoom");
                return;
            }
            if ("drafts".equals(System.getProperty("petal.test"))) {
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    gallery(p,2);
                    var table=Workshop.get("design_table");
                    var at=p.blockPosition().offset(0,0,2);
                    p.level().setBlockAndUpdate(at,table.block().defaultBlockState());
                    ca.defnotean.pastelpetal.social.Social.diary(p).collect("built:nightstand");
                    var bag=p.getInventory();
                    bag.setItem(1,new ItemStack(Items.PAPER));bag.setItem(2,new ItemStack(Items.INK_SAC));
                    bag.setItem(3,new ItemStack(Items.STICK));bag.setItem(4,new ItemStack(Items.BIRCH_PLANKS,2));
                    bag.setItem(5,new ItemStack(Items.OAK_PLANKS));
                    p.teleportTo(p.level(),p.getX(),p.getY(),p.getZ(),java.util.Set.of(),0,30,false);
                });
                ctx.runOnClient(mc->mc.gui.screen().onClose());
                ctx.waitTicks(12);
                ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(6);
                ctx.takeScreenshot("drawing");
                choose(ctx,"Ready to draw");choose(ctx,"Ribbon Nightstand");choose(ctx,"Draw blueprint");
                ctx.takeScreenshot("sketch");choose(ctx,"Craft from bag");ctx.takeScreenshot("buildfrombag");
                choose(ctx,"Make 1");
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    if(ca.defnotean.pastelpetal.gameplay.Supplies.count(p,Workshop.get("nightstand").item())!=1)throw new AssertionError("Nightstand");
                });
                return;
            }
            if ("lagoon".equals(System.getProperty("petal.test"))) {
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    gallery(p,2);var base=p.blockPosition();
                    Showground.setTime(p,0,5000);
                    var world=p.level();
                    var aquarium=Workshop.get("aquarium").block().defaultBlockState();
                    var visitors=ca.defnotean.pastelpetal.collection.Lagoon.ALL;
                    for(int i=-1;i<=1;i++) {
                        var pos=base.offset(i,0,2);
                        world.setBlockAndUpdate(pos,Workshop.get("wainscot").block().defaultBlockState());
                        pos=pos.above();world.setBlockAndUpdate(pos,aquarium);
                        for(int k=0;k<4;k++){
                            var b=new ItemStack(visitors.get((k+3+2*i)%6).bucket());
                            if(b.is(Items.TROPICAL_FISH_BUCKET)){
                                b.set(net.minecraft.core.component.DataComponents.TROPICAL_FISH_BASE_COLOR,net.minecraft.world.item.DyeColor.ORANGE);
                                b.set(net.minecraft.core.component.DataComponents.TROPICAL_FISH_PATTERN_COLOR,net.minecraft.world.item.DyeColor.PURPLE);
                                b.set(net.minecraft.core.component.DataComponents.TROPICAL_FISH_PATTERN,net.minecraft.world.entity.animal.fish.TropicalFish.Pattern.BETTY);
                            }
                            aquarium.useItemOn(b,world,p,net.minecraft.world.InteractionHand.MAIN_HAND,
                                new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false));
                        }
                    }
                    if(ca.defnotean.pastelpetal.social.Social.diary(p).count("fish")!=6)throw new AssertionError("Lost fish");
                    p.teleportTo(p.level(),p.getX(),p.getY(),p.getZ(),java.util.Set.of(),0,-3,false);
                });
                choose(ctx,"Collection");choose(ctx,"Lagoon friends");ctx.takeScreenshot("fishbook");choose(ctx,"Tadpole");ctx.takeScreenshot("tadpole");
                ctx.runOnClient(mc->mc.gui.screen().onClose());ctx.waitTicks(12);ctx.takeScreenshot("swim1");
                ctx.waitTicks(27);ctx.takeScreenshot("swim2");
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    p.teleportTo(p.level(),p.getX(),p.getY(),p.getZ()+.95,java.util.Set.of(),0,-6,false);
                });
                ctx.waitTicks(18);ctx.takeScreenshot("swim3");
                return;
            }
            if ("plush".equals(System.getProperty("petal.test"))) {
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    gallery(p,3);var base=p.blockPosition();
                    Showground.setTime(p,0,5000);
                    for(int x=-3;x<=3;x++)for(int y=0;y<=3;y++)for(int z=1;z<=5;z++)
                        p.level().setBlockAndUpdate(base.offset(x,y,z),Blocks.AIR.defaultBlockState());
                    var toys=ca.defnotean.pastelpetal.collection.Plushies.all();
                    for(int i=0;i<12;i++) {
                        int x=2-(i%4),y=2-i/4;
                        var pos=base.offset(x,y,y+3);
                        for(int a=1;a<=y;a++)p.level().setBlockAndUpdate(pos.below(a),Workshop.get("wainscot").block().defaultBlockState());
                        var toy=net.minecraft.world.level.block.Block.byItem(toys.get(i).item());
                        p.level().setBlockAndUpdate(pos,toy.defaultBlockState().setValue(ca.defnotean.pastelpetal.block.PastelColor.COLOR,
                            ca.defnotean.pastelpetal.block.PastelColor.byIndex(i)));
                    }
                    p.teleportTo(p.level(),p.getX(),p.getY(),p.getZ(),java.util.Set.of(),0,17,false);
                });
                choose(ctx,"Collection");ctx.takeScreenshot("keepsakes");
                choose(ctx,"Plushie shelf");ctx.takeScreenshot("toypage");
                choose(ctx,"Yuzu Capybara");ctx.takeScreenshot("yuzu");
                ctx.runOnClient(mc->mc.gui.screen().onClose());ctx.waitTicks(18);ctx.takeScreenshot("toyshop");
                ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);ctx.waitTicks(8);
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    if(ca.defnotean.pastelpetal.social.Social.diary(p).count("toys")!=1)throw new AssertionError("Missing cuddle");
                });
                ctx.getInput().pressKey(InputConstants.KEY_J);ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(5);
                choose(ctx,"Collection");choose(ctx,"Plushie shelf");choose(ctx,"Pebble Penguin");ctx.takeScreenshot("penguin");
                return;
            }
            if ("events".equals(System.getProperty("petal.test"))) {
                ctx.runOnClient(mc->mc.gui.screen().onClose());
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    Showground.setTime(p,9,14800);
                    ca.defnotean.pastelpetal.gameplay.CozyWorldEventManager.triggerEvent(s,
                        ca.defnotean.pastelpetal.gameplay.CozyWorldEventManager.EventType.FIREFLY_FESTIVAL);
                });
                ctx.waitTicks(115);
                game.getServer().runOnServer(s->ca.defnotean.pastelpetal.gameplay.EventPreview.face(
                    game.getConnection().getServerPlayer()));
                ctx.waitTicks(22);
                ctx.takeScreenshot("wishlight");
                game.getServer().runOnServer(s->ca.defnotean.pastelpetal.gameplay.EventPreview.catchLight(
                    game.getConnection().getServerPlayer()));
                ctx.waitTicks(9);
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    if(ca.defnotean.pastelpetal.social.Social.diary(p).count("beacons")!=1)
                        throw new AssertionError("One catch");
                });
                ctx.takeScreenshot("beaconreward");
                ctx.getInput().pressKey(InputConstants.KEY_J);ctx.waitForScreen(JournalScreen.class);
                choose(ctx,"Calendar");choose(ctx,"World events");ctx.takeScreenshot("eventbook");
                choose(ctx,"Settings");choose(ctx,"Atmosphere");choose(ctx,"World event notices");
                ctx.runOnClient(mc->mc.gui.screen().onClose());ctx.waitTicks(12);ctx.takeScreenshot("quietevent");
                return;
            }
            if ("festivals".equals(System.getProperty("petal.test"))) {
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    gallery(p,3);Showground.setTime(p,0,5000);
                    p.teleportTo(p.level(),p.getX(),p.getY(),p.getZ(),java.util.Set.of(),0,29,false);
                });
                ctx.waitTicks(7);
                choose(ctx,"Calendar");ctx.takeScreenshot("calendar");
                choose(ctx,"All festivals");ctx.takeScreenshot("festivalbook");
                choose(ctx,"Cherry Picnic");ctx.takeScreenshot("springfair");
                choose(ctx,"Play solo");ctx.waitTicks(15);
                ctx.takeScreenshot("petalpairs");
                ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
                ctx.waitTicks(8);
                ctx.takeScreenshot("flipped");
                game.getServer().runOnServer(s->Showground.checkFlip(game.getConnection().getServerPlayer()));
                for(int i=1;i<8;i++) {
                    int n=i;
                    game.getServer().runOnServer(s->Showground.show(game.getConnection().getServerPlayer(),n));
                    ctx.waitTicks(n==2?25:56);
                    ctx.takeScreenshot("tiles"+n);
                }
                ctx.getInput().pressKey(InputConstants.KEY_J);
                ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(8);
                choose(ctx,"Calendar");choose(ctx,"Leave the game");choose(ctx,"End game");choose(ctx,"Marigold");
                ctx.takeScreenshot("road");choose(ctx,"Ring for Marigold");ctx.takeScreenshot("market");
                ctx.runOnClient(mc->mc.gui.screen().onClose());ctx.waitTicks(8);ctx.takeScreenshot("marigold");
                return;
            }
            if ("stars".equals(System.getProperty("petal.test"))) {
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    Showground.setTime(p,10,18000);
                    p.teleportTo(p.level(),p.getX(),p.getY(),p.getZ(),java.util.Set.of(),0,-32,false);
                });
                ctx.waitTicks(8);choose(ctx,"Calendar");choose(ctx,"Night sky");choose(ctx,"Guide stars");
                ctx.takeScreenshot("chart_south");choose(ctx,"Trace Paper Boat");choose(ctx,"Look up");
                ctx.waitTicks(20);ctx.takeScreenshot("boat_south");
                for(int i=1;i<8;i++){
                    int n=i;
                    game.getServer().runOnServer(s->{
                        var p=game.getConnection().getServerPlayer();
                        p.teleportTo(p.level(),p.getX(),p.getY(),p.getZ(),java.util.Set.of(),45*n,-32,false);
                    });
                    ctx.waitTicks(8);
                    if(i==4 || i==1)ctx.takeScreenshot("bearing"+i);
                    ctx.getInput().pressKey(InputConstants.KEY_J);ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(7);
                    choose(ctx,"Calendar");choose(ctx,"Night sky");choose(ctx,"Trace "+Stargazing.SIGNS.get(i).name());
                    if(i<7)choose(ctx,"Look up");
                }
                ctx.takeScreenshot("stars_earned");
                choose(ctx,"Wear Wish Crown");ctx.takeScreenshot("crowned");
                return;
            }
            if ("sky".equals(System.getProperty("petal.test"))) {
                ctx.runOnClient(mc->mc.gui.screen().onClose());
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    gallery(p,3);
                    var key=p.level().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_CLOCK)
                        .getOrThrow(net.minecraft.world.clock.WorldClocks.OVERWORLD);
                    p.level().clockManager().setTotalTicks(key,28*24000L+18000L);

                    ca.defnotean.pastelpetal.social.Social.diary(p).comfort=341;
                    ca.defnotean.pastelpetal.journal.Comfort.sync(p);
                    p.teleportTo(p.level(),p.getX(),p.getY(),p.getZ(),java.util.Set.of(),0,-24,false);
                });
                ctx.waitTicks(35);
                ctx.runOnClient(mc->System.out.println("Petal clock "+mc.level.getOverworldClockTime()+" game tick "+mc.level.getGameTime()));
                ctx.runOnClient(mc-> {
                    var emitted=new boolean[1];
                    net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.COLLECT_SUBMITS.register(event->{
                        if(emitted[0])return;
                        emitted[0]=true;
                        var state=event.levelState();
                        System.out.println("Petal sky "+state.gameTime+" brightness "+state.skyRenderState.starBrightness+" rain "+state.skyRenderState.rainBrightness+
                            " fog "+state.cameraRenderState.fogData.renderDistanceStart+" / "+state.cameraRenderState.fogData.renderDistanceEnd);
                    });
                });
                ctx.takeScreenshot("northlights");
                ctx.waitTicks(47);
                ctx.takeScreenshot("nightwatch");
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    ca.defnotean.pastelpetal.social.Social.diary(p).comfort=682;
                    ca.defnotean.pastelpetal.journal.Comfort.sync(p);
                });
                ctx.waitTicks(21);
                ctx.takeScreenshot("quietnight");
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    var social=ca.defnotean.pastelpetal.social.Social.diary(p);
                    social.comfort=341;
                    ca.defnotean.pastelpetal.gameplay.CozyWorldEventManager.triggerEvent(s,
                        ca.defnotean.pastelpetal.gameplay.CozyWorldEventManager.EventType.WISHING_STARFALL);
                    long index=p.level().getGameTime()/114+1;
                    float yaw=(float)(-Math.toDegrees(index*2.39996323+.47-.45)%360);
                    float pitch=(float)-Math.toDegrees(.57+Math.sin(index*1.61)*.18-.19);
                    p.teleportTo(p.level(),p.getX(),p.getY(),p.getZ(),java.util.Set.of(),yaw,pitch,false);
                });
                ctx.waitTicks(8);
                int skip=ctx.computeOnClient(mc->(int)(114-mc.level.getGameTime()%114+21));
                ctx.waitTicks(skip);
                ctx.takeScreenshot("meteors");
                ctx.runOnClient(mc->{
                    if(!ca.defnotean.pastelpetal.client.studio.Settings.preferences.event(
                        ca.defnotean.pastelpetal.gameplay.CozyWorldEventManager.EventType.WISHING_STARFALL))throw new AssertionError("No event");
                    for(var base:java.util.List.of("coffee","tea","milk","soda")) {
                        var hot=new ca.defnotean.pastelpetal.cafe.Recipes.Design(true,java.util.List.of("honey",base,"plain","leaf")).create("");
                        if(ca.defnotean.pastelpetal.client.studio.Ambience.warm(hot)!=(base.equals("coffee")||base.equals("tea")))
                            throw new AssertionError("Drink steam");
                    }
                });
                game.getServer().runOnServer(s->{
                    ca.defnotean.pastelpetal.gameplay.CozyWorldEventManager.stopEvent(s);
                    var p=game.getConnection().getServerPlayer();
                    gallery(p,2);
                    var pos=p.blockPosition().offset(0,0,2);
                    var state=Workshop.get("dining_table").block().defaultBlockState();
                    p.level().setBlockAndUpdate(pos,state);
                    for(int i=0;i<4;i++) {
                        var spot=Vec3.atCenterOf(pos).add((i%2-.5)*.5,.3,(i/2-.5)*.5);
                        var drink=new ca.defnotean.pastelpetal.cafe.Recipes.Design(true,java.util.List.of("matcha",i%2==0?"tea":"coffee","cream","leaf")).create("");
                        state.useItemOn(drink,p.level(),p,net.minecraft.world.InteractionHand.MAIN_HAND,
                            new BlockHitResult(spot,Direction.UP,pos,false));
                    }
                    p.level().setBlockAndUpdate(pos.west(),Workshop.get("scented_candles").block().defaultBlockState());
                    p.level().setBlockAndUpdate(pos.east().above(),Workshop.get("wind_chimes").block().defaultBlockState());
                });
                ctx.waitTicks(90);ctx.takeScreenshot("hearth");
                ctx.waitTicks(65);ctx.takeScreenshot("tea_time");
                return;
            }
            if ("music".equals(System.getProperty("petal.test"))) {
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    gallery(p,2);
                    p.getInventory().setItem(8,new ItemStack(Items.PAPER,3));
                    var pos=p.blockPosition().offset(0,0,2);
                    var box=Workshop.get("music_box").block().defaultBlockState();
                    p.level().setBlockAndUpdate(pos,box);
                    box.useWithoutItem(p.level(),p,new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false));
                });
                ctx.waitTicks(10);
                ctx.takeScreenshot("musicbox");
                click(ctx,"My music");click(ctx,"New tune");ctx.takeScreenshot("notes");
                ctx.runOnClient(mc -> mc.gui.screen().children().stream()
                    .filter(x -> x instanceof net.minecraft.client.gui.components.EditBox)
                    .forEach(x -> ((net.minecraft.client.gui.components.EditBox)x).setValue("Bonfire Waltz")));
                for(String key:new String[]{"C","E","G","Rest","C+","B","A","G","Undo last","D","C"})
                    click(ctx,key);
                ctx.takeScreenshot("melody");click(ctx,"Play in the room");
                ctx.waitTicks(6);
                ctx.runOnClient(mc->{
                    var box=(FurnitureEntity)mc.level.getBlockEntity(mc.player.blockPosition().offset(0,0,2));
                    if(!box.melody().equals("CEG-cBADC") || box.selection()!=4)throw new AssertionError("Song not synchronized");
                    mc.gui.screen().resize(320,200);
                });
                ctx.waitTicks(4);ctx.takeScreenshot("compactnotes");
                ctx.runOnClient(mc -> mc.gui.screen().resize(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight()));
                ctx.waitTicks(4);
                choose(ctx,"Save tune");ctx.takeScreenshot("mymusic");
                choose(ctx,"Copy onto paper");
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();var inv=p.getInventory();
                    var note=inv.getNonEquipmentItems().stream().filter(x->x.is(MusicBox.SCORE)).findFirst().orElseThrow();
                    var song=MusicBox.Song.read(note);
                    if(song==null || !song.title().equals("Bonfire Waltz") || !song.notes().equals("CEG-cBADC")
                        || inv.countItem(Items.PAPER)!=2)throw new AssertionError("Incorrect sheet");
                });
                choose(ctx,"Index");choose(ctx,"Settings");choose(ctx,"Atmosphere");
                ctx.takeScreenshot("ambience");
                choose(ctx,"Quiet mode");
                ctx.runOnClient(mc->{
                    for(var option:ca.defnotean.pastelpetal.journal.Comfort.Option.values())
                        if(ca.defnotean.pastelpetal.client.studio.Settings.volume(option)!=0)throw new AssertionError("Mute failed");
                    var random=net.minecraft.util.RandomSource.create(0);
                    for(int i=0;i<100;i++)if(ca.defnotean.pastelpetal.gameplay.WorldEffects.ambient(random))
                        throw new AssertionError("Ambient particles remained on in Quiet mode");
                });
                choose(ctx,"Restore defaults");choose(ctx,"Gentle particles");
                ctx.runOnClient(mc->{
                    var random=net.minecraft.util.RandomSource.create(0);
                    for(int i=0;i<100;i++)if(!ca.defnotean.pastelpetal.gameplay.WorldEffects.ambient(random))
                        throw new AssertionError("Full effects did not resume");
                });
                click(ctx,"< Back");choose(ctx,"Reduce motion");
                ctx.runOnClient(mc->{
                    var random=net.minecraft.util.RandomSource.create(0);
                    for(int i=0;i<100;i++)if(ca.defnotean.pastelpetal.gameplay.WorldEffects.ambient(random))
                        throw new AssertionError("Reduced motion did not suppress local particles");
                });
                return;
            }
            if ("movie".equals(System.getProperty("petal.test"))) {
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    MockCircle.join(p);
                    gallery(p,2);
                    var pos=p.blockPosition().offset(0,0,2);
                    var screen=Workshop.get("movie_projector").block().defaultBlockState();
                    p.level().setBlockAndUpdate(pos,screen);
                    var offer=ca.defnotean.pastelpetal.social.Invitations.outgoing(MockCircle.friend());
                    ca.defnotean.pastelpetal.social.Invitations.reply(p,offer,true);
                    screen.useWithoutItem(p.level(),p,new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false));
                });
                ctx.waitTicks(12);
                ctx.takeScreenshot("movies");
                choose(ctx,"The Last Ferry");ctx.takeScreenshot("ticket");
                choose(ctx,"Invite someone");choose(ctx,"Luna");ctx.takeScreenshot("movieinvite");
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    var offer=ca.defnotean.pastelpetal.social.Invitations.outgoing(p);
                    String problem=ca.defnotean.pastelpetal.social.Invitations.reply(MockCircle.friend(),offer,true);
                    if(problem!=null)throw new AssertionError(problem);
                });
                ctx.waitTicks(115);ctx.takeScreenshot("ferry");
                choose(ctx,"Bigger picture");ctx.waitTicks(100);ctx.takeScreenshot("cinema");
                click(ctx,"Smaller view");choose(ctx,"Send hearts");choose(ctx,"Watch in the room");
                ctx.waitTicks(36);ctx.takeScreenshot("television");
                ctx.waitTicks(262);
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    for(var person:java.util.List.of(p,MockCircle.friend())) {
                        var diary=ca.defnotean.pastelpetal.social.Social.diary(person);
                        if(!diary.discoveries.contains("tune:0") || diary.count("friend_moments")!=1)
                            throw new AssertionError("Movie credit missing for "+person.getPlainTextName());
                    }
                    var pos=p.blockPosition().offset(0,0,2);
                    p.level().getBlockState(pos).useWithoutItem(p.level(),p,new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false));
                });
                ctx.waitTicks(8);
                choose(ctx,"Cake on the Run");choose(ctx,"Invite someone");choose(ctx,"Luna");
                ctx.runOnClient(mc->mc.gui.screen().onClose());ctx.waitTicks(10);
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    var offer=ca.defnotean.pastelpetal.social.Invitations.outgoing(p);
                    String err=ca.defnotean.pastelpetal.social.Invitations.reply(MockCircle.friend(),offer,true);
                    if(err!=null)throw new AssertionError(err);
                });
                ctx.waitTicks(130);
                ctx.runOnClient(mc->{if(mc.gui.screen()!=null)throw new AssertionError("Book reopened after closing");});
                ctx.takeScreenshot("cakemovie");
                return;
            }
            if ("album".equals(System.getProperty("petal.test"))) {
                game.getServer().runOnServer(s->gallery(game.getConnection().getServerPlayer(),0));
                choose(ctx,"Memories");choose(ctx,"Open camera");
                click(ctx,"Take photo");ctx.waitTicks(20);
                ctx.waitForScreen(ca.defnotean.pastelpetal.client.journal.CameraScreen.class);
                ctx.takeScreenshot("newcaption");
                click(ctx,"Keep privately");
                ctx.runOnClient(AlbumChecks::seed);
                click(ctx,"Private album");
                click(ctx,"Favorite");
                ctx.runOnClient(mc->AlbumChecks.stars(mc,1));
                click(ctx,"Browse photos");ctx.waitTicks(10);ctx.takeScreenshot("contacts");
                click(ctx,"Next");ctx.waitTicks(8);ctx.takeScreenshot("latepage");
                click(ctx,"Photo 11");click(ctx,"Favorite");
                ctx.runOnClient(mc->AlbumChecks.stars(mc,2));
                click(ctx,"Browse photos");click(ctx,"Favorites");ctx.waitTicks(9);ctx.takeScreenshot("starred");
                ctx.runOnClient(mc->mc.gui.screen().resize(320,200));ctx.waitTicks(6);ctx.takeScreenshot("smallalbum");
                ctx.runOnClient(mc->mc.gui.screen().resize(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight()));
                click(ctx,"All photos");click(ctx,"Previous");click(ctx,"Photo 1");ctx.takeScreenshot("badphoto");
                click(ctx,"Photo 2");
                if(!has(ctx,"Unfavorite"))throw new AssertionError("Expected the starred photo");
                click(ctx,"Close");ctx.getInput().pressKey(ControlChecks.cameraKey());ctx.waitTicks(5);
                click(ctx,"Private album");click(ctx,"Browse photos");click(ctx,"Favorites");
                if(!has(ctx,"Photo 2") || !has(ctx,"Photo 11") || has(ctx,"Photo 3"))throw new AssertionError("Stars across reopen");
                click(ctx,"Photo 11");click(ctx,"Unfavorite");
                ctx.runOnClient(mc->AlbumChecks.stars(mc,1));
                click(ctx,"Edit a copy");ctx.runOnClient(mc->mc.gui.screen().onClose());ctx.waitTicks(4);
                ctx.takeScreenshot("discardquestion");click(ctx,"Keep editing");
                ctx.runOnClient(mc->mc.gui.screen().resize(320,200));ctx.waitTicks(5);ctx.takeScreenshot("tinyeditor");
                click(ctx,"Print a postcard");ctx.takeScreenshot("tinyshare");click(ctx,"Cancel");
                game.getServer().runOnServer(s->{
                    if(game.getConnection().getServerPlayer().getInventory().countItem(Items.FILLED_MAP)>0)
                        throw new AssertionError("Private browsing printed a map");
                });
                return;
            }
            if ("photo".equals(System.getProperty("petal.test"))) {
                game.getServer().runOnServer(s -> {
                    var p=game.getConnection().getServerPlayer();
                    gallery(p,0);
                    p.getInventory().setItem(2,new ItemStack(Items.PAPER,5));
                    p.getInventory().setItem(3,new ItemStack(Items.INK_SAC,5));
                });
                choose(ctx,"Memories");choose(ctx,"Open camera");ctx.takeScreenshot("pocket");
                click(ctx,"Take photo");ctx.waitTicks(22);
                ctx.waitForScreen(ca.defnotean.pastelpetal.client.journal.CameraScreen.class);
                ctx.takeScreenshot("preview");
                click(ctx,"Filter  ·  Natural");click(ctx,"Frame  ·  Bare");click(ctx,"Instant");click(ctx,"Sticker  ·  None");
                ctx.takeScreenshot("stickers");click(ctx,"Heart");
                click(ctx,"Place  ·  Lower right");click(ctx,"Sticker  ·  None");click(ctx,"Daisy");
                ctx.runOnClient(mc -> mc.gui.screen().children().stream().filter(v->v instanceof net.minecraft.client.gui.components.EditBox)
                    .forEach(v->((net.minecraft.client.gui.components.EditBox)v).setValue("Home sweet home")));
                ctx.takeScreenshot("developed");
                click(ctx,"Keep privately");
                int originals=ctx.computeOnClient(SketchChecks::saved);
                caption(ctx,"Home with hummingbirds");
                click(ctx,"Keep privately");
                ctx.runOnClient(mc->SketchChecks.captions(mc,originals,"Home sweet home","Home with hummingbirds"));
                click(ctx,"Private album");ctx.takeScreenshot("filmroll");
                click(ctx,"Print a postcard");ctx.takeScreenshot("printpermission");click(ctx,"Share & print");ctx.waitTicks(16);
                ctx.takeScreenshot("printed");
                click(ctx,"Close");ctx.waitTicks(4);
                game.getServer().runOnServer(s -> {
                    var p=game.getConnection().getServerPlayer();
                    var inv=p.getInventory();
                    var print=inv.getNonEquipmentItems().stream().filter(i->i.is(Items.FILLED_MAP)).findFirst().orElseThrow();
                    if(inv.countItem(Items.INK_SAC)!=4 || inv.countItem(Items.PAPER)!=4)throw new AssertionError("Print cost");
                    var pos=p.blockPosition().offset(0,1,2);
                    var frame=Workshop.get("photo_frame").block().defaultBlockState();
                    p.level().setBlockAndUpdate(pos,frame);
                    var cord=Workshop.get("photo_string").block().defaultBlockState();
                    var clip=pos.east();
                    p.level().setBlockAndUpdate(clip,cord);
                    for(int i=0;i<2;i++)cord.useItemOn(print.copy(),p.level(),p,net.minecraft.world.InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(clip),Direction.NORTH,clip,false));
                    frame.useItemOn(print,p.level(),p,net.minecraft.world.InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false));
                    if(!ca.defnotean.pastelpetal.photo.Prints.queryFrame(p,pos,0)
                        || !ca.defnotean.pastelpetal.photo.Prints.queryFrame(p,clip,1))throw new AssertionError("Frame not filled");
                });
                ctx.waitTicks(14);ctx.takeScreenshot("onwall");
                ctx.runOnClient(mc -> {
                    var frame=(FurnitureEntity)mc.level.getBlockEntity(mc.player.blockPosition().offset(0,1,2));
                    if(frame.isEmpty() || net.minecraft.world.item.MapItem.getSavedData(frame.getItem(0),mc.level)==null)
                        throw new AssertionError("Display not synchronized");
                });
                ctx.getInput().pressKey(InputConstants.KEY_J);
                ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(5);
                choose(ctx,"Memories");choose(ctx,"My prints");choose(ctx,"Home with hummingbirds");ctx.takeScreenshot("mapinbook");
                ctx.runOnClient(mc -> mc.gui.screen().onClose());ctx.waitTicks(5);
                game.getServer().runOnServer(s -> gallery(game.getConnection().getServerPlayer(),0));
                ctx.getInput().pressKey(ControlChecks.cameraKey());ctx.waitTicks(6);
                click(ctx,"Scene");click(ctx,"Timer  ·  Off");click(ctx,"Take photo");
                ctx.getInput().pressKey(ControlChecks.cameraKey());ctx.waitTicks(5);
                ctx.runOnClient(mc -> {
                    if(mc.gui.hud.isHidden() || mc.options.getCameraType()!=net.minecraft.client.CameraType.FIRST_PERSON)
                        throw new AssertionError("Camera not restored");
                });
                ctx.getInput().pressKey(ControlChecks.cameraKey());ctx.waitTicks(5);
                click(ctx,"Pose  ·  Natural");click(ctx,"Take photo");ctx.waitTicks(85);
                ctx.takeScreenshot("selfie");
                return;
            }
            if("quilt".equals(System.getProperty("petal.test"))){
                ctx.runOnClient(mc->QuiltChecks.exercise());
                int before=ctx.computeOnClient(SketchChecks::saved);
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    Showground.setTime(p,0,5000);
                    MockCircle.join(p);
                    p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                    p.getInventory().setItem(1,new ItemStack(Items.PAPER));
                    p.getInventory().setItem(2,new ItemStack(Items.INK_SAC));
                });
                ctx.waitTicks(12);
                choose(ctx,"Friends");choose(ctx,"Invitations");choose(ctx,"Luna");
                choose(ctx,"Accept");choose(ctx,"Index");
                choose(ctx,"Friends");choose(ctx,"My circle");choose(ctx,"Luna");
                choose(ctx,"Our quilt");ctx.takeScreenshot("firstquilt");
                choose(ctx,"Find a patch");choose(ctx,"Goodnight");ctx.takeScreenshot("quiltclue");
                choose(ctx,"Our quilt");
                game.getServer().runOnServer(s->MockCircle.patches(game.getConnection().getServerPlayer(),0x95d5));
                choose(ctx,"Change colors");ctx.takeScreenshot("halfquilt");
                choose(ctx,"Our friendship");ctx.takeScreenshot("quiltrank");
                click(ctx,"< Back");
                game.getServer().runOnServer(s->MockCircle.patches(game.getConnection().getServerPlayer(),0xffff));
                for(int i=2;i<=8;i++){
                    choose(ctx,"Change colors");
                    ctx.takeScreenshot("cloth"+i%8);
                }
                choose(ctx,"Our firsts");ctx.takeScreenshot("quiltfirsts");choose(ctx,"Picnic for two");ctx.takeScreenshot("quiltpatch");
                click(ctx,"< Back");click(ctx,"< Back");
                ctx.runOnClient(mc->mc.gui.screen().resize(320,200));ctx.waitTicks(4);ctx.takeScreenshot("tinyquilt");
                ctx.runOnClient(mc->mc.gui.screen().resize(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight()));
                choose(ctx,"Frame a copy");ctx.takeScreenshot("quiltframe");
                if(has(ctx,"Retake"))throw new AssertionError("Retake is not a quilt action");
                click(ctx,"Close");ctx.takeScreenshot("quiltdiscard");click(ctx,"Keep editing");
                if(ctx.computeOnClient(SketchChecks::saved)!=before)throw new AssertionError("Preview saved automatically");
                click(ctx,"Keep privately");
                var expected=ctx.computeOnClient(mc->QuiltChecks.check(mc,before));
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    if(!ca.defnotean.pastelpetal.social.Social.diary(p).prints.isEmpty())throw new AssertionError("Private quilt created a map");
                });
                click(ctx,"Print a postcard");click(ctx,"Share & print");ctx.waitTicks(16);
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    var inv=p.getInventory();
                    var print=ca.defnotean.pastelpetal.social.Social.diary(p).prints.getFirst();
                    var colors=p.level().getMapData(new net.minecraft.world.level.saveddata.maps.MapId(print.id())).colors;
                    if(!java.util.Arrays.equals(colors,expected) || inv.countItem(Items.FILLED_MAP)!=1 ||
                        inv.countItem(Items.PAPER)!=0 || inv.countItem(Items.INK_SAC)!=0)throw new AssertionError("Wrong quilt or printing cost");
                });
                click(ctx,"Close");
                ctx.getInput().pressKey(InputConstants.KEY_J);ctx.waitForScreen(JournalScreen.class);
                choose(ctx,"Memories");choose(ctx,"My prints");choose(ctx,"Our quilt");ctx.waitTicks(10);ctx.takeScreenshot("quiltmap");
                return;
            }
            if ("social".equals(System.getProperty("petal.test"))) {
                game.getServer().runOnServer(s -> MockCircle.join(game.getConnection().getServerPlayer()));
                ctx.waitTicks(14);
                choose(ctx,"Friends");choose(ctx,"Invitations");choose(ctx,"Luna");
                ctx.takeScreenshot("ask");choose(ctx,"Accept");choose(ctx,"Index");
                choose(ctx,"Friends");choose(ctx,"My circle");choose(ctx,"Luna");ctx.takeScreenshot("friend");
                choose(ctx,"Shared adventure");ctx.takeScreenshot("coop");
                ctx.runOnClient(mc->mc.gui.screen().onClose());
                ctx.getInput().pressKey(InputConstants.KEY_F5);
                ctx.getInput().pressKey(InputConstants.KEY_F5);
                ctx.waitTicks(10);
                for(int i=0;i<5;i++) {
                    int which=i;
                    game.getServer().runOnServer(s -> MockCircle.perform(game.getConnection().getServerPlayer(),which));
                    ctx.waitTicks(i==1?18:24);
                    ctx.takeScreenshot("duo"+i);
                }
                return;
            }
            if ("cafe".equals(System.getProperty("petal.test"))) {
                game.getServer().runOnServer(s -> {
                    var p=game.getConnection().getServerPlayer();
                    gallery(p,1);
                    var at=p.blockPosition();
                    p.level().setBlockAndUpdate(at.offset(2,0,3),Workshop.get("cake_station").block().defaultBlockState());
                    p.level().setBlockAndUpdate(at.offset(-2,0,3),Workshop.get("cafe_register").block().defaultBlockState());
                    var f=(FurnitureEntity)p.level().getBlockEntity(at.offset(-2,0,3));
                    f.counter().owner=p.getStringUUID();
                    var supplied=new net.minecraft.world.item.Item[]{Items.WHEAT,Items.EGG,Items.GLASS_BOTTLE,Items.MILK_BUCKET,Items.CAKE,
                        Items.SUGAR,Items.CANDLE,Items.COCOA_BEANS,Items.GLOW_BERRIES,Items.PINK_PETALS,Items.SWEET_BERRIES};
                    int n=0;
                    for(var i:supplied)p.getInventory().setItem(n++,new ItemStack(i,i==Items.MILK_BUCKET||i==Items.CAKE?1:5));
                });
                choose(ctx,"Cookbook");ctx.takeScreenshot("cookbook");
                choose(ctx,"Sugar Oven");ctx.takeScreenshot("pastries");
                choose(ctx,"Butter Croissant");choose(ctx,"Bake one");ctx.takeScreenshot("baked");
                choose(ctx,"Index");choose(ctx,"Cookbook");choose(ctx,"Drink studio");ctx.takeScreenshot("drinkstudio");
                choose(ctx,"Flavor");choose(ctx,"Twilight");choose(ctx,"Topping");choose(ctx,"Boba pearls");
                choose(ctx,"Cup");choose(ctx,"Moon cup");choose(ctx,"Save favorite");ctx.takeScreenshot("moonmilk");
                choose(ctx,"Ingredients");choose(ctx,"Mix drink");ctx.takeScreenshot("drinkmixed");
                choose(ctx,"Index");choose(ctx,"Cookbook");choose(ctx,"Cake studio");choose(ctx,"Topping");choose(ctx,"Blossoms");
                choose(ctx,"Decoration");choose(ctx,"Birthday candles");ctx.takeScreenshot("customcake");
                choose(ctx,"Ingredients");choose(ctx,"Ice cake");ctx.takeScreenshot("iced");
                game.getServer().runOnServer(s -> {
                    var inv=game.getConnection().getServerPlayer().getInventory();
                    if(inv.countItem(ca.defnotean.pastelpetal.cafe.Recipes.DRINK)!=1 || inv.countItem(ca.defnotean.pastelpetal.cafe.Recipes.CAKE)!=1)
                        throw new AssertionError("Custom recipe failed");
                });
                choose(ctx,"Index");choose(ctx,"Cookbook");choose(ctx,"Run a café");choose(ctx,"Open till");
                ctx.takeScreenshot("till");choose(ctx,"Ring the bell");ctx.takeScreenshot("guest");
                choose(ctx,"Return to the kitchen");
                ctx.waitTicks(12);
                game.getServer().runOnServer(s -> {
                    var p=game.getConnection().getServerPlayer();
                    var pos=p.blockPosition();
                    for(int i=0;i<7;i++)ca.defnotean.pastelpetal.cafe.Visitor.invite(
                        p.level(),i,Vec3.atBottomCenterOf(pos.offset(3-i,0,4)),ignored->{});
                    p.teleportTo(p.level(),p.getX(),p.getY(),p.getZ()-1,java.util.Set.of(),0,7,false);
                });
                ctx.waitTicks(30);ctx.takeScreenshot("visitors");
                return;
            }
            if ("creative".equals(System.getProperty("petal.test"))) {
                ctx.runOnClient(mc -> mc.gui.screen().onClose());ctx.waitTicks(6);
                game.getServer().runOnServer(s -> game.getConnection().getServerPlayer().setGameMode(net.minecraft.world.level.GameType.CREATIVE));
                ctx.waitTicks(10);ctx.getInput().pressKey(InputConstants.KEY_E);
                ctx.waitForScreen(net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.class);
                ctx.waitTicks(10);
                ctx.runOnClient(mc->{
                    var items=net.minecraft.core.registries.BuiltInRegistries.ITEM;
                    var main=ca.defnotean.pastelpetal.item.ModCreativeTab.COZY_TAB.getDisplayItems();
                    var extras=ca.defnotean.pastelpetal.item.ModCreativeTab.KEEPSAKES.getDisplayItems();
                    var shown=new java.util.HashSet<net.minecraft.world.item.Item>();
                    var names=new java.util.ArrayList<String>();
                    int songs=0,plans=0,cards=0;
                    for(var list:java.util.List.of(main,extras))for(var stack:list) {
                        if(stack.isEmpty() || stack.getCount()!=1)throw new AssertionError("Invalid creative stack "+stack);
                        shown.add(stack.getItem());
                        String name=stack.getHoverName().getString();
                        if(name.contains(".pastelpetal.") || name.isBlank())names.add(name);
                        if(MusicBox.Song.read(stack)!=null)songs++;
                        if(ca.defnotean.pastelpetal.collection.Blueprints.read(stack)!=null)plans++;
                        if(CardBook.read(stack)!=null)cards++;
                    }
                    var missing=items.stream().filter(i->items.getKey(i).getNamespace().equals("pastelpetal") && !shown.contains(i)).toList();
                    System.out.println("Creative tabs "+main.size()+" + "+extras.size()+" entries for "+shown.size()+" items");
                    if(!missing.isEmpty() || !names.isEmpty())throw new AssertionError("Creative inventory gaps "+missing+" keys "+names);
                    if(plans!=Workshop.all().size() || songs<2 || cards!=CardBook.cards().size())
                        throw new AssertionError("Creative keepsakes "+plans+" plans, "+songs+" tunes, "+cards+" cards");
                });
                for(int i=0;i<2;i++){
                    int tab=i;
                    ctx.runOnClient(mc->{
                        var page=(net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen)mc.gui.screen();
                        var nav=(net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen)page;
                        var target=tab==0?ca.defnotean.pastelpetal.item.ModCreativeTab.COZY_TAB:ca.defnotean.pastelpetal.item.ModCreativeTab.KEEPSAKES;
                        nav.switchToPage(nav.getPage(target));
                        nav.setSelectedTab(target);
                        if(nav.getSelectedTab()!=target)throw new AssertionError("Wrong tab "+nav.getSelectedTab().getDisplayName());
                        var expected=target.getDisplayItems().stream().toList();
                        var actual=page.getMenu().items;
                        if(actual.size()!=expected.size())throw new AssertionError("Wrong inventory length "+actual.size()+" / "+expected.size());
                        for(int j=0;j<expected.size();j++)if(!ItemStack.matches(expected.get(j),actual.get(j)))
                            throw new AssertionError("Wrong stack on tab "+tab+" slot "+j);
                    });
                    for(int row=0;row<5;row++){
                        int step=row;
                        ctx.runOnClient(mc->{
                            var page=(net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen)mc.gui.screen();
                            page.getMenu().scrollTo(step/4f);
                        });
                        ctx.waitTicks(8);ctx.takeScreenshot("creative"+tab+"s"+step);
                    }
                }
                return;
            }
            if ("bookmarks".equals(System.getProperty("petal.test"))) {
                game.getServer().runOnServer(s -> {
                    var p=game.getConnection().getServerPlayer();
                    var diary=ca.defnotean.pastelpetal.social.Social.diary(p);
                    for(int i=1;i<=125;i++) {
                        var pet=new ca.defnotean.pastelpetal.entity.PetJournal.Card();
                        pet.name="Mochi "+i;pet.type="mochi_moose";
                        diary.pets.put(java.util.UUID.randomUUID().toString(),pet);
                    }
                });
                choose(ctx,"Pets");ctx.takeScreenshot("roster");
                choose(ctx,"Mochi 19");click(ctx,"< Back");
                if(!has(ctx,"Mochi 19"))throw new AssertionError("Lost roster bookmark");
                ctx.runOnClient(mc -> mc.gui.screen().children().stream()
                    .filter(x -> x instanceof net.minecraft.client.gui.components.EditBox).forEach(x->{
                        var field=(net.minecraft.client.gui.components.EditBox)x;
                        field.setValue("Mochi 125");
                        mc.gui.screen().setFocused(field);
                    }));
                ctx.waitTicks(4);ctx.takeScreenshot("typing");
                ctx.getInput().pressKey(InputConstants.KEY_RETURN);ctx.waitTicks(8);
                click(ctx,"Mochi 125");choose(ctx,"Pin companion");click(ctx,"< Back");click(ctx,"All companions");
                if(!has(ctx,"Mochi 125"))throw new AssertionError("Favorite not visible first");
                ctx.takeScreenshot("pinned");
                click(ctx,"< Back");choose(ctx,"Home");choose(ctx,"Crafting guide");choose(ctx,"Interiors");
                choose(ctx,"Backstage Vanity");ctx.takeScreenshot("fixedvanity");click(ctx,"< Back");
                if(!has(ctx,"Backstage Vanity"))throw new AssertionError("Lost recipe bookmark");
                click(ctx,"< Back");
                choose(ctx,"Clothes");click(ctx,"< Back");
                if(!has(ctx,"Clothes"))throw new AssertionError("Lost category bookmark");
                ctx.takeScreenshot("bookmarked");
                return;
            }
            if ("home".equals(System.getProperty("petal.test"))) {
                choose(ctx,"Home");ctx.takeScreenshot("emptyhome");
                click(ctx,"< Back");
                game.getServer().runOnServer(s -> {
                    var p=game.getConnection().getServerPlayer();
                    var level=p.level();
                    var pos=p.blockPosition();
                    var blocks=java.util.List.of(Blocks.LANTERN,Workshop.get("design_table").block(),Blocks.POPPY,
                        ca.defnotean.pastelpetal.block.ModBlocks.BUNNY_PLUSHIE,Workshop.get("kitchen_counter").block());
                    for(int i=0;i<blocks.size();i++)level.setBlockAndUpdate(pos.offset(i-2,0,3),blocks.get(i).defaultBlockState());
                    level.setBlockAndUpdate(pos.offset(0,0,2),Workshop.get("flower_arch").block().defaultBlockState());
                });
                ctx.waitTicks(45);
                choose(ctx,"Home");ctx.takeScreenshot("myhome");
                choose(ctx,"Decorating tips");ctx.takeScreenshot("mytips");
                choose(ctx,"How scoring works");ctx.takeScreenshot("myscore");
                click(ctx,"< Back");click(ctx,"< Back");
                choose(ctx,"Tea parties");click(ctx,"Join tea parties");ctx.takeScreenshot("teaparty");
                return;
            }
            if ("recipes".equals(System.getProperty("petal.test"))) {
                game.getServer().runOnServer(s -> {
                    var p=game.getConnection().getServerPlayer();
                    p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                    var bag=p.getInventory();
                    bag.clearContent();
                    bag.setItem(0,new ItemStack(Items.STICK,2));
                    bag.setItem(1,new ItemStack(Items.STRING,3));
                    bag.setItem(2,new ItemStack(Items.CHERRY_PLANKS,2));
                    bag.setItem(3,new ItemStack(Items.POPPY,1));
                });
                choose(ctx,"Home");choose(ctx,"Crafting guide");
                ctx.takeScreenshot("guide");
                ctx.runOnClient(mc -> mc.gui.screen().children().stream()
                    .filter(x -> x instanceof net.minecraft.client.gui.components.EditBox).forEach(
                        x -> ((net.minecraft.client.gui.components.EditBox)x).setValue("bloom box")));
                click(ctx,"Search");
                if(!has(ctx,"Seasonal Window Box"))ctx.takeScreenshot("searchresults");
                choose(ctx,"Seasonal Window Box");ctx.takeScreenshot("craftgrid");
                ctx.runOnClient(mc->mc.gui.screen().resize(320,200));ctx.waitTicks(6);ctx.takeScreenshot("tinygrid");
                ctx.runOnClient(mc->mc.gui.screen().resize(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight()));
                choose(ctx,"Any planks");ctx.takeScreenshot("alternatives");
                click(ctx,"< Back");click(ctx,"< Back");click(ctx,"< Back");
                choose(ctx,"Ready to craft");choose(ctx,"Butterfly Net");
                ctx.takeScreenshot("readynet");
                return;
            }
            if ("rooms".equals(System.getProperty("petal.test"))) {
                choose(ctx,"Home");choose(ctx,"Interiors");
                ctx.takeScreenshot("catalog");
                choose(ctx,"Bedroom");
                ctx.takeScreenshot("furnishings");
                choose(ctx,"Rosewater Canopy");ctx.takeScreenshot("bed");
                choose(ctx,"Crafting plan");ctx.takeScreenshot("plan");
                ctx.runOnClient(mc -> mc.gui.screen().onClose());
                ctx.waitTicks(6);
                for(int i=0;i<4;i++){
                    final int room=i;
                    game.getServer().runOnServer(s -> gallery(game.getConnection().getServerPlayer(),room));
                    ctx.waitTicks(26);
                    ctx.takeScreenshot("room"+room);
                }
                return;
            }
            if ("pets".equals(System.getProperty("petal.test"))) {
                game.getServer().runOnServer(server -> {
                    var p=game.getConnection().getServerPlayer();
                    var cat=ca.defnotean.pastelpetal.entity.ModEntities.SAKURA_KITTY.create(p.level(),net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
                    cat.setPos(p.position().add(1,0,1));
                    cat.tame(p);
                    cat.setCustomName(net.minecraft.network.chat.Component.literal("Truffle"));
                    p.level().addFreshEntity(cat);
                    ca.defnotean.pastelpetal.entity.PetJournal.memory(cat,p,"Our first day together");
                });
                ctx.waitTicks(12);
                click(ctx,"Pets");
                click(ctx,"Truffle");
                ctx.takeScreenshot("petcard");
                choose(ctx,"Dress up");
                choose(ctx,"Sky bow");
                ctx.takeScreenshot("petbow");
                choose(ctx,"Raincoat");
                ctx.takeScreenshot("raincoat");
                click(ctx,"< Back");
                choose(ctx,"Carry");
                ctx.waitFor(mc -> mc.gui.screen()==null);
                ctx.getInput().pressKey(InputConstants.KEY_F5);
                ctx.getInput().pressKey(InputConstants.KEY_F5);
                ctx.waitTicks(12);
                ctx.takeScreenshot("carry");
                return;
            }
            if ("fashion".equals(System.getProperty("petal.test"))) { fashion(ctx); return; }
            if(!"core".equals(System.getProperty("petal.test","core")))throw new AssertionError("Unknown client scenario");
            ctx.clickScreenButton("Profile");
            ctx.waitTicks(8);
            ctx.takeScreenshot("profile");
            ctx.clickScreenButton("Starter Basket");
            ctx.waitTicks(8);
            ctx.clickScreenButton("Claim my basket");
            ctx.waitTicks(8);
            ctx.clickScreenButton("Index");
            ctx.waitTicks(8);
            ctx.clickScreenButton("Quests");
            ctx.waitTicks(8);
            ctx.takeScreenshot("quests");
            ctx.clickScreenButton("Index");
            ctx.waitTicks(8);
            ctx.clickScreenButton("Settings");
            ctx.waitTicks(8);
            ctx.clickScreenButton("Journal theme");
            ctx.waitTicks(8);
            ctx.clickScreenButton("Midnight Bloom");
            ctx.waitTicks(8);
            ctx.takeScreenshot("themes");
            ctx.clickScreenButton("Index");
            ctx.waitTicks(8);
            ctx.runOnClient(mc -> mc.gui.screen().resize(320, 200));
            ctx.waitTicks(8);
            ctx.takeScreenshot("compact");
            ctx.runOnClient(mc -> mc.gui.screen().onClose());
            ctx.waitTicks(3);
        }
    }
}
