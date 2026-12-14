package ca.defnotean.pastelpetal.petalborn;

import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.tests.Players;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.*;
import static ca.defnotean.pastelpetal.petalborn.Origin.*;
import static ca.defnotean.pastelpetal.petalborn.Petalborn.*;
import static ca.defnotean.pastelpetal.petalborn.OriginItems.*;
import static ca.defnotean.pastelpetal.petalborn.OriginChecks.*;

public final class LightChecks {
    @GameTest public void kitAndEcho(GameTestHelper h){
        var p=start(h,KITSUNE);var j=active(p);
        invoke(p,j,true);
        h.assertTrue(j.echo==null,"No doubles until transformed");
        invoke(p,j,false);tick(p);
        h.assertTrue(Spirit.has(Spirit.of(p),Spirit.FOX),"Wear the fox");
        invoke(p,j,true);
        h.assertTrue(j.echo!=null && !j.away,"Call the doubles");
        Vec3 here=j.echo;
        p.setOnGround(false);p.setPos(here.add(0,1,0));
        invoke(p,j,false);
        h.assertTrue(p.getDeltaMovement().horizontalDistance()>.6 && j.usedLift,"A running pounce");
        p.setPos(here.add(3.75,0,0));tick(p);
        h.assertFalse(j.away,"Go four blocks first");
        p.setPos(here.add(4.1,0,0));tick(p);p.setPos(here);tick(p);
        stage(h,p,5,"Foxfire story");
        h.assertTrue(j.echo==null && j.is(Spirit.FOX),"Resolve the illusion");
        stand(p,floor(h));invoke(p,j,false);tick(p);
        h.assertFalse(Spirit.has(Spirit.of(p),Spirit.FOX),"Back on two feet");
        h.succeed();
    }
    @GameTest public void ornaments(GameTestHelper h){
        var p=start(h,CRYSTAL);var w=p.level();var j=active(p);
        var pos=floor(h).south().above();
        w.setBlockAndUpdate(floor(h).above(4),Blocks.STONE.defaultBlockState());
        Block[] ore={Blocks.AMETHYST_BLOCK,Blocks.COPPER_ORE,Blocks.DEEPSLATE_DIAMOND_ORE,Blocks.GOLD_ORE};
        for(int i=0;i<4;i++){
            var crystal=CRYSTALS.get(i);
            var block=((BlockItem)crystal).getBlock();
            w.setBlockAndUpdate(pos,ore[i].defaultBlockState());
            aim(p,pos);
            h.assertTrue(LightMagic.vein(p,pos) && LightMagic.facet(p,pos)==i,"Facet "+i);
            String result=invoke(p,j,false);
            h.assertTrue(result.contains(GEM_NAMES.get(i)),"Listen "+result);
            invoke(p,j,true);
            h.assertTrue(count(p,crystal)==0,"No free light");
            p.getInventory().add(new ItemStack(Items.GLASS));
            result=invoke(p,j,true);
            h.assertTrue(count(p,crystal)==1 && count(p,Items.GLASS)==0 && w.getBlockState(pos).is(ore[i]),"Cut, never mine "+result);
            var placed=floor(h).east().above();
            w.setBlockAndUpdate(placed,block.defaultBlockState());
            block.setPlacedBy(w,placed,w.getBlockState(placed),p,new ItemStack(crystal));
            h.assertTrue(w.getBlockState(placed).getLightEmission()==14,"Cave light");
            w.removeBlock(placed,false);
        }
        stage(h,p,5,"Crystal story");
        for(var dir:Direction.values())w.setBlockAndUpdate(pos.relative(dir),Blocks.STONE.defaultBlockState());
        h.assertFalse(LightMagic.vein(p,pos),"A sealed vein is hidden");
        h.succeed();
    }

