package ca.defnotean.pastelpetal.petalborn;

import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.social.*;
import ca.defnotean.pastelpetal.tests.Players;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;
import static ca.defnotean.pastelpetal.petalborn.Origin.*;
import static ca.defnotean.pastelpetal.petalborn.Petalborn.*;
import static ca.defnotean.pastelpetal.petalborn.OriginChecks.*;

public final class HarmonyChecks {
    static void connect(ServerPlayer p,ServerPlayer q){
        Social.book(p).friends.put(q.getStringUUID(),new FriendBook.Bond(0));
        Social.book(q).friends.put(p.getStringUUID(),new FriendBook.Bond(0));
    }
    private static void moveNextTo(ServerPlayer p,ServerPlayer q){
        q.setPos(p.position().add(.98,0,0));q.setOnGround(true);
    }
    @GameTest public void allPairings(GameTestHelper h){
        var p=start(h,HUMAN);var q=start(h,SPRITE);moveNextTo(p,q);
        h.assertFalse(Harmony.friends(p,q),"No duet with a stranger");
        connect(p,q);
        h.assertFalse(Harmony.band(p,HUMAN,SPRITE),"Bands require a duet");
        int seen=0;
        for(var player:java.util.List.of(p,q)){
            var c=book(player);c.river=c.butterflies=c.aurora=true;
        }
        for(var first:ALL){
            for(var other:ALL){
                if(other.ordinal()<first.ordinal())continue;
                awaken(p,first,false);awaken(q,other,false);
                p.removeAllEffects();q.removeAllEffects();
                book(p).duetAfter=book(q).duetAfter=0;
                var result=Harmony.start(p,q,first,other,false);
                if(first==other){
                    h.assertTrue(result!=null,"Share a different origin");
                    continue;
                }
                seen++;
                h.assertTrue(result==null && !p.getActiveEffects().isEmpty() && !q.getActiveEffects().isEmpty(),
                    "Share magic "+first+" "+other+" "+result);
                h.assertTrue(p.getActiveEffectsMap().keySet().equals(q.getActiveEffectsMap().keySet()),"Symmetric duet");
                h.assertTrue(Harmony.band(p,first,other) && Harmony.band(q,other,first),"Unlock both colors");
                h.assertTrue(Spirit.band(Spirit.of(p))==other && Spirit.band(Spirit.of(q))==first,"Visible bracelets");
                h.assertTrue(Harmony.start(p,q,first,other,false)!=null,"Respect duet recovery");
            }
        }
        h.assertTrue(seen==120,"All unordered pairs");
        h.assertTrue(Harmony.band(p,STAG,null) && Spirit.band(Spirit.of(p))==null,"Take it off");
        h.succeed();
    }

