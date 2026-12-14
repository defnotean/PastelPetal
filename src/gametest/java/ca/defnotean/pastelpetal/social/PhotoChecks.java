package ca.defnotean.pastelpetal.social;

import ca.defnotean.pastelpetal.photo.*;
import ca.defnotean.pastelpetal.studio.*;
import ca.defnotean.pastelpetal.tests.Players;
import java.util.Arrays;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;

public class PhotoChecks {
    @GameTest public void printer(GameTestHelper h) {
        var p=Players.survival(h);
        var b=Players.survival(h);
        var pixels=new byte[Prints.SIZE];
        Arrays.fill(pixels,(byte)14);
        var inv=p.getInventory();
        inv.clearContent();
        inv.setItem(1,new ItemStack(Items.PAPER,2));
        inv.setItem(3,new ItemStack(Items.INK_SAC));
        h.assertTrue(Prints.develop(p,new byte[33],"Tiny")!=null,"Size checked");
        h.assertTrue(Prints.develop(p,pixels,"Peach sky")==null,"Print");
        h.assertTrue(inv.countItem(Items.PAPER)==1 && inv.countItem(Items.INK_SAC)==0 && inv.countItem(Items.FILLED_MAP)==1,"Exactly one set spent");
        var print=inv.getItem(0);
        var map=p.level().getMapData(print.get(DataComponents.MAP_ID));
        h.assertTrue(map!=null && map.locked && !map.getDecorations().iterator().hasNext() && Arrays.equals(map.colors,pixels),"Locked copy without markers");
        pixels[83]=12;
        h.assertTrue(map.colors[83]==14,"Original image detached");
        h.assertTrue(Prints.develop(p,pixels,"Twin")!=null,"No accidental repeat");
        var photo=Social.diary(p).prints.getFirst();
        h.assertTrue(photo.title().equals("Peach sky") && Albums.add(p,b,photo)!=null,"Unshared by default");
        h.assertTrue(Social.befriend(p,b)==null,"Friends");
        h.assertTrue(Albums.add(p,b,new Prints.Photo(photo.id()+1,"p","Test",0))!=null,"Only own prints");
        h.assertTrue(Invitations.send(p,b,"Photo","Test",(from,to)->Albums.add(from,to,photo))==null,"Request");
        var book=Social.book(b).friends.get(p.getStringUUID()).album;
        h.assertTrue(book.isEmpty(),"Wait for acceptance");
        h.assertTrue(Invitations.reply(b,Invitations.outgoing(p),true)==null && book.contains(photo),"Add once");
        h.assertTrue(Albums.add(p,b,photo)!=null && book.size()==1 && Social.diary(b).prints.isEmpty(),"No duplication or ownership transfer");
        var pos=h.absolutePos(new BlockPos(2,1,2));
        p.setPos(Vec3.atCenterOf(pos).add(0,0,-2));
        p.level().setBlockAndUpdate(pos,Workshop.get("photo_frame").block().defaultBlockState());
        ((FurnitureEntity)p.level().getBlockEntity(pos)).setItem(0,print.copy());
        h.assertTrue(Prints.queryFrame(p,pos,0) && !Prints.queryFrame(p,pos,1) && !Prints.queryFrame(p,pos,-1),"Only visible slots");
        p.setPos(p.position().add(0,0,60));
        h.assertFalse(Prints.queryFrame(p,pos,0),"Stays in range");
        Social.remove(p,b.getStringUUID());
        h.assertFalse(Social.book(b).friends.containsKey(p.getStringUUID()),"Shared pages removed");
        h.succeed();
    }
    @GameTest public void invalidPrints(GameTestHelper h) {
        var pixels=new byte[Prints.SIZE];
        for(int i=0;i<3;i++) {
            var p=Players.survival(h);
            var inv=p.getInventory();inv.clearContent();
            inv.setItem(1,new ItemStack(Items.PAPER,2));
            if(i!=1)inv.setItem(3,new ItemStack(Items.INK_SAC));
            if(i>0)Arrays.fill(pixels,(byte)14);
            if(i==2)for(int n=0;n<36;n++)if(inv.getItem(n).isEmpty())inv.setItem(n,new ItemStack(Items.STONE,64));
            h.assertTrue(Prints.develop(p,pixels,"Test")!=null,"Malformed, unpaid or no room");
            h.assertTrue(inv.countItem(Items.PAPER)==2 && inv.countItem(Items.INK_SAC)==(i==1?0:1) && Social.diary(p).prints.isEmpty(),"Nothing spent");
        }
        h.succeed();
    }
}
