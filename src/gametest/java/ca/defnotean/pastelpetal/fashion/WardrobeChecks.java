package ca.defnotean.pastelpetal.fashion;

import ca.defnotean.pastelpetal.season.Festival;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.tests.Players;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import static ca.defnotean.pastelpetal.fashion.Look.Slot.*;

public class WardrobeChecks {
    @GameTest public void seams(GameTestHelper h){
        var p=Players.survival(h);
        var diary=Social.diary(p);
        h.assertTrue(Treasures.unlocked(diary)==0,"Fresh closet");
        h.assertTrue(Look.read(null)==Look.BARE && Look.read("bad")==Look.BARE,"Malformed saves");
        for(var ordinary:Look.SETS){
            String code=ordinary.encode();
            h.assertTrue(Treasures.allowed(diary,ordinary)==ordinary && Look.read(code.substring(0,14)).encode().equals(code),"Classic looks work without rewards");
            var travel=ordinary.change(BACK,1);
            var legacy=Look.read(travel.encode().substring(0,15));
            h.assertTrue(legacy.get(BACK)==1 && legacy.get(CHEEKS)==0 && legacy.encode().equals(travel.encode()),"Earlier bags survive added face slots");
        }
        var hats=new HashSet<Integer>();
        var tops=new HashSet<Integer>();
        for(var festival:Festival.ALL){
            var look=Salon.seasonalLook(festival.ordinal());
            h.assertTrue(hats.add(look.get(HAT))&&tops.add(look.get(TOP)),"Different garments for each event");
            Salon.wear(p,look);
            h.assertTrue(Look.read(Salon.worn(p)).get(HAT)==0 && Look.read(diary.outfit).get(TOP)==0,"Pieces cannot be equipped early");
            diary.collect(festival.stamp());
            Salon.wear(p,look);
            h.assertTrue(Salon.worn(p).equals(look.encode()) && diary.outfit.equals(look.encode()),"Unlocked "+festival.title);
        }
        for(var find:Treasures.ALL){
            var look=find.apply(Look.SETS.get(2));
            h.assertFalse(Treasures.allowed(diary,look)==look,"Saved reward needs progress");
            for(int k=0;k<find.goal();k++){
                if(find.key().equals("stars"))diary.collect("star:"+k);
                else diary.increment(find.key());
            }
            if(find.key().equals("stars"))diary.collect("secret:stars");
            h.assertTrue(find.earned(diary) && find.progress(diary)==find.goal(),"Completed "+find.name());
            Salon.wear(p,look);
            h.assertTrue(Salon.worn(p).equals(look.encode()),"Equip "+find.name());
        }
        h.assertTrue(Treasures.unlocked(diary)==Treasures.ALL.size(),"All secrets available");
        for(var slot:Look.Slot.values())for(int i=0;i<slot.options.size();i++){
            var look=Look.BARE.change(slot,i);
            h.assertTrue(Look.read(look.encode()).get(slot)==i && Treasures.allowed(diary,look)==look,"Round trip "+slot+" "+i);
        }
        h.succeed();
    }
}
