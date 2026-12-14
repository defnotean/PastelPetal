package ca.defnotean.pastelpetal.petalborn;

import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.gameplay.Supplies;
import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import ca.defnotean.pastelpetal.social.Social;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.*;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import static ca.defnotean.pastelpetal.petalborn.Origin.*;
import static ca.defnotean.pastelpetal.petalborn.Petalborn.*;
import static ca.defnotean.pastelpetal.petalborn.Spirit.*;

final class Tides {
    private Tides(){}
    static boolean water(ServerPlayer p,BlockPos pos){
        return p.level().isLoaded(pos) && p.level().getFluidState(pos).is(FluidTags.SWIMMABLE);
    }
    static void swim(ServerPlayer p,Journey j){
        if(j.pebble!=null && !j.pebble.advance(p))j.pebble=null;
        if(!p.isUnderWater()){j.immersed=0;return;}
        if(j.origin==SIREN) {
            if(p.getAirSupply()<p.getMaxAirSupply())p.setAirSupply(p.getMaxAirSupply());
            if(++j.immersed==80)moment(p,SIREN,0);
        } else if(p.tickCount%3==0 && p.getAirSupply()>0 && p.getAirSupply()<p.getMaxAirSupply())
            p.setAirSupply(p.getAirSupply()+1);
    }
    private static boolean seabed(ServerPlayer p){
        var pos=p.blockPosition();
        for(int n=0;n<5;n++){
            var q=pos.below(n);
            if(!p.level().isLoaded(q))return false;
            var block=p.level().getBlockState(q);
            if(block.is(Blocks.SAND)||block.is(Blocks.RED_SAND)||block.is(Blocks.CLAY)||block.is(Blocks.GRAVEL))return true;
            if(!water(p,q))break;
        }
        return false;
    }
    static boolean pocket(ServerPlayer p,Item item,boolean pearl){
        var c=book(p);
        long now=p.level().getGameTime();
        if(Journey.waiting(now,pearl?c.pearlAfter:c.shellAfter))return false;
        var gift=new ItemStack(item);
        if(!Supplies.fits(p,gift))return false;
        Supplies.deliver(p,gift);
        if(pearl)c.pearlAfter=now+1800;else c.shellAfter=now+1200;
        CozyProfileManager.markDirty();
        return true;
    }
    static String act(ServerPlayer p,Journey j,boolean alt){
        var pos=p.position();
        var feet=p.blockPosition();
        if(j.origin==OTTER && alt){
            if(j.pebble!=null)return "Wait for the last ripple";
            if(p.isUnderWater())return "Surface to skip a stone";
            if(p.getXRot()<-15 || p.getXRot()>65)return "Aim almost level across a stretch of water";
            j.pebble=new Pebble(p);
            j.pause(p,true,25);
            return "Watch the ripples";
        }
        if(j.origin==OTTER){
            if(p.isUnderWater() && seabed(p)){
                j.pause(p,false,28);
                boolean got=pocket(p,OriginItems.SHELL,false);
                moment(p,OTTER,1);
                Spirit.scene(p,Scene.RIPPLE,1,pos,35);
                return got?"Found a River Shell":"Riverbed  ·  Leave room for a shell and come back in a minute";
            }
            if(!p.isInWater() && !water(p,feet.below()) && !water(p,BlockPos.containing(pos.add(Passage.forward(p)).add(0,-.3,0))))
                return "Slide from the water’s edge";
            if(book(p).path().weakness && !p.isInWater())return "Dip your paws in the water first";
            j.pause(p,false,30);
            Passage.lift(p,Passage.forward(p).scale(.97).add(0,.24,0));
            j.liftUntil=j.now(p)+16;
            Spirit.scene(p,Scene.RIPPLE,2,pos,30);
            moment(p,OTTER,0);
            return "River slide";
        }
        if(!p.isInWater())return "Come into the water";
        if(alt){
            j.pause(p,true,46);
            var direction=p.getLookAngle().normalize();
            Passage.lift(p,direction.scale(1.12));
            Passage.gentle(p,MobEffects.DOLPHINS_GRACE,72);
            j.liftUntil=j.now(p)+31;
            Spirit.scene(p,Scene.RIPPLE,3,pos,28);
            moment(p,SIREN,2);
            return "Riding the current";
        }
        if(book(p).path().weakness && (!p.isUnderWater() || !water(p,feet.below())))return "Find deeper water for your song";
        j.pause(p,false,54);
        Spirit.scene(p,Scene.RIPPLE,0,pos,52);
        Spirit.scene(p,Scene.NOTE,SIREN.ordinal(),p.getEyePosition(),p.getLookAngle(),50);
        int drawn=0;
        for(var fish:p.level().getEntitiesOfClass(AbstractFish.class,p.getBoundingBox().inflate(8),
                f->f.isAlive() && f.isInWater() && !f.isPassenger())){
            if(p.isUnderWater() && p.distanceToSqr(fish)<=64 && seabed(p))Epilogue.mark(p,SIREN);
            if(!fish.getNavigation().moveTo(pos.x,pos.y,pos.z,.94))continue;
            if(++drawn>=8)break;
        }
        moment(p,SIREN,1);
        if(p.isUnderWater() && seabed(p)){
            boolean got=pocket(p,OriginItems.PEARL,true);
            moment(p,SIREN,3);
            return got?"A Humming Pearl answered":"The shell hums  ·  Try again in a little while";
        }
        return drawn>0?"The shoal swims closer":"A song beneath the waves";
    }
    /** A small ballistic simulation. Substeps test the actual water surface and solid shapes.
     * Send the start of each arc once so a pond game needs no invisible projectile entities. */
    static final class Pebble {
        static final double GRAVITY=.039;
        private Vec3 pos,delta;
        private int age,bounces;
        Pebble(ServerPlayer p){
            pos=p.getEyePosition().add(0,-.21,0);
            double pitch=Math.toRadians(p.getXRot());
            delta=Passage.forward(p).scale(.54*Math.cos(pitch)).add(0,.034-.54*Math.sin(pitch),0);
        }
        int count(){return bounces;}
        boolean advance(ServerPlayer p){
            if(age==0)arc(p);
            if(++age>80 || p.distanceToSqr(pos)>44*44)return finish(p);
            var level=p.level();
            for(int k=0;k<3;k++){
                var next=pos.add(delta.scale(1/3d));
                var block=BlockPos.containing(next);
                if(!level.isLoaded(block) || !level.getWorldBorder().isWithinBounds(block))return finish(p);
                var state=level.getBlockState(block);
                if(!state.getCollisionShape(level,block).isEmpty())return finish(p);
                var fluid=state.getFluidState();
                if(fluid.is(FluidTags.SWIMMABLE) && delta.y<0 && next.y<=block.getY()+fluid.getHeight(level,block)){
                    pos=new Vec3(next.x,block.getY()+fluid.getHeight(level,block)+.018,next.z);
                    Spirit.scene(p,Scene.RIPPLE,5,pos,17);
                    WorldEffects.particles(level,ParticleTypes.SPLASH,pos.x,pos.y,pos.z,4,.12,.02,.12,.012);
                    bounces++;
                    if(bounces==1)moment(p,OTTER,2);
                    if(bounces==3)moment(p,OTTER,3);
                    if(bounces==5)Epilogue.mark(p,OTTER);
                    if(bounces>=6 || delta.horizontalDistance()<.20 || Math.abs(delta.y)>delta.horizontalDistance()*1.12)return finish(p);
                    delta=delta.horizontal().scale(.785).add(0,Math.min(.174,-delta.y*.55),0);
                    arc(p);
                    return true;
                }
                pos=next;
            }
            delta=delta.add(0,-GRAVITY,0);
            return true;
        }
        private void arc(ServerPlayer p){
            // The render side uses the same arc and cuts off an earlier arc on impact.
            Spirit.scene(p,Scene.SKIP,p.getId(),pos,delta,26);
        }
        private boolean finish(ServerPlayer p){
            Spirit.scene(p,Scene.SKIP,p.getId(),pos,Vec3.ZERO,1);
            if(bounces==0){
                hint(p,"Try a longer pool with a low, level throw");
            }else{
                var d=Social.diary(p);
                int best=Math.max(d.count("stone_skips"),bounces);
                if(best>d.count("stone_skips")){
                    d.counts.put("stone_skips",best);CozyProfileManager.markDirty();
                }
                hint(p,bounces+(bounces==1?" ripple":" ripples")+"  ·  Best "+best);
            }
            return false;
        }
    }
}
