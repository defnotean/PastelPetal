package ca.defnotean.pastelpetal.tests;

import ca.defnotean.pastelpetal.block.ModBlocks;
import ca.defnotean.pastelpetal.gameplay.ModAttachments;
import ca.defnotean.pastelpetal.item.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import java.util.List;
import ca.defnotean.pastelpetal.entity.*;
import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.fashion.*;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import ca.defnotean.pastelpetal.studio.*;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;

public class WorldChecks {
    @GameTest
    public void wildCompanions(GameTestHelper h){
        var level=h.getLevel();
        var pos=new BlockPos(2,2,2);
        var at=h.absolutePos(pos);
        for(var type:List.of(ModEntities.PASTEL_BUNNY,ModEntities.CORGI_PUP,ModEntities.SAKURA_KITTY,
                ModEntities.STAR_FAIRY,ModEntities.PEACH_FOX,ModEntities.MOCHI_MOOSE)){
            var wood=type==ModEntities.PEACH_FOX || type==ModEntities.MOCHI_MOOSE;
            h.assertTrue(SpawnPlacements.getPlacementType(type)==SpawnPlacementTypes.ON_GROUND,"Footing for "+type);
            h.setBlock(pos.below(),Blocks.AIR);
            h.assertTrue(!SpawnPlacements.isSpawnPositionOk(type,level,at),"No mid-air spawns "+type);
            h.setBlock(pos.below(),Blocks.GRASS_BLOCK);
            h.assertTrue(SpawnPlacements.isSpawnPositionOk(type,level,at),"Open grass space "+type);
            // Skip just the light test. The six types should still require their own surfaces.
            for(var base:List.of(Blocks.GRASS_BLOCK,Blocks.PODZOL,Blocks.SNOW_BLOCK,Blocks.OAK_LEAVES,Blocks.GLASS,Blocks.MAGMA_BLOCK)){
                h.setBlock(pos.below(),base);
                var allowed=base==Blocks.GRASS_BLOCK || (wood && (base==Blocks.PODZOL || base==Blocks.SNOW_BLOCK));
                h.assertTrue(SpawnPlacements.checkSpawnRules(type,level,EntitySpawnReason.TRIAL_SPAWNER,at,level.getRandom())==allowed,
                    "Passive spawn for "+type+" on "+base);
            }
            h.setBlock(pos.below(),Blocks.GRASS_BLOCK);
            h.setBlock(pos,Blocks.WATER);
            h.assertTrue(!SpawnPlacements.isSpawnPositionOk(type,level,at),"Avoid water "+type);
            h.setBlock(pos,Blocks.AIR);
        }
        h.succeed();
    }

