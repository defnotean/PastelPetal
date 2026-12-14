package ca.defnotean.pastelpetal.petalborn;

import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.season.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import java.util.List;
import static ca.defnotean.pastelpetal.petalborn.Origin.*;
import static ca.defnotean.pastelpetal.petalborn.Petalborn.*;
import static ca.defnotean.pastelpetal.petalborn.Spirit.*;
import static ca.defnotean.pastelpetal.petalborn.Surroundings.*;

final class LightMagic {
    private LightMagic(){}
    static final List<String> WISHES=List.of("A gentle landing","A little courage","A swift return");
    static String act(ServerPlayer p,Journey j,boolean alt){
        return switch(j.origin){
            case CELESTIAL -> stars(p,j,alt);
            case KITSUNE -> fox(p,j,alt);
            case MOTH -> lantern(p,j,alt);
            case CRYSTAL -> chime(p,j,alt);
            default -> null;
        };
    }
    static void tick(ServerPlayer p,Journey j){
        long now=j.now(p);
        if(j.origin==CELESTIAL){
            boolean moon=Passage.night(p) && Passage.sky(p) && !(book(p).path().weakness && p.level().isRaining());
            if(moon){
                if(++j.basking==100)moment(p,CELESTIAL,0);
                if(j.basking%80==0 && p.getHealth()<p.getMaxHealth())p.heal(1);
            }else j.basking=0;
            j.set(STAR,moon);
        }else if(j.origin==KITSUNE){
            if(j.is(FOX) && (p.isPassenger() || ca.defnotean.pastelpetal.entity.PetCarry.held(p)>=0))j.set(FOX,false);
            if(j.echo!=null){
                if(!j.is(FOX) || now>j.echoUntil || book(p).path().weakness && p.isInWater()){
                    Spirit.scene(p,Scene.ECHO,0,j.echo,1);
                    j.echo=null;return;
                }
                double r=p.distanceToSqr(j.echo);
                if(r>=16)j.away=true;
                if(j.away && r<=2.25){
                    moment(p,KITSUNE,3);
                    if(j.pounced)Epilogue.mark(p,KITSUNE);
                    Spirit.scene(p,Scene.FOXFIRE,2,j.echo,44);
                    Spirit.scene(p,Scene.ECHO,0,j.echo,1);
                    j.echo=null;
                }
            }
        }else if(j.origin==MOTH && p.tickCount%5==0){
            var c=book(p);
            if(c.homeWorld.equals(p.level().dimension().identifier().toString())){
                var goal=Vec3.atBottomCenterOf(c.home());
                double d=p.distanceToSqr(goal);
                if(d>=144)moment(p,MOTH,1);
                if(now<j.trailUntil){
                    if(d<4){
                        if(j.away)moment(p,MOTH,3);
                        if(j.longTrail && Passage.night(p))Epilogue.mark(p,MOTH);
                        Spirit.scene(p,Scene.SHIMMER,MOTH.ordinal(),p.position(),30);
                        j.trailUntil=0;j.away=false;
                    }else if(p.tickCount%15==0)guide(p,goal);
                }
            }
        }
    }
    private static String stars(ServerPlayer p,Journey j,boolean wish){
        var c=book(p);
        if(wish){
            if(!Passage.sky(p)||!Passage.night(p))return "Call a star outside after dark";
            if(c.path().weakness && p.level().isRaining())return "Wait for the clouds to pass";
            int k=Math.min(2,c.path().choice);
            boolean shower=SkyDates.shower(p.level().getOverworldClockTime());
            // Cross the player's sky from one side to the other, regardless of compass bearing.
            var eye=p.getEyePosition();
            var heading=Passage.forward(p);
            var side=new Vec3(heading.z,0,-heading.x);
            var ray=Vec3.directionFromRotation(Math.clamp(p.getXRot(),-66f,-12f),p.getYRot());
            var start=eye.add(ray.scale(6.8)).add(side.scale(4.8)).add(0,1.53,0);
            var end=eye.add(ray.scale(4.65)).subtract(side.scale(2.52)).add(0,-.67,0);
            Spirit.scene(p,Scene.STARFALL,k,start,end,60);
            Passage.gentle(p,switch(k){case 0->MobEffects.SLOW_FALLING;case 1->MobEffects.REGENERATION;default->MobEffects.SPEED;},
                k==1?(shower?240:130):(shower?600:340));
            j.pause(p,true,shower?380:740);
            moment(p,CELESTIAL,2);
            return WISHES.get(k)+(shower?"  ·  Star shower!":"");
        }
        String issue=Stargazing.conditions(p);
        if(issue!=null)return issue;
        int k=Stargazing.bearing(p.getYRot());
        String reply=Stargazing.trace(p,k);
        Epilogue.mark(p,CELESTIAL,k);
        c.signs|=1<<k;CozyProfileManager.markDirty();
        Spirit.scene(p,Scene.SIGN,k,p.getEyePosition().add(p.getLookAngle().scale(6.55)),48);
        switch(k%4){
            case 0 -> Passage.gentle(p,MobEffects.WATER_BREATHING,450);
            case 1 -> Passage.gentle(p,MobEffects.JUMP_BOOST,260);
            case 2 -> Passage.gentle(p,MobEffects.HASTE,260);
            default -> Passage.gentle(p,MobEffects.SLOW_FALLING,260);
        }
        j.pause(p,false,48);
        moment(p,CELESTIAL,1);
        if(Integer.bitCount(c.signs)>=3)moment(p,CELESTIAL,3);
        return reply+"  ·  "+switch(k%4){case 0->"Deep breath";case 1->"Spring";case 2->"Haste";default->"Featherfall";};
    }
    private static String fox(ServerPlayer p,Journey j,boolean alt){
        if(p.isPassenger() || ca.defnotean.pastelpetal.entity.PetCarry.held(p)>=0)return "Settle your passenger first";
        if(alt){
            if(!j.is(FOX))return "Take fox form first";
            if(book(p).path().weakness && p.isInWater())return "Find a dry spot for your doubles";
            j.echo=p.position();j.echoUntil=j.now(p)+280;j.away=false;j.pounced=false;
            j.pause(p,true,280);
            Spirit.scene(p,Scene.ECHO,Traits.Slot.COLOR.index(book(p).path().traits),j.echo,Passage.forward(p),280);
            Spirit.scene(p,Scene.FOXFIRE,1,j.echo,280);
            moment(p,KITSUNE,2);
            return "Run four blocks, then return to your foxfire";
        }
        if(!p.onGround() && j.is(FOX) && !p.isInWater()){
            var issue=Passage.launch(p,j,.73,.32,17);
            if(issue!=null)return issue;
            j.pause(p,false,12);moment(p,KITSUNE,1);
            if(j.echo!=null && j.now(p)<j.echoUntil && p.distanceToSqr(j.echo)<=9)j.pounced=true;
            Spirit.scene(p,Scene.FOXFIRE,0,p.position(),30);
            return null;
        }
        if(!p.onGround() && !j.is(FOX))return "Find your feet before taking fox form";
        j.set(FOX,!j.is(FOX));
        j.pause(p,false,14);
        if(j.is(FOX))moment(p,KITSUNE,0);
        else if(j.echo!=null){
            Spirit.scene(p,Scene.ECHO,0,j.echo,1);
            j.echo=null;
        }
        Spirit.scene(p,Scene.FOXFIRE,0,p.position(),32);
        return j.is(FOX)?"Fox form  ·  Jump and use again to pounce":"Back on two feet";
    }
    private static void guide(ServerPlayer p,Vec3 goal){
        Vec3 here=p.position().add(0,.46,0);
        Vec3 dir=goal.subtract(here);
        var limited=here.add(dir.normalize().scale(Math.min(8,dir.length())));
        Spirit.only(p,Scene.LIGHTS,0,here,limited,24);
    }
    private static String lantern(ServerPlayer p,Journey j,boolean alt){
        var c=book(p);
        if(!alt){
            if(!Passage.grounded(p))return "Mark the trail on solid ground";
            if(!c.homeWorld.isEmpty() && !p.isCrouching() && p.getMainHandItem().isEmpty() && c.home().distToCenterSqr(p.position())>16)
                return "Hold an item to move your trailhead";
            c.markHome(p.level().dimension().identifier().toString(),p.blockPosition());
            CozyProfileManager.markDirty();j.pause(p,false,23);
            j.trailUntil=0;j.away=false;
            moment(p,MOTH,0);
            Spirit.only(p,Scene.LIGHTS,1,p.position(),p.position().add(0,2.7,0),100);
            return "Trailhead saved  ·  Walk twelve blocks away";
        }
        if(c.homeWorld.isEmpty())return "Mark a trailhead first";
        if(!c.homeWorld.equals(p.level().dimension().identifier().toString()))return "Return to your trailhead’s dimension";
        var goal=Vec3.atBottomCenterOf(c.home());
        int distance=(int)Math.round(p.position().distanceTo(goal));
        j.away=p.distanceToSqr(goal)>=144;
        j.longTrail=p.distanceToSqr(goal)>=576;
        if(j.away){moment(p,MOTH,1);moment(p,MOTH,2);}
        boolean dim=c.path().weakness && p.isInWaterOrRain();
        j.trailUntil=j.now(p)+(dim?220:1200);
        j.pause(p,true,40);guide(p,goal);
        return "Trailhead  ·  "+distance+" blocks";
    }
    static boolean vein(ServerPlayer p,BlockPos pos){
        if(!loaded(p,pos))return false;
        var state=p.level().getBlockState(pos);
        if(!(state.is(BlockTags.ORES) || state.is(Blocks.AMETHYST_BLOCK) || state.is(Blocks.AMETHYST_CLUSTER)
            || state.is(Blocks.BUDDING_AMETHYST) || state.is(Blocks.DIAMOND_ORE) || state.is(Blocks.EMERALD_ORE)
            || state.is(Blocks.REDSTONE_ORE) || state.is(Blocks.LAPIS_ORE)))return false;
        for(Direction d:Direction.values()){
            var adjacent=pos.relative(d);
            if(loaded(p,adjacent) && p.level().getBlockState(adjacent).isAir())return true;
        }
        return false;
    }
    static int facet(ServerPlayer p,BlockPos q){
        var state=p.level().getBlockState(q);
        if(state.is(Blocks.EMERALD_ORE)||state.is(Blocks.DEEPSLATE_EMERALD_ORE)||state.is(BlockTags.COPPER_ORES))return 1;
        if(state.is(Blocks.DIAMOND_ORE)||state.is(Blocks.DEEPSLATE_DIAMOND_ORE)
                ||state.is(Blocks.LAPIS_ORE)||state.is(Blocks.DEEPSLATE_LAPIS_ORE))return 2;
        if(state.is(BlockTags.GOLD_ORES) || state.is(BlockTags.IRON_ORES))return 3;
        return 0;
    }
    private static String chime(ServerPlayer p,Journey j,boolean cut){
        var c=book(p);var world=p.level();
        boolean covered=sheltered(p,p.blockPosition().above());
        if(c.path().weakness && !covered && Passage.sky(p) && !Passage.night(p))return "Try the shade of a cave";
        var target=point(p);
        if(cut){
            if(!vein(p,target) || !writable(p,target))return "Face an exposed ore or amethyst at close range";
            int tone=facet(p,target);
            var focus=new ItemStack(OriginItems.CRYSTALS.get(tone));
            if(!Supplies.fits(p,focus))return "Make room for a crystal";
            if(!Supplies.take(p,List.of(Items.GLASS)))return "Bring one plain glass block to catch the light";
            Supplies.deliver(p,focus);
            c.gem=tone;CozyProfileManager.markDirty();
            j.pause(p,true,30);moment(p,CRYSTAL,2);
            Spirit.scene(p,Scene.GEM,tone,Vec3.atCenterOf(target),p.getEyePosition(),36);
            return "A new crystal ornament";
        }
        j.pause(p,false,50);
        if(p.getY()<world.getSeaLevel() || covered)moment(p,CRYSTAL,0);
        BlockPos nearest=vein(p,target)?target:null;
        // Test a bounded, loaded neighborhood. Only highlight a visible face.
        if(nearest==null){
            int checked=0;
            for(var q:BlockPos.withinManhattan(p.blockPosition(),7)){
                if(p.distanceToSqr(Vec3.atCenterOf(q))>42 || !vein(p,q))continue;
                if(++checked>36)break;
                var hit=world.clip(new ClipContext(p.getEyePosition(),Vec3.atCenterOf(q),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
                if(hit.getType()==HitResult.Type.BLOCK && hit.getBlockPos().equals(q)){nearest=q.immutable();break;}
            }
        }
        if(nearest==null){
            Spirit.only(p,Scene.RIPPLE,6,p.position(),p.position(),46);
            return "A low chime  ·  Look for exposed ore or amethyst";
        }
        int tone=facet(p,nearest);
        Spirit.only(p,Scene.GEM,tone,p.position().add(0,.9,0),Vec3.atCenterOf(nearest),54);
        WorldEffects.particles(world,ParticleTypes.END_ROD,nearest.getX()+.5,nearest.getY()+.55,nearest.getZ()+.5,5,.4,.45,.4,.013);
        moment(p,CRYSTAL,1);
        return OriginItems.GEM_NAMES.get(tone)+"  ·  Cut with one block of glass";
    }
}
