package ca.defnotean.pastelpetal.studio;

import ca.defnotean.pastelpetal.gameplay.Supplies;
import ca.defnotean.pastelpetal.cafe.Guestbook;
import ca.defnotean.pastelpetal.petalborn.Origin;
import ca.defnotean.pastelpetal.petalborn.OriginBook;
import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.social.Mail;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.studio.Workshop.Site;
import static ca.defnotean.pastelpetal.journal.Desk.*;
import java.util.*;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

public final class MusicBox {
    private MusicBox() {}
    public static final String KEYS="CDEFGABc-";
    public static final int CUSTOM=4;
    public static final List<String> TRACKS=List.of("tidal_pool","apple_lane","lavender_sky","chimes");
    private static final List<String> LABELS=List.of("Do  ·  C","Re  ·  D","Mi  ·  E","Fa  ·  F","Sol  ·  G","La  ·  A","Ti  ·  B","Do  ·  High C","Rest");
    public static Item SCORE;
    public static long duration(int track,String notes) {
        return switch(track) {case 0->250;case 1->272;case 2->291;case 3->65;case CUSTOM->validSequence(notes)?notes.length()*8L+15:0;default->0;};
    }
    public static boolean validSequence(String notes) {
        return notes!=null && !notes.isEmpty() && notes.length()<=32 && notes.chars().allMatch(c->KEYS.indexOf(c)>=0) && !notes.chars().allMatch(c->c=='-');
    }
    public record Song(String title,String notes,String composer) {
        public boolean valid() {
            return title!=null && !title.isBlank() && title.length()<=56 && composer!=null && !composer.isBlank() && composer.length()<=64
                && validSequence(notes) && title.equals(Desk.clean(title,28)) && composer.equals(Desk.clean(composer,64));
        }
        public ItemStack sheet() {
            if(!valid())return ItemStack.EMPTY;
            var stack=new ItemStack(SCORE);
            CompoundTag tag=new CompoundTag();
            tag.putString("Composer",composer);tag.putString("Score",notes);tag.putString("Title",title);
            stack.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));
            stack.set(DataComponents.ITEM_NAME,Component.literal(title).withColor(0xffc2cd));
            stack.set(DataComponents.LORE,new ItemLore(List.of(Component.literal("By "+composer),
                Component.literal("Use to learn this tune").withColor(0xffdfac))));
            return stack;
        }
        public static Song read(ItemStack stack) {
            if(!stack.is(SCORE) || !stack.has(DataComponents.CUSTOM_DATA))return null;
            var tag=stack.get(DataComponents.CUSTOM_DATA).copyTag();
            var song=new Song(tag.getStringOr("Title",""),tag.getStringOr("Score",""),tag.getStringOr("Composer",""));
            return song.valid()?song:null;
        }
    }
    public static void register() {
        Workshop.station("music",MusicBox::open);
        var key=ResourceKey.create(Registries.ITEM,Workshop.id("sheet_music"));
        SCORE=Registry.register(BuiltInRegistries.ITEM,key,new Item(new Item.Properties().setId(key).stacksTo(1)) {
            @Override public InteractionResult use(Level world,Player player,InteractionHand hand) {
                if(player instanceof ServerPlayer p) {
                    var song=Song.read(p.getItemInHand(hand));
                    if(song!=null)Desk.open(p,d->learn(d,song,hand));else Desk.open(p,d->library(d,null));
                }
                return InteractionResult.SUCCESS;
            }
        });
    }
    private static void learn(Desk d,Song song,InteractionHand hand) {
        d.page(song.title,icon(SCORE),"Music by "+song.composer,notation(song.notes),"Sheet music");
        if(!d.diary().songs.contains(song))d.button("note","Learn the tune","Keep the sheet to pass on",()->{
            if(!song.equals(Song.read(d.player().getItemInHand(hand)))){d.say("Hold this music");return;}
            d.say(save(d.player(),song));
        });
        else d.note("star","Learned","Play it on a music box");
        d.link("camera","My music","View your scores",a->library(a,null));
        d.link("gift","Send to a friend","Hold the sheet in your main hand",Mail::open);
    }
    public static String save(ServerPlayer player,Song song) {
        var diary=Social.diary(player);
        if(!song.valid())return "Check your notes and title";
        if(diary.songs.contains(song))return "Already in your songbook";
        if(diary.songs.size()>=12)return "Songbook full  ·  12 scores";
        diary.songs.addFirst(song);
        if(diary.increment("songs")==1)diary.remember("Added “"+song.title+"” to my songbook.");
        return "Saved to your songbook";
    }
    public static String play(ServerPlayer p,Site site,int track,String notes) {
        if(site==null || !site.piece().kind().equals("music") || !site.available(p) || !p.mayBuild()
            || !(p.level().getBlockEntity(site.pos()) instanceof FurnitureEntity f))return "Move closer to your music box";
        long now=p.level().getGameTime();
        if(track==-1) {
            f.music(-1,now,"");
            return "Music stopped";
        }
        if(duration(track,notes)<=0)return "Add some notes first";
        if(track<Cinema.FILMS.size() && !Social.diary(p).discoveries.contains("tune:"+track))return "Watch the film first";
        if(f.selection()!=-1 && now-f.started()<10)return "Give the key a moment";
        f.music(track,now+3,track==CUSTOM?notes:"");
        return "Wound up the music box";
    }
    public static void open(Desk d,Site site) {
        var item=Workshop.get("music_box").item();
        d.page("Music box",icon(item),"A tune for the room","Compose a melody or play a film score. Nearby players can hear it too.","Wind the key");
        d.link(icon(SCORE),"My music",d.diary().songs.size()+" of 12 saved",a->library(a,site));
        d.button("note","Glass bells","Play the welcome tune",()->d.say(play(d.player(),site,3,"")));
        d.button("home","Stop music","Let the room go quiet",()->d.say(play(d.player(),site,-1,"")));
        d.link("coffee","Café tunes",Guestbook.finished(d.diary())+" of 6 guest stories",b->Guestbook.open(b,site));
        storyLink(d,site);
        scores(d,site);
    }
    private static void scores(Desk d,Site site) {
        for(int i=0;i<Cinema.FILMS.size();i++) {
            int track=i;
            String title=human(TRACKS.get(track));
            boolean own=d.diary().discoveries.contains("tune:"+track);
            String movie=Cinema.FILMS.get(track).name();
            if(own && site!=null)d.button("star",title,"Play  ·  "+movie,()->d.say(play(d.player(),site,track,"")));
            else d.link(own?"star":"lock",title,own?"Find a music box":"Watch "+movie,
                a->Catalogue.detail(a,Workshop.get(own?"music_box":"movie_projector")));
        }
    }
    public static void collection(Desk d) {
        var found=d.diary().count("premieres");
        d.page("Little scores","note",found+" / 3 film tunes","Each short at the Cinema Console unlocks a song for the Spinning Peony music box.", "Songbook");
        d.link(icon(SCORE),"My music",d.diary().songs.size()+" tunes saved",a->library(a,null));
        d.link("coffee","Café tunes",Guestbook.finished(d.diary())+" of 6 guest stories",Guestbook::open);
        storyLink(d,null);
        scores(d,null);
        for(String id:List.of("music_box","movie_projector")) {
            var piece=Workshop.get(id);
            d.link(icon(piece.item()),piece.name(),"Order or craft",a->Catalogue.detail(a,piece));
        }
    }
    public static void library(Desk d,Site site) {
        var diary=d.diary();
        d.page("My music",icon(SCORE),diary.songs.size()+" / 12 scores","Your tunes are saved in this world. Copy one onto paper to teach it to a friend.","Compose");
        d.link("note","New tune","Write up to 32 notes",new Composer(site,"",""));
        for(Song song:diary.songs)d.link(icon(SCORE),song.title,"By "+song.composer,a->detail(a,site,song));
        if(site==null)d.link("house","Find a music box","Listen with friends",a->Catalogue.detail(a,Workshop.get("music_box")));
    }
    private static void detail(Desk d,Site site,Song song) {
        d.page(song.title,icon(SCORE),"Music by "+song.composer,notation(song.notes),"My tune");
        if(!d.diary().songs.contains(song))return;
        playOrCopy(d,site,song,()->d.diary().songs.contains(song));
        d.button("lock","Forget tune","Remove from songbook",()->d.confirm("note","Forget it?",
            "Remove “"+song.title+"” from your book? Paper copies will remain.","Forget",()->{
                d.diary().songs.remove(song);d.changed();d.back();
            }));
    }
    /** Finished stories live on a separate shelf. They never displace a player's own compositions. */
    public static Song storyTune(Diary diary,Origin origin) {
        var path=diary.origins.path(origin);
        if(path==null || path.stage()!=5)return null;
        String notes=switch(origin) {
            case FAIRY -> "CEG-c-BGACEG-E-C";
            case FELINE -> "A-EC-B-C-AGEC-E-";
            case SIREN -> "C-GAG-E-G-AcBAG-EDC-";
            case SPRITE -> "CC-EGG-E-AE-DC--";
            case CELESTIAL -> "G-EB-c--BG-EDA-GC---";
            case DREAM -> "A-G-E-ED-C-D-E--";
            case SUGAR -> "ccAG-EEG-AG-ECD-C---";
            case KITSUNE -> "G-EA-GEc-AGE-DC-";
            case HONEY -> "CECEG-A-AGGE-DC-";
            case CRYSTAL -> "E-c-E-B-E-G-D-C-";
            case CLOUD -> "G-A-c--G-A-c--B-G---";
            case WITCH -> "A-EG-A-ECD-E-G-C";
            case HUMAN -> "CDE-GE-CCDE-FE-DG-EC";
            case MOTH -> "A-C-EDA-CE-GA-E-DC--";
            case OTTER -> "AG-AG-E-CD-E-G-E-C--";
            case STAG -> "G-D-G-ABc-BGA-G-EC--";
        };
        return new Song(origin.form(),notes,origin.title);
    }
    private static void storyLink(Desk d,Site site) {
        long n=Origin.ALL.stream().filter(o->storyTune(d.diary(),o)!=null).count();
        if(n==0)return;
        d.link("origins/dream_seal","Story tunes",n+" / "+Origin.ALL.size()+" unlocked",a->{
            a.page("Story tunes","origins/twilight","From the wishing pool",
                "Each completed Petalborn story leaves a tune. Play it, write a variation or copy it for a friend.","Songbook");
            for(var o:Origin.ALL)if(storyTune(a.diary(),o)!=null)
                a.link(o.seal(),o.form(),o.title,b->storyScore(b,site,o));
            a.link("note","My stories","Return to the wishing pool",OriginBook::open);
        });
    }
    public static void storyScore(Desk d,Site site,Origin origin) {
        var song=storyTune(d.diary(),origin);
        if(song==null){OriginBook.open(d);return;}
        d.page(song.title(),origin.art(),origin.title,notation(song.notes()),"Story tune");
        playOrCopy(d,site,song,()->song.equals(storyTune(d.diary(),origin)));
        d.note("star","Radiant","Uses no songbook space");
    }
    public static void guestTune(Desk d,Site site,int guest) {
        var song=Guestbook.tune(d.diary(),guest);
        if(song==null){Guestbook.open(d);return;}
        d.page(song.title(),"guests/"+guest,"Music by "+song.composer(),notation(song.notes()),"Guest book");
        playOrCopy(d,site,song,()->song.equals(Guestbook.tune(d.diary(),guest)));
        d.note("star","Guest score","Uses no songbook space");
    }
    private static void playOrCopy(Desk d,Site site,Song song,java.util.function.BooleanSupplier available) {
        if(site!=null)d.button("note","Play in the room","Wind the key",()->d.say(play(d.player(),site,CUSTOM,song.notes)));
        else d.link("note","Play at a music box","Learn how to craft one",a->Catalogue.detail(a,Workshop.get("music_box")));
        d.link("star","Edit a copy","Keep the original",new Composer(site,song.title,song.notes));
        d.button("gift","Copy onto paper","Uses one paper",()-> {
            if(!available.getAsBoolean()){d.say("Open the score again");return;}
            if(Supplies.take(d.player(),List.of(Items.PAPER))) {
                Desk.give(d.player(),song.sheet());
                d.say("Hold the sheet to share it");
            } else d.say("Bring one paper");
        });
    }
    private static String notation(String notes) {
        var out=new StringBuilder();
        for(int i=0;i<notes.length();i++) {
            if(i%4==0 && i>0)out.append(i%16==0?"\n":"   ");
            out.append(notes.charAt(i));
        }
        return out.toString();
    }
    private static final class Composer implements Desk.Page {
        private final Site site;
        private String title,notes;
        Composer(Site site,String name,String input){this.site=site;title=name;notes=input;}
        @Override public void draw(Desk d) {
            d.preview(notes);
            d.page("Compose","composer",notes.length()+" / 32 beats",notes.isEmpty()?
                "Tap a key below. Each letter is a beat. A dash leaves space. Small c is high C.":notation(notes),"Keys & notes");
            d.field("Name this tune",28,title);
            for(int i=0;i<KEYS.length();i++) {
                int key=i;
                d.button("swatch"+i,LABELS.get(i),i==8?"One quiet beat":"Add one beat",()-> {
                    title=d.input();
                    if(notes.length()>=32){d.say("32 beats  ·  save or undo");return;}
                    notes+=KEYS.charAt(key);
                    if(key<8)d.listen(key);
                });
            }
            d.button("note","Undo last","Take off one beat",()->{
                title=d.input();if(!notes.isEmpty())notes=notes.substring(0,notes.length()-1);
            });
            if(site!=null)d.button("friends","Play in the room","Try it on this music box",()->{
                title=d.input();
                d.say(play(d.player(),site,CUSTOM,notes));
            });
            d.button("gift","Save tune","Keep in your songbook",()->{
                title=d.input();
                if(!validSequence(notes)) {d.say("Play at least one note");return;}
                if(title.isBlank()){d.say("Give your tune a name");return;}
                var song=new Song(title,notes,d.player().getPlainTextName());
                d.say(save(d.player(),song));
                if(d.diary().songs.contains(song))d.replace(a->detail(a,site,song));
            });
        }
    }
}
