package ca.defnotean.pastelpetal.nature;

import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.magic.AuraManager;
import ca.defnotean.pastelpetal.social.*;
import ca.defnotean.pastelpetal.studio.*;
import ca.defnotean.pastelpetal.studio.Workshop.Site;
import java.util.*;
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

public final class Perfumery {
    public static Item PERFUME;
    private Perfumery(){}
    private static final String[] LINE={"Blush","Orchard","Seaglass","Cider","Moonlight","Snowdrop","Love Letter","Twilight"};
    private static final int[] COLORS={0xec7892,0xffbb49,0x4dd2c9,0xff7f4c,0xdcb9e8,0x82c7f7,0xce4068,0x9474ee};
    private static final String[] HEART={"almond petals","wild honey","sea salt","spiced apple","pear blossom","frosted mint","velvet rose","night violets"};
    private static final List<Item> FIX=List.of(Items.COCOA_BEANS,Items.FERN,Items.SUGAR,Items.AMETHYST_SHARD);
    private static final List<String> BASE=List.of("Mocha","Grove","Sugar","Mist");
    private static final String[] FINISH={"warm cocoa","crushed fern","sugar crystals","cool rain"};
    public static final int COUNT=32;
    public static int color(int blend){return COLORS[Math.clamp(blend/4,0,7)];}
    public static String title(int id){return LINE[id/4]+" "+BASE.get(id%4);}
    public static String art(int id){return "fragrance/"+id;}
    private static String notes(int id){return "A hint of "+HEART[id/4]+" with "+FINISH[id%4]+".";}
    private static boolean known(Diary diary,int id){return diary.discoveries.contains("scent:"+id);}
    public static void register(){
        var key=ResourceKey.create(Registries.ITEM,Workshop.id("perfume"));
        PERFUME=Registry.register(BuiltInRegistries.ITEM,key,new Item(new Item.Properties().setId(key).stacksTo(16)){
            @Override public InteractionResult use(Level level,Player who,InteractionHand hand) {
                if(who instanceof ServerPlayer p) {
                    int id=read(p.getItemInHand(hand));
                    if(id<0)Desk.open(p,Perfumery::open);
                    else Desk.open(p,d->spritz(d,id,hand));
                }
                return InteractionResult.SUCCESS;
            }
        });
        Workshop.station("perfume",Perfumery::tray);
    }
    public static ItemStack bottle(int id) {
        if(id<0 || id>=COUNT)return ItemStack.EMPTY;
        var item=new ItemStack(PERFUME);
        item.set(DataComponents.CUSTOM_MODEL_DATA,new CustomModelData(List.of(),List.of(),List.of(Integer.toString(id)),List.of()));
        item.set(DataComponents.ITEM_NAME,Component.literal(title(id)).withColor(color(id)));
        item.set(DataComponents.LORE,new ItemLore(List.of(Component.literal(notes(id)),
            Component.literal("Use to try this fragrance or give as a gift").withColor(0xf7c0b5))));
        return item;
    }
    public static int read(ItemStack bottle) {
        if(!bottle.is(PERFUME))return -1;
        var data=bottle.get(DataComponents.CUSTOM_MODEL_DATA);
        if(data==null || data.strings().size()!=1)return -1;
        try {
            int id=Integer.parseInt(data.strings().getFirst());
            return id>=0 && id<COUNT?id:-1;
        } catch(NumberFormatException ex){return -1;}
    }
    static List<Item> ingredients(int id) {
        return List.of(Garden.all().get(id/4).item(),FIX.get(id%4),Items.GLASS_BOTTLE);
    }
    private static void discover(ServerPlayer p,int id) {
        Diary diary=Social.diary(p);
        if(diary.collect("scent:"+id)) {
            int found=diary.increment("scents");
            if(found==1||found==COUNT)diary.remember("Tried "+title(id)+". "+notes(id));
            if(found==8)CozyProfileManager.unlockTitle(p,"perfumer");
        }
    }
    static boolean apply(ServerPlayer p,int id){
        var diary=Social.diary(p);
        if(id< -1 || id>=COUNT || id>=0 && !known(diary,id))return false;
        diary.perfume=id+1;
        CozyProfileManager.markDirty();AuraManager.sync(p);
        return true;
    }
    static boolean make(ServerPlayer p,int id,Site site) {
        if(id<0 || id>=COUNT || site==null || !site.piece().kind().equals("perfume") || !site.available(p)
            || !Supplies.take(p,ingredients(id)))return false;
        discover(p,id);
        Desk.give(p,bottle(id));
        ca.defnotean.pastelpetal.gameplay.CozyQuestManager.recordProgress(p,"perfume",1);
        return true;
    }
    static boolean learn(ServerPlayer p,InteractionHand hand,int id) {
        var held=p.getItemInHand(hand);
        if(id<0 || id>=COUNT || read(held)!=id || known(Social.diary(p),id))return false;
        if(!p.isCreative()){held.shrink(1);Desk.give(p,new ItemStack(Items.GLASS_BOTTLE));}
        discover(p,id);
        return apply(p,id);
    }
    private static void wearButton(Desk d,int id) {
        boolean active=d.diary().perfume==id+1;
        d.button(art(id),active?"Take it off":"Wear this perfume",active?"Currently wearing":"A trail of color",()->{
            if(apply(d.player(),active?-1:id))d.say(active?"Perfume off":title(id));
        });
    }
    private static void spritz(Desk d,int id,InteractionHand hand) {
        d.page(title(id),art(id),"Eau de parfum",notes(id),"This bottle");
        if(known(d.diary(),id))wearButton(d,id);
        else d.button("star","Learn and wear","Open one bottle",()->d.confirm(art(id),"Try it on?",
            "Use one bottle to keep this fragrance forever. You'll get the glass back.","Open one bottle",()->{
                if(learn(d.player(),hand,id)){d.replace(Perfumery::open);d.say(title(id)+" learned");}
                else d.say("Hold the original perfume");
            }));
        d.link("gift","Send to a friend","Mail from your main hand",Mail::open);
        d.link("note","Fragrance book","Mix and match",Perfumery::open);
    }
    public static void open(Desk d){tray(d,null);}
    private static void tray(Desk d,Site site) {
        var diary=d.diary();
        boolean mixing=site!=null && site.available(d.player());
        int id=diary.perfume-1;
        d.page("Perfumery",id>=0 && id<COUNT?art(id):art(18),diary.count("scents")+" / "+COUNT+" scents",
            mixing?"Choose a flower and a base. Mix one bottle to learn the scent and share it with a friend.":
            "Mix at a Perfume Atelier or Rose Bath Oils. Wear any scent you have learned.","Scent families");
        if(id>=0 && id<COUNT)d.button(art(id),title(id),"Wearing  ·  Take it off",()->{
            apply(d.player(),-1);d.say("Perfume off");
        });
        if(!mixing)station(d);
        for(int i=0;i<8;i++) {
            int n=i,have=0;
            var flower=Garden.all().get(n);
            for(int j=0;j<4;j++)if(known(diary,4*i+j))have++;
            d.row(flower.sprite(),LINE[i],flower.name()+"  ·  "+have+"/4",25*have,()->d.go(b->family(b,n,site)));
        }
        d.link("flower","Grow ingredients","Seasonal flowers",Garden::open);
        d.link("settings","Effect settings","Reduce motion hides trails",Journal::settings);
    }
    private static void family(Desk d,int line,Site site){
        var stem=Garden.all().get(line);
        d.page(LINE[line],stem.art(),stem.name(),"Top note of "+HEART[line]+". Choose a base to finish the blend.","Four finishes");
        for(int j=0;j<4;j++){
            int id=4*line+j;
            d.link(art(id),title(id),(known(d.diary(),id)?"★  ":"")+FINISH[j],b->details(b,id,site));
        }
        d.link("flower","Find a cutting","Mini Greenhouse",b->Catalogue.detail(b,Workshop.get("greenhouse")));
    }
    private static void station(Desk d) {
        var piece=Workshop.get("perfume_tray");
        d.link(icon(piece.item()),piece.name(),"Order or craft",b->Catalogue.detail(b,piece));
    }
    private static void details(Desk d,int id,Site site) {
        d.page(title(id),art(id),known(d.diary(),id)?"On my shelf":"New blend",notes(id),"Mix a bottle");
        if(known(d.diary(),id))wearButton(d,id);
        if(site!=null)d.button("flower","Blend one","Use the supplies below",()->{
            if(site.check(d))d.say(make(d.player(),id,site)?"Bottled "+title(id):"Bring the ingredients");
        });
        else station(d);
        Supplies.list(d,ingredients(id));
    }
}