    @GameTest public void consentAndHumanBonus(GameTestHelper h){
        var p=start(h,HUMAN);var q=start(h,CRYSTAL);moveNextTo(p,q);connect(p,q);
        Social.book(q).profiles=FriendBook.NOBODY;
        Harmony.invite(p,q,HUMAN,CRYSTAL,false);
        h.assertTrue(Invitations.incoming(q).isEmpty(),"Profiles must be visible");
        Social.book(q).profiles=FriendBook.FRIENDS;
        Harmony.invite(p,q,HUMAN,CRYSTAL,false);
        var invitation=Invitations.incoming(q).getFirst();
        h.assertTrue(!p.hasEffect(MobEffects.NIGHT_VISION) && !Harmony.band(p,HUMAN,CRYSTAL),"No effects before permission");
        h.assertTrue(Invitations.reply(p,invitation,true)!=null,"Only the recipient accepts");
        Social.book(q).invitations=FriendBook.NOBODY;
        h.assertTrue(Invitations.reply(q,invitation,true)!=null && !Harmony.band(p,HUMAN,CRYSTAL),"Revoked before accepting");
        Social.book(q).invitations=FriendBook.FRIENDS;
        Harmony.invite(q,p,CRYSTAL,HUMAN,false);
        var response=Invitations.incoming(p).getFirst();
        for(int i=0;i<4;i++)moment(q,CRYSTAL,i);
        h.assertTrue(Invitations.reply(p,response,true)==null && Invitations.reply(p,response,true)!=null,"Accept exactly once");
        h.assertTrue(p.hasEffect(MobEffects.NIGHT_VISION) && q.hasEffect(MobEffects.SPEED) && p.hasEffect(MobEffects.HASTE),"Share both blessings");
        h.assertTrue(book(p).duetAfter-p.level().getGameTime()==1500 && p.getEffect(MobEffects.NIGHT_VISION).getDuration()==1500,
            "Radiant partner extends both gifts");
        h.assertTrue(Social.book(q).friends.get(p.getStringUUID()).points==6 && Social.book(p).friends.get(q.getStringUUID()).points==6,
            "Human adds a friendship point for both");
        h.assertTrue(book(p).path().earned(3),"Invite someone in");
        h.assertTrue(Harmony.band(p,HUMAN,CRYSTAL),"Wear a crystal band");
        awaken(p,FAIRY,true);
        h.assertTrue(Spirit.band(Spirit.of(p))==null && !Harmony.band(p,HUMAN,CRYSTAL),"Each outfit has its own band");
        awaken(p,HUMAN,false);
        h.assertTrue(Spirit.band(Spirit.of(p))==CRYSTAL,"Return with the same band");
        h.succeed();
    }
    private static Harmony.Pond pond(GameTestHelper h,ServerPlayer a,ServerPlayer b){
        String issue=Harmony.start(b,a,SIREN,FAIRY,true);
        var dance=Harmony.pond(a);
        h.assertTrue(issue==null && dance!=null && Harmony.pond(b)==dance,"A new dance "+issue);
        return dance;
    }
    private static void water(GameTestHelper h){
        var pos=floor(h).south(2);
        for(int i=-1;i<2;i++)h.getLevel().setBlockAndUpdate(pos.east(i),Blocks.WATER.defaultBlockState());
    }

