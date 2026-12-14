package ca.defnotean.pastelpetal.nature;

import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.studio.*;
import ca.defnotean.pastelpetal.tests.Players;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.*;

public class NatureChecks {
    @GameTest public void habitat(GameTestHelper h) {
        var level=h.getLevel();
        var pos=new BlockPos(3,2,3);
        var at=h.absolutePos(pos);
        for(var base:List.of(Blocks.GRASS_BLOCK,Blocks.PODZOL,Blocks.DIRT,Blocks.COARSE_DIRT,
                Blocks.ROOTED_DIRT,Blocks.MOSS_BLOCK,Blocks.SAND)){
            h.setBlock(pos.below(),base);
            h.assertTrue(Outings.ground(level,at,false),"Wildlife on "+base);
        }
        h.setBlock(pos.below(),Blocks.GRASS_BLOCK);
        for(var plant:List.of(Blocks.SHORT_GRASS,Blocks.POPPY,Blocks.PINK_PETALS)){
            h.setBlock(pos,plant);
            h.assertTrue(Outings.ground(level,at,false),"Beside "+plant);
        }
        for(var obstacle:List.of(Blocks.WATER,Blocks.SWEET_BERRY_BUSH,Blocks.STONE,Blocks.OAK_LEAVES)){
            h.setBlock(pos,obstacle);
            h.assertFalse(Outings.ground(level,at,false),"Avoid "+obstacle);
        }
        h.setBlock(pos,Blocks.AIR);
        for(var floor:List.of(Blocks.STONE,Blocks.OAK_PLANKS,Blocks.GLASS,Blocks.MAGMA_BLOCK,Blocks.AIR)){
            h.setBlock(pos.below(),floor);
            h.assertFalse(Outings.ground(level,at,false),"Wild visitors stay off "+floor);
        }
        h.setBlock(pos.below(),Blocks.OAK_PLANKS);
        h.assertTrue(Outings.ground(level,at,true),"Invited visitors can use a deck");
        h.setBlock(pos.above(),Blocks.STONE);
        h.assertFalse(Outings.ground(level,at,true),"Invited visitors need headroom");
        h.succeed();
    }

    @GameTest public void fragrance(GameTestHelper h) {
        var p=Players.survival(h);
        var q=Players.survival(h);
        var w=p.level();var origin=h.absolutePos(new BlockPos(3,1,3));var gear=Workshop.get("perfume_tray");
        var site=new Workshop.Site(w.dimension(),origin,gear);
        w.setBlockAndUpdate(origin,gear.block().defaultBlockState());
        p.setPos(Vec3.atBottomCenterOf(origin.north()));
        var hand=InteractionHand.MAIN_HAND;
        for(int i=0;i<Perfumery.COUNT;i++) {
            final int id=i;
            p.getInventory().clearContent();
            h.assertFalse(Perfumery.apply(p,i),"Locked scent");
            Perfumery.ingredients(i).forEach(it->p.getInventory().add(new ItemStack(it)));
            h.assertTrue(Perfumery.make(p,i,site) && !Perfumery.make(p,i,site),"Blend once per bottle "+i);
            h.assertTrue(Perfumery.apply(p,i) && Social.diary(p).perfume==i+1,"Wear");
            var bottle=p.getInventory().getNonEquipmentItems().stream().filter(s->Perfumery.read(s)==id).findFirst().orElseThrow();
            q.setItemInHand(hand,bottle.copy());
            h.assertTrue(Perfumery.learn(q,hand,i) && !Perfumery.learn(q,hand,i) && Social.diary(q).perfume==i+1,"Learn and return the bottle");
            ca.defnotean.pastelpetal.magic.AuraManager.choose(p,"pastel_halo");
            h.assertTrue(ca.defnotean.pastelpetal.magic.AuraManager.getAura(p).equals("pastel_halo")
                && (ca.defnotean.pastelpetal.magic.AuraManager.visible(p)&63)==i+1,"Aura and fragrance do not overwrite one another");
        }
        h.assertTrue(Social.diary(p).count("scents")==32 && Social.diary(q).count("scents")==32 && Perfumery.apply(p,-1),"Unlocked and removed");
        w.removeBlock(origin,false);
        Perfumery.ingredients(0).forEach(it->p.getInventory().add(new ItemStack(it)));
        h.assertFalse(Perfumery.make(p,0,site),"Need the station");
        h.succeed();
    }

