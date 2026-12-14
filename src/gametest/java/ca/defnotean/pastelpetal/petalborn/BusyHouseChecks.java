package ca.defnotean.pastelpetal.petalborn;

import ca.defnotean.pastelpetal.gameplay.CozyHomeSystem;
import ca.defnotean.pastelpetal.gameplay.CozyHomeSystem.RoomScan;
import ca.defnotean.pastelpetal.studio.Workshop;
import ca.defnotean.pastelpetal.tests.Players;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Optional, standalone server scenario. Never registered in ordinary builds or player worlds. */
public final class BusyHouseChecks {
    private static final int WARM=30, SAMPLES=120;

    @GameTest(maxTicks=550)
    public void room(GameTestHelper h) throws Exception {
        var root=Path.of("").toRealPath();
        var installed=FabricLoader.getInstance().getModContainer("pastelpetal").orElseThrow().getOrigin().getPaths();
        h.assertTrue(installed.size()==1 && Files.isSameFile(installed.getFirst(), Path.of(System.getProperty("petal.archive"))),
            "Only the built mod can be measured");
        h.assertTrue(root.getFileName().toString().startsWith("server-house-")
            && root.getParent().getFileName().toString().equals("pack-tests")
            && Files.isRegularFile(root.resolve("isolated")), "Expected a disposable test server");
        var center=h.absolutePos(new BlockPos(3,16,3));
        var level=h.getLevel();
        for(int x=-14;x<=14;x++)for(int z=-14;z<=14;z++){
            var at=center.offset(x,0,z);
            level.setBlock(at.below(),Blocks.BIRCH_PLANKS.defaultBlockState(),2);
            if(Math.max(Math.abs(x),Math.abs(z))==6){
                var block=switch(Math.floorMod(x+z,4)){
                    case 0 -> Blocks.LANTERN;
                    case 1 -> Blocks.FLOWER_POT;
                    case 2 -> Workshop.get("gingham_rug").block();
                    default -> Blocks.GLASS;
                };
                level.setBlock(at,block.defaultBlockState(),2);
            }
        }
        new Batch(h,center,2).start();
    }

    private static final class Batch {
        final GameTestHelper h;
        final BlockPos center;
        final ServerPlayer[] players;
        final RoomScan[] rows;
        final long[] moved=new long[SAMPLES], repeated=new long[SAMPLES];
        int round;
        Batch(GameTestHelper h,BlockPos center,int count){
            this.h=h;
            this.center=center;
            players=new ServerPlayer[count];
            rows=new RoomScan[count];
        }
        void start(){
            for(int i=0;i<players.length;i++){
                var p=players[i]=Players.survival(h);
                p.setNoGravity(true);
                p.setPos(position(i,0));
                var c=Petalborn.book(p);
                c.aurora=c.butterflies=c.river=true;
                var origin=Origin.ALL.get(i);
                Petalborn.awaken(p,origin,false);
                h.assertTrue(Petalborn.current(p)==origin,"Distinct active origins");
            }
            h.runAfterDelay(4,this::sample);
        }
        Vec3 position(int index,int step){
            return Vec3.atBottomCenterOf(center.offset((index%4)*2-3+step,0,(index/4)*2-3));
        }
        void sample(){
            for(int i=0;i<players.length;i++){
                var p=players[i];
                p.setPos(position(i,round&1));
                h.assertTrue(p.isAlive() && Petalborn.current(p)==Origin.ALL.get(i),"Player changed during the test");
            }
            var fresh=new RoomScan[rows.length];
            long before=System.nanoTime();
            for(int i=0;i<players.length;i++)fresh[i]=CozyHomeSystem.report(players[i]);
            long after=System.nanoTime();
            for(int i=0;i<players.length;i++){
                h.assertTrue(fresh[i]!=rows[i],"Moving one block must invalidate the room cache");
                h.assertTrue(fresh[i].lighting()>0 && fresh[i].florals()>0,"Room must contain lights and flowers");
                rows[i]=fresh[i];
            }
            measureHits(after-before);
            if(++round<WARM+SAMPLES){
                h.runAfterDelay(1,this::sample);
                return;
            }
            // Hold still while a light is added. Idle reports may reuse the cached scan for 39 ticks.
            h.getLevel().setBlockAndUpdate(center.above(2),Blocks.SEA_LANTERN.defaultBlockState());
            h.runAfterDelay(39,()->{
                for(int i=0;i<players.length;i++)
                    h.assertTrue(CozyHomeSystem.report(players[i])==rows[i],"Premature cache expiry");
            });
            h.runAfterDelay(40,this::finish);
        }
        void measureHits(long elapsed){
            var hits=new RoomScan[rows.length];
            long before=System.nanoTime();
            for(int i=0;i<players.length;i++)hits[i]=CozyHomeSystem.report(players[i]);
            long after=System.nanoTime();
            for(int i=0;i<players.length;i++)
                h.assertTrue(hits[i]==rows[i],"Repeated report must reuse the player's own scan");
            if(round>=WARM){
                moved[round-WARM]=elapsed;
                repeated[round-WARM]=after-before;
            }
        }
        void finish(){
            for(int i=0;i<players.length;i++){
                var result=CozyHomeSystem.report(players[i]);
                h.assertTrue(result!=rows[i] && result.lighting()==rows[i].lighting()+1,
                    "The new light must appear once the cache expires");
            }
            print("moved",moved);
            print("repeat",repeated);
            h.getLevel().setBlockAndUpdate(center.above(2),Blocks.AIR.defaultBlockState());
            leave(0);
        }
        void leave(int index){
            // Let the server drain the departing player's connection before the next departure.
            if(index<players.length){
                Players.disconnect(players[index]);
                h.runAfterDelay(2,()->leave(index+1));
                return;
            }
            for(var p:players)h.assertTrue(h.getLevel().getServer().getPlayerList().getPlayer(p.getUUID())==null,
                "A disconnected player is still in the server roster");
            if(players.length==2){
                h.runAfterDelay(5,()->new Batch(h,center,Origin.ALL.size()).start());
            }else{
                System.out.println("Verified room caching, movement, expiry and player separation");
                h.succeed();
            }
        }
        void print(String mode,long[] ns){
            Arrays.sort(ns);
            System.out.printf(Locale.ROOT,"ROOM_SAMPLE players=%d mode=%s samples=%d median_ns=%d p95_ns=%d max_ns=%d%n",
                players.length,mode,ns.length,(ns[ns.length/2-1]+ns[ns.length/2])/2,ns[ns.length*95/100-1],ns[ns.length-1]);
        }
    }
}
