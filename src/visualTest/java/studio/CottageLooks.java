package studio;

import ca.defnotean.pastelpetal.fashion.*;
import ca.defnotean.pastelpetal.petalborn.*;
import ca.defnotean.pastelpetal.season.Showground;
import ca.defnotean.pastelpetal.social.Social;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.CameraType;
import net.minecraft.world.level.GameType;

import static ca.defnotean.pastelpetal.fashion.Look.Slot.*;
import static ca.defnotean.pastelpetal.petalborn.Origin.*;

/** Fit all sixteen special forms over real outfits in a disposable copy of Honeybell. */
final class CottageLooks {
    private final ClientGameTestContext ctx;
    private final TestSingleplayerContext game;
    CottageLooks(ClientGameTestContext ctx,TestSingleplayerContext game){this.ctx=ctx;this.game=game;}
    private record Scene(Origin path,double x,double z,float heading,int time,int set,int coat,int fabric,int trim,
                         int accent,int hair,int tint) {
        Look outfit(){
            return Look.SETS.get(set).change(TOP,coat).change(BASE,fabric).change(TRIM,trim).change(ACCENT,accent)
                .change(HAT,0).change(FACE,0).change(HAIR,hair).change(HAIR_TINT,tint);
        }
    }
    private static final List<Scene> CAST=List.of(
        new Scene(FAIRY,-1.8,-5.3,177,2500,0,2,0,13,2,2,5),
        new Scene(SIREN,-6.5,-4.2,222,11400,4,8,12,13,15,5,21),
        new Scene(FELINE,-3.8,2.4,184,12800,2,3,9,10,1,1,20),
        new Scene(KITSUNE,-2.5,3.4,158,11750,7,10,16,1,22,3,6),
        new Scene(SPRITE,-12.2,-5.3,17,5900,1,5,4,3,1,4,5),
        new Scene(HONEY,5.1,-5.8,13,3600,1,5,7,1,18,2,18),
        new Scene(CELESTIAL,-1.4,-8.6,186,13810,2,16,21,11,22,5,9),
        new Scene(CLOUD,6,10.3,7,8100,4,4,14,13,11,1,18),
        new Scene(WITCH,-11.9,-5.7,342,12400,6,13,4,13,7,5,6),
        new Scene(SUGAR,-3.6,6.4,175,3500,7,11,2,1,0,4,5),
        new Scene(CRYSTAL,-1.6,-8.6,181,13100,2,8,10,9,15,3,8),
        new Scene(HUMAN,1.3,-4.5,198,4700,3,1,6,17,7,6,18),
        new Scene(DREAM,6,11.6,179,12100,5,4,10,13,11,2,9),
        new Scene(MOTH,-4.5,3.1,161,14600,3,9,20,1,22,4,8),
        new Scene(OTTER,-5.8,-4.4,246,7300,4,12,12,1,7,6,5),
        new Scene(STAG,-2.4,-6.1,182,14280,6,14,12,15,1,4,18)
    );

    private void frame(Scene scene){
        // Fence and lantern collisions can silently collapse a third-person portrait.
        for(int offset:new int[]{0,9,-9,18,-18,26,-26,35,-35}){
            if(offset!=0){
                ctx.runOnClient(mc->mc.player.setYRot(scene.heading+offset));
                ctx.waitTicks(6);
            }
            double distance=ctx.computeOnClient(mc->mc.gameRenderer.mainCamera().position().distanceTo(mc.player.getEyePosition()));
            if(distance>=3.85 && distance<4.2){
                System.out.println("Framed "+scene.path+" at "+distance+" blocks, offset "+offset);
                return;
            }
        }
        throw new AssertionError("No clear view of "+scene.path);
    }

    void run(){
        var oldView=ctx.computeOnClient(mc->mc.options.getCameraType());
        var fov=ctx.computeOnClient(mc->mc.options.fov().get());
        boolean hidden=ctx.computeOnClient(mc->mc.gui.hud.isHidden());
        try{
            ctx.runOnClient(mc->{
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                if(!hidden)mc.gui.hud.toggle();
                mc.options.fov().set(52);
            });
            var seen=EnumSet.noneOf(Origin.class);
            for(var scene:CAST){
                var o=scene.path;
                var look=scene.outfit();
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    if(!p.isCreative())p.setGameMode(GameType.CREATIVE);
                    for(int id=0;id<8;id++)Social.diary(p).collect("festival:"+id);
                    p.level().resetWeatherCycle();
                    Showground.setTime(p,8,scene.time);
                    Honeybell.move(p,scene.x,scene.z,0,scene.heading,-5);
                    Salon.wear(p,look);
                    if(!Salon.worn(p).equals(look.encode()))throw new AssertionError("Could not coordinate "+o);
                    AtPool.wear(p,o,5,true);
                });
                ctx.waitFor(mc->Spirit.origin(Spirit.of(mc.player))==o && Spirit.has(Spirit.of(mc.player),Spirit.FORM)
                    && Spirit.stage(Spirit.of(mc.player))==5 && Salon.worn(mc.player).equals(look.encode()),120);
                ctx.waitTicks(21);
                frame(scene);
                if(o==FAIRY || o==SIREN || o==STAG || o==DREAM)ctx.takeScreenshot("light"+o.id);
                ctx.waitTicks(48);
                ctx.takeScreenshot("portrait"+o.id);
                if(!seen.add(o))throw new AssertionError("Repeated "+o);
            }
            if(seen.size()!=Origin.ALL.size())throw new AssertionError("Missing outfit");
            System.out.println("Checked "+seen.size()+" complete Petalborn outfits at Honeybell Cottage");
        }finally{
            ctx.runOnClient(mc->{
                if(mc.gui.hud.isHidden()!=hidden)mc.gui.hud.toggle();
                mc.options.fov().set(fov);mc.options.setCameraType(oldView);
            });
        }
    }
}
