package ca.defnotean.pastelpetal.petalborn;

import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import ca.defnotean.pastelpetal.season.SkyDates;
import ca.defnotean.pastelpetal.studio.Workshop;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import static ca.defnotean.pastelpetal.petalborn.Petalborn.*;
import static ca.defnotean.pastelpetal.petalborn.Origin.*;
import static ca.defnotean.pastelpetal.petalborn.Spirit.*;

final class Passage {
    private Passage(){}
    private static final net.minecraft.resources.Identifier PAWS=Workshop.id("graceful_landing");
    static void reset(ServerPlayer p){
        var feet=p.getAttribute(Attributes.SAFE_FALL_DISTANCE);
        if(feet!=null && feet.hasModifier(PAWS))feet.removeModifier(PAWS);
    }
    static void setup(ServerPlayer p,Origin o){
        double extra=switch(o){
            case FELINE -> 10;
            case STAG,FAIRY,CLOUD -> 4;
            case KITSUNE,MOTH -> 2;
            default -> 0;
        };
        var feet=p.getAttribute(Attributes.SAFE_FALL_DISTANCE);
        if(extra>0 && feet!=null && !feet.hasModifier(PAWS))feet.addTransientModifier(
            new AttributeModifier(PAWS,extra,AttributeModifier.Operation.ADD_VALUE));
    }
    static boolean movement(Origin o,boolean alt){
        return switch(o){
            case STAG,FAIRY,CLOUD,FELINE,OTTER,KITSUNE -> !alt;
            case SIREN -> alt;
            default -> false;
        };
    }
    static boolean night(ServerPlayer p){
        return p.level().dimension()==Level.OVERWORLD && SkyDates.night(p.level().getOverworldClockTime());
    }
    static boolean sky(ServerPlayer p){
        return p.level().dimension()==Level.OVERWORLD && p.level().canSeeSky(p.blockPosition().above());
    }
    static void gentle(ServerPlayer p,Holder<MobEffect> effect,int duration){
        var before=p.getEffect(effect);
        if(before==null || (!before.isInfiniteDuration() && before.getDuration()<duration/3 && before.getAmplifier()==0))
            p.addEffect(new MobEffectInstance(effect,duration,0,true,false,false));
    }
    static void lift(ServerPlayer p,Vec3 movement){
        p.setDeltaMovement(movement);
        p.syncVelocity=true;
    }
    static Vec3 forward(ServerPlayer p){
        return Vec3.directionFromRotation(0,p.getYRot()).horizontal().normalize();
    }
    static boolean grounded(ServerPlayer p){
        return p.onGround() && !p.isInWater() && !p.isInLava() && !p.isPassenger() && !p.getAbilities().flying;
    }
    static String launch(ServerPlayer p,Journey j,double forward,double up,int duration){
        if(j.usedLift || p.isInWater() || p.isInLava() || p.isPassenger() || p.getAbilities().flying || p.isFallFlying())
            return "Land on dry ground before the next leap";
        if(!p.level().noCollision(p,p.getBoundingBox().move(0,.28,0)))return "Leave a little headroom";
        j.usedLift=true;
        book(p).airStepSpent=true;
        ca.defnotean.pastelpetal.gameplay.CozyProfileManager.markDirty();
        j.flight=p.position();j.liftUntil=j.now(p)+duration;j.groundTicks=0;
        var move=forward(p).scale(forward).add(0,up,0);
        lift(p,move);p.resetFallDistance();
        return null;
    }
    static void tick(ServerPlayer p,Journey j,Chronicle.Path path){
        long now=j.now(p);
        var o=j.origin;
        boolean dry=!p.isInWater() && !p.isInLava() && !p.isFallFlying() && !p.isPassenger() && !p.getAbilities().flying;
        boolean floor=grounded(p);
        boolean jump=p.getLastClientInput().jump();
        double y=p.getY();
        if(floor || !dry)j.groundTicks++;else j.groundTicks=0;
        if(j.groundTicks>=2 || !dry){
            j.usedLift=false;
            if(book(p).airStepSpent){
                book(p).airStepSpent=false;
                ca.defnotean.pastelpetal.gameplay.CozyProfileManager.markDirty();
            }
            if(j.flight!=null){j.flight=null;j.liftUntil=0;}
        }
        if(floor && !j.lastGround && j.peak-y>=2.86 && o==FELINE)moment(p,o,1);
        if(floor || !dry)j.peak=y;else j.peak=Math.max(j.peak,y);
        if(!dry || p.isPassenger() || p.isFallFlying()){
            j.drifting=0;
            j.liftUntil=0;
            j.flight=null;
        }
        if(o==FELINE)cat(p,j,path,jump,floor,dry);
        if(o==SIREN || o==OTTER)Tides.swim(p,j);
        if(o==CLOUD || o==MOTH || o==FAIRY){
            boolean drift=dry && !floor && (o==CLOUD && jump || o==MOTH && now<j.trailUntil
                || o==FAIRY && (now<j.liftUntil || jump && !(path.weakness && p.isInWaterOrRain())));
            if(drift && (y<j.lastY || p.fallDistance>0)){
                j.drifting++;
                gentle(p,MobEffects.SLOW_FALLING,15);
                if(o==CLOUD && j.drifting>=20)moment(p,o,1);
            } else if(!drift || floor)j.drifting=0;
            if(o==FAIRY && j.flight!=null && now<j.liftUntil && !floor && p.position().subtract(j.flight).horizontalDistanceSqr()>=16)
                moment(p,o,2);
            if(o==FAIRY && p.tickCount%5==0 && dry && !p.isInvisible() &&
                    (!floor || p.getKnownMovement().horizontalDistanceSqr()>.001))
                WorldEffects.particles(p.level(),ParticleTypes.CHERRY_LEAVES,p.getX(),p.getY()+.65,p.getZ(),1,.2,.13,.2,.006);
        }
        if(o==STAG && now<j.archUntil && j.arch!=null && now<j.liftUntil && night(p)
                && p.position().subtract(j.arch).horizontalDistanceSqr()<2.1 && Math.abs(y-j.arch.y)<3.3){
            moment(p,STAG,3);
            if(j.sapling)Epilogue.mark(p,STAG);
        }
        j.lastGround=floor;j.lastY=y;
    }
    private static void cat(ServerPlayer p,Journey j,Chronicle.Path path,boolean jump,boolean floor,boolean dry){
        boolean grip=dry && jump && !j.is(CURL) && !(path.weakness && p.isInWaterOrRain()) && canClimb(p);
        if(grip){
            if(j.climbing==0)j.climbStart=p.getY();
            j.climbing++;
            if(p.getY()-j.climbStart>=1.75)moment(p,FELINE,0);
            p.resetFallDistance();
            // A short upward step leaves horizontal movement in the player's hands.
            if(j.climbing%3==1 && p.level().noCollision(p,p.getBoundingBox().move(0,.13,0))){
                var v=p.getKnownMovement().horizontal().scale(.45);
                if(v.horizontalDistanceSqr()>.04)v=v.normalize().scale(.15);
                lift(p,v.add(0,.245,0));
            }
        }else j.climbing=0;
        j.set(CLIMB,grip);
        if(j.is(CURL)){
            if(jump || !floor || j.curlStart==null || p.distanceToSqr(j.curlStart)>.07 || p.isShiftKeyDown()){
                j.set(CURL,false);j.rest=0;
            }else if(++j.rest==60){
                moment(p,FELINE,2);
                if(p.getHealth()<p.getMaxHealth())p.heal(1);
            }
        }
    }
    static boolean canClimb(ServerPlayer p){
        var b=p.getBoundingBox().deflate(.003,.12,.003);
        var heading=forward(p);
        return !p.level().noCollision(p,b.move(heading.x*.15,0,heading.z*.15));
    }
    static String act(ServerPlayer p,Journey j,boolean alt){
        return switch(j.origin){
            case FAIRY -> {
                if(alt)yield GreenMagic.flower(p,j);
                if(p.onGround())yield "Jump, then flutter in the air";
                if(book(p).path().weakness && p.isInWaterOrRain())yield "Find shelter to dry your wings";
                var issue=launch(p,j,.36,.42,58);
                if(issue!=null)yield issue;
                j.pause(p,false,22);
                gentle(p,MobEffects.SLOW_FALLING,48);
                moment(p,FAIRY,0);
                Spirit.scene(p,Scene.SHIMMER,FAIRY.ordinal(),p.position(),28);
                yield null;
            }
            case FELINE -> {
                if(alt){
                    if(!sky(p)||!night(p))yield "Sing outside at night";
                    j.pause(p,true,144);
                    Spirit.scene(p,Scene.NOTE,FELINE.ordinal(),p.getEyePosition(),p.getLookAngle(),60);
                    gentle(p,MobEffects.SPEED,180);
                    moment(p,FELINE,3);Epilogue.sing(p);
                    yield "Moon song  ·  Swift paws";
                }
                if(!grounded(p))yield "Find a cushion on dry ground";
                if(ca.defnotean.pastelpetal.entity.PetCarry.held(p)>=0)yield "Put your pet down first";
                j.pause(p,false,8);
                j.set(CURL,!j.is(CURL));j.rest=0;j.curlStart=p.position();
                yield j.is(CURL)?"Curling up  ·  Move to stretch":"A good stretch";
            }
            case SIREN,OTTER -> Tides.act(p,j,alt);
            case CLOUD -> {
                if(alt)yield GreenMagic.weather(p,j);
                if(book(p).path().weakness && !p.level().noCollision(p,p.getBoundingBox().expandTowards(0,3,0)))
                    yield "Give the cloud three blocks of headroom";
                var issue=launch(p,j,.12,.70,56);
                if(issue!=null)yield issue;
                j.pause(p,false,60);
                gentle(p,MobEffects.SLOW_FALLING,38);
                Spirit.scene(p,Scene.CLOUD,0,p.position(),58);
                moment(p,CLOUD,0);
                yield "Hold Jump to drift";
            }
            case STAG -> {
                if(alt)yield GreenMagic.arch(p,j);
                if(!grounded(p))yield "Bound from solid ground";
                var issue=launch(p,j,.74,.56,22);
                if(issue!=null)yield issue;
                j.pause(p,false,27);
                moment(p,STAG,0);
                Spirit.scene(p,Scene.SHIMMER,STAG.ordinal(),p.position(),28);
                yield null;
            }
            default -> null;
        };
    }
}
