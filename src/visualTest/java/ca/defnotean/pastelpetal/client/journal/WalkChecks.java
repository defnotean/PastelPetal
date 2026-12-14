package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.entity.*;
import ca.defnotean.pastelpetal.nature.*;
import ca.defnotean.pastelpetal.season.Showground;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import static net.minecraft.world.level.block.Blocks.*;
import static ca.defnotean.pastelpetal.client.journal.NatureWalk.*;

public final class WalkChecks {
    private final ClientGameTestContext ctx;
    private final TestSingleplayerContext game;
    private BlockPos base;
    private Entity last;
    private int entityId;
    private WalkChecks(ClientGameTestContext context,TestSingleplayerContext world){ctx=context;game=world;}
    public static void run(ClientGameTestContext ctx,TestSingleplayerContext game){new WalkChecks(ctx,game).run();}
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private void click(String name){ctx.clickScreenButton(name);ctx.waitTicks(3);}
    private boolean has(String label){
        return ctx.computeOnClient(mc->mc.gui.screen().children().stream().anyMatch(
            child->child instanceof Button b && b.getMessage().getString().equals(label)));
    }
    private void lawn(ServerPlayer p){
        base=p.blockPosition().above(7);
        var level=p.level();
        for(int x=-7;x<=7;x++)for(int z=-3;z<11;z++){
            var pos=base.offset(x,-1,z);
            level.setBlockAndUpdate(pos,GRASS_BLOCK.defaultBlockState());
            if(z>=4 || Math.abs(x)>1){
                var flower=List.of(POPPY,ALLIUM,DANDELION,CORNFLOWER,OXEYE_DAISY,PEONY,AZURE_BLUET)
                    .get(Math.floorMod(x*16+z*5,7));
                if(flower!=PEONY)level.setBlockAndUpdate(pos.above(),flower.defaultBlockState());
            }
            if(z==6 || z==8 || Math.abs(x)==4){
                for(int i=1;i<=2;i++)level.setBlockAndUpdate(pos.above(i),FLOWERING_AZALEA_LEAVES.defaultBlockState());
                if((x+z)%3==0)level.setBlockAndUpdate(pos.above(3),CHERRY_LEAVES.defaultBlockState());
            }
            if(Math.abs(x)==2 && z==3){
                level.setBlockAndUpdate(pos.above(),OAK_FENCE.defaultBlockState());
                level.setBlockAndUpdate(pos.above(2),LANTERN.defaultBlockState());
            }
        }
        var b=Vec3.atBottomCenterOf(base);
        p.teleportTo(level,b.x,b.y,b.z,Set.of(),0f,15f,false);
    }
    private void pose(Subject subject){
        game.getServer().runOnServer(s->{
            var p=game.getConnection().getServerPlayer();
            var level=p.level();
            if(last!=null)last.discard();
            Showground.setTime(p,23,subject.group()==1?14920:7000);
            var pos=Vec3.atBottomCenterOf(base).add(0,0,subject==Subject.MOOSE?2.25:1.5);
            if(subject.kind!=null){
                if(subject.kind.winged())last=Flutter.visit(level,pos.add(0,1.2,0),subject.kind);
                else {
                    var animal=Woodlander.visit(level,subject.kind,pos);
                    animal.setNoAi(true);last=animal;
                }
            }else{
                var kinds=List.of(ModEntities.PASTEL_BUNNY,ModEntities.CORGI_PUP,ModEntities.SAKURA_KITTY,
                    ModEntities.STAR_FAIRY,ModEntities.PEACH_FOX,ModEntities.MOCHI_MOOSE);
                var pet=(AbstractPastelPetEntity)kinds.get(subject.ordinal()-12).create(level,EntitySpawnReason.TRIGGERED);
                pet.setNoAi(true);pet.setNoGravity(true);
                pet.setPos(pos.add(0,subject==Subject.FAIRY?.86:0,0));
                pet.accessory(subject.ordinal()-11);
                check(level.addFreshEntity(pet),"Could not add test pet");
                last=pet;
            }
            check(last!=null,"Could not add "+subject);
            last.setYRot(165);
            if(last instanceof LivingEntity living){living.setYHeadRot(165);living.setYBodyRot(165);}
            entityId=last.getId();
        });
        ctx.waitTicks(9);
        ctx.runOnClient(mc->{
            var e=mc.level.getEntity(entityId);
            check(e!=null && Subject.of(e)==subject,"Subject mismatch "+subject+" "+e);
            var v=e.getBoundingBox().getCenter().subtract(mc.player.getEyePosition());
            mc.player.setYRot((float)Math.toDegrees(Math.atan2(-v.x,v.z)));
            mc.player.setXRot((float)-Math.toDegrees(Math.atan2(v.y,v.horizontalDistance())));
        });
        ctx.waitTicks(3);
    }
    private void wall(boolean blocked){
        game.getServer().runOnServer(s->{
            var level=game.getConnection().getServerPlayer().level();
            for(int n=0;n<3;n++)level.setBlockAndUpdate(base.offset(0,n,1),(blocked?STONE:AIR).defaultBlockState());
        });
        ctx.waitTicks(6);
    }
    private static int count(Minecraft mc){
        try{return Film.roll(mc).size();}catch(IOException e){throw new AssertionError(e);}
    }
    private void shutter(){
        click("Take photo");
        ctx.waitForScreen(CameraScreen.class);
        ctx.waitTicks(4);
    }
    private void portrait(Subject subject,int expected){
        click(subject.title);
        pose(subject);
        ctx.runOnClient(LensChecks::snapshot);
        click("Viewfinder");
        if(subject==Subject.ROSEWING){
            click("Next");click("Previous");click("Grid");
            ctx.waitTicks(5);ctx.takeScreenshot("findrose");
            ctx.runOnClient(mc->{
                mc.player.setYRot(mc.player.getYRot()+90);
                check(focus(mc)==null,"Focusing outside the viewfinder");
                mc.player.setYRot(mc.player.getYRot()-90);
            });
            wall(true);
            ctx.runOnClient(mc->check(focus(mc)==null,"Found animal behind blocks"));
            wall(false);
            shutter();
            check(ctx.computeOnClient(mc->pictures(mc).isEmpty()),"Added a portrait before keeping it");
            click("Retake");click("Discard and retake");
        }
        ctx.runOnClient(mc->{
            LensChecks.lens(mc,CameraType.FIRST_PERSON);
            check(focus(mc)==subject,"Cannot frame "+subject+" got "+focus(mc));
        });
        if(subject==Subject.FAIRY)ctx.takeScreenshot("findfairy");
        shutter();
        ctx.runOnClient(mc->{
            LensChecks.restored(mc);
            check(Camera.mode==1,"A photo walk changed the regular lens");
        });
        if(subject==Subject.PUP)ctx.takeScreenshot("petportrait");
        click("Keep privately");
        ctx.runOnClient(mc->{
            var roll=pictures(mc);
            check(roll.size()==expected && roll.get(subject)!=null,"Missed portrait "+subject+" in "+roll.keySet());
        });
        click("Photo walks");ctx.waitTicks(3);
    }
    private void sheet(int group){
        ctx.waitTicks(6);
        ctx.takeScreenshot("walk"+group);
        check(has("Make collage"),"Missing completed collage "+group);
        click("Make collage");ctx.waitTicks(4);ctx.takeScreenshot("collage"+group);
        click("Keep privately");ctx.waitTicks(2);
        ctx.runOnClient(mc->{
            try{
                var last=Film.open(Film.roll(mc).getFirst());
                check(last.caption.contains(WALKS.get(group)),"Lost collage caption");
                var all=last.samples(384);
                var portraits=pictures(mc);
                int slot=0;
                for(var entry:subjects(group)){
                    var photo=Film.open(portraits.get(entry)).previewPixels(102);
                    int dx=21+(slot%3)*120,dy=65+(slot/3)*138;
                    for(int y=0;y<102;y++)for(int x=0;x<102;x++)
                        if(all[(dy+y)*384+dx+x]!=(photo[y*102+x]|0xff000000))throw new AssertionError("Wrong pixels "+entry);
                    slot++;
                }
            }catch(IOException e){throw new AssertionError(e);}
        });
        click("Photo walks");
    }
    private static void damage(Minecraft mc){
        try{
            var dir=Film.directory(mc);
            Files.writeString(dir.resolve(Subject.PUP.id+".portrait"),"../not-a-picture.png");
            Files.writeString(dir.resolve(Subject.KITTY.id+".portrait"),"0".repeat(120));
            Files.delete(pictures(mc).get(Subject.FAIRY));
            Files.writeString(pictures(mc).get(Subject.BUNNY),"Bad picture");
            check(pictures(mc).size()==15 && pictures(mc).containsKey(Subject.FOX),"Shortcut check");
        }catch(IOException e){throw new AssertionError(e);}
    }
    private void run(){
        ctx.runOnClient(mc->{
            check(System.getenv("PETAL_QA_DESKTOP")!=null,"Needs a private desktop");
            check(mc.getUser().getName().startsWith("WalkQA") && count(mc)==0,"Needs a clean QA profile");
        });
        game.getServer().runOnServer(s->lawn(game.getConnection().getServerPlayer()));
        ctx.waitTicks(10);
        click("Scene");
        click("Photo walks");
        ctx.takeScreenshot("walkfirst");
        int expected=0;
        for(var subject:ALL){
            int group=subject.group();
            if(subject.ordinal()%6==0 && group>0)click(WALKS.get(group)+"  0/6");
            portrait(subject,++expected);
            if(expected==3)ctx.takeScreenshot("halfwalk");
            if(expected%6==0)sheet(group);
        }
        var original=ctx.computeOnClient(mc->pictures(mc).get(Subject.PUP));
        portrait(Subject.PUP,18);
        ctx.runOnClient(mc->check(count(mc)==22 && !pictures(mc).get(Subject.PUP).equals(original) &&
            Files.isRegularFile(original),"Retaking a portrait overwrote its original"));
        click("Open photo");
        check(has("Browse photos"),"Cannot open the pinned portrait");
        click("Take another");
        ctx.runOnClient(WalkChecks::damage);
        click("Photo walks");click("Companions  3/6");ctx.waitTicks(14);
        check(has("Companions  2/6") && !has("Make collage"),"Unreadable portrait was counted");
        click(Subject.FOX.title);
        check(has("Open photo"),"One bad portrait blocked another");
        click("Back");
        check(has("Selfie"),"Didn't restore the user's lens");
        System.out.println("Checked all 18 animals and 3 six-photo collages, retakes, blocked subjects and incomplete files");
    }
}