    @GameTest
    public void designs(GameTestHelper h) {
        String archive=System.getProperty("petal.archive");
        if(archive!=null){
            var paths=net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("pastelpetal").orElseThrow().getOrigin().getPaths();
            h.assertTrue(paths.size()==1 && paths.getFirst().toAbsolutePath().equals(java.nio.file.Path.of(archive)),"Verify packaged server origin "+paths);
            System.out.println("Verified packaged server origin "+paths.getFirst().getFileName());
        }
        var level=h.getLevel();
        var pos=h.absolutePos(new BlockPos(2,1,2));
        h.assertTrue(Workshop.all().size()>=86,"Whole workshop is present");
        for(var design:Workshop.all()) {
            var block=design.block();
            h.assertTrue(block.asItem()==design.item(),"Block item "+design.id());
            var plan=ResourceKey.create(Registries.RECIPE,Workshop.id(design.id()));
            h.assertTrue(level.getServer().getRecipeManager().byKey(plan).isPresent(),"Recipe "+design.id());
            var state=block.defaultBlockState();
            if(state.hasProperty(BlockStateProperties.BED_PART))state=state.setValue(BlockStateProperties.BED_PART,BedPart.HEAD);
            var drops=Block.getDrops(state,level,pos,null,null,ItemStack.EMPTY);
            h.assertTrue(drops.size()==1 && drops.getFirst().is(design.item()),"Recover "+design.id());
            for(var orientation:block.getStateDefinition().getPossibleStates())
                h.assertFalse(orientation.getShape(level,pos).isEmpty(),"Missing outline "+design.id());
            if(state.hasProperty(BlockStateProperties.OPEN) && design.light()>0)
                h.assertTrue(state.getLightEmission()==design.light() && state.cycle(BlockStateProperties.OPEN).getLightEmission()==0,"Light switch "+design.id());
            if(design.slots()>0) {
                level.setBlockAndUpdate(pos,state);
                h.assertTrue(level.getBlockEntity(pos) instanceof FurnitureEntity f && f.getContainerSize()==design.slots(),"Slots "+design.id());
                level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
            }
        }
        h.succeed();
    }
    @GameTest
    public void tableAndStorage(GameTestHelper h) {
        var p=Players.survival(h);
        var level=h.getLevel();
        var pos=h.absolutePos(new BlockPos(2,1,2));
        p.setPos(Vec3.atBottomCenterOf(pos.north()));
        var state=Workshop.get("dining_table").block().defaultBlockState();
        level.setBlockAndUpdate(pos,state);
        var table=(FurnitureEntity)level.getBlockEntity(pos);
        var positions = new java.util.HashSet<String>();
        for(int i=0;i<4;i++) {
            table.setItem(i,new ItemStack(Items.PAPER));
            h.assertTrue(table.x(i)>.18 && table.x(i)<.82 && table.z(i)>.18 && table.z(i)<.82 &&
                positions.add(table.x(i)+"/"+table.z(i)),"Safe distinct defaults without a hit point");
        }
        table.clearContent();
        var stack=new ItemStack(Items.APPLE,6);
        for(int i=0;i<4;i++) {
            var spot=Vec3.atBottomCenterOf(pos).add(i%2==0?-.24:.24,.9,i<2?-.24:.24);
            var hit=new BlockHitResult(spot,Direction.UP,pos,false);
            state.useItemOn(stack,level,p,InteractionHand.MAIN_HAND,hit);
            state.useItemOn(stack,level,p,InteractionHand.MAIN_HAND,hit);
            h.assertTrue(table.getItem(i).is(Items.APPLE),"Display slot "+i);
            h.assertTrue(table.x(i)<.5==(i%2==0),"Item follows cursor");
        }
        h.assertTrue(!p.isCreative() && stack.getCount()==2,"One item per spot, no overlap");
        var bag=new ItemStack(ModItems.FOX_BACKPACK);
        bag.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND))));
        table.setItem(3,bag);
        var data=table.saveWithFullMetadata(level.registryAccess());
        var copy=(FurnitureEntity)BlockEntity.loadStatic(pos,state,data,level.registryAccess());
        h.assertTrue(copy!=null && copy.getItem(3).has(DataComponents.CONTAINER) && copy.z(3)==table.z(3),"Saves and loads original contents");
        h.assertFalse(table.getUpdateTag(level.registryAccess()).toString().contains("diamond"),"No nested data sent to viewers");
        level.setBlockAndUpdate(pos,state.rotate(net.minecraft.world.level.block.Rotation.CLOCKWISE_90));
        h.assertTrue(level.getBlockEntity(pos)==table && table.getItem(3)==bag,"Rotation preserves contents");
        level.setBlockAndUpdate(pos,Workshop.get("fridge").block().defaultBlockState());
        var cabinet=(FurnitureEntity)level.getBlockEntity(pos);
        cabinet.setItem(26,new ItemStack(Items.EMERALD,19));
        h.assertTrue(cabinet.getUpdateTag(level.registryAccess()).isEmpty(),"Cabinet is private");
        h.assertTrue(cabinet.removeItem(26,8).getCount()==8 && cabinet.getItem(26).getCount()==11,"Cabinet splits stacks");
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        var nearby=level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(pos).inflate(.6));
        h.assertTrue(nearby.stream().filter(e->e.getItem().is(Items.EMERALD)).mapToInt(e->e.getItem().getCount()).sum()==11,"Contents drop exactly once");
        h.assertTrue(nearby.stream().filter(e->e.getItem().is(ModItems.FOX_BACKPACK)).count()==1,"Displayed backpack drops once");
        h.succeed();
    }
    @GameTest
    public void switchesAndSeats(GameTestHelper h) {
        var p=Players.survival(h);
        var level=h.getLevel();
        var pos=h.absolutePos(new BlockPos(2,1,2));
        p.setPos(Vec3.atBottomCenterOf(pos.north()));
        var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false);
        for (var b:List.of(ModBlocks.PASTEL_CURTAIN,Workshop.get("linen_drapes").block(),Workshop.get("fireplace").block(),Workshop.get("fountain").block())) {
            var state=b.defaultBlockState();
            level.setBlockAndUpdate(pos,state);
            state.useWithoutItem(level,p,hit);
            h.assertTrue(level.getBlockState(pos)==state.cycle(BlockStateProperties.OPEN),"Toggle "+b);
        }
        var bowl=Workshop.get("pet_bowl").block().defaultBlockState();
        level.setBlockAndUpdate(pos,bowl);
        var snack=new ItemStack(Items.APPLE,2);
        bowl.useItemOn(snack,level,p,InteractionHand.MAIN_HAND,hit);
        h.assertTrue(level.getBlockState(pos).getValue(BlockStateProperties.OPEN),"Filled bowl");
        var sofa=Workshop.get("sofa_middle").block().defaultBlockState();
        level.setBlockAndUpdate(pos,sofa);
        sofa.useWithoutItem(level,p,hit);
        h.assertTrue(p.getVehicle() instanceof SeatEntity,"Sitting on the sofa");
        p.stopRiding();
        h.assertFalse(p.isPassenger(),"Stand up");
        h.succeed();
    }
    @GameTest
    public void wardrobeAndPet(GameTestHelper h) {
        var p=Players.survival(h);
        for (var l:Look.SETS) {
            Salon.wear(p,l);
            h.assertTrue(Salon.worn(p).equals(l.encode()),"Public outfit reaches wearer");
            h.assertTrue(Look.read(Salon.worn(p)).encode().equals(l.encode()),"Style round trip");
        }
        for(int x=0;x<=6;x++)for(int z=0;z<=6;z++)h.setBlock(x,0,z,Blocks.OAK_PLANKS);
        Vec3 pos=Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(3,1,3)));
        p.setPos(pos);
        var bunny=ModEntities.PASTEL_BUNNY.create(h.getLevel(),EntitySpawnReason.TRIGGERED);
        bunny.setPos(pos.add(1,0,0));
        h.getLevel().addFreshEntity(bunny);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.STRAWBERRY));
        bunny.mobInteract(p,InteractionHand.MAIN_HAND);
        h.assertTrue(bunny.isOwnedBy(p),"Tame with a berry");
        h.assertTrue(CozyProfileManager.get(p).diary.pets.containsKey(bunny.getStringUUID()),"Adoption history");
        h.assertTrue(PetJournal.carry(bunny,p),"Carry pet");
        h.assertTrue(PetCarry.isHeld(bunny) && PetCarry.held(p)==bunny.getId(),"Pet is held");
        var cat=ModEntities.SAKURA_KITTY.create(h.getLevel(),EntitySpawnReason.TRIGGERED);
        cat.setPos(pos.add(-1,0,0));cat.tame(p);
        h.getLevel().addFreshEntity(cat);
        cat.setOrderedToSit(true);cat.setInSittingPose(true);
        h.assertTrue(!PetJournal.carry(cat,p) && cat.isOrderedToSit() && cat.isInSittingPose()
            && PetCarry.isHeld(bunny) && !PetCarry.isHeld(cat),"No disturbing a second pet when arms are full");
        cat.discard();
        PetJournal.putDown(bunny,p);
        h.assertFalse(PetCarry.isHeld(bunny),"Release on safe ground");
        bunny.accessory(3);
        bunny.setPos(pos.add(2,0,2));
        h.assertTrue(PetJournal.call(p,bunny.getUUID()).equals("Welcome home!"),"Recover living companion");
        h.assertTrue(PetJournal.resolve(p,bunny.getUUID())==bunny && bunny.accessory()==3,"No copy and accessories survive");
        h.succeed();
    }
    @GameTest
    public void privateBackpack(GameTestHelper h) {
        var p = Players.survival(h);
        var bag = new ItemStack(ModItems.FOX_BACKPACK);
        bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.APPLE))));
        ModAttachments.setBackpack(p, bag);
        h.assertTrue(ModAttachments.getBackpack(p).has(DataComponents.CONTAINER), "Preserve owner contents");
        h.assertTrue(ModAttachments.appearance(p).is(ModItems.FOX_BACKPACK), "Fox appearance");
        h.assertFalse(ModAttachments.appearance(p).has(DataComponents.CONTAINER), "Hide inventory from observers");
        h.succeed();
    }

    @GameTest
    public void pastelBlockRoundTrip(GameTestHelper h) {
        var at = new BlockPos(1, 1, 1);
        h.setBlock(at, ModBlocks.PASTEL_SOFA);
        h.assertBlockPresent(ModBlocks.PASTEL_SOFA, at);
        h.succeed();
    }
}
