package ca.defnotean.pastelpetal.gameplay;

import ca.defnotean.pastelpetal.gameplay.CozyWorldEventManager.EventBeacon;
import ca.defnotean.pastelpetal.gameplay.CozyWorldEventManager.EventType;
import ca.defnotean.pastelpetal.item.SafeLanding;
import ca.defnotean.pastelpetal.social.FriendBook;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.tests.Players;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** No client timing assumptions. Use a real saved world in the two-process restart test. */
public final class EventChecks {
    @GameTest public void sharedWishes(GameTestHelper h) {
        var server=h.getLevel().getServer();
        var phase=System.getProperty("petal.restart","single");
        if("verify".equals(phase)) {
            h.assertTrue(CozyWorldEventManager.getActiveEvent()==EventType.WISHING_STARFALL &&
                    CozyWorldEventManager.nextEvent()==EventType.FIREFLY_FESTIVAL,
                    "Another JVM restores the active event and the correct successor");
        }
        var a=Players.survival(h);
        var b=Players.survival(h);
        var visitor=Players.survival(h);
        var p=h.absolutePos(new BlockPos(1,4,1));
        var level=a.level();
        var light=Vec3.atBottomCenterOf(p).add(0,.15,0);
        var beacon=new EventBeacon(level.dimension(),light,400,a.getUUID());
        Social.book(a).friends.put(b.getStringUUID(),new FriendBook.Bond(0));
        Social.book(b).friends.put(a.getStringUUID(),new FriendBook.Bond(0));
        int tick=server.getTickCount();
        for(var player:List.of(a,b,visitor))player.setPos(light);
        visitor.setGameMode(GameType.SPECTATOR);
        int i=0;
        for(var type:EventType.values()) {
            CozyWorldEventManager.triggerEvent(server,type);
            int start=CozyProfileManager.get(a).petals;
            h.assertTrue(CozyWorldEventManager.collect(level,beacon,tick),"Catch "+type);
            h.assertFalse(CozyWorldEventManager.collect(level,beacon,tick),"No double rewards for overlapping lights");
            i++;
            h.assertTrue(CozyProfileManager.get(a).petals>=start+15 && Social.diary(a).count("beacons")==i &&
                Social.diary(b).count("beacons")==i && Social.diary(visitor).count("beacons")==0,
                "Friends at a beacon share the wish, spectators receive nothing");
        }
        h.assertTrue(Social.diary(a).count("friend_moments")==1 && Social.diary(b).count("friend_moments")==1,
            "Friendship gains only once per activity each day");
        for(var player:List.of(a,b))h.assertTrue(CozyProfileManager.get(player).unlockedTitles.contains("wishkeeper"),
            "All four stamps unlock the title for each friend");
        visitor.setGameMode(GameType.SURVIVAL);
        visitor.setPos(light);
        b.setPos(light.add(7,0,0));
        CozyWorldEventManager.triggerEvent(server,EventType.FIREFLY_FESTIVAL);
        h.assertTrue(CozyWorldEventManager.collect(level,beacon,tick) && Social.diary(visitor).count("beacons")==0 &&
                Social.diary(a).count("beacons")==5 && Social.diary(b).count("beacons")==4,
            "The intended player has priority. Shared credit requires mutual friendship and proximity");
        CozyWorldEventManager.stopEvent(server);
        h.assertFalse(CozyWorldEventManager.collect(level,beacon,tick),"Inactive events cannot grant rewards");
        if("seed".equals(phase))CozyWorldEventManager.triggerEvent(server,EventType.WISHING_STARFALL);
        for(var player:List.of(a,b,visitor))Players.disconnect(player);
        h.succeed();
    }

    @GameTest public void beaconFooting(GameTestHelper h) {
        var feet=h.absolutePos(new BlockPos(1,3,1));
        var level=h.getLevel();
        level.setBlockAndUpdate(feet,Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(feet.above(),Blocks.AIR.defaultBlockState());
        for(var bad:List.of(Blocks.CAMPFIRE,Blocks.SOUL_CAMPFIRE,Blocks.MAGMA_BLOCK,Blocks.WATER,
                Blocks.LAVA,Blocks.CACTUS,Blocks.POWDER_SNOW,Blocks.AIR)) {
            level.setBlockAndUpdate(feet.below(),bad.defaultBlockState());
            h.assertFalse(SafeLanding.canStand(level,feet),"Unsafe beacon floor "+bad);
        }
        level.setBlockAndUpdate(feet.below(),Blocks.STONE.defaultBlockState());
        h.assertTrue(SafeLanding.canStand(level,feet),"Clear spot on a solid floor");
        level.setBlockAndUpdate(feet.above(),Blocks.STONE.defaultBlockState());
        h.assertFalse(SafeLanding.canStand(level,feet),"Check headroom");
        h.succeed();
    }
}