    @GameTest public void botany(GameTestHelper h) {
        var p=Players.survival(h);
        var w=p.level();
        var o=h.absolutePos(new BlockPos(3,1,3));
        p.setPos(Vec3.atBottomCenterOf(o.north()));
        var hand=InteractionHand.MAIN_HAND;
        var hit=new BlockHitResult(Vec3.atCenterOf(o),Direction.NORTH,o,false);
        var diary=Social.diary(p);
        var box=Garden.BOX.defaultBlockState();
        w.setBlockAndUpdate(o,box);
        h.assertTrue(WindowBox.grow(w,o,box,1) && !WindowBox.grow(w,o,box,2),"Reject stale growth");
        w.setBlockAndUpdate(o,box);
        h.assertTrue(WindowBox.grow(w,o,box,2) && w.getBlockState(o).getValue(WindowBox.AGE)==2,"Rain growth");
        var press=Workshop.get("flower_press");
        var site=new Workshop.Site(w.dimension(),o.east(),press);
        var stem=Garden.all().getFirst();
        h.assertFalse(Garden.press(p,site,stem),"Press must exist");
        w.setBlockAndUpdate(o.east(),press.block().defaultBlockState());
        for(var f:Garden.all()) {
            p.getInventory().clearContent();
            p.getInventory().add(new ItemStack(Items.PAPER));
            if(f.seasonal()){
                w.setBlockAndUpdate(o,box);
                var cutting=new ItemStack(f.item());
                box.useItemOn(cutting,w,p,hand,hit);
                var buds=w.getBlockState(o);
                h.assertTrue(cutting.isEmpty() && buds.getValue(WindowBox.AGE)==2 && buds.getValue(WindowBox.BLOOM)==f.index(),"Root cutting "+f.id());
                h.assertTrue(WindowBox.grow(w,o,buds,1),"Grow "+f.id());
                var state=w.getBlockState(o);
                state.useWithoutItem(w,p,hit);state.useWithoutItem(w,p,hit);
                h.assertTrue(Supplies.count(p,f.item())==2 && w.getBlockState(o).getValue(WindowBox.AGE)==0,"Harvest once "+f.id());
                h.assertTrue(Block.byItem(f.item()).defaultBlockState().is(net.minecraft.tags.BlockTags.SMALL_FLOWERS),"Works with flower tags");
            } else p.getInventory().add(new ItemStack(f.item()));
            h.assertTrue(Garden.press(p,site,f) && !Garden.press(p,site,f),"One sheet per flower "+f.id());
            var gift=p.getInventory().getNonEquipmentItems().stream().filter(v->v.is(Garden.PRESS)).findFirst().orElseThrow();
            h.assertTrue(Garden.read(gift).equals(List.of(f)) && Garden.frame(gift).equals(f.art()),"Study and display "+f.id());
        }
        h.assertTrue(diary.count("flowers")==24 && diary.count("harvests")==8 && CozyProfileManager.get(p).unlockedTitles.contains("botanist"),"Herbarium");
        var vase=Workshop.get("bud_vase").block().defaultBlockState();
        w.setBlockAndUpdate(o,vase);
        var stand=(FurnitureEntity)w.getBlockEntity(o);
        var flowers=List.of(Garden.all().get(0),Garden.all().get(13),Garden.all().get(3));
        var sheet=new ItemStack(Items.PAPER,2);
        vase.useItemOn(sheet,w,p,hand,hit);
        h.assertTrue(sheet.getCount()==2,"No wrap for empty vase");
        for(var f:flowers)vase.useItemOn(new ItemStack(f.item()),w,p,hand,hit);
        vase.useItemOn(sheet,w,p,hand,hit);
        h.assertTrue(sheet.getCount()==1 && stand.isEmpty() && diary.count("bouquets")==1,"Tied three stems");
        var bunch=p.getInventory().getNonEquipmentItems().stream().filter(v->v.is(Garden.BOUQUET)).findFirst().orElseThrow();
        h.assertTrue(Garden.read(bunch).equals(flowers),"Preserved selection");
        vase.useItemOn(bunch,w,p,hand,hit);
        h.assertTrue(bunch.isEmpty() && stand.getItem(0).is(flowers.get(0).item()) && stand.getItem(2).is(flowers.get(2).item()),"Place bouquet once");
        h.succeed();
    }
    @GameTest public void butterflyGarden(GameTestHelper h) {
        var p=Players.survival(h);
        var w=p.level();
        var o=h.absolutePos(new BlockPos(3,1,3));
        var box=new AABB(o).inflate(5);
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)
            w.setBlockAndUpdate(o.offset(x,-1,z),Blocks.GRASS_BLOCK.defaultBlockState());
        p.setPos(Vec3.atBottomCenterOf(o));
        var hand=InteractionHand.MAIN_HAND;
        var diary=Social.diary(p);
        var house=Workshop.get("butterfly_house");
        var ware=house.block().defaultBlockState();
        var pos=o.east(1);
        w.setBlockAndUpdate(pos,ware);
        var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false);
        var be=(FurnitureEntity)w.getBlockEntity(pos);
        var empty=new ItemStack(ButterflyNet.NET);
        ware.useItemOn(empty,w,p,hand,hit);
        h.assertTrue(be.isEmpty() && !empty.isEmpty(),"No empty net in viewer");
        for(var k:FieldKind.WINGS) {
            p.getInventory().clearContent();
            p.setItemInHand(hand,new ItemStack(ButterflyNet.NET));
            var bad=Outings.invite(p,k);
            h.assertTrue(bad!=null,"Need an offering");
            p.getInventory().add(new ItemStack(k.favorite,2));
            diary.nextWild=0;
            h.assertTrue(Outings.invite(p,k)==null && Outings.invite(p,k)!=null && Supplies.count(p,k.favorite)==1,"One offering and cooldown "+k);
            var visitors=w.getEntitiesOfClass(Flutter.class,box,e->e.kind()==k);
            h.assertTrue(visitors.size()==1,"Found one insect "+k);
            var guest=visitors.getFirst();
            p.setPos(Vec3.atBottomCenterOf(o).add(0,0,16));
            h.assertFalse(ButterflyNet.catchOne(p,guest,p.getMainHandItem()),"Check range");
            p.setPos(Vec3.atBottomCenterOf(o));
            guest.interact(p,hand,guest.position());
            var net=p.getMainHandItem();
            h.assertTrue(ButterflyNet.guest(net)==k && guest.isRemoved() && diary.discoveries.contains(k.key()),"Capture and sketch "+k);
            ware.useItemOn(net,w,p,hand,hit);
            h.assertTrue(net.isEmpty() && ButterflyNet.guest(be.getItem(0))==k && be.getUpdateTag(w.registryAccess()).toString().contains(k.id()),"See in house "+k);
            var copy=(FurnitureEntity)BlockEntity.loadStatic(pos,ware,be.saveWithFullMetadata(w.registryAccess()),w.registryAccess());
            h.assertTrue(copy!=null && ButterflyNet.guest(copy.getItem(0))==k,"Butterfly house save "+k);
            ware.useWithoutItem(w,p,hit);
            var back=p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(ButterflyNet.NET)).findFirst().orElseThrow();
            h.assertTrue(ButterflyNet.release(p,back,k) && !ButterflyNet.release(p,back,k) && ButterflyNet.guest(back)==null,"Release once "+k);
            for(var e:w.getEntitiesOfClass(Flutter.class,box))e.discard();
        }
        for(var k:FieldKind.WOODS){
            var guest=Woodlander.visit(w,k,Vec3.atBottomCenterOf(o.north()));
            p.setItemInHand(hand,new ItemStack(k.favorite,2));
            diary.nextFeed=0;
            FieldGuide.observe(p,guest,k,hand);FieldGuide.observe(p,guest,k,hand);
            h.assertTrue(p.getMainHandItem().getCount()==1 && diary.discoveries.contains(k.key()),"Feed once "+k);
            guest.discard();
        }
        h.assertTrue(diary.count("insects")==8 && diary.count("released")==8 && diary.count("woodland")==4 && diary.count("fed")==4,"Twelve wild visitors");
        h.assertTrue(CozyProfileManager.get(p).unlockedTitles.containsAll(List.of("field_guide","wings")),"Field guide rewards");
        h.succeed();
    }
}