    @GameTest public void moonpool(GameTestHelper h){
        var a=start(h,FAIRY);var b=start(h,SIREN);connect(a,b);moveNextTo(a,b);
        h.assertTrue(Harmony.start(a,b,FAIRY,SIREN,true)!=null,"No dance on dry ground");
        water(h);
        for(int time=0;time<2;time++){
            var dance=pond(h,a,b);
            h.assertTrue(dance.pads.stream().distinct().count()==3,"Three different pads");
            for(int turn=0;turn<6;turn++){
                var next=turn%2==0?a:b;
                dance.next=0;
                Harmony.tap(next==a?b:a);
                h.assertTrue(dance.beat==turn && next==dance.turn(),"Wrong player waits "+turn);
                Harmony.tap(next);
                h.assertTrue(dance.beat==turn+1,"Correct player "+turn);
                if(turn<5){
                    Harmony.tap(dance.turn());
                    h.assertTrue(dance.beat==turn+1,"Leave time to see each note");
                }
            }
            h.assertTrue(dance.done && Harmony.pond(a)==null && Harmony.pond(b)==null,"Dance closes");
            for(var p:java.util.List.of(a,b)){
                h.assertTrue(count(p,OriginItems.LILY)==1 && Social.diary(p).discoveries.contains("moonpool"),"One reward per day each");
                h.assertTrue(p.hasEffect(MobEffects.SLOW_FALLING) && p.hasEffect(MobEffects.WATER_BREATHING),"Two elements");
            }
            for(var pad:dance.pads)h.assertTrue(Tides.water(a,pad) && a.level().getBlockState(pad.above()).isAir(),"No pond edits");
        }
        h.succeed();
    }
    @GameTest public void reservations(GameTestHelper h){
        var a=start(h,FAIRY);var b=start(h,SIREN);connect(a,b);moveNextTo(a,b);
        var c=start(h,FAIRY);var d=start(h,SIREN);connect(c,d);moveNextTo(c,d);
        water(h);
        var first=pond(h,a,b);
        h.assertTrue(Harmony.water(c,d).isEmpty(),"Cannot start a second dance over the same three lilies");
        var issue=Harmony.invite(c,d,FAIRY,SIREN,true);
        h.assertTrue(issue.contains("open water") && Invitations.incoming(d).isEmpty(),"No invitation without pads");
        var pos=floor(h).north(2);
        for(int i=-1;i<2;i++)h.getLevel().setBlockAndUpdate(pos.east(i),Blocks.WATER.defaultBlockState());
        var second=pond(h,c,d);
        h.assertTrue(java.util.Collections.disjoint(first.pads,second.pads),"Reserve separate pads");
        first.finish(false);
        h.assertTrue(Harmony.pond(c)==second && Harmony.water(a,b).size()==3,"Leave one dance without ending another");
        second.finish(false);
        h.succeed();
    }
    @GameTest public void pondCancellation(GameTestHelper h){
        var a=start(h,FAIRY);var b=start(h,SIREN);connect(a,b);moveNextTo(a,b);water(h);
        var d=pond(h,a,b);
        Social.book(b).muted.add(a.getStringUUID());d.tick();
        h.assertTrue(d.done && Harmony.pond(a)==null && Harmony.pond(b)==null,"Respect blocking immediately");
        Social.book(b).muted.clear();d=pond(h,a,b);
        awaken(a,HONEY,false);
        h.assertTrue(d.done && Harmony.pond(b)==null,"Changing path withdraws");
        awaken(a,FAIRY,false);d=pond(h,a,b);
        b.setPos(a.position().add(17,0,0));d.tick();
        h.assertTrue(d.done,"Leave the pond");moveNextTo(a,b);
        d=pond(h,a,b);
        a.level().setBlockAndUpdate(d.pads.getFirst().above(),Blocks.GLASS.defaultBlockState());
        d.tick();
        h.assertTrue(d.done && count(a,OriginItems.LILY)==0 && count(b,OriginItems.LILY)==0,"Blocked lily cancels without rewards");
        h.succeed();
    }

    private static BlockPos bed(GameTestHelper h,int row){
        var w=h.getLevel();
        var foot=floor(h).south(row).above();
        var mattress=Blocks.BED.pink().defaultBlockState().setValue(BedBlock.FACING,Direction.EAST);
        w.setBlock(foot,mattress.setValue(BedBlock.PART,BedPart.FOOT),Block.UPDATE_CLIENTS);
        w.setBlock(foot.east(),mattress.setValue(BedBlock.PART,BedPart.HEAD),Block.UPDATE_CLIENTS);
        return foot.east();
    }
    @GameTest public void sleepover(GameTestHelper h){
        var a=start(h,DREAM);var b=start(h,FELINE);connect(a,b);moveNextTo(a,b);
        var pillow=bed(h,-1);var cushion=bed(h,1);
        int before=CozyProfileManager.get(a).petals;
        a.startSleeping(pillow);
        h.assertTrue(a.isSleeping() && book(a).dream==1 && book(a).sleepoverDay<0,"An illustrated dream, no solo bonus");
        b.startSleeping(cushion);
        h.assertTrue(b.isSleeping() && book(a).sleepoverDay==Social.day(a) && book(b).sleepoverDay==Social.day(b),"A real shared night");
        int paid=CozyProfileManager.get(a).petals;
        h.assertTrue(paid>=before+4 && a.hasEffect(MobEffects.REGENERATION) && b.hasEffect(MobEffects.REGENERATION),"Morning gifts");
        h.assertFalse(Dreaming.sleepover(a,b),"No repeated claim");
        h.assertTrue(CozyProfileManager.get(a).petals==paid,"No double payment");
        a.stopSleeping();b.stopSleeping();h.succeed();
    }
}
