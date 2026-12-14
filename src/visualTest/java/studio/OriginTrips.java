package studio;

import ca.defnotean.pastelpetal.client.journal.JournalScreen;
import ca.defnotean.pastelpetal.client.journal.AlbumChecks;
import ca.defnotean.pastelpetal.client.journal.ControlChecks;
import ca.defnotean.pastelpetal.client.petalborn.GuideChecks;
import ca.defnotean.pastelpetal.client.studio.Settings;
import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.petalborn.*;
import ca.defnotean.pastelpetal.season.Showground;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.studio.Workshop;
import ca.defnotean.pastelpetal.studio.MusicBox;
import ca.defnotean.pastelpetal.studio.FurnitureEntity;
import ca.defnotean.pastelpetal.collection.CardBook;
import ca.defnotean.pastelpetal.nature.*;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;
import java.util.*;
import java.util.function.Consumer;
import static studio.VisualChecks.*;
import static ca.defnotean.pastelpetal.petalborn.Origin.*;
import static ca.defnotean.pastelpetal.petalborn.OriginItems.*;

/** Real Survival inputs on disposable terrain. Set up short trips, then use the packaged gift binding. */
final class OriginTrips {
    private final ClientGameTestContext ctx;
    private final TestSingleplayerContext game;
    private BlockPos land;
    private Origin current;
    OriginTrips(ClientGameTestContext ctx,TestSingleplayerContext game){this.ctx=ctx;this.game=game;}
    static void need(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private void host(Consumer<ServerPlayer> task){
        game.getServer().runOnServer(s->task.accept(game.getConnection().getServerPlayer()));
    }
    private void close(){
        ctx.runOnClient(mc->{if(mc.gui.screen()!=null)mc.gui.screen().onClose();});
        ctx.waitFor(mc->mc.gui.screen()==null,80);ctx.waitTicks(5);
    }
    private void shot(String name){ctx.takeScreenshot(name);}
    private void setup(){
        close();
        host(p->{
            land=p.blockPosition().below();
            p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();
            Showground.setTime(p,1,4000);
            p.level().resetWeatherCycle();
            for(int dx=-4;dx<=4;dx++)for(int dz=-2;dz<=14;dz++){
                var spot=land.offset(dx,0,dz);
                p.level().setBlockAndUpdate(spot,Blocks.GRASS_BLOCK.defaultBlockState());
                if(Math.abs(dx)==4 && dz%2==0)
                    p.level().setBlockAndUpdate(spot.above(),(dz%4==0?Blocks.PINK_TULIP:Blocks.CORNFLOWER).defaultBlockState());
            }
        });
        go(land.above(),0,12);
    }
    private void go(BlockPos feet,float yaw,float pitch){
        host(p->p.teleportTo(p.level(),feet.getX()+.5,feet.getY(),feet.getZ()+.5,Set.of(),yaw,pitch,false));
        ctx.waitTicks(10);
    }
    private void face(float yaw,float pitch){
        ctx.runOnClient(mc->{mc.player.setYRot(yaw);mc.player.setXRot(pitch);});
        ctx.waitTicks(5);
    }
    private void face(BlockPos pos){
        ctx.runOnClient(mc->{
            var shape=mc.level.getBlockState(pos).getShape(mc.level,pos);
            var at=shape.isEmpty()?Vec3.atCenterOf(pos):Vec3.atLowerCornerOf(pos).add(shape.bounds().getCenter());
            var d=at.subtract(mc.player.getEyePosition());
            mc.player.setYRot((float)Math.toDegrees(Math.atan2(-d.x,d.z)));
            mc.player.setXRot((float)-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance())));
        });
        ctx.waitTicks(5);
    }
    private void extraAt(BlockPos pos){
        ctx.getInput().holdKey(o->o.keyShift);
        try{
            ctx.waitTicks(7);
            ctx.runOnClient(mc->{
                var shape=mc.level.getBlockState(pos).getShape(mc.level,pos);
                var bounds=shape.bounds();
                var aim=Vec3.atLowerCornerOf(pos).add(bounds.getCenter().x,bounds.maxY-.031,bounds.getCenter().z);
                var d=aim.subtract(mc.player.getEyePosition());
                mc.player.setYRot((float)Math.toDegrees(Math.atan2(-d.x,d.z)));
                mc.player.setXRot((float)-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance())));
            });
            // A wandering animal can intercept the interaction crosshair. Gifts use a block ray.
            // Check that ray from both ends before the keypress, then verify the actual result.
            try{
                ctx.waitFor(mc->mc.gui.screen()==null && mc.player.isShiftKeyDown()
                    && mc.player.pick(Math.min(6,mc.player.blockInteractionRange()),1,false)
                        instanceof net.minecraft.world.phys.BlockHitResult b
                    && b.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK && b.getBlockPos().equals(pos),70);
                var aligned=new java.util.concurrent.atomic.AtomicBoolean();
                for(int tick=0;tick<30 && !aligned.get();tick++){
                    ctx.waitTicks(1);
                    host(p->aligned.set(AtPool.aiming(p,pos)));
                }
                need(aligned.get(),"Server did not aim at "+pos);
            }catch(AssertionError missed){
                ctx.runOnClient(mc->System.out.println("Target "+pos+" crosshair "+mc.hitResult
                    +" aimed "+mc.player.pick(mc.player.blockInteractionRange(),1,false)+" crouching="+mc.player.isShiftKeyDown()));
                shot("missedgarden");
                throw missed;
            }
            ctx.waitTicks(2);
            gift();
        }finally{ctx.getInput().releaseKey(o->o.keyShift);}
        ctx.waitTicks(5);
    }
    private void camera(CameraType view){
        ctx.runOnClient(mc->mc.options.setCameraType(view));ctx.waitTicks(3);
    }
    private void wear(Origin o){
        current=o;
        host(p->AtPool.awaken(p,o));
        ctx.waitFor(mc->Spirit.origin(Spirit.of(mc.player))==o,80);
        ctx.waitTicks(6);
    }
    private void stage(int expected){
        ctx.waitTicks(4);
        host(p->need(Petalborn.current(p)==current && Petalborn.book(p).path().stage()==expected,
            current+" stage "+expected+" "+AtPool.status(p)));
        ctx.waitFor(mc->Spirit.stage(Spirit.of(mc.player))==expected,80);
    }
    private void frame(Origin o){
        host(p->{
            var d=Social.diary(p);
            need(Epilogue.earned(d,o) && d.discoveries.contains("epilogue:"+o.id),
                "Missing "+o+" epilogue "+d.origins.path(o).epilogue+" "+AtPool.status(p));
        });
        ctx.waitFor(mc->Settings.preferences.storyFrame(o.ordinal()),100);
        System.out.println("Completed "+o+" and received "+Epilogue.of(o).frame());
    }
    private void kitten(){
        host(p->{
            var cat=ca.defnotean.pastelpetal.entity.ModEntities.SAKURA_KITTY.create(p.level(),net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            cat.setPos(p.position().add(1.5,0,1));cat.tame(p);
            cat.setOrderedToSit(true);
            p.level().addFreshEntity(cat);
        });
        ctx.waitTicks(5);
    }
    private void ready(boolean extra){
        int[] wait={0};host(p->wait[0]=AtPool.remaining(p,extra));
        if(wait[0]>0)ctx.waitTicks(wait[0]+2);
    }
    private void gift(){
        ctx.getInput().pressKey(InputConstants.KEY_V);
        ctx.waitTicks(6);
    }
    private void extra(){
        ctx.getInput().holdKey(o->o.keyShift);
        try{ctx.waitTicks(3);gift();}finally{ctx.getInput().releaseKey(o->o.keyShift);}
        ctx.waitTicks(4);
    }

    private void menu(String... labels){
        ctx.getInput().pressKey(InputConstants.KEY_J);ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(7);
        choose(ctx,"Petalborn");
        for(String label:labels)choose(ctx,label);
    }
    private void night(){
        host(p->{
            Showground.setTime(p,8,17500);
            p.level().resetWeatherCycle();
        });
        ctx.waitTicks(10);
    }
    private void crop(BlockPos floor){
        host(p->{
            p.level().setBlockAndUpdate(floor,Blocks.FARMLAND.defaultBlockState());
            p.level().setBlockAndUpdate(floor.above(),Blocks.WHEAT.defaultBlockState());
        });ctx.waitTicks(6);
    }
    void run(String scenario){
        setup();
        try{
            switch(scenario){
                case "originflight"->flutter();
                case "originclimb"->climb();
                case "originweather"->weather();
                case "originfox"->fox();
                case "originocean"->ocean();
                case "originriver"->river();
                case "originstars"->stars();
                case "originlantern"->lantern();
                case "originwoods"->woods();
                case "originhoney"->honey();
                case "origindream"->dream();
                case "origincrystal"->crystal();
                case "originsugar"->sugar();
                case "originherbs"->herbs();
                case "originhuman"->human();
                case "originmusic"->music();
                case "originornaments"->ornaments();
                case "originrain"->showers();
                case "originshore"->shoreline();
                case "originshelter"->shelter();
                case "origindim"->dim();
                case "originframes"->allFrames();
                case "originpool"->wishGarden();
                case "originguide"->guide();
                default->throw new IllegalStateException(scenario);
            }
            host(p->System.out.println("Test trip passed "+scenario+" "+AtPool.status(p)));
        }finally{
            host(p->System.out.println("End of "+scenario+" "+AtPool.status(p)));
            camera(CameraType.FIRST_PERSON);
        }
    }
    private BlockPos pool(){
        var water=land.above(5);
        host(p->{
            var world=p.level();
            for(int dx=-5;dx<=5;dx++)for(int dz=-6;dz<30;dz++){
                var cell=water.offset(dx,0,dz);
                world.setBlockAndUpdate(cell.below(4),Blocks.SAND.defaultBlockState());
                for(int dy=0;dy<4;dy++){
                    var wall=Math.abs(dx)==5 || dz==-6 || dz==29 || dz==0 && dx==0;
                    world.setBlock(cell.below(dy),(wall?Blocks.SAND:Blocks.WATER).defaultBlockState(),Block.UPDATE_CLIENTS);
                }
            }
        });
        go(water.above(),0,12);
        return water;
    }
    private void ocean(){
        var sea=pool();
        wear(SIREN);
        gift();stage(1);
        go(sea.south(4).below(3),0,8);
        ctx.waitTicks(83);stage(2);
        ctx.runOnClient(mc->need(mc.player.isUnderWater() && mc.player.getAirSupply()>=mc.player.getMaxAirSupply()-3,
            "Siren keeps full breath"));
        host(p->{
            var cod=net.minecraft.world.entity.EntityTypes.COD.create(p.level(),net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            cod.setPos(p.position().add(1,.6,2));p.level().addFreshEntity(cod);
        });
        ctx.waitTicks(8);gift();stage(4);shot("pearlsong");
        host(p->need(p.getInventory().contains(new ItemStack(PEARL)),"Singing near sand leaves a pearl"));
        camera(CameraType.THIRD_PERSON_BACK);face(0,-6);
        ctx.getInput().holdKey(o->o.keyUp);
        ctx.getInput().holdKey(o->o.keySprint);
        try{
            ctx.waitTicks(10);shot("sirenstroke");
            extra();stage(5);shot("sirencurrent");
        }finally{
            ctx.getInput().releaseKey(o->o.keyUp);
            ctx.getInput().releaseKey(o->o.keySprint);
        }
        host(p->need(p.getZ()>sea.getZ()+7,"Swimming current carries the player"));
        frame(SIREN);
        camera(CameraType.FIRST_PERSON);
        go(sea.south(8).below(3),0,5);
        wear(HUMAN);ctx.waitTicks(86);
        ctx.runOnClient(mc->need(mc.player.getAirSupply()<mc.player.getMaxAirSupply()-25,"Air drains after changing away from Siren"));
    }
    private void river(){
        var sea=pool();
        host(p->{
            var lagoon=ca.defnotean.pastelpetal.collection.Lagoon.ALL;
            ca.defnotean.pastelpetal.collection.Lagoon.welcome(p,lagoon.get(0));
            ca.defnotean.pastelpetal.collection.Lagoon.welcome(p,lagoon.get(1));
            need(!Petalborn.book(p).river,"Fish alone do not unlock an origin");
            var server=p.level().getServer();
            var lo=sea.offset(-4,-3,-3);var hi=sea.offset(4,3,18);
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
                "fillbiome "+lo.getX()+" "+lo.getY()+" "+lo.getZ()+" "+hi.getX()+" "+hi.getY()+" "+hi.getZ()+" minecraft:river");
        });
        go(sea.south(4).below(3),0,0);
        ctx.waitTicks(24);
        host(p->need(Petalborn.book(p).river && Petalborn.current(p)==null,"An underwater river discovery "+p.level().getBiome(p.blockPosition())));
        menu("Hidden paths");shot("otterfound");choose(ctx,OTTER.title);choose(ctx,"Begin ritual");
        choose(ctx,"Sunrise");choose(ctx,"Awaken as "+OTTER.title);current=OTTER;close();
        gift();stage(2);
        host(p->need(p.getInventory().contains(new ItemStack(SHELL)),"An otter finds a shell"));
        go(sea.above(),0,3);extra();shot("skipfirst");
        ctx.waitTicks(13);shot("skiprings");ctx.waitTicks(29);stage(4);
        go(sea.south(2),0,0);
        gift();stage(5);shot("riverdash");
        frame(OTTER);
    }
    private void feed(FieldKind kind){
        host(p->{
            var friend=Woodlander.visit(p.level(),kind,p.position().add(1,0,1));
            need(friend!=null,"Woodlander visits");
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(kind.favorite));
            friend.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
            need(Social.diary(p).count("fed")>0,"A snack for "+kind.title);
            if(Petalborn.current(p)==SPRITE)need(friend.walksWith(p),"Walking together");
        });
        ctx.waitTicks(5);
    }
    private void stars(){
        feed(FieldKind.BADGER);
        night();
        host(p->{p.setHealth(14);p.getFoodData().setFoodLevel(12);});
        wear(CELESTIAL);
        for(int k=0;k<3;k++){
            ready(false);
            face(k*45,-32);gift();
            if(k==0){ctx.waitTicks(22);shot("paperboat");}
        }
        ctx.waitTicks(26);
        host(p->{
            need(p.getHealth()>=15,"Healed by moonlight");
            need(Petalborn.book(p).aurora,"A fed friend and three signs under an aurora");
        });
        stage(4);
        menu("Make a wish","A swift return");shot("wishchoice");close();
        extra();ctx.waitTicks(12);shot("fallingwish");stage(5);
        host(p->need(p.hasEffect(MobEffects.SPEED),"Swift return"));
        for(int k=3;k<8;k++){
            ready(false);face(k*45,-32);gift();
        }
        frame(CELESTIAL);
        menu("Hidden paths",STAG.title,"Begin ritual","Twilight","Awaken as "+STAG.title);
        current=STAG;
        close();stage(1);
        var seed=land.south(3);
        host(p->p.level().setBlockAndUpdate(seed.above(),Blocks.OAK_SAPLING.defaultBlockState()));
        ctx.waitTicks(6);extraAt(seed.above());face(0,3);shot("auroraarch");stage(3);
        camera(CameraType.THIRD_PERSON_BACK);
        gift();shot("stagbound");ctx.waitTicks(20);stage(5);
        frame(STAG);
    }
    private void lantern(){
        // Observe, catch and release one specific night visitor using the ordinary net screen.
        host(p->{
            var visitor=Flutter.visit(p.level(),p.position().add(0,.85,1.55),FieldKind.MOON);
            need(visitor!=null,"Moth arrived");
            var net=new ItemStack(ButterflyNet.NET);
            p.setItemInHand(InteractionHand.MAIN_HAND,net);
            visitor.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
            need(ButterflyNet.guest(net)==FieldKind.MOON,"Caught the moon moth");
            net.getItem().use(p.level(),p,InteractionHand.MAIN_HAND);
        });
        ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(5);
        choose(ctx,"Release nearby");close();
        host(p->need(!Petalborn.book(p).butterflies && Social.diary(p).count("released")==1,"Must wait for night"));
        night();ctx.waitTicks(25);
        host(p->need(Petalborn.book(p).butterflies,"Hidden night visitor"));
        wear(MOTH);face(0,0);gift();stage(2);
        ctx.getInput().holdKey(o->o.keyUp);
        try{ctx.waitFor(mc->Spirit.stage(Spirit.of(mc.player))==3,140);}
        finally{ctx.getInput().releaseKey(o->o.keyUp);}
        stage(3);
        ctx.getInput().holdKey(o->o.keyUp);
        try{ctx.waitFor(mc->mc.player.distanceToSqr(Vec3.atBottomCenterOf(land.above()))>=625,150);}
        finally{ctx.getInput().releaseKey(o->o.keyUp);}
        face(180,13);extra();stage(4);shot("lanterntrail");
        ctx.getInput().holdKey(o->o.keyUp);
        try{ctx.waitFor(mc->Spirit.stage(Spirit.of(mc.player))==5,230);}
        finally{ctx.getInput().releaseKey(o->o.keyUp);}
        stage(5);
        frame(MOTH);
        host(p->need(p.distanceToSqr(Vec3.atBottomCenterOf(land.above()))<5,"Guided to the trailhead"));
    }
    private void woods(){
        wear(SPRITE);feed(FieldKind.BADGER);stage(2);
        var root=land.south(2);
        host(p->p.level().setBlockAndUpdate(root,Blocks.PODZOL.defaultBlockState()));
        face(0,35);gift();stage(3);
        var position=new Vec3[1];host(p->position[0]=AtPool.mushroom(p));
        var cap=BlockPos.containing(position[0]);
        face(cap);shot("morelsearch");
        // Look at the real mushroom, move until within reach, then listen again.
        ctx.getInput().holdKey(o->o.keyUp);
        try{ctx.waitFor(mc->mc.player.distanceToSqr(position[0])<1.25,100);}
        finally{ctx.getInput().releaseKey(o->o.keyUp);}
        gift();stage(4);shot("morelfind");
        host(p->need(p.getInventory().contains(new ItemStack(MOREL)),"A gift for the kitchen"));
        go(land.above(),0,18);var seed=land.south(3);crop(seed);
        extraAt(seed.above());stage(5);
        frame(SPRITE);
        host(p->need(p.level().getBlockState(seed.above()).getValue(CropBlock.AGE)>0,"Garden grew"));
    }
    private void honey(){
        wear(HONEY);
        host(p->{
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.GLASS_BOTTLE,2));
            p.level().setBlockAndUpdate(land.offset(-1,1,2),Blocks.CORNFLOWER.defaultBlockState());
            p.level().setBlockAndUpdate(land.offset(0,1,2),Blocks.POPPY.defaultBlockState());
            p.level().setBlockAndUpdate(land.offset(1,1,2),Blocks.OXEYE_DAISY.defaultBlockState());
        });
        ctx.waitTicks(5);
        for(int k=-1;k<=1;k++){
            ready(false);face(land.offset(k,1,2));gift();
        }
        stage(3);
        host(p->need(Petalborn.book(p).nectar==3,"Three different flowers"));
        camera(CameraType.THIRD_PERSON_FRONT);
        face(0,9);shot("honeyfriend");
        camera(CameraType.FIRST_PERSON);
        var seed=land.east(2);crop(seed);extraAt(seed.above());stage(4);
        host(p->need(p.level().getBlockState(seed.above()).getValue(CropBlock.AGE)>0,"Pollination"));
        ready(true);face(45,-22);extra();stage(5);
        frame(HONEY);
        host(p->need(p.getInventory().countItem(Items.HONEY_BOTTLE)==1 && Petalborn.book(p).nectar==0,"A bottle from nectar"));
        var hive=land.west(2).above();
        host(p->p.level().setBlockAndUpdate(hive,Blocks.BEEHIVE.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL,5)));
        ready(true);extraAt(hive);
        host(p->need(p.getInventory().countItem(Items.HONEY_BOTTLE)==2 && p.level().getBlockState(hive).getValue(BeehiveBlock.HONEY_LEVEL)==0,
            "A real hive is emptied"));
    }
    private void click(BlockPos pos,Direction side){
        ctx.runOnClient(mc->{
            var center=Vec3.atCenterOf(pos).relative(side,.5);
            mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(center,side,pos,false));
        });
        ctx.waitTicks(6);
    }
    private void select(Item item){
        ctx.runOnClient(mc->{
            var inv=mc.player.getInventory();
            for(int i=0;i<9;i++)if(inv.getItem(i).is(item)){
                inv.setSelectedSlot(i);return;
            }
            throw new AssertionError("Missing hotbar item "+item);
        });
        ctx.waitTicks(5);
    }
    private void crystal(){
        var ore=land.south(3).above();
        host(p->{
            var level=p.level();
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.GLASS,4));
            for(var q:BlockPos.betweenClosed(land.offset(-6,0,-5),land.offset(6,5,8))){
                int x=q.getX()-land.getX(),z=q.getZ()-land.getZ(),y=q.getY()-land.getY();
                if(y==0 || y==5 || Math.abs(x)==6 || z==8 || z==-5)
                    level.setBlockAndUpdate(q,Blocks.DEEPSLATE.defaultBlockState());
                else if(y==1)level.setBlockAndUpdate(q,Blocks.AIR.defaultBlockState());
            }
            level.setBlockAndUpdate(ore,Blocks.DIAMOND_ORE.defaultBlockState());
        });
        face(ore);ctx.waitTicks(24);shot("crystalbefore");
        wear(CRYSTAL);ctx.waitTicks(24);shot("crystalsight");gift();stage(3);shot("orechime");
        extraAt(ore);stage(4);
        select(CRYSTALS.get(2));click(ore.below().north(),Direction.UP);
        stage(5);
        host(p->need(p.level().getBlockState(ore.north()).is(((BlockItem)CRYSTALS.get(2)).getBlock()),"Placed the Tideglass Spire"));
        click(ore.north(),Direction.UP);shot("crystalnote");
        supply(CRYSTALS.get(0),CRYSTALS.get(1),CRYSTALS.get(3));
        for(int k:new int[]{0,1,3}){
            select(CRYSTALS.get(k));click(land.offset(k-2,0,2),Direction.UP);
        }
        frame(CRYSTAL);
        host(p->{
            p.getInventory().clearContent();
            var pieces=List.of(CRYSTALS.get(0),CRYSTALS.get(1),CRYSTALS.get(2),CRYSTALS.get(3),KNOT,LILY);
            for(int k=0;k<pieces.size();k++)p.level().setBlockAndUpdate(land.offset(k-2,1,2),((BlockItem)pieces.get(k)).getBlock().defaultBlockState());
            p.level().setBlockAndUpdate(ore,Blocks.AIR.defaultBlockState());
        });
        go(land.north(2).above(),-7,12);ctx.waitTicks(20);shot("glassgallery");
    }
    private void dream(){
        var bed=land.above().south(2);
        host(p->{
            var pink=Blocks.BED.pink().defaultBlockState().setValue(BedBlock.FACING,Direction.EAST);
            p.level().setBlock(bed,pink.setValue(BedBlock.PART,BedPart.FOOT),Block.UPDATE_CLIENTS);
            p.level().setBlock(bed.east(),pink.setValue(BedBlock.PART,BedPart.HEAD),Block.UPDATE_CLIENTS);
        });
        wear(DREAM);face(bed);
        menu("Butterfly companion",FieldKind.MOON.title);close();
        gift();stage(2);
        need(ctx.computeOnClient(mc->Spirit.has(Spirit.of(mc.player),Spirit.BUDDY)
            && Spirit.butterfly(Spirit.of(mc.player))==FieldKind.MOON.ordinal()),"Moon moth as companion");
        camera(CameraType.THIRD_PERSON_FRONT);face(0,5);shot("dreamfriend");
        camera(CameraType.FIRST_PERSON);face(bed);
        extra();stage(3);shot("dreambed");
        menu("Last dream");shot("dreamdoors");choose(ctx,"The vine");shot("dreamvine");close();
        stage(4);
        gift();stage(4);
        go(land.above().east(3),-90,27);ready(false);gift();stage(5);
        host(p->need(p.hasEffect(MobEffects.SLOW_FALLING) && Social.diary(p).discoveries.contains("dream:flower")
            && Petalborn.book(p).dream==0,"Complete a flower dream"));
        ctx.waitTicks(602);
        go(land.above(),0,15);face(bed);extra();
        menu("Last dream","The river");shot("dreamwater");close();
        host(p->p.level().setBlockAndUpdate(land.west(2),Blocks.WATER.defaultBlockState()));
        gift();
        host(p->need(p.hasEffect(MobEffects.WATER_BREATHING) && Social.diary(p).discoveries.contains("dream:river"),"Second letter"));
        frame(DREAM);
    }
    private void supply(Item... items){
        host(p->{for(var item:items)need(p.getInventory().add(new ItemStack(item)),"Supplying "+item);});
        ctx.waitTicks(5);
    }
    private void prepare(Item product,String screenshot){
        if(current==HUMAN)extra();else gift();
        ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(4);
        String name=ctx.computeOnClient(mc->Labels.item(new ItemStack(product)));
        choose(ctx,name);
        if(screenshot!=null)shot(screenshot);
        choose(ctx,"Make one");
        close();
        host(p->need(p.getInventory().countItem(product)>=1,"Did not make "+name+" "+AtPool.status(p)));
    }
    private void sugar(){
        wear(SUGAR);
        host(p->{
            int x=-1;
            for(String id:List.of("baking_station","espresso_machine","cake_station"))
                p.level().setBlockAndUpdate(land.offset(x++,1,3),Workshop.get(id).block().defaultBlockState());
        });
        supply(Items.SUGAR,Items.EGG,Items.SUGAR,Items.GLOW_BERRIES,Items.GLASS_BOTTLE,Items.SWEET_BERRIES,Items.MILK_BUCKET);
        prepare(MERINGUE,"sugaroven");stage(2);
        prepare(SODA,"moonbrew");stage(3);
        prepare(PARFAIT,"sugarcake");stage(4);
        host(p->need(p.getInventory().countItem(Items.BUCKET)==1 && p.getInventory().countItem(MERINGUE)==0,"A parfait uses a meringue and returns a bucket"));
        var pastry=ca.defnotean.pastelpetal.cafe.Recipes.BOOK.values().iterator().next().item();
        supply(pastry);select(pastry);extra();stage(5);
        host(p->need(p.getInventory().countItem(FROSTED)==1 && p.getInventory().countItem(pastry)==0,"A springy bun"));
        select(SODA);face(0,-23);
        ctx.getInput().holdKey(o->o.keyUse);
        try{ctx.waitTicks(42);}finally{ctx.getInput().releaseKey(o->o.keyUse);}
        host(p->need(p.hasEffect(MobEffects.DOLPHINS_GRACE) && p.getInventory().countItem(Items.GLASS_BOTTLE)==1,"A drink and an empty bottle, held "+p.getMainHandItem()+" swim "+p.hasEffect(MobEffects.DOLPHINS_GRACE)+" bottles "+p.getInventory().countItem(Items.GLASS_BOTTLE)));
        select(PARFAIT);shot("parfaitready");
        taste();supply(Items.SUGAR,Items.EGG);prepare(MERINGUE,null);
        select(MERINGUE);taste();
        frame(SUGAR);
    }
    private void taste(){
        face(0,-27);
        ctx.getInput().holdKey(o->o.keyUse);
        try{ctx.waitTicks(42);}finally{ctx.getInput().releaseKey(o->o.keyUse);}
        ctx.waitTicks(4);
    }
    private void herbs(){
        wear(WITCH);
        supply(Items.GLASS_BOTTLE,Items.DANDELION,Items.SWEET_BERRIES);
        prepare(TONIC,"herbs");stage(2);
        select(TONIC);face(0,-23);
        host(p->p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.POISON,250)));
        ctx.getInput().holdKey(o->o.keyUse);
        try{ctx.waitTicks(42);}finally{ctx.getInput().releaseKey(o->o.keyUse);}
        host(p->need(!p.hasEffect(MobEffects.POISON) && p.hasEffect(MobEffects.REGENERATION),"A restorative drink, held "+p.getMainHandItem()+" effects "+p.getActiveEffects()));
        var seed=land.south(3);crop(seed);extraAt(seed.above());stage(3);
        ctx.waitTicks(56);shot("witchgarden");ctx.waitTicks(68);
        host(p->need(p.level().getBlockState(seed.above()).getValue(CropBlock.AGE)>=4,"Three more growth pulses"));
        supply(Items.STRING,Items.STRING,Items.OXEYE_DAISY,Items.TORCH);
        prepare(KNOT,"hearthknot");stage(4);
        select(KNOT);
        var target=land.south(2);
        click(target,Direction.UP);click(target.above(),Direction.UP);stage(5);
        host(p->need(p.hasEffect(MobEffects.RESISTANCE),"Hearth protection"));
        shot("hearthlight");
        var other=land.east(2);
        crop(other);ready(true);extraAt(other.above());
        frame(WITCH);
    }
    private void human(){
        wear(HUMAN);gift();
        ctx.waitForScreen(net.minecraft.client.gui.screens.inventory.CraftingScreen.class);
        shot("travelbench");close();stage(2);
        supply(Items.WOOL.pink(),Items.WOOL.white(),Items.STRING);
        Item pillow=Workshop.get("bean_bag").item();
        prepare(pillow,"sewing");stage(3);
        kitten();
        select(pillow);click(land.south(2),Direction.UP);stage(4);
        var spot=land.offset(-1,1,2);
        host(p->p.level().setBlockAndUpdate(spot,((BlockItem)ca.defnotean.pastelpetal.item.ModItems.BUNNY_PLUSHIE).getBlock().defaultBlockState()));
        face(spot);click(spot,Direction.UP);stage(5);shot("humanwelcome");
        frame(HUMAN);
    }
    private void music(){
        var place=land.south(2).above();
        host(p->{
            p.level().setBlockAndUpdate(place,Workshop.get("music_box").block().defaultBlockState());
            for(var o:ALL)AtPool.wear(p,o,5,false);
            CardBook.refresh(p);
        });
        current=STAG;
        stage(5);
        supply(Items.PAPER,Items.PAPER,Items.INK_SAC);
        menu("Story keepsakes");shot("storyshelf");
        choose(ctx,"Card and sticker");shot("stagcard");
        choose(ctx,"Print a copy");choose(ctx,"Print a card");close();
        select(CardBook.CARD);
        host(p->need(CardBook.read(p.getMainHandItem()).id()==57,"The last print"));
        menu("Story keepsakes","Story tune");
        choose(ctx,"Copy onto paper");close();
        select(MusicBox.SCORE);
        host(p->{
            var song=MusicBox.storyTune(Social.diary(p),STAG);
            need(song.equals(MusicBox.Song.read(p.getMainHandItem())),"Copy keeps its origin melody");
            need(p.getInventory().countItem(Items.PAPER)==0 && p.getInventory().countItem(Items.INK_SAC)==0,"One card and one song");
        });
        wear(null);
        ctx.runOnClient(mc->mc.player.getInventory().setSelectedSlot(7));ctx.waitTicks(5);
        face(place);click(place,Direction.UP);
        ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(4);
        choose(ctx,"Story tunes");shot("finishedstories");
        choose(ctx,STAG.form());shot("stagmusic");choose(ctx,"Play in the room");close();
        ctx.waitTicks(12);
        host(p->{
            var f=(FurnitureEntity)p.level().getBlockEntity(place);
            need(f.selection()==MusicBox.CUSTOM && f.melody().equals(MusicBox.storyTune(Social.diary(p),STAG).notes()),
                "A music box plays the tune even when resting");
        });
        shot("originmusicbox");
    }
    private void ornaments(){
        var surface=land.south(2);
        host(p->{
            for(int dx=-2;dx<=2;dx++)for(int dz=-1;dz<=1;dz++)
                p.level().setBlockAndUpdate(surface.offset(dx,0,dz),Blocks.WATER.defaultBlockState());
            for(int dx:new int[]{-2,2})p.level().setBlockAndUpdate(surface.offset(dx,1,2),Blocks.AZALEA.defaultBlockState());
        });
        night();
        supply(LILY);select(LILY);face(surface);shot("lilybefore");
        ctx.getInput().holdKey(o->o.keyUse);
        try{ctx.waitTicks(2);}finally{ctx.getInput().releaseKey(o->o.keyUse);}
        ctx.waitTicks(14);shot("lilyplaced");
        host(p->{
            var level=p.level();
            need(level.getBlockState(surface.above()).is(((BlockItem)LILY).getBlock()),"Missing lily above water, got "
                +level.getBlockState(surface.above())+" over "+level.getBlockState(surface));
            need(level.getBlockState(surface).is(Blocks.WATER) && level.getFluidState(surface).isSource(),"Lost water");
            need(p.getInventory().countItem(LILY)==0,"Should spend one lily in Survival");
        });
        face(surface.above());ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        ctx.waitTicks(18);shot("lilyagain");
        host(p->need(Social.diary(p).nextMagicBell>p.level().getGameTime(),"Inactive lily"));
        ctx.getInput().holdKey(o->o.keyAttack);
        try{ctx.waitFor(mc->mc.level.getBlockState(surface.above()).isAir(),100);}
        finally{ctx.getInput().releaseKey(o->o.keyAttack);}
        ctx.waitTicks(16);
        go(surface.above(),0,0);
        ctx.waitFor(mc->mc.player.getInventory().countItem(LILY)==1,100);
        host(p->need(p.level().getFluidState(surface).isSource(),"Removing the lily drained water"));
    }
    private void weakness(){
        menu("Origin settings","Optional weakness");close();
        ctx.waitFor(mc->Spirit.has(Spirit.of(mc.player),Spirit.WEAK),90);
    }
    private void weak(Origin o){
        if(o.secret())host(p->{
            var c=Petalborn.book(p);
            c.butterflies=c.aurora=c.river=true;
        });
        wear(o);
        host(p->need(!Petalborn.book(p).path().weakness,"Weakness must start disabled"));
        weakness();
    }
    private void rain(boolean wet){
        host(p->{
            var w=p.level();var data=w.getWeatherData();
            data.setClearWeatherTime(wet?0:6000);
            data.setRainTime(6000);data.setRaining(wet);w.setRainLevel(wet?1:0);
            data.setThunderTime(6000);data.setThundering(false);w.setThunderLevel(0);
        });
        ctx.waitTicks(16);
        host(p->need(p.isInWaterOrRain()==wet && p.level().isRaining()==wet,"Rain fixture "+wet));
    }
    private void showers(){
        weak(FAIRY);rain(true);
        ctx.getInput().holdKey(o->o.keyJump);
        try{ctx.waitTicks(3);gift();shot("wetwings");}finally{ctx.getInput().releaseKey(o->o.keyJump);}
        ctx.waitTicks(16);stage(1);
        weak(HONEY);gift();stage(1);
        host(p->need(!Spirit.has(Spirit.of(p),Spirit.BUDDY),"A sheltered bee"));
        weak(MOTH);gift();stage(2);go(land.south(13).above(),180,8);extra();
        host(p->need(AtPool.timer(p)>170 && AtPool.timer(p)<=220,"Wet trail "+AtPool.timer(p)));
        stage(4);
        rain(false);ready(true);extra();
        host(p->need(AtPool.timer(p)>1150 && AtPool.timer(p)<=1200,"Dry trail "+AtPool.timer(p)));
        go(land.above(),0,0);stage(5);
        host(p->{
            for(int x=-1;x<=1;x++)for(int y=1;y<=4;y++)
                p.level().setBlockAndUpdate(land.offset(x,y,1),Blocks.OAK_PLANKS.defaultBlockState());
        });
        weak(FELINE);rain(true);
        ctx.getInput().holdKey(o->o.keyJump);ctx.getInput().holdKey(o->o.keyUp);
        try{
            ctx.waitTicks(31);stage(1);
            host(p->need(p.getY()<land.getY()+2.6,"No wet climbing"));
            rain(false);ctx.waitTicks(27);
            host(p->need(p.getY()>land.getY()+3.7,"Climb once dry "+AtPool.status(p)));
            stage(2);
        }finally{ctx.getInput().releaseKey(o->o.keyUp);ctx.getInput().releaseKey(o->o.keyJump);}
    }
    private void shoreline(){
        host(p->{
            for(int x=-3;x<=3;x++)for(int z=1;z<=6;z++)
                p.level().setBlockAndUpdate(land.offset(x,0,z),Blocks.WATER.defaultBlockState());
        });
        weak(OTTER);gift();stage(1);
        var edge=land.south(2).above();
        go(edge,0,7);gift();stage(2);
        go(land.above(),0,6);
        weak(KITSUNE);gift();stage(2);
        go(edge,0,10);extra();stage(2);
        host(p->need(AtPool.remaining(p,true)==0,"No cooldown for a declined echo"));
        go(land.above(),0,20);extra();stage(3);
        weak(SIREN);go(edge,0,6);gift();stage(1);
        host(p->need(AtPool.remaining(p,false)==0,"No cooldown for shallow water"));
        var ocean=pool();go(ocean.below().south(2),0,32);gift();stage(3);
        shot("deepsong");
    }
    private void shelter(){
        var tree=land.south(2);
        host(p->{
            p.level().setBlockAndUpdate(land,Blocks.STONE.defaultBlockState());
            p.level().setBlockAndUpdate(tree,Blocks.PODZOL.defaultBlockState());
        });
        weak(SPRITE);face(tree);gift();stage(1);
        host(p->p.level().setBlockAndUpdate(land,Blocks.GRASS_BLOCK.defaultBlockState()));
        gift();stage(2);
        var gem=tree.above();
        host(p->p.level().setBlockAndUpdate(gem,Blocks.EMERALD_ORE.defaultBlockState()));
        weak(CRYSTAL);face(gem);gift();stage(1);
        var roof=land.above(4);
        host(p->p.level().setBlockAndUpdate(roof,Blocks.OAK_PLANKS.defaultBlockState()));
        gift();stage(3);
        weak(CLOUD);gift();stage(1);
        host(p->p.level().setBlockAndUpdate(roof,Blocks.AIR.defaultBlockState()));
        gift();stage(2);
        go(land.above(),0,6);
        var bed=tree.above();
        host(p->{
            var pink=Blocks.BED.pink().defaultBlockState().setValue(BedBlock.FACING,Direction.EAST);
            p.level().setBlock(bed,pink.setValue(BedBlock.PART,BedPart.FOOT),Block.UPDATE_CLIENTS);
            p.level().setBlock(bed.east(),pink.setValue(BedBlock.PART,BedPart.HEAD),Block.UPDATE_CLIENTS);
        });
        weak(DREAM);face(bed);extra();stage(1);
        host(p->need(AtPool.remaining(p,true)==0,"No cooldown for an unsheltered dream"));
        host(p->p.level().setBlockAndUpdate(bed.above(3),Blocks.OAK_PLANKS.defaultBlockState()));
        extra();stage(2);
        host(p->{
            var level=p.level();
            level.setBlockAndUpdate(bed.above(3),Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(bed,((BlockItem)KNOT).getBlock().defaultBlockState());
        });
        weak(WITCH);face(bed);click(bed,Direction.NORTH);stage(1);
        host(p->need(!p.hasEffect(MobEffects.RESISTANCE),"Outdoor knot should wait"));
        host(p->p.level().setBlockAndUpdate(bed.above(3),Blocks.OAK_PLANKS.defaultBlockState()));
        click(bed,Direction.NORTH);stage(2);
        host(p->need(p.hasEffect(MobEffects.RESISTANCE),"Shelter should wake the knot"));
        shot("shelter");
    }
    private void dim(){
        weak(STAG);face(0,17);extra();
        host(p->need(AtPool.timer(p)>70 && AtPool.timer(p)<=110,"Short arch under sun"));
        stage(2);
        night();ready(true);extra();
        host(p->need(AtPool.timer(p)>200 && AtPool.timer(p)<=240,"Full arch after dark"));
        rain(true);
        weak(CELESTIAL);face(0,-30);extra();stage(1);
        host(p->need(!AtPool.basking(p) && AtPool.remaining(p,true)==0,"Moonlight waits for clear sky"));
        rain(false);extra();stage(2);
        host(p->need(AtPool.basking(p) && AtPool.remaining(p,true)>0,"Stars after rain"));
        shot("moonreturns");
    }
    private void chooseFrame(Origin o,boolean full){
        ctx.getInput().pressKey(ControlChecks.cameraKey());ctx.waitTicks(8);
        VisualChecks.click(ctx,"Take photo");ctx.waitTicks(28);
        VisualChecks.click(ctx,"Frame  ·  Bare");VisualChecks.click(ctx,"Stories");
        shot(full?"storyframes":"firstframe");
        for(var other:ALL)
            need(has(ctx,Epilogue.of(other).frame())==(full || other==o),"Unowned or missing frame "+other);
        if(full){
            VisualChecks.click(ctx,"Classic");VisualChecks.click(ctx,"Stories");
        }
        VisualChecks.click(ctx,Epilogue.of(o).frame());shot(full?"stagprint":"daisyprint");
        VisualChecks.click(ctx,"Keep privately");
        ctx.runOnClient(mc->AlbumChecks.frame(mc,Epilogue.FIRST_FRAME+o.ordinal()));
        VisualChecks.click(ctx,"Private album");
        shot(full?"stagroll":"daisyroll");close();
    }
    private void allFrames(){
        host(p->{
            for(var path:ALL){
                AtPool.wear(p,path,5,true);
                Petalborn.book(p).path().epilogue=255;
            }
            Comfort.sync(p);
        });
        current=STAG;stage(5);
        ctx.waitFor(mc->Settings.preferences.storyFrame(STAG.ordinal()),90);
        menu("Story keepsakes","Epilogue");shot("nightgarden");close();
        wear(null);
        chooseFrame(STAG,true);
    }
    private void wishes(BlockPos basin){
        face(basin);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(6);
    }
    private void wishGarden(){
        var basin=land.south(3).above();
        var piece=Workshop.get("wishing_pool");
        host(p->{
            var world=p.level();
            for(int side:new int[]{-1,1}){
                for(int dz=-2;dz<5;dz++){
                    var edge=basin.offset(side*(2+Math.max(dz,0)),0,dz);
                    world.setBlockAndUpdate(edge,(dz%2==0?Blocks.FLOWERING_AZALEA:Blocks.PINK_TULIP).defaultBlockState());
                    world.setBlockAndUpdate(edge.offset(side,0,0),(dz%3==0?Blocks.LANTERN:Blocks.AZALEA).defaultBlockState());
                }
                for(int dz=2;dz<=7;dz++){
                    var tree=basin.offset(side*(dz%2+3),0,dz);
                    for(int dy=0;dy<5;dy++)world.setBlockAndUpdate(tree.above(dy),Blocks.CHERRY_LOG.defaultBlockState());
                    for(var q:BlockPos.betweenClosed(tree.offset(-2,3,-2),tree.offset(2,5,2)))
                        if(world.isEmptyBlock(q))world.setBlockAndUpdate(q,Blocks.CHERRY_LEAVES.defaultBlockState());
                    if(dz==2)world.setBlockAndUpdate(tree.offset(-side,2,0),Blocks.SHROOMLIGHT.defaultBlockState());
                }
                world.setBlockAndUpdate(basin.offset(side,0,0),Blocks.PINK_TULIP.defaultBlockState());
                world.setBlockAndUpdate(basin.offset(side,0,1),Blocks.FLOWERING_AZALEA.defaultBlockState());
            }
            for(int x=-4;x<=4;x++)for(int z=2;z<9;z++){
                var q=basin.offset(x,-1,z);
                if(world.isEmptyBlock(q.above()))world.setBlockAndUpdate(q,Blocks.WATER.defaultBlockState());
                if((x*7+z)%5==0 && world.getBlockState(q).is(Blocks.WATER))
                    world.setBlockAndUpdate(q.above(),Blocks.LILY_PAD.defaultBlockState());
            }
            for(int x=-2;x<=2;x++)
                world.setBlockAndUpdate(basin.offset(x,0,9),(x%2==0?Blocks.FLOWERING_AZALEA:Blocks.LANTERN).defaultBlockState());
        });
        night();
        supply(piece.item());select(piece.item());face(0,28.4f);
        ctx.runOnClient(mc->need(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult b && b.getBlockPos().equals(basin.below()),
            "Aim at the top of the grass at "+basin.below()));
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        ctx.waitFor(mc->mc.level.getBlockEntity(basin) instanceof FurnitureEntity && mc.player.getMainHandItem().isEmpty(),90);
        ctx.waitTicks(6);wishes(basin);
        need(has(ctx,"Wish lanterns") && !has(ctx,"Replay my wish"),"Wishing Pool before a first song");
        shot("wishbook");choose(ctx,"Wish lanterns");choose(ctx,"Heart");choose(ctx,"Undo");
        choose(ctx,"Blossom");choose(ctx,"Butterfly");shot("wishsong");
        choose(ctx,"Star");choose(ctx,"Blossom");choose(ctx,"Undo");choose(ctx,"Heart");
        shot("wishfull");choose(ctx,"Release lanterns");
        ctx.waitFor(mc->mc.gui.screen()==null && mc.level.getBlockEntity(basin) instanceof FurnitureEntity f && f.selection()==228,80);
        host(p->need(Petalborn.book(p).current()==null && Petalborn.book(p).lanternSong==228,"Song before an awakening"));
        face(0,7);
        ctx.runOnClient(mc->{if(!mc.gui.hud.isHidden())mc.gui.hud.toggle();});
        ctx.waitTicks(34);shot("wishfirst");ctx.waitTicks(46);shot("wishlights");ctx.waitTicks(23);shot("wishparade");
        ctx.waitFor(mc->mc.level.getGameTime()-((FurnitureEntity)mc.level.getBlockEntity(basin)).started()>=WishingPool.DURATION,160);
        ctx.waitTicks(6);face(0,13);shot("wishpool");
        ctx.runOnClient(mc->{if(mc.gui.hud.isHidden())mc.gui.hud.toggle();});
        wishes(basin);choose(ctx,"Choose an origin");need(has(ctx,"Blossom Fairy"),"Path from a placed pool");close();
        wear(HONEY);
        host(p->{Social.diary(p).simple=true;Comfort.sync(p);});
        ctx.waitFor(mc->Settings.preferences.simple(),60);
        long[] first={0};
        ctx.runOnClient(mc->first[0]=((FurnitureEntity)mc.level.getBlockEntity(basin)).started());
        wishes(basin);choose(ctx,"Replay my wish");
        ctx.waitFor(mc->mc.gui.screen()==null && mc.level.getBlockEntity(basin) instanceof FurnitureEntity f &&
            f.selection()==228 && f.started()>first[0],70);
        face(0,7);ctx.waitTicks(61);
        ctx.runOnClient(mc->{
            var lit=ca.defnotean.pastelpetal.client.petalborn.PoolLight.read((FurnitureEntity)mc.level.getBlockEntity(basin),0);
            need(lit!=null && lit.still() && lit.stage()==1 && lit.song()==228 &&
                lit.tint()==Traits.Slot.COLOR.index(Spirit.traits(Spirit.of(mc.player))),"Quiet reflection after awakening");
        });
        shot("wishquiet");
    }
    private void guide(){
        wear(FAIRY);
        ctx.runOnClient(mc->need(GuideChecks.off(),"No guide until requested"));
        menu("My story","Make a landing","Pin this chapter");
        ctx.waitFor(mc->GuideChecks.showing(FAIRY,2,2),60);shot("whichchapter");close();
        face(0,20);shot("storynote");
        menu("My gifts","On-screen guide","Gift keys");
        ctx.waitFor(mc->GuideChecks.showing(FAIRY,3,2),60);shot("pinguide");close();shot("fieldnote");
        extraAt(land.south(2));
        ctx.waitFor(mc->GuideChecks.showing(FAIRY,3,1),100);
        ctx.runOnClient(GuideChecks::counters);
        ctx.waitTicks(82);shot("nextnote");
        extraAt(land.south(2).west());shot("coolnote");
        menu("My story","Three colors","Pin this chapter");close();
        ctx.waitFor(mc->GuideChecks.showing(FAIRY,3,4),60);
        wear(FELINE);
        ctx.waitFor(mc->GuideChecks.showing(FELINE,3,1),60);shot("catnote");
        wear(FAIRY);
        ctx.waitFor(mc->GuideChecks.showing(FAIRY,3,4),60);
        menu("Origin settings","On-screen guide","Follow in order","Story clue");
        ctx.waitFor(mc->GuideChecks.showing(FAIRY,1,0),60);close();shot("keysnote");
        menu("My gifts","On-screen guide","Hide guide");close();
        ctx.runOnClient(mc->need(GuideChecks.off(),"Hide both reminders"));
        host(p->need(Petalborn.book(p).guidance==0 && Petalborn.book(p).path().bookmark==0,
            "Hide and reset a selected chapter"));
    }
    private void flutter(){
        wear(FAIRY);
        camera(CameraType.THIRD_PERSON_BACK);
        ctx.getInput().holdKey(o->o.keyUp);ctx.getInput().holdKey(o->o.keyJump);
        try{
            ctx.waitTicks(4);
            gift();shot("fairyflight");
            ctx.waitTicks(14);stage(3);
        }finally{
            ctx.getInput().releaseKey(o->o.keyUp);ctx.getInput().releaseKey(o->o.keyJump);
        }
        camera(CameraType.FIRST_PERSON);ctx.waitTicks(24);
        go(land.above(),0,28);
        for(int k=0;k<3;k++){
            var target=land.offset(k-1,0,2);
            if(k>0){
                menu("Garden colors",k==1?"Cornflower":"Pink Tulip");
                close();ready(true);
            }
            extraAt(target);
            var bloom=k==0?Blocks.POPPY:k==1?Blocks.CORNFLOWER:Blocks.PINK_TULIP;
            host(p->need(p.level().getBlockState(target.above()).is(bloom),"Wrong flower "+bloom+" "+AtPool.status(p)));
        }
        stage(5);face(0,22);shot("fairygarden");
        menu("My story");shot("fairyfinished");choose(ctx,"Three colors");shot("lastseed");close();
        menu("Story keepsakes","Epilogue");shot("daisyplan");close();
        String[] colors={"Oxeye Daisy","Allium","Azure Bluet","Blue Orchid","Orange Tulip"};
        Block[] stems={Blocks.OXEYE_DAISY,Blocks.ALLIUM,Blocks.AZURE_BLUET,Blocks.BLUE_ORCHID,Blocks.ORANGE_TULIP};
        for(int k=0;k<colors.length;k++){
            go(land.above().south(5),180,28);
            var target=land.offset(k-2,0,3);
            menu("Garden colors",colors[k]);close();ready(true);
            extraAt(target);
            var stem=stems[k];
            ctx.waitFor(mc->mc.level.getBlockState(target.above()).is(stem),80);
            host(p->need(p.level().getBlockState(target.above()).is(stem),"Missing "+stem+" at "+target));
        }
        frame(FAIRY);
        menu("Story keepsakes","Epilogue");shot("daisyprize");close();
        face(180,28);chooseFrame(FAIRY,false);
    }
    private void climb(){
        host(p->{
            for(int x=-1;x<=1;x++)for(int y=1;y<=4;y++)
                p.level().setBlockAndUpdate(land.offset(x,y,1),Blocks.OAK_PLANKS.defaultBlockState());
        });
        wear(FELINE);face(0,0);
        camera(CameraType.THIRD_PERSON_BACK);
        ctx.getInput().holdKey(o->o.keyUp);ctx.getInput().holdKey(o->o.keyJump);
        try{
            ctx.waitTicks(14);shot("catclimb");ctx.waitTicks(18);
            host(p->need(p.getY()>land.getY()+3,"Did not climb "+AtPool.status(p)));
        }finally{
            ctx.getInput().releaseKey(o->o.keyUp);ctx.getInput().releaseKey(o->o.keyJump);
        }
        ctx.waitTicks(28);
        camera(CameraType.FIRST_PERSON);
        go(land.above(6).south(5),0,0);ctx.waitTicks(24);
        stage(3);
        host(p->need(p.getHealth()>=19.99f,"Should land without damage"));
        gift();ctx.waitTicks(65);stage(4);gift();
        night();kitten();face(45,-31);extra();stage(5);frame(FELINE);
        ctx.waitTicks(63);face(180,6);ctx.waitTicks(16);shot("moonsight");
        wear(null);ctx.waitTicks(20);shot("withoutmoonsight");
    }
    private void weather(){
        wear(CLOUD);face(0,36);
        ctx.getInput().holdKey(o->o.keyJump);
        try{
            gift();shot("cloudstep");ctx.waitTicks(42);
        }finally{ctx.getInput().releaseKey(o->o.keyJump);}
        ctx.waitTicks(12);stage(3);
        var field=land.south(3);
        crop(field);go(land.above(),0,18);
        // Sneaking changes eye height. Aim straight at the crop while the player is crouching.
        extraAt(field.above());
        stage(4);
        face(0,2);shot("shower");
        host(p->need(p.level().getBlockState(field.above()).getValue(CropBlock.AGE)>=2 && !p.level().isRaining(),"A garden-sized shower"));
        menu("Little weather","Sunbreak");close();ready(true);
        face(0,19);extra();face(0,0);shot("sunbreak");stage(5);
        menu("Little weather","Flurry");close();ready(true);
        face(0,19);extra();face(0,0);shot("flurry");
        frame(CLOUD);
    }
    private void fox(){
        wear(KITSUNE);gift();stage(2);
        need(ctx.computeOnClient(mc->Spirit.has(Spirit.of(mc.player),Spirit.FOX)),"Transformation");
        extra();stage(3);
        camera(CameraType.THIRD_PERSON_BACK);
        ctx.getInput().holdKey(o->o.keyUp);
        ctx.getInput().holdKey(o->o.keyJump);
        try{
            ctx.waitTicks(3);gift();shot("foxbound");ctx.waitTicks(10);
        }finally{
            ctx.getInput().releaseKey(o->o.keyJump);ctx.getInput().releaseKey(o->o.keyUp);
        }
        ctx.waitTicks(16);stage(4);
        camera(CameraType.FIRST_PERSON);
        host(p->need(p.position().distanceTo(Vec3.atBottomCenterOf(land.above()))>=4,"Pounce across four blocks"));
        face(180,13);shot("foxdoubles");
        ctx.getInput().holdKey(o->o.keyUp);
        try{ctx.waitFor(mc->Spirit.stage(Spirit.of(mc.player))==5,110);}
        finally{ctx.getInput().releaseKey(o->o.keyUp);}
        stage(5);
        frame(KITSUNE);
    }
}
