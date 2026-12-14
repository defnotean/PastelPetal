package ca.defnotean.pastelpetal.collection;

import ca.defnotean.pastelpetal.cafe.Visitor;
import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.nature.FieldKind;
import ca.defnotean.pastelpetal.petalborn.Origin;
import ca.defnotean.pastelpetal.petalborn.OriginBook;
import ca.defnotean.pastelpetal.season.Festival;
import ca.defnotean.pastelpetal.social.*;
import ca.defnotean.pastelpetal.studio.*;
import java.util.*;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.level.Level;
import static ca.defnotean.pastelpetal.journal.Desk.*;

/** Earn a motif on an adventure, or study a friend's printed copy. A card never grants the underlying milestone. */
public final class CardBook {
    private CardBook(){}
    public static final int CLASSIC=42;
    public static final int COUNT=CLASSIC+16;
    private static final long FIRST_ALBUM=(1L<<CLASSIC)-1;
    public static Item CARD;
    public enum Series {
        FETES("Celebrations"), NATURAL("Field notes"), TOWN("Neighbors"), PETS("Companions"), SOUVENIRS("Milestones"), STORIES("Petalborn stories");
        final String label;
        Series(String label){this.label=label;}
    }
    public record Card(int id,Series series,String title,String hint,Predicate<Diary> earned){
        public String art(){return "cards/"+id;}
        public String sticker(){return "stickers/"+id;}
        public String number(){return "No. "+(id<9?"0":"")+(id+1);}
        public boolean owned(Diary d){return earned.test(d) || d.discoveries.contains("card:"+id);}
        public boolean visible(long mask){return (mask & (1L<<id))!=0;}
        public ItemStack print(){
            var item=new ItemStack(CARD);
            item.set(DataComponents.CUSTOM_MODEL_DATA,new CustomModelData(List.of(),List.of(),List.of(Integer.toString(id)),List.of()));
            item.set(DataComponents.ITEM_NAME,Component.literal(number()+"  ·  "+title).withColor(0xffd18c));
            item.set(DataComponents.LORE,new ItemLore(List.of(Component.literal(series.label+"  ·  Keepsake card"),
                Component.literal("Use to study or hang in a frame").withColor(0xfcb5cf))));
            return item;
        }
    }
    private static final List<Card> ART=new ArrayList<>();
    public static List<Card> cards(){return Collections.unmodifiableList(ART);}
    private static void add(Series group,String title,String hint,Predicate<Diary> award) {
        ART.add(new Card(ART.size(),group,title,hint,award));
    }
    private static void milestone(String title,String hint,String key,int amount){
        add(Series.SOUVENIRS,title,hint,d->d.count(key)>=amount);
    }
    public static void register(){
        for(var f:Festival.ALL)add(Series.FETES,f.title,"Complete "+f.game+" in the Calendar.",d->d.discoveries.contains(f.stamp()));
        for(var f:FieldKind.ALL)add(Series.NATURAL,f.title,"Sketch this visitor. "+f.where+".",d->d.discoveries.contains(f.key()));
        for(int i=0;i<6;i++){
            String key="visitor:"+i,name=Visitor.NAMES.get(i);
            add(Series.TOWN,name,"Serve "+name+" a treat at your café.",d->d.count(key)>0);
        }
        add(Series.TOWN,"Marigold","Deliver the traveling merchant's request.",d->d.count("marigold")>0);
        for(String pet:List.of("pastel_bunny","corgi_pup","sakura_kitty","star_fairy","peach_fox","mochi_moose")) {
            String key="pet:"+pet;
            add(Series.PETS,human(pet),"Welcome this companion to your pet journal.",d->d.discoveries.contains(key));
        }
        add(Series.SOUVENIRS,"Make a wish","Trace all eight constellations.",d->d.discoveries.contains("secret:stars"));
        milestone("Teddy time","Meet all twelve plushies.","toys",12);
        milestone("Rock pool","Welcome six kinds of aquatic friends.","fish",6);
        milestone("Movie club","Finish all three short films.","premieres",3);
        milestone("In bloom","Collect six different pressed flowers.","flowers",6);
        milestone("Perfume counter","Learn eight fragrances.","scents",8);
        milestone("Open house","Learn twelve blueprints.","plans",12);
        milestone("Afternoon tea","Bake six different treats.","different_bakes",6);
        milestone("First print","Print a postcard at the pocket camera.","photos",1);
        if(ART.size()!=CLASSIC)throw new IllegalStateException("The first five series have fixed print numbers");
        for(var o:Origin.ALL)add(Series.STORIES,o.form(),"Finish all four chapters of "+o.book+" to unlock this print and its sticker.",
            diary->diary.origins.path(o)!=null && diary.origins.path(o).stage()==5);
        if(ART.size()!=COUNT || COUNT>Long.SIZE)throw new IllegalStateException("Check the sticker sheet");
        var key=ResourceKey.create(Registries.ITEM,Workshop.id("keepsake_card"));
        CARD=Registry.register(BuiltInRegistries.ITEM,key,new Item(new Item.Properties().setId(key).stacksTo(16)){
            @Override public InteractionResult use(Level world,Player player,InteractionHand hand) {
                if(player instanceof ServerPlayer p) {
                    Card card=read(p.getItemInHand(hand));
                    if(card==null)Desk.open(p,CardBook::open);
                    else Desk.open(p,d->details(d,card,hand));
                }
                return InteractionResult.SUCCESS;
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server->{
            int now=server.getTickCount();
            for(var p:server.getPlayerList().getPlayers())if(((now+p.getId()) & 31)==0)refresh(p);
        });
    }
    public static Card read(ItemStack stack){
        if(!stack.is(CARD))return null;
        var data=stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if(data==null || data.strings().size()!=1)return null;
        try {
            int id=Integer.parseInt(data.strings().getFirst());
            return id>=0 && id<ART.size() && Integer.toString(id).equals(data.strings().getFirst())?ART.get(id):null;
        } catch(NumberFormatException e){return null;}
    }
    public static boolean validStamp(String id){
        if(id==null || !id.startsWith("stickers/"))return false;
        int i;
        try{i=Integer.parseInt(id.substring(9));}catch(NumberFormatException e){return false;}
        return i>=0 && i<COUNT && id.equals("stickers/"+i);
    }
    public static boolean mayStamp(Diary d,String id){
        if(!validStamp(id))return false;
        int i=Integer.parseInt(id.substring(9));
        return i<ART.size() && ART.get(i).owned(d);
    }
    public static long mask(Diary d){
        long mask=0L;
        for(var c:ART)if(c.owned(d))mask|=1L<<c.id;
        return mask;
    }
    public static void refresh(ServerPlayer p) {
        var d=Social.diary(p);
        long cards=mask(d);
        if(cards!=d.lastStickers) {
            d.lastStickers=cards;
            Comfort.sync(p);
        }
        if((cards&FIRST_ALBUM)==FIRST_ALBUM && d.collect("secret:cards")) {
            d.collect("frame:4");
            d.remember("Filled my first five card series and found the Golden Ticket frame.");
            CozyProfileManager.unlockTitle(p,"collector");
        }
    }
    static boolean study(ServerPlayer p,Card card,InteractionHand hand){
        var diary=Social.diary(p);
        if(card==null || read(p.getItemInHand(hand))!=card || card.owned(diary))return false;
        diary.collect("card:"+card.id);
        refresh(p);
        return true;
    }
    static boolean print(ServerPlayer p,Card card){
        if(card==null || !card.owned(Social.diary(p)) || !Supplies.take(p,List.of(Items.PAPER,Items.INK_SAC)))return false;
        Desk.give(p,card.print());
        return true;
    }
    public static void story(Desk d,Origin o) {details(d,ART.get(CLASSIC+o.ordinal()),null);}
    public static void open(Desk d) {book(d,false);}
    public static void stickers(Desk d){book(d,true);}
    private static void book(Desk d,boolean stickers) {
        refresh(d.player());
        int count=Long.bitCount(mask(d.diary()));
        d.page(stickers?"Stickers":"Keepsake cards",stickers?"stickers/27":"cards/0",count+" / "+COUNT,
            stickers?"Every card adds a sticker to your camera and your mailbox. Pick one when editing or sealing a letter.":
            "Earn cards or study a friend’s print. The first five series unlock a frame. Petalborn adds a bonus series.","My album");
        for(var series:Series.values()){
            var set=cards().stream().filter(c->c.series==series).toList();
            int have=(int)set.stream().filter(c->c.owned(d.diary())).count();
            CollectionBook.progress(d,stickers?set.getFirst().sticker():set.getFirst().art(),series.label,have,set.size(),b->group(b,series,set,stickers));
        }
        d.link("note",stickers?"Keepsake cards":"Sticker sheet","Flip the page",b->book(b,!stickers));
        d.link("gift","Write a letter","Use stickers as stamps",Mail::open);
        d.link("camera","Photo album","Decorate a photo",Journal::memories);
    }
    private static void group(Desk d,Series series,List<Card> set,boolean stickers){
        var cover=set.stream().filter(c->c.owned(d.diary())).findFirst().orElse(set.getFirst());
        d.page(series.label,stickers?cover.sticker():cover.art(),stickers?"Sticker sheet":"Keepsake cards",
            "Choose a design to see how to find it, or print a copy to share.",series.label);
        for(var c:set) {
            boolean own=c.owned(d.diary());
            d.link(own?(stickers?c.sticker():c.art()):"lock",c.title,c.number()+(own?"  ·  Collected":"  ·  Find me"),b->details(b,c,null));
        }
    }
    private static void details(Desk d,Card c,InteractionHand hand) {
        boolean own=c.owned(d.diary());
        String caption=c.hint;
        if(own && c.series==Series.STORIES){
            var origin=Origin.at(c.id-CLASSIC);
            caption=c.earned.test(d.diary())?"The last page of "+origin.book+". Your melody is in Story keepsakes."
                :"A friend's story. Reach Radiant as "+origin.title+" to learn its melody.";
        }
        d.page(c.title,own || hand!=null?c.art():"lock",c.number()+"  ·  "+c.series.label,caption,"In the album");
        if(hand!=null && !own)d.button(c.sticker(),"Study this card","Keep the original for sharing",()->{
            d.say(study(d.player(),c,hand)?"Card and sticker collected":"Hold the same card");
        });
        if(own) {
            d.button("note","Print a copy","1 paper and 1 ink sac",()->d.confirm(c.art(),"Print this card?",
                "Use 1 paper and 1 ink sac. The original stays in your album.","Print a card",()->d.say(print(d.player(),c)?"Ready to share":"Bring paper and ink")));
            d.link(c.sticker(),"Sticker unlocked","For photographs and letters",b->{
                b.page(c.title,c.sticker(),"Sticker","Choose this in your camera editor or while sealing a letter.","Try it out");
                b.link("camera","Photographs","Pocket camera",Journal::memories);
                b.link("gift","Write a letter","Sticker on the envelope",Mail::open);
            });
            d.link("gift","Send to a friend","Hold a print in your main hand",Mail::open);
        } else d.note("note","Trading tip","Study a friend's card to unlock it");
        switch(c.series) {
            case FETES -> d.link("date","Festivals","Play any event",ca.defnotean.pastelpetal.season.Almanac::year);
            case NATURAL -> d.link("flower","Field guide","Meet the wildlife",b->{
                if(c.id<16)ca.defnotean.pastelpetal.nature.FieldGuide.bugs(b);else ca.defnotean.pastelpetal.nature.FieldGuide.woods(b);
            });
            case TOWN -> {
                if(c.id==26)d.link("bag","Marigold","Calendar",ca.defnotean.pastelpetal.season.Almanac::open);
                else d.link("coffee","Cookbook","Open your café",ca.defnotean.pastelpetal.cafe.Cookbook::open);
            }
            case PETS -> d.link("pets","Pets","Meet companions",ca.defnotean.pastelpetal.entity.PetJournal::open);
            case SOUVENIRS -> d.link("flower","Collections","Explore achievements",CollectionBook::open);
            case STORIES -> {
                var o=Origin.at(c.id-CLASSIC);
                if(d.diary().origins.unlocked(o))d.link(o.seal(),o.title,o.book,a->OriginBook.preview(a,o));
                else d.link("lock","A hidden story","Look in Hidden paths",OriginBook::open);
            }
        }
    }
}