    @GameTest public void lanternTrail(GameTestHelper h){
        var p=start(h,HUMAN);var c=book(p);
        c.butterflies=true;
        awaken(p,MOTH,false);var j=active(p);
        invoke(p,j,true);
        h.assertTrue(!j.away && j.trailUntil==0,"No destination without a marker");
        var root=p.blockPosition();
        invoke(p,j,false);
        h.assertTrue(c.home().equals(root) && !c.homeWorld.isEmpty(),"Trailhead");
        p.setPos(p.position().add(13,0,0));p.setOnGround(true);
        invoke(p,j,false);
        h.assertTrue(c.home().equals(root),"No accidental overwrite");
        invoke(p,j,true);tick(p);
        h.assertTrue(j.away && Spirit.has(Spirit.of(p),Spirit.TRAIL),"Home lights");
        stand(p,floor(h));
        p.tickCount+=Math.floorMod(-p.tickCount,5);tick(p);
        h.assertFalse(j.away || Spirit.has(Spirit.of(p),Spirit.TRAIL),"Arrive");
        stage(h,p,5,"The way home");
        p.setPos(p.position().add(15,0,0));p.setOnGround(true);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.STICK));
        invoke(p,j,false);
        h.assertTrue(c.home().equals(p.blockPosition()),"Move the light deliberately");
        h.succeed();
    }
    @GameTest public void bothDreamDeliveries(GameTestHelper h){
        var p=start(h,DREAM);var w=p.level();var j=active(p);
        var c=book(p);
        h.assertFalse(Dreaming.choose(p,2),"No choice before a dream");
        var root=floor(h);
        var bed=root.above().north();
        var mattress=Blocks.BED.pink().defaultBlockState().setValue(BedBlock.FACING,Direction.EAST);
        w.setBlock(bed,mattress.setValue(BedBlock.PART,BedPart.FOOT),Block.UPDATE_CLIENTS);
        w.setBlock(bed.east(),mattress.setValue(BedBlock.PART,BedPart.HEAD),Block.UPDATE_CLIENTS);
        w.setBlockAndUpdate(bed.above(3),Blocks.STONE.defaultBlockState());
        c.path().weakness=true;
        String response=Dreaming.weave(p,bed);
        h.assertTrue(c.dream==1 && !Dreaming.choose(p,4) && Dreaming.choose(p,2) && !Dreaming.choose(p,3),"Choose the vine "+response);
        c.path().choice=5;
        invoke(p,j,false);tick(p);
        h.assertTrue(c.dream==2 && Spirit.has(Spirit.of(p),Spirit.BUDDY) && Spirit.butterfly(Spirit.of(p))==5,"Call a moon moth");
        var target=root.south();
        w.setBlockAndUpdate(target,Blocks.GRASS_BLOCK.defaultBlockState());
        w.setBlockAndUpdate(target.above(),Blocks.OXEYE_DAISY.defaultBlockState());
        invoke(p,j,false);
        h.assertTrue(c.dream==0 && p.hasEffect(MobEffects.SLOW_FALLING),"Deliver on a flower");
        stage(h,p,5,"Butterfly post");
        Dreaming.weave(p,bed);
        h.assertTrue(c.dream==0,"A dream must return first");
        c.dreamAfter=0;Dreaming.weave(p,bed);
        h.assertTrue(Dreaming.choose(p,3),"Choose water");
        w.setBlockAndUpdate(target.above(),Blocks.WATER.defaultBlockState());
        invoke(p,j,false);
        h.assertTrue(p.hasEffect(MobEffects.WATER_BREATHING) && Social.diary(p).discoveries.containsAll(java.util.List.of(
            "dream:flower","dream:river")) && c.dream==0,"Two different deliveries");
        h.succeed();
    }
    @GameTest public void singingSouvenirs(GameTestHelper h){
        var p=start(h,HUMAN);
        for(Item key:new Item[]{PEARL,SHELL}){
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(key));
            key.use(p.level(),p,InteractionHand.MAIN_HAND);
            h.assertTrue(p.hasEffect(key==PEARL?MobEffects.WATER_BREATHING:MobEffects.DOLPHINS_GRACE)
                && count(p,key)==1 && p.getCooldowns().isOnCooldown(p.getMainHandItem()),"Anyone can play a shell or pearl");
            p.removeAllEffects();
            key.use(p.level(),p,InteractionHand.MAIN_HAND);
            h.assertFalse(p.hasEffect(MobEffects.DOLPHINS_GRACE) || p.hasEffect(MobEffects.WATER_BREATHING),"One song at a time");
        }
        h.succeed();
    }
}
