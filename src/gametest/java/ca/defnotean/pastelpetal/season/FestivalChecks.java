package ca.defnotean.pastelpetal.season;

import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.social.Invitations;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.tests.Players;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class FestivalChecks {
    private static void clear(GameTestHelper h,ServerPlayer p) {
        for(int x=0;x<7;x++)for(int z=0;z<7;z++) {
            h.setBlock(x,0,z,Blocks.BIRCH_PLANKS);
            h.setBlock(x,1,z,Blocks.AIR);
            h.setBlock(x,2,z,Blocks.AIR);
        }
        p.setYRot(0);
        p.setPos(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(3,1,1))));
    }
    @GameTest public void worldGames(GameTestHelper h) {
        var p=Players.survival(h);
        var bystander=Players.survival(h);
        int initial=CozyProfileManager.get(p).petals;
        for(int run=0;run<2;run++)for(var festival:Festival.ALL) {
            clear(h,p);
            String failure=FestivalGames.start(festival,p,null);
            h.assertTrue(failure==null,"Open "+festival+" "+failure);
            h.assertTrue(FestivalGames.start(festival,p,null)!=null,"Only one board per player");
            var game=FestivalGames.current(p);
            h.assertTrue(game.pieces.size()==6,"Six squares");
            var sample=game.pieces.getFirst();
            bystander.setPos(p.position());
            h.assertTrue(sample.broadcastToPlayer(p) && !sample.broadcastToPlayer(bystander),"Private game");
            int start=game.board.progress();
            sample.interact(bystander,InteractionHand.MAIN_HAND,Vec3.ZERO);
            h.assertTrue(game.board.progress()==start && game.board.mistakes()==0,"No outside taps");
            h.assertTrue(festival.recipe().festival()==festival.ordinal(),"Correct recipe");
            h.assertTrue(sample.getType().canSerialize()==false,"No saved entities");
            for(int i=0;i<700 && !game.closed;i++) {
                game.tick();
                int id=game.board.solution();
                if(id<0 || game.closed)continue;
                var piece=game.pieces.get(id);
                p.setPos(piece.position().add(0,0,-.92));
                piece.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
            }
            h.assertTrue(game.board.won() && game.closed && !FestivalGames.playing(p),festival+" completed");
            h.assertTrue(Social.diary(p).discoveries.contains(festival.stamp()),"Permanent reward");
            for(var item:game.pieces) {
                h.assertTrue(item.isRemoved(),"Pieces removed");
                h.assertTrue(h.getLevel().getBlockState(item.blockPosition().below()).is(Blocks.BIRCH_PLANKS),"No terrain changes");
            }
        }
        h.assertTrue(CozyProfileManager.get(p).petals==initial+8*12+6+20 && CozyProfileManager.get(p).questsCompleted==1,
            "First win, one seasonal bonus and starter quest, never twice");
        h.assertTrue(Social.diary(p).count("festivals")==8 && Social.diary(p).count("festival_games")==16,"Records");
        h.succeed();
    }
    @GameTest public void allJournalGames(GameTestHelper h) {
        var p=Players.survival(h);
        var other=Players.survival(h);
        var seat=ca.defnotean.pastelpetal.entity.ModEntities.SEAT.create(h.getLevel(),net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        seat.setPos(p.position());
        h.assertTrue(h.getLevel().addFreshEntity(seat) && p.startRiding(seat),"Seated player");
        h.assertTrue(FestivalGames.start(Festival.HEARTS,p,null)!=null,"Only the journal can play while seated");
        int initial=CozyProfileManager.get(p).petals;
        for(int run=0;run<2;run++)for(var festival:Festival.ALL){
            String issue=FestivalGames.start(festival,p,null,true);
            h.assertTrue(issue==null,"Start from a seat "+festival+" "+issue);
            var game=FestivalGames.current(p);
            h.assertTrue(game.pieces.isEmpty(),"No world entities");
            var view=game.table.visible(p);
            h.assertTrue(view.result()==0 && view.companion().isEmpty() && view.faces().size()==6,"Six solo tiles");
            game.onPaper(p,7);
            game.onPaper(other,game.board.solution());
            game.onPaper(other,6);
            h.assertTrue(view.equals(game.table.visible(p)) && game.board.hints()==0,"No outside turns");
            if(festival==Festival.BLOSSOM){
                h.assertTrue(view.faces().stream().allMatch(i->Board.Tile.read(i).glyph()==Board.Glyph.CARD),"Cards start face down");
                game.onPaper(p,6);
                h.assertTrue(game.table.visible(p).faces().stream().filter(i->Board.Tile.read(i).color()==Board.Color.LIT).count()==1,"One hint star");
            }
            for(int i=0;i<700 && !game.closed;i++){
                game.tick();
                int id=game.board.solution();
                if(id>=0)game.onPaper(p,id);
            }
            var won=game.table.visible(p);
            h.assertTrue(won.result()==1 && won.first()==(run==0) && !FestivalGames.playing(p),festival+" win");
            h.assertTrue(won.perfect()==(festival!=Festival.BLOSSOM),"A hint only affects the gold star");
            h.assertTrue(run==0?won.petals()>=12:won.petals()==0,"No duplicate rewards");
            game.onPaper(p,0);game.tick();
            h.assertTrue(won.equals(game.table.visible(p)),"Settlement final");
        }
        h.assertTrue(CozyProfileManager.get(p).petals==initial+8*12+6+20 && p.getVehicle()==seat,"Same rewards, still seated");
        p.stopRiding();
        h.succeed();
    }

    @GameTest public void sharedJournal(GameTestHelper h){
        var p=Players.survival(h);
        var b=Players.survival(h);
        clear(h,p);b.setPos(p.position().add(1,0,0));
        String issue=Invitations.send(p,b,"Sweet Post","",(a,f)->FestivalGames.start(Festival.HEARTS,a,f,true));
        h.assertTrue(issue==null && !FestivalGames.playing(b),"Wait for either player to decline");
        h.assertTrue(Invitations.reply(b,Invitations.outgoing(p),true)==null,"Consent starts a shared journal");
        var round=FestivalGames.current(p);
        h.assertTrue(round==FestivalGames.current(b) && round.pieces.isEmpty(),"One board, no entities");
        for(int n=0;n<6;n++){
            var who=n%2==0?p:b;
            round.onPaper(who,round.board.solution());
            var prior=round.table.visible(p);
            if(n<5)round.onPaper(who==p?b:p,round.board.solution());
            h.assertTrue(prior.equals(round.table.visible(p)) && prior.faces().equals(round.table.visible(b).faces()),"Same-tick moves do not stack");
            for(int t=0;t<3;t++)round.tick();
        }
        h.assertTrue(round.table.visible(p).first() && round.table.visible(b).first() && round.closed,"Both players earn the stamp");
        h.assertTrue(FestivalGames.start(Festival.WINTER,p,b,true)==null,"New game after settlement");
        round=FestivalGames.current(b);
        Social.book(b).muted.add(p.getStringUUID());
        round.onPaper(p,round.board.solution());round.tick();
        h.assertTrue(round.board.progress()==0 && round.table.visible(p).result()==2 && !FestivalGames.playing(b),"Revoke access during play");
        h.assertTrue(!Social.diary(p).discoveries.contains(Festival.WINTER.stamp()),"No stamp on early finish");
        h.succeed();
    }

    @GameTest public void festivalConsent(GameTestHelper h) {
        var p=Players.survival(h);
        var b=Players.survival(h);
        clear(h,p);
        b.setPos(p.position().add(1,0,0));
        String issue=Invitations.send(p,b,"Dance","",(a,f)->FestivalGames.start(Festival.BALL,a,f));
        h.assertTrue(issue==null && !FestivalGames.playing(b),"Wait for consent");
        h.assertTrue(Invitations.reply(b,Invitations.outgoing(p),true)==null,"Join");
        var game=FestivalGames.current(p);
        h.assertTrue(game==FestivalGames.current(b),"One shared board");
        for(int step=0;step<10;step++) {
            var target=game.pieces.get(game.board.solution());
            var who=step%2==0?p:b;
            p.setPos(game.pieces.getFirst().position().add(0,0,1));
            b.setPos(p.position());
            who.setPos(target.position());who.setOnGround(true);
            for(int t=0;t<7 && !game.closed;t++)game.tick();
            h.assertTrue(game.board.progress()==step+1,"Walking on a star dances");
        }
        h.assertTrue(game.closed && Social.diary(b).count("festivals")==1 && Social.diary(p).count("festivals")==1,"Shared win");
        clear(h,p);b.setPos(p.position());
        FestivalGames.start(Festival.WINTER,p,b);
        var second=FestivalGames.current(b);
        var spot=second.pieces.getFirst().blockPosition();
        h.getLevel().setBlockAndUpdate(spot,Blocks.STONE.defaultBlockState());
        for(int t=0;t<11;t++)second.tick();
        h.assertTrue(second.closed && h.getLevel().getBlockState(spot).is(Blocks.STONE),"Never overwrite new blocks");
        clear(h,p);b.setPos(p.position());
        FestivalGames.start(Festival.HEARTS,p,b);
        var third=FestivalGames.current(b);
        h.getLevel().getServer().getPlayerList().remove(b);
        third.tick();
        h.assertTrue(third.closed && !FestivalGames.playing(p),"Disconnect cleanup");
        h.succeed();
    }
    @GameTest public void travellingMarket(GameTestHelper h) {
        var p=Players.survival(h);
        clear(h,p);
        var seller=Marigold.call(p,true);
        h.assertTrue(seller!=null && seller.style()==6 && seller.nearby(p),"Invited merchant");
        h.assertTrue(Marigold.call(p,true)==seller,"One merchant in a neighborhood");
        var inv=p.getInventory();
        inv.clearContent();
        long day=Social.day(p);
        var item=Marigold.request(day);
        var profile=CozyProfileManager.get(p);
        int initial=profile.petals;
        inv.setItem(0,new net.minecraft.world.item.ItemStack(item,1));
        Marigold.deliver(p,seller,day);
        h.assertTrue(profile.petals==initial && inv.countItem(item)==1,"No partial deliveries");
        inv.setItem(0,new net.minecraft.world.item.ItemStack(item,5));
        Marigold.deliver(p,seller,day-1);
        h.assertTrue(profile.petals==initial && inv.countItem(item)==5,"No stale order");
        Marigold.deliver(p,seller,day);Marigold.deliver(p,seller,day);
        h.assertTrue(profile.petals==initial+8 && inv.countItem(item)==3,"Commission pays once");
        seller.discard();
        h.assertTrue(Marigold.call(p,true)==null,"Wait between invitations");
        for(int i=0;i<32;i++) {
            var goods=Marigold.goods(i);
            h.assertTrue(goods.size()==5 && goods.stream().allMatch(g->g.item()!=null && g.price()>0),"Real offers");
            h.assertTrue(Stargazing.bearing(45*i-360)==i%8,"Wrap around bearings");
        }
        h.succeed();
    }
}
