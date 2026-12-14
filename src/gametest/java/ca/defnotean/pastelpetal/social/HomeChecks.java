package ca.defnotean.pastelpetal.social;

import ca.defnotean.pastelpetal.entity.SeatEntity;
import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.studio.Workshop;
import ca.defnotean.pastelpetal.tests.Players;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;

public class HomeChecks {
    @GameTest public void quilts(GameTestHelper h) {
        var p=Players.survival(h);
        var level=p.level();
        var pos=h.absolutePos(new BlockPos(1,1,1));
        p.setPos(Vec3.atBottomCenterOf(pos.south()));
        for(String id:java.util.List.of("canopy_bed","star_bed","cloud_bed")) {
            var piece=Workshop.get(id);
            var foot=piece.block().defaultBlockState().setValue(BlockStateProperties.BED_PART,BedPart.FOOT)
                .setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST);
            h.assertTrue(Block.getDrops(foot,level,pos,null,p,ItemStack.EMPTY).isEmpty(),"Only heads return bedding");
            for(var half:java.util.List.of(pos,pos.east())) {
                level.setBlock(pos,foot,Block.UPDATE_CLIENTS);
                piece.block().setPlacedBy(level,pos,foot,p,new ItemStack(piece.item()));
                h.assertTrue(level.getBlockState(pos.east()).is(piece.block()),"Head placed");
                h.assertTrue(p.gameMode.destroyBlock(half),"Can pick up "+id);
                h.assertTrue(level.isEmptyBlock(pos) && level.isEmptyBlock(pos.east()),"Both halves removed");
                var pickups=level.getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(2),e->e.getItem().is(piece.item()));
                h.assertTrue(pickups.size()==1 && pickups.getFirst().getItem().getCount()==1,"Exactly one "+id+" from "+half);
                pickups.getFirst().discard();
            }
        }
        h.succeed();
    }

    @GameTest public void tea(GameTestHelper h) {
        var p=Players.survival(h);
        var q=Players.survival(h);
        var level=p.level();
        var pos=h.absolutePos(new BlockPos(1,1,1));
        p.setPos(Vec3.atBottomCenterOf(pos.south()));
        q.setPos(Vec3.atBottomCenterOf(pos.east().south()));
        var state=Workshop.get("bean_bag").block().defaultBlockState();
        for(var who:java.util.List.of(p,q)) {
            var seat=who==p?pos:pos.east();
            level.setBlockAndUpdate(seat,state);
            state.useWithoutItem(level,who,new BlockHitResult(Vec3.atCenterOf(seat),Direction.UP,seat,false));
            h.assertTrue(who.getVehicle() instanceof SeatEntity,"A real seat");
        }
        var profile=CozyProfileManager.get(p);
        var diary=profile.diary;
        int start=profile.petals;
        CozyHomeSystem.onPlayerSeated(p);
        h.assertTrue(profile.petals==start && diary.teaEarned==0,"No bonus with a stranger");
        h.assertTrue(Social.befriend(p,q)==null,"Became friends");
        Social.diary(q).noTea=true;
        CozyHomeSystem.onPlayerSeated(p);
        h.assertTrue(profile.petals==start,"Respect opt-out");
        Social.diary(q).noTea=false;
        CozyHomeSystem.onPlayerSeated(p);
        CozyHomeSystem.onPlayerSeated(p);
        CozyHomeSystem.onPlayerSeated(q);
        h.assertTrue(profile.petals==start+2 && diary.teaEarned==2 && Social.diary(q).teaEarned==2,"One bonus each");
        h.assertTrue(diary.social.friends.get(q.getStringUUID()).points==5,"One shared stamp");
        diary.nextTea=0;
        diary.teaEarned=CozyHomeSystem.TEA_PARTY_DAY_CAP;
        var patches=diary.social.friends.get(q.getStringUUID()).firsts;
        h.assertTrue(patches.remove("tea_party")!=null,"Shared tea patch");
        Social.book(q).friends.get(p.getStringUUID()).firsts.clear();
        CozyHomeSystem.onPlayerSeated(p);
        h.assertTrue(profile.petals==start+2 && patches.containsKey("tea_party"),"Daily currency limit still permits patches");
        diary.nextTea=0;
        diary.teaEarned=2;
        ((SeatEntity)q.getVehicle()).forPiggyback();
        CozyHomeSystem.onPlayerSeated(p);
        h.assertTrue(profile.petals==start+2,"Piggybacks aren't chairs");
        var scan=CozyHomeSystem.report(p);
        h.assertTrue(scan.architecture()>0 && scan.variety()>0 && diary.bestRoom>=scan.score(),"Measured furniture");
        p.stopRiding();q.stopRiding();
        h.succeed();
    }
}
