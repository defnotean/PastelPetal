package ca.defnotean.pastelpetal.nature;

import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.season.*;
import ca.defnotean.pastelpetal.social.*;
import ca.defnotean.pastelpetal.studio.*;
import ca.defnotean.pastelpetal.studio.Workshop.Site;
import com.google.gson.Gson;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.shapes.*;
import static ca.defnotean.pastelpetal.journal.Desk.*;

public final class Garden {
    private Garden(){}
    private record Definition(String id,String name,String story){}
    public record Flower(String id,String name,String story,Item item,int index) {
        public String art(){return "flora/"+id;}
        public String sprite(){return "bloom/"+id;}
        public boolean seasonal(){return index<8;}
        public String stamp(){return "pressed:"+id;}
    }
    public static WindowBox BOX;
    public static Item PRESS,BOUQUET;
    private static final List<Flower> ALL=new ArrayList<>();
    private static final Map<Item,Flower> STEMS=new IdentityHashMap<>();
    private static final Map<String,Flower> KEYS=new HashMap<>();
    public static List<Flower> all(){return Collections.unmodifiableList(ALL);}
    public static Flower match(ItemStack stack){return stack.isEmpty()?null:STEMS.get(stack.getItem());}
    public static Flower byId(String key){return KEYS.get(key);}
    private static <T extends Block> T plant(String id,BlockBehaviour.Properties properties,Function<BlockBehaviour.Properties,T> create) {
        var blockKey=ResourceKey.create(Registries.BLOCK,Workshop.id(id));
        T block=create.apply(properties.setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK,blockKey,block);
        var key=ResourceKey.create(Registries.ITEM,Workshop.id(id));
        Registry.register(BuiltInRegistries.ITEM,key,new BlockItem(block,new Item.Properties().setId(key).useBlockDescriptionPrefix()));
        return block;
    }
    public static void register(){
        BOX=plant("bloom_box",BlockBehaviour.Properties.of().noOcclusion().strength(.55f).sound(BlockSoundSets.WOOD),WindowBox::new);
        try(var source=new InputStreamReader(Objects.requireNonNull(Garden.class.getResourceAsStream("/pastelpetal/garden.json")),StandardCharsets.UTF_8)) {
            for(var v:new Gson().fromJson(source,Definition[].class)) {
                Item it;
                if(ALL.size()<8) {
                    plant(v.id,BlockBehaviour.Properties.of().noOcclusion().noCollision().instabreak().sound(BlockSoundSets.GRASS),Bloom::new);
                    it=BuiltInRegistries.ITEM.getValue(Workshop.id(v.id));
                } else it=BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(v.id));
                if(it==null || it==Items.AIR || KEYS.containsKey(v.id) || STEMS.containsKey(it))throw new IllegalStateException("Unknown flower "+v.id);
                var flower=new Flower(v.id,v.name,v.story,it,ALL.size());
                STEMS.put(it,flower);KEYS.put(v.id,flower);ALL.add(flower);
            }
        } catch(IOException ex) {throw new UncheckedIOException(ex);}
        if(ALL.size()!=24)throw new IllegalStateException("Incomplete garden");
        PRESS=paper("pressed_flower",1);
        BOUQUET=paper("bouquet",3);
        Workshop.station("garden",Garden::desk);
    }
    private static final class Bloom extends VegetationBlock {
        private static final VoxelShape SHAPE=Block.box(4,0,4,12,14,12);
        Bloom(BlockBehaviour.Properties settings){super(settings);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return SHAPE;}
    }
    private static Item paper(String id,int count) {
        var key=ResourceKey.create(Registries.ITEM,Workshop.id(id));
        return Registry.register(BuiltInRegistries.ITEM,key,new Item(new Item.Properties().setId(key).stacksTo(16)){
            @Override public InteractionResult use(Level level,Player player,InteractionHand hand) {
                if(player instanceof ServerPlayer p) {
                    var flowers=read(p.getItemInHand(hand));
                    if(flowers.size()!=count)Desk.open(p,Garden::open);
                    else if(count==1)Desk.open(p,d->sample(d,flowers.getFirst(),hand));
                    else Desk.open(p,d->parcel(d,flowers,hand));
                }
                return InteractionResult.SUCCESS;
            }
        });
    }
    public static ItemStack create(List<Flower> parts){
        if((parts.size()!=1 && parts.size()!=3) || parts.stream().anyMatch(k->k==null || KEYS.get(k.id)!=k))return ItemStack.EMPTY;
        boolean one=parts.size()==1;
        ItemStack out=new ItemStack(one?PRESS:BOUQUET);
        out.set(DataComponents.CUSTOM_MODEL_DATA,new CustomModelData(List.of(),List.of(),parts.stream().map(Flower::id).toList(),List.of()));
        if(one)out.set(DataComponents.ITEM_NAME,Component.literal("Pressed "+parts.getFirst().name).withColor(0xffacc7));
        var lore=new ArrayList<Component>();
        if(!one)parts.forEach(f->lore.add(Component.literal(f.name).withColor(0xaaf1ab)));
        lore.add(Component.literal(one?"Use to study or hang in a photo frame":"Use to open or place in an empty Ribbon Vase").withColor(0xffdb9c));
        out.set(DataComponents.LORE,new ItemLore(lore));
        return out;
    }
    public static List<Flower> read(ItemStack stack) {
        if(!stack.is(PRESS) && !stack.is(BOUQUET))return List.of();
        var data=stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if(data==null || data.strings().size()!=(stack.is(PRESS)?1:3))return List.of();
        var list=new ArrayList<Flower>(3);
        for(String id:data.strings()) {
            var bloom=KEYS.get(id);
            if(bloom==null)return List.of();
            list.add(bloom);
        }
        return List.copyOf(list);
    }
    public static String frame(ItemStack stack) {
        if(!stack.is(PRESS))return null;
        var parts=read(stack);
        return parts.size()==1?parts.getFirst().art():null;
    }
    static boolean collect(ServerPlayer p,Flower f) {
        var diary=Social.diary(p);
        if(!diary.collect(f.stamp()))return false;
        int found=diary.increment("flowers");
        if(found==1 || found==ALL.size())diary.remember("Pressed "+f.name+" for my herbarium.");
        if(found==ALL.size())CozyProfileManager.unlockTitle(p,"botanist");
        return true;
    }
    static boolean press(ServerPlayer p,Site site,Flower f) {
        if(site==null || site.piece()!=Workshop.get("flower_press") || !site.available(p) || !Supplies.take(p,List.of(f.item,Items.PAPER)))return false;
        collect(p,f);
        Desk.give(p,create(List.of(f)));
        ca.defnotean.pastelpetal.gameplay.CozyQuestManager.recordProgress(p,"flowers",1);
        return true;
    }
    private static void sample(Desk d,Flower f,InteractionHand hand) {
        d.page(f.name,f.art(),"Pressed flower",f.story,"In my hand");
        if(!d.diary().discoveries.contains(f.stamp()))d.button("note","Study flower","Keep the original to display",()->{
            if(!read(d.player().getItemInHand(hand)).equals(List.of(f))) {d.say("Hold this flower");return;}
            collect(d.player(),f);d.say("Added to herbarium");
        });
        else d.note("star","In my herbarium","Hang in a photo frame");
        furniture(d,"photo_frame");furniture(d,"photo_string");
        d.link("gift","Send a flower","Mail from your main hand",Mail::open);
    }
    private static void parcel(Desk d,List<Flower> flowers,InteractionHand hand) {
        d.page("Bouquet",flowers.get(1).sprite(),"Three stems","Use on an empty Ribbon Vase or unwrap to get the three stems back.","Tied with care");
        for(var f:flowers)d.link(f.sprite(),f.name,"Field notes",b->entry(b,null,f));
        d.button("gift","Unwrap bouquet","Reclaim the flowers",()->d.confirm("gift","Unwrap?","The three flowers will return to your bag.","Unwrap one",()->{
            var held=d.player().getItemInHand(hand);
            if(!read(held).equals(flowers)){d.say("Hold this bouquet");return;}
            held.shrink(1);
            for(var f:flowers)d.give(f.item,1);
            d.back();d.say("Three flowers returned");
        }));
        furniture(d,"bud_vase");d.link("gift","Send a bouquet","Mail from your main hand",Mail::open);
    }
    private static void furniture(Desk d,String id) {
        var piece=Workshop.get(id);
        d.link(icon(piece.item()),piece.name(),"Order or craft",b->Catalogue.detail(b,piece));
    }
    public static void open(Desk d){desk(d,null);}
    private static void desk(Desk d,Site site) {
        boolean press=site!=null && site.piece()==Workshop.get("flower_press");
        boolean glass=site!=null && site.piece()==Workshop.get("greenhouse");
        String name=press?"Flower Press":glass?"Mini Greenhouse":"Herbarium";
        Flower current=ALL.get(SkyDates.festival(d.player().level().getOverworldClockTime()));
        d.page(name,current.art(),d.diary().count("flowers")+" / "+ALL.size()+" pressed",
            press?"Press any of these flowers onto paper. You can hang them up or put them in the mail.":
            glass?"Choose a cutting to grow in your window box, even out of season.":"Collect pressed flowers or borrow a specimen from a friend. Each has its own page.","In bloom");
        if(press)d.link("bag","In my bag","Ready for pressing",b->pages(b,site,2));
        d.link(current.sprite(),current.name,"This season",b->entry(b,site,current));
        d.link(icon(BOX),"Window garden","Grow eight seasonal flowers",Garden::box);
        d.link("date","Seasonal flowers","Eight varieties",b->pages(b,site,1));
        d.link("flower","Wildflowers","Sixteen varieties",b->pages(b,site,0));
        d.link(icon(Workshop.get("bud_vase").item()),"Make a bouquet","Choose and arrange three",Garden::arrange);
        if(!press)furniture(d,"flower_press");
        if(!glass)furniture(d,"greenhouse");
        d.link("field/rose","Invite a butterfly","Learn their favorite blooms",FieldGuide::bugs);
    }
    private static void arrange(Desk d) {
        var piece=Workshop.get("bud_vase");
        d.page("Arrange flowers",icon(piece.item()),"Ribbon Vase","Add three stems in any order. Use paper on the full vase to wrap a bouquet.","Flower shop");
        d.note("flower","Stems","Seasonal or wild flowers");
        d.note("gift","Unwrap","Use a bouquet on an empty vase");
        d.note("house","Change the trim","Use dyes or the Sparkle Wand");
        furniture(d,"bud_vase");
    }
    private static void pages(Desk d,Site site,int mode) {
        d.page(mode==0?"Wildflowers":mode==2?"In my bag":"Seasonal flowers","flower","Herbarium",
            "A star marks a pressed sample. Select a bloom to read the field notes.","Botanical index");
        int n=0;
        for(var f:ALL) {
            int have=Supplies.count(d.player(),f.item);
            if(mode==2?have<1 && !d.player().isCreative():f.seasonal()!=(mode==1))continue;
            n++;
            boolean own=d.diary().discoveries.contains(f.stamp());
            d.link(f.sprite(),f.name,(own?"★  ":"")+have+" in bag",b->entry(b,site,f));
        }
        if(n==0)d.note("lock","Bring flowers","Try a poppy or a tulip");
    }
    private static void entry(Desk d,Site site,Flower f) {
        boolean own=d.diary().discoveries.contains(f.stamp());
        d.page(f.name,own?f.art():f.sprite(),f.seasonal()?Festival.ALL.get(f.index).title:"Wildflower",f.story,"Herbarium");
        if(site!=null && site.piece()==Workshop.get("flower_press")){
            d.button(icon(PRESS),"Press one","1 bloom and 1 paper",()->{
                if(site.check(d))d.say(press(d.player(),site,f)?"Pressed with care":"Bring a flower and paper");
            });
            Supplies.list(d,List.of(f.item,Items.PAPER));
        } else if(f.seasonal() && site!=null && site.piece()==Workshop.get("greenhouse")) {
            d.button("flower","Order a cutting","4 Petals",()->d.confirm(f.sprite(),f.name,
                "Use this stem in a window box before the buds appear.","Spend 4 Petals",()->{
                    if(site.check(d) && d.order(f.item,1,4)){d.say("A cutting for your garden");}
                }));
        }
        d.note(own?"star":"note",own?"In my collection":"Still to press",f.seasonal()?"Grows in a window box":"Look in the Overworld");
        if(f.seasonal())d.link(icon(BOX),"Window garden","Grow and harvest",Garden::box);
        if(site==null || site.piece()!=Workshop.get("flower_press"))furniture(d,"flower_press");
        if(f.seasonal() && (site==null || site.piece()!=Workshop.get("greenhouse")))furniture(d,"greenhouse");
    }
    private static void box(Desk d) {
        var current=ALL.get(SkyDates.festival(d.player().level().getOverworldClockTime()));
        d.page("Window garden",icon(BOX),"Now  ·  "+current.name,"Light, rain and bone meal help. Pick two flowers by hand. Mature blooms stay until you pick them.","Seasonal Window Box");
        d.button("coin","Order a window box","6 Petals",()->d.confirm(icon(BOX),"Window box","Follow the seasons in a garden of your own.","Spend 6 Petals",()->{
            if(d.order(BOX,1,6)){d.say("Ready to plant");}
        }));
        d.link("quests","Crafting plan","Planks, soil and a flower",b->CraftGuide.plan(b,"bloom_box"));
        d.note("date","Choose a variety","Plant a seasonal cutting before buds form");
        d.note("flower","Rain","Grows two stages at once");
        d.note("star","Garden log",d.diary().count("harvests")+" / 8 harvested");
        furniture(d,"greenhouse");
    }
}
