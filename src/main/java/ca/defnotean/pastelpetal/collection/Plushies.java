package ca.defnotean.pastelpetal.collection;

import ca.defnotean.pastelpetal.block.PlushieBlock;
import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.studio.Workshop;
import java.util.*;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import static ca.defnotean.pastelpetal.journal.Desk.*;

/** Twelve shelf companions. A squeeze counts whether the toy is yours or a friend's. */
public final class Plushies {
    private Plushies() {}
    public record Toy(String id,String name,String wool,String story,Item item,boolean classic) {
        public String key(){return "plush:"+id;}
        public String shopKey(){return "plush_"+id;}
    }
    private static final List<Toy> ALL=new ArrayList<>();
    public static List<Toy> all(){return Collections.unmodifiableList(ALL);}
    public static void register(){
        ALL.add(new Toy("bunny","Bunny","White","Always saves a seat for you at the tea table.",ModItems.BUNNY_PLUSHIE,true));
        ALL.add(new Toy("bear","Bear","Brown","A little worn around the ears from years of hugs.",ModItems.BEAR_PLUSHIE,true));
        ALL.add(new Toy("cat","Cat","White","Loves sunny windows. Once tried to be a bookend.",ModItems.CAT_PLUSHIE,true));
        sew("fox","Orchard Fox","Orange","Knows where the first sweet apples will fall.",1.42f);
        sew("moose","Maple Moose","Brown","Hangs tiny wish lanterns on both antlers every fall.",.82f);
        sew("corgi","Honey Corgi","Yellow","Two short legs, one big plan. A race to the bakery!",1.14f);
        sew("fairy","Twinkle Fairy","Pink","Leaves a little stardust on the pillow where she naps.",1.7f);
        sew("frog","Rainy Frog","Lime","Can hear the rain coming three clouds away.",.94f);
        sew("bee","Pollen Bee","Black","Gives every flower a nickname. The poppies are all called Pip.",1.6f);
        sew("hedgehog","Chestnut Hedgehog","Gray","Collects fallen leaves to sew tiny quilts for field mice.",1.3f);
        sew("penguin","Pebble Penguin","Blue","Carries one smooth stone from home on every trip.",1.05f);
        sew("capybara","Yuzu Capybara","Light gray","Keeps an orange handy in case of a surprise bath.",.75f);
    }
    private static void sew(String id,String name,String wool,String story,float pitch) {
        var path=Workshop.id(id+"_plushie");
        var key=ResourceKey.create(Registries.BLOCK,path);
        var block=Registry.register(BuiltInRegistries.BLOCK,key,new PlushieBlock(pitch,
            BlockBehaviour.Properties.of().setId(key).strength(.4f).sound(BlockSoundSets.WOOL).noOcclusion()));
        var itemKey=ResourceKey.create(Registries.ITEM,path);
        var item=Registry.register(BuiltInRegistries.ITEM,itemKey,new BlockItem(block,
            new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
        ALL.add(new Toy(id,name,wool,story,item,false));
    }
    public static boolean squeeze(ServerPlayer p,Block block) {
        if(p.isSpectator() || !p.isAlive())return false;
        Diary diary=Social.diary(p);
        long now=p.level().getGameTime();
        if(now<diary.nextSqueak && diary.nextSqueak-now<=6)return false;
        diary.nextSqueak=now+6;
        for(Toy t:ALL)if(Block.byItem(t.item())==block && diary.collect(t.key())) {
            int n=diary.increment("toys");
            Social.notify(p,t.name()+"  ·  "+n+" of "+ALL.size()+" plushies");
            if(n==1 || n==ALL.size())diary.remember("Hugged "+t.name()+". "+t.story());
            if(n==ALL.size())CozyProfileManager.unlockTitle(p,"quilt_club");
            break;
        }
        if(now>=diary.nextCuddle || diary.nextCuddle-now>300) {
            diary.nextCuddle=now+300;
            CozyQuestManager.recordProgress(p,"cuddle",1);
            CozyProfileManager.addPetals(p,2,"Plushie squeeze");
            CozyProfileManager.markDirty();
        }
        return true;
    }
    public static void open(Desk d) {
        d.page("Plushie shelf",icon(ModItems.BUNNY_PLUSHIE),d.diary().count("toys")+" of "+ALL.size(),
            "Place a toy and give it a squeeze. Try changing its fabric with dye or your wand.", "Stuffed friends");
        for(Toy toy:ALL) {
            boolean found=d.diary().discoveries.contains(toy.key());
            d.link(icon(toy.item()),toy.name(),found?"★ Story unlocked":"Give me a hug",b->detail(b,toy));
        }
    }
    private static void detail(Desk d,Toy toy) {
        boolean found=d.diary().discoveries.contains(toy.key());
        d.page(toy.name(),icon(toy.item()),found?"A little story":"Squeeze to discover",found?toy.story():"Give this toy a squeeze to learn its story.","Make a plushie");
        d.button("coin","Order one","30 Petals",()->d.confirm(icon(toy.item()),toy.name(),"Buy this toy for 30 Petals?","Spend 30 Petals",
            ()->d.say(CozyGachaSystem.buyShopItem(d.player(),toy.shopKey())?"Packed with love!":"Not enough Petals")));
        d.link("quests","Sew at a crafting table",toy.wool()+" wool",b->CraftGuide.plan(b,toy.item()));
    }
}
