package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.entity.AbstractPastelPetEntity;
import ca.defnotean.pastelpetal.nature.Flutter;
import ca.defnotean.pastelpetal.nature.Woodlander;
import java.io.IOException;
import java.nio.file.Files;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;

/** An ordinary generated Overworld, with time, weather, AI, wild spawning and Survival all enabled.
 * No summons, jumps between coordinates, world edits, inventory grants or server commands. */
public final class WildStart {
    private WildStart(){}
    public static void settings(WorldCreationUiState state){
        state.setWorldType(state.getNormalPresetList().stream().filter(e->e.preset().is(WorldPresets.NORMAL)).findFirst().orElseThrow());
        state.setGameMode(WorldCreationUiState.SelectedGameMode.SURVIVAL);
        state.setDifficulty(Difficulty.NORMAL);
        state.setAllowCommands(false);
        state.setSeed("219913");
        var rules=state.getGameRules();
        rules.set(GameRules.RESPAWN_RADIUS,0,null);
        state.setGameRules(rules);
    }
    private static void need(boolean ok,String reason){if(!ok)throw new AssertionError(reason);}
    private static boolean valid(Minecraft mc,Entity e){
        double distance=mc.player.distanceToSqr(e);
        return (e instanceof Flutter || e instanceof Woodlander) && e.isAlive() && distance<125 && distance>1
            && mc.player.hasLineOfSight(e) && !e.isInvisibleTo(mc.player);
    }
    private static int find(Minecraft mc){
        return mc.level.getEntities(mc.player,mc.player.getBoundingBox().inflate(12),e->valid(mc,e))
            .stream().min(Comparator.comparingDouble(e->mc.player.distanceToSqr(e))).map(Entity::getId).orElse(-1);
    }
    private static void aim(Minecraft mc,Entity e){
        var v=e.getBoundingBox().getCenter().subtract(mc.player.getEyePosition());
        mc.player.setYRot((float)Math.toDegrees(Math.atan2(-v.x,v.z)));
        mc.player.setXRot((float)-Math.toDegrees(Math.atan2(v.y,v.horizontalDistance())));
    }
    private static void inspect(TestSingleplayerContext game){
        game.getServer().runOnServer(server->{
            var player=game.getConnection().getServerPlayer();
            var world=player.level();
            var rules=world.getGameRules();
            var spot=player.blockPosition();
            need(world.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator,"Expected normal terrain");
            need(player.gameMode.getGameModeForPlayer()==GameType.SURVIVAL && player.getInventory().isEmpty(),"New survival player");
            need(rules.get(GameRules.SPAWN_MOBS) && rules.get(GameRules.ADVANCE_TIME) && rules.get(GameRules.ADVANCE_WEATHER),"Expected default game rules");
            var area=player.getBoundingBox().inflate(60);
            var pets=world.getEntitiesOfClass(AbstractPastelPetEntity.class,area);
            System.out.println("Wild start "+world.getSeed()+" / "+spot+" in "+world.getBiome(spot).unwrapKey()+
                " under open sky "+world.canSeeSky(spot.above())+", companions "+pets.size());
            pets.forEach(pet->System.out.println("Found a "+pet.getType()+" on "+world.getBlockState(pet.blockPosition().below())));
        });
    }
    public static void run(ClientGameTestContext ctx,TestSingleplayerContext game){
        inspect(game);
        ctx.runOnClient(mc->mc.gui.screen().onClose());
        ctx.waitFor(mc->mc.gui.screen()==null,60);
        ctx.waitTicks(20);
        ctx.takeScreenshot("wildspawn");
        int id=-1;
        for(int step=0;step<180 && id<0;step++){
            if(step%30==0)game.getServer().runOnServer(s->ca.defnotean.pastelpetal.nature.FieldWatch.report(game.getConnection().getServerPlayer()));
            if(step%30==0)ctx.runOnClient(mc->{
                var p=mc.player;
                var visitors=mc.level.getEntities(p,p.getBoundingBox().inflate(24),e->e instanceof Flutter || e instanceof Woodlander);
                System.out.println("Fieldwatch "+p.blockPosition()+" at "+mc.level.getOverworldClockTime()+
                    ", visitors "+visitors.size()+", sky "+mc.level.canSeeSky(p.blockPosition().above()));
            });
            id=ctx.computeOnClient(WildStart::find);
            if(id<0)ctx.waitTicks(12);
        }
        need(id!=-1,"No visible wildlife during the walk");
        final int target=id;
        var animal=ctx.computeOnClient(mc->{
            var found=mc.level.getEntity(target);
            aim(mc,found);
            return NatureWalk.Subject.of(found);
        });
        need(animal!=null && animal.kind!=null,"A real wild visitor");
        ctx.waitTicks(4);ctx.takeScreenshot("wildarrival");
        ctx.runOnClient(mc->{LensChecks.snapshot(mc);Camera.open(mc);});
        ctx.clickScreenButton("Photo walks");
        ctx.waitForScreen(PhotoWalkScreen.class);
        if(animal.group()!=0)ctx.clickScreenButton(NatureWalk.WALKS.get(animal.group())+"  0/6");
        ctx.clickScreenButton(animal.title);
        ctx.clickScreenButton("Viewfinder");
        ctx.waitForScreen(ViewfinderScreen.class);
        ctx.clickScreenButton("Zoom 1x");ctx.clickScreenButton("Zoom 2x");ctx.clickScreenButton("Zoom 3x");
        ctx.waitTicks(4);
        ctx.runOnClient(mc->LensChecks.zoom(mc,4));
        ctx.runOnClient(mc->aim(mc,mc.level.getEntity(target)));
        ctx.waitTicks(4);
        ctx.takeScreenshot("wildfocus");
        ctx.runOnClient(mc->{aim(mc,mc.level.getEntity(target));need(NatureWalk.focus(mc)==animal,"Camera cannot see "+animal.title);});
        ctx.clickScreenButton("Take photo");
        ctx.waitForScreen(CameraScreen.class);
        ctx.waitTicks(3);
        ctx.clickScreenButton("Keep privately");
        ctx.waitTicks(5);
        ctx.runOnClient(mc->{
            need(Camera.magnification()==1,"Did not reset lens");
            var photos=NatureWalk.pictures(mc);
            need(photos.containsKey(animal),"No new portrait of "+animal.title);
            try{
                var file=photos.get(animal);
                need(Files.size(file)>6000 && Film.open(file).caption.isBlank(),"Unexpected photo");
                System.out.println("Wild start portrait: "+animal.title+" / "+Files.size(file)+" bytes");
            }catch(IOException e){throw new AssertionError(e);}
        });
        ctx.takeScreenshot("wildportrait");
    }
}
