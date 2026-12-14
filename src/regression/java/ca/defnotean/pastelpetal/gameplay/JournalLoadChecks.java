package ca.defnotean.pastelpetal.gameplay;

import ca.defnotean.pastelpetal.entity.PetJournal;
import ca.defnotean.pastelpetal.fashion.Look;
import ca.defnotean.pastelpetal.petalborn.Chronicle;
import ca.defnotean.pastelpetal.petalborn.Origin;
import ca.defnotean.pastelpetal.petalborn.Traits;
import ca.defnotean.pastelpetal.photo.Prints;
import ca.defnotean.pastelpetal.social.FriendBook;
import ca.defnotean.pastelpetal.social.Mail;
import ca.defnotean.pastelpetal.studio.MusicBox;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Save a busy group at the journal limits, close it twice and compare every persistent field. */
final class JournalLoadChecks {
    private static final int PEOPLE=16;
    private static String id(int i){return new UUID(12,i+1).toString();}
    private static final String[] BASES={"milk","coffee","tea","soda"};
    private static final String[] CUPS={"glass","leaf","moon","picnic"};

    private static CozyProfile fill(int index){
        var p=new CozyProfile();
        p.uuid=id(index);
        p.name="Guest"+index;
        p.favoriteBestie="Guest"+((index+1)%PEOPLE);
        p.title="pastel_dreamer";
        p.unlockedTitles.add(p.title);
        p.petals=570+index;
        p.kitClaimed=true;
        var d=p.diary;
        var c=d.origins;
        c.river=c.butterflies=c.aurora=true;
        for(var o:Origin.ALL){
            var path=new Chronicle.Path();
            path.twilight=(index+o.ordinal())%2==1;
            path.traits=Traits.preset(o,path.twilight);
            path.weakness=(index+o.ordinal())%3==2;
            for(int n=3;n>=0;n--)assert path.earn(n);
            assert path.stage()==5;
            path.radiant=true;
            path.band=1+(o.ordinal()+1)%16;
            path.nextGift=120_000+o.ordinal();
            c.paths.put(o.id,path);
        }
        c.active=Origin.ALL.get(index).id;
        c.lanternSong=255-index;
        c.guidance=3;
        for(int k=0;k<12;k++){
            var look=Look.SETS.get(k%8).change(Look.Slot.BASE,k);
            d.savedLooks.put("Soirée "+k,look.encode());
            d.songs.add(new MusicBox.Song("Nocturne "+k,"CDEFGABc".repeat(4-k%4),p.name));
            var pet=new PetJournal.Card();
            pet.name="雲 "+k;
            pet.world="minecraft:overworld";pet.type="pastelpetal:sakura_kitty";
            pet.accessory=k%4;pet.pinned=k==0;
            pet.memories.add("Rain on the porch");
            d.pets.put(new UUID(13+index,k+1).toString(),pet);
        }
        d.outfit=d.savedLooks.get("Soirée 11");
        for(int k=0;k<32;k++){
            var code="d/"+(k<16?"twilight":"berry")+"/"+BASES[k%4]+"/pearls/"+CUPS[k/4%4];
            d.recipes.add(code);
            d.recipeNames.put(code,"Crème d’été "+index+" • "+k);
        }
        for(int k=0;k<48;k++){
            var letter=new Mail.Letter();
            int friend=(index+1)%PEOPLE;
            letter.author=id(friend);letter.name="Guest"+friend;
            letter.parcel="";letter.stamp="flower";letter.day=k;
            letter.read=k>=6;
            letter.text="Tea at sunset? 🌷 "+index+" / "+k+" "+"雪".repeat(300);
            d.letters.add(letter);
        }
        for(int k=0;k<40;k++){
            d.prints.add(new Prints.Photo(index*1000+k,p.name,"夕焼け • "+k,k));
            d.memories.add("A winter morning "+k);
        }
        for(int neighbor:new int[]{(index+1)%PEOPLE,(index+PEOPLE-1)%PEOPLE}){
            var bond=new FriendBook.Bond(7);
            int sender=(index+1)%PEOPLE==neighbor?index:neighbor;
            for(int k=0;k<24;k++)
                bond.album.add(new Prints.Photo(sender*1000+k,"Guest"+sender,"夕焼け • "+k,k));
            d.social.friends.put(id(neighbor),bond);
        }
        assert d.valid();
        return p;
    }

    static void run(Map<String,CozyProfile> profiles,Method load,Path file,Path backup)throws Exception {
        var gson=new Gson();
        var expected=new LinkedHashMap<String,JsonElement>();
        for(int i=0;i<PEOPLE;i++){
            var player=fill(i);
            profiles.put(player.uuid,player);
            expected.put(player.uuid,gson.toJsonTree(player));
        }
        for(int pass=0;pass<2;pass++){
            byte[] previous=Files.readAllBytes(file);
            CozyProfileManager.markDirty();
            assert CozyProfileManager.saveDirty();
            assert java.util.Arrays.equals(previous,Files.readAllBytes(backup));
            profiles.clear();
            load.invoke(null);
            assert profiles.size()==PEOPLE+2;
            for(var entry:expected.entrySet()){
                var p=profiles.get(entry.getKey());
                assert p!=null && gson.toJsonTree(p).equals(entry.getValue()):"Journal changed for "+entry.getKey();
            }
            if(pass==0){
                var changed=profiles.get(id(0));
                changed.diary.letters.removeFirst();
                changed.diary.remember("One more day at the cottage");
                assert changed.diary.memories.size()==40;
                changed.diary.origins.path().radiant=false;
                expected.put(changed.uuid,gson.toJsonTree(changed));
            }
        }
        System.out.println("Verified 16 full journals, all stories, private names, mail, albums and a subsequent edit.");
    }
}
