package ca.defnotean.pastelpetal.entity;

import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.tests.Players;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class AttentionChecks {
    @GameTest(maxTicks=90) public void keepNearbyWhileChoosing(GameTestHelper h){
        var owner=Players.survival(h);
        for(int x=0;x<=6;x++)for(int z=0;z<=6;z++)h.setBlock(x,0,z,Blocks.OAK_PLANKS);
        Vec3 pos=Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(3,1,3)));
        owner.setPos(pos);
        var dog=ModEntities.CORGI_PUP.create(h.getLevel(),EntitySpawnReason.TRIGGERED);
        dog.setPos(pos.add(1,0,0));h.getLevel().addFreshEntity(dog);
        var listen=new PetLife.Listen(dog);
        h.assertFalse(listen.canUse(),"Wild companions still explore");
        owner.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.BOBA_TEA));
        dog.mobInteract(owner,InteractionHand.MAIN_HAND);
        h.assertTrue(dog.isOwnedBy(owner) && listen.canUse(),"Stay close after adoption");
        owner.setPos(pos.add(-6,0,0));
        h.assertFalse(listen.canUse(),"Do not override follow when the owner walks away");
        dog.life.tick();
        owner.setPos(pos);
        h.assertFalse(listen.canUse(),"Resume exploring after separation");
        dog.life.listen(3);
        dog.life.tick();dog.life.tick();
        h.assertTrue(listen.canUse(),"Stay attentive for the full interval");
        dog.life.tick();
        h.assertFalse(listen.canUse(),"Waiting ends naturally");
        dog.life.listen(30);dog.setOrderedToSit(true);
        h.assertFalse(listen.canUse(),"Stay command takes priority");
        dog.setOrderedToSit(false);dog.hurtTime=3;
        h.assertFalse(listen.canUse(),"An injured pet can move immediately");
        dog.hurtTime=0;
        dog.life.listen(30);
        h.assertTrue(PetJournal.carry(dog,owner) && !listen.canUse(),"Carry interrupts attention");
        PetJournal.putDown(dog,owner);
        h.assertFalse(listen.canUse(),"Free to move after a carry");
        dog.discard();Players.disconnect(owner);
        h.succeed();
    }
}
