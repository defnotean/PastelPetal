package ca.defnotean.pastelpetal.studio;

import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.tests.Players;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class StudioChecks {
    private static Workshop.Site place(GameTestHelper h,int z,String id) {
        var pos=h.absolutePos(new BlockPos(3,1,z));
        var piece=Workshop.get(id);
        h.getLevel().setBlockAndUpdate(pos,piece.block().defaultBlockState());
        return new Workshop.Site(h.getLevel().dimension(),pos,piece);
    }
    @GameTest public void screenings(GameTestHelper h) {
        var player=Players.survival(h);
        var guest=Players.survival(h);
        var room=place(h,3,"movie_projector");
        var at=Vec3.atCenterOf(room.pos());
        player.setPos(at.add(0,0,2));
        guest.setPos(at.add(0,0,12));
        h.assertTrue(Cinema.start(room,0,player,guest)==null,"Only local guests");
        guest.setPos(at.add(1,0,2));
        var show=Cinema.start(room,2,player,guest);
        h.assertTrue(show!=null && show.viewers.size()==2 && show.elapsed()==-40,"Two tickets and a countdown");
        h.assertTrue(Cinema.start(room,0,guest,null)==null,"No interruptions");
        h.assertTrue(show.screen.getUpdateTag(h.getLevel().registryAccess()).getIntOr("Selection",-1)==2,"Synced programme");
        guest.setPos(at.add(26,0,0));
        Cinema.tick(h.getLevel().getServer());
        h.assertTrue(!show.viewers.containsKey(guest.getUUID()),"Leave the theatre");
        h.getLevel().removeBlock(room.pos(),false);
        Cinema.tick(h.getLevel().getServer());
        h.assertTrue(Social.diary(player).count("premieres")==0 && Social.diary(guest).count("premieres")==0,"No credit for abandoned films");
        h.succeed();
    }
    @GameTest public void musicBox(GameTestHelper h) {
        var p=Players.survival(h);
        var guest=Players.survival(h);
        var site=place(h,2,"music_box");
        var pt=Vec3.atCenterOf(site.pos());
        p.setPos(pt.add(0,0,-1));guest.setPos(pt.add(1,0,-1));
        var song=new MusicBox.Song("Summer rain","EG-CDBcA-",p.getPlainTextName());
        h.assertTrue(song.valid() && song.equals(MusicBox.Song.read(song.sheet())),"Notes on paper");
        h.assertTrue(MusicBox.Song.read(new ItemStack(Items.PAPER))==null,"Ignore plain paper");
        h.assertTrue(!MusicBox.validSequence("2X") && !MusicBox.validSequence("--")
            && !MusicBox.validSequence("C".repeat(33)),"Reject invalid scores");
        MusicBox.save(p,song);
        MusicBox.save(guest,MusicBox.Song.read(song.sheet()));
        MusicBox.save(guest,song);
        h.assertTrue(Social.diary(guest).songs.equals(java.util.List.of(song)),"Learned a friend's tune once");
        h.assertTrue(!MusicBox.play(p,site,0,"").startsWith("Wound"),"Film required");
        h.assertTrue(MusicBox.play(p,site,MusicBox.CUSTOM,song.notes()).startsWith("Wound"),"Play tune");
        var f=(FurnitureEntity)p.level().getBlockEntity(site.pos());
        h.assertTrue(f.melody().equals(song.notes()) && f.started()>p.level().getGameTime(),"Active tune");
        h.assertTrue(f.getUpdateTag(p.level().registryAccess()).getStringOr("Notes","").equals(song.notes()),"Playback sync");
        MusicBox.play(guest,site,-1,"");
        h.assertTrue(f.selection()==-1 && f.melody().isBlank(),"Stop");
        Social.diary(guest).collect("tune:1");
        MusicBox.play(guest,site,1,"");
        h.assertTrue(f.selection()==1,"Unlocked track");
        guest.setPos(pt.add(20,0,0));
        MusicBox.play(guest,site,-1,"");
        h.assertTrue(f.selection()==1,"Range rechecked");
        h.succeed();
    }
}
