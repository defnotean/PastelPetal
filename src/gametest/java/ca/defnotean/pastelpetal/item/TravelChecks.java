package ca.defnotean.pastelpetal.item;

import ca.defnotean.pastelpetal.magic.CozyPlayerEffects;
import ca.defnotean.pastelpetal.social.*;
import ca.defnotean.pastelpetal.tests.Players;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public class TravelChecks {
    @GameTest public void visitAndReturn(GameTestHelper h) {
        var p=Players.survival(h);
        var host=Players.survival(h);
        var guest=Players.survival(h);
        var hand=InteractionHand.MAIN_HAND;
        var bracelet=ModItems.FRIENDSHIP_BRACELET;
        var start=p.level();
        var server=start.getServer();
        var away=server.getLevel(net.minecraft.world.level.Level.NETHER);
        var shrine=h.absolutePos(new BlockPos(2,1,2));
        p.setPos(Vec3.atBottomCenterOf(shrine.south()));
        host.setPos(Vec3.atBottomCenterOf(shrine.east()));
        guest.setPos(Vec3.atBottomCenterOf(shrine.west()));
        var charm=new ItemStack(ModItems.WAYSTONE_CHARM);
        start.setBlockAndUpdate(shrine,ca.defnotean.pastelpetal.block.ModBlocks.PASTEL_WAYSTONE.defaultBlockState());
        p.setItemInHand(hand,charm);
        var hit=new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(shrine),net.minecraft.core.Direction.UP,shrine,false);
        charm.useOn(new net.minecraft.world.item.context.UseOnContext(p,hand,hit));
        var linked=new ItemStack(bracelet);
        p.setItemInHand(hand,linked);
        bracelet.interactLivingEntity(linked,p,host,hand);
        p.getCooldowns().removeCooldown(p.getCooldowns().getCooldownGroup(linked));
        var dest=new BlockPos(8,96,8);
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)
            for(int y=-2;y<=2;y++)
                away.setBlock(dest.offset(x,y,z),Blocks.AIR.defaultBlockState(),2);
        away.setBlockAndUpdate(dest.below(),Blocks.STONE.defaultBlockState());
        h.assertTrue(host.teleportTo(away,dest.getX()+.5,dest.getY(),dest.getZ()+.5,java.util.Set.of(),0,0,true),"Host abroad");
        h.assertTrue(SafeLanding.find(away,dest,false)==null,"No arrival over a drop");
        var slot=dest.east();
        for(var block:java.util.List.of(Blocks.MAGMA_BLOCK,Blocks.CAMPFIRE,Blocks.CACTUS,Blocks.POWDER_SNOW,Blocks.LAVA)) {
            away.setBlock(slot.below(),block.defaultBlockState(),2);
            h.assertTrue(SafeLanding.find(away,dest,false)==null,"Hazard "+block);
        }
        away.setBlock(slot.below(),Blocks.STONE.defaultBlockState(),2);
        away.setBlock(slot.above(),Blocks.STONE.defaultBlockState(),2);
        h.assertTrue(SafeLanding.find(away,dest,false)==null,"Low ceiling");
        bracelet.use(start,p,hand);
        h.assertTrue(p.level()==start && VisitRequests.reply(host,p,true)==1,"No arrival before consent");
        guest.setItemInHand(hand,linked.copy());
        bracelet.use(start,guest,hand);
        h.assertTrue(guest.level()==start && VisitRequests.pending(host)==1 &&
            VisitRequests.reply(host,guest,false)==1,"Copying a bracelet cannot copy approval");
        bracelet.use(start,p,hand);
        h.assertTrue(p.level()==start && VisitRequests.matches(p.getUUID(),host.getUUID(),server.getTickCount(),true),
            "Unsuccessful trip keeps the one-time approval");
        away.setBlock(slot.above(),Blocks.AIR.defaultBlockState(),2);
        p.fallDistance=20;
        bracelet.use(start,p,hand);
        h.assertTrue(p.level()==away && p.blockPosition().equals(slot) && p.fallDistance==0 &&
            !VisitRequests.matches(p.getUUID(),host.getUUID(),server.getTickCount(),true),"One safe visit");
        p.setItemInHand(hand,charm);
        start.setBlockAndUpdate(shrine,Blocks.AIR.defaultBlockState());
        charm.getItem().use(away,p,hand);
        h.assertTrue(p.level()==away,"Lost shrine");
        start.setBlockAndUpdate(shrine,ca.defnotean.pastelpetal.block.ModBlocks.PASTEL_WAYSTONE.defaultBlockState());
        start.setBlockAndUpdate(shrine.above(),Blocks.AIR.defaultBlockState());
        start.setBlockAndUpdate(shrine.above(2),Blocks.AIR.defaultBlockState());
        charm.getItem().use(away,p,hand);
        h.assertTrue(p.level()==start && p.blockPosition().equals(shrine.above()),"Waystone across dimensions");
        h.succeed();
    }
    @GameTest public void permission(GameTestHelper h) {
        var p=Players.survival(h);
        var host=Players.survival(h);
        int now=p.level().getServer().getTickCount();
        Social.book(host).quiet=true;
        var pos=h.absolutePos(new BlockPos(2,1,2));
        for(int dx=-1;dx<2;dx++)for(int dz=-1;dz<2;dz++) {
            var f=pos.offset(dx,0,dz);
            p.level().setBlockAndUpdate(f.below(),Blocks.OAK_PLANKS.defaultBlockState());
            for(int y=0;y<2;y++)p.level().setBlockAndUpdate(f.above(y),Blocks.AIR.defaultBlockState());
        }
        host.setPos(Vec3.atBottomCenterOf(pos));
        p.setPos(Vec3.atBottomCenterOf(pos.south()));
        var bracelet=ModItems.FRIENDSHIP_BRACELET;
        var hand=InteractionHand.MAIN_HAND;
        var stack=new ItemStack(bracelet);
        p.setItemInHand(hand,stack);
        bracelet.interactLivingEntity(stack,p,host,hand);
        h.assertTrue(!VisitRequests.approved(p,host) && Invitations.waiting(host)==1,"Consent required even for quiet hosts");
        h.assertTrue(VisitRequests.reply(host,p,true)==1 && Invitations.waiting(host)==0 && VisitRequests.approved(p,host),"One approval");
        Social.book(host).visits=FriendBook.NOBODY;
        VisitRequests.privacyChanged(host);
        Social.book(host).visits=FriendBook.EVERYONE;
        h.assertFalse(VisitRequests.matches(p.getUUID(),host.getUUID(),now,true),"Revoking permission is final");
        h.assertTrue(VisitRequests.request(p.getUUID(),host.getUUID(),now),"New request");
        p.setShiftKeyDown(true);
        bracelet.use(p.level(),p,hand);
        p.setShiftKeyDown(false);
        h.assertTrue(Invitations.waiting(host)==0 && !stack.getOrDefault(
            net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.EMPTY).copyTag().contains("LinkedUuid"),
            "Unlink erases the request and link");
        h.succeed();
    }
    @GameTest public void floating(GameTestHelper h) {
        var p=Players.survival(h);
        p.setOnGround(false);
        p.setDeltaMovement(0,-.8,0);
        h.assertFalse(CozyPlayerEffects.floating(p),"Normal fall");
        p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(ModItems.FAIRY_WINGS));
        h.assertTrue(CozyPlayerEffects.floating(p),"Wings");
        p.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(ModItems.SAKURA_PARASOL));
        h.assertTrue(CozyPlayerEffects.floating(p),"Parasol");
        p.setOnGround(true);
        h.assertFalse(CozyPlayerEffects.floating(p),"Grounded");
        h.succeed();
    }
}
