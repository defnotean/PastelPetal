package ca.defnotean.pastelpetal.studio;

import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.collection.Lagoon;
import ca.defnotean.pastelpetal.collection.CardBook;
import ca.defnotean.pastelpetal.collection.Blueprints;
import ca.defnotean.pastelpetal.nature.ButterflyNet;
import ca.defnotean.pastelpetal.nature.Garden;
import ca.defnotean.pastelpetal.gameplay.Supplies;
import static ca.defnotean.pastelpetal.studio.FurnitureBlock.hint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;

/** The server owns original stacks. Viewers get base items and only the visual data needed on a shelf. */
public final class FurnitureEntity extends BlockEntity implements Container {
    private final Workshop.Piece piece;
    private final NonNullList<ItemStack> items;
    private final int[] spots=new int[4];
    // Projection, wishing pool and music-box clocks are ephemeral. Synchronize the starting tick, never frames.
    private int selection=-1;
    private long started;
    private String melody="";
    public String melody(){return melody;}
    public void music(int track,long start,String notes) {
        if(!piece.kind().equals("music"))return;
        melody=notes;
        play(track,start);
    }
    public int selection() { return selection; }
    public long started() { return started; }
    public void play(int track,long start) {
        if(!piece.player() || level==null || level.isClientSide())return;
        selection=track;
        started=start;
        level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_CLIENTS);
    }
    private final ca.defnotean.pastelpetal.cafe.Counter counter;

    public FurnitureEntity(BlockPos pos, BlockState state) {
        super(Workshop.INVENTORY,pos,state);
        piece=Workshop.piece(state.getBlock());
        counter=piece.kind().equals("cafe")?new ca.defnotean.pastelpetal.cafe.Counter():null;
        items=NonNullList.withSize(piece.slots(),ItemStack.EMPTY);
        if(piece.display())for(int i=0;i<items.size();i++)spots[i]=defaultSpot(i).encoded();
    }
    public Workshop.Piece piece() {return piece;}
    public ca.defnotean.pastelpetal.cafe.Counter counter() {return counter;}
    @Override public int getContainerSize() {return items.size();}
    @Override public boolean isEmpty() {return items.stream().allMatch(ItemStack::isEmpty);}
    @Override public ItemStack getItem(int index) {return items.get(index);}
    @Override public void setItem(int index,ItemStack stack) {
        items.set(index,stack);
        stack.limitSize(getMaxStackSize(stack));
        setChanged();
    }
    @Override public ItemStack removeItem(int index,int count) {
        ItemStack result=ContainerHelper.removeItem(items,index,count);
        if(!result.isEmpty())setChanged();
        return result;
    }
    @Override public ItemStack removeItemNoUpdate(int index) {return ContainerHelper.takeItem(items,index);}
    @Override public void clearContent() {items.clear();setChanged();}
    @Override public boolean stillValid(Player p) {return Container.stillValidBlockEntity(this,p);}
    @Override public boolean canPlaceItem(int index,ItemStack stack) {return piece.kind().equals("storage");}
    @Override public boolean canTakeItem(Container other,int index,ItemStack stack) {return piece.kind().equals("storage");}
    @Override public int getMaxStackSize() {return piece.kind().equals("storage") ? Container.super.getMaxStackSize() : 1;}
    @Override public void setChanged() {
        super.setChanged();
        if (level!=null && !level.isClientSide() && piece.display() && !isRemoved()) {
            level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_CLIENTS);
        }
    }
    @Override public void preRemoveSideEffects(BlockPos pos,BlockState state) {
        if(level!=null && !level.isClientSide() && piece.kind().equals("record") && !isEmpty())
            level.levelEvent(LevelEvent.SOUND_STOP_JUKEBOX_SONG,pos,0);
        super.preRemoveSideEffects(pos,state);
    }
    @Override protected void loadAdditional(ValueInput data) {
        super.loadAdditional(data);
        if(piece.player()) {
            selection=data.getIntOr("Selection",-1);
            started=data.getLongOr("Started",0L);
            melody=data.getStringOr("Notes","");
        }
        items.clear();
        ContainerHelper.loadAllItems(data,items);
        if (counter!=null)counter.read(data);
        if(piece.display())for(int i=0;i<items.size();i++) {
            int saved=data.getIntOr("Spot"+i,0);
            int x=saved>>>8,z=saved&255;
            spots[i]=x>=26 && x<=102 && z>=26 && z<=102?saved:defaultSpot(i).encoded();
        }
    }
    private void saveSpots(ValueOutput data) {
        if(piece.display())for(int i=0;i<items.size();i++)data.putInt("Spot"+i,spots[i]);
    }
    @Override protected void saveAdditional(ValueOutput data) {
        super.saveAdditional(data);
        ContainerHelper.saveAllItems(data,items);
        if(counter!=null)counter.write(data);
        saveSpots(data);
    }
    @Override public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        if(piece.player()) {
            var clock=new CompoundTag();
            clock.putInt("Selection",selection);
            clock.putLong("Started",started);
            clock.putString("Notes",melody);
            return clock;
        }
        if(!piece.display())return new CompoundTag();
        var tag=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,registries);
        var visible=NonNullList.withSize(items.size(),ItemStack.EMPTY);
        for(int i=0;i<items.size();i++) {
            var actual=items.get(i);
            if(actual.isEmpty())continue;
            var sample=new ItemStack(actual.getItem());
            var pastry=ca.defnotean.pastelpetal.cafe.Recipes.Design.read(actual);
            if(pastry!=null)sample=pastry.create("");
            if(actual.has(DataComponents.MAP_ID))sample.set(DataComponents.MAP_ID,actual.get(DataComponents.MAP_ID));
            if(actual.has(DataComponents.DYED_COLOR))sample.set(DataComponents.DYED_COLOR,actual.get(DataComponents.DYED_COLOR));
            if(actual.has(DataComponents.ITEM_MODEL))sample.set(DataComponents.ITEM_MODEL,actual.get(DataComponents.ITEM_MODEL));
            int scent=ca.defnotean.pastelpetal.nature.Perfumery.read(actual);
            if(scent>=0)sample=ca.defnotean.pastelpetal.nature.Perfumery.bottle(scent);
            var card=CardBook.read(actual);
            if(card!=null)sample=card.print();
            var plan=Blueprints.read(actual);
            if(plan!=null)sample=Blueprints.sheet(plan);
            var flowers=Garden.read(actual);
            if(!flowers.isEmpty())sample=Garden.create(flowers);
            if(piece.kind().equals("tank"))Lagoon.appearance(actual,sample);
            if(piece.kind().equals("flutter") && ButterflyNet.guest(actual)!=null)ButterflyNet.fill(sample,ButterflyNet.guest(actual));
            visible.set(i,sample);
        }
        ContainerHelper.saveAllItems(tag,visible);
        saveSpots(tag);
        return tag.buildResult();
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return piece.display() || piece.player() ? ClientboundBlockEntityDataPacket.create(this) : null;
    }

    // Store 1/128-block positions in the furniture's local coordinate space, so they rotate with it.
    public float x(int slot) {return (spots[slot]>>8)/128f;}
    public float z(int slot) {return (spots[slot]&255)/128f;}
    private record Point(double x,double z) {
        int encoded() {return (int)Math.round(Math.clamp(x,.2,.8)*128)<<8 | (int)Math.round(Math.clamp(z,.2,.8)*128);}
    }
    private Point point(BlockHitResult hit) {
        var world=hit.getLocation();
        double x=world.x-worldPosition.getX(), z=world.z-worldPosition.getZ();
        Direction facing=getBlockState().getValue(FurnitureBlock.FACING);
        return switch(facing) {
            case NORTH -> new Point(x,z);
            case SOUTH -> new Point(1-x,1-z);
            case WEST -> new Point(1-z,x);
            case EAST -> new Point(z,1-x);
            default -> new Point(.5,.5);
        };
    }
    private double distance(int i,Point spot) {
        double dx=x(i)-spot.x,dz=z(i)-spot.z;
        return dx*dx+dz*dz;
    }
    private int closest(Point at) {
        double best=10;
        int chosen=-1;
        for(int i=0;i<items.size();i++) {
            if(items.get(i).isEmpty())continue;
            double d=distance(i,at);
            if(d<best){best=d;chosen=i;}
        }
        return chosen;
    }
    public static String frameArt(ItemStack stack){
        var card=CardBook.read(stack);
        return card==null?Garden.frame(stack):card.art();
    }
    private static Point vaseSpot(int i){return new Point(i==0?.36:i==1?.64:.5,i==2?.42:.53);}
    // Direct container writes and older data can lack a hit point. Keep each slot
    // on its surface and use the same coordinates as normal interaction.
    private Point defaultSpot(int slot) {
        return switch(piece.kind()){
            case "vase" -> vaseSpot(slot);
            case "shelf" -> new Point(slot==0?.25:.75,piece.id().equals("floating_shelf")?.63:.5);
            case "frame" -> new Point(.5,.8);
            case "string" -> new Point(slot==0?.25:.75,.8);
            case "tank" -> new Point(slot%2==0?.28:.72,slot<2?.32:.62);
            case "surface" -> new Point(slot%2==0?.27:.73,slot<2?.3:.7);
            default -> new Point(.5,.5);
        };
    }
    private void arrange(ServerPlayer p,ItemStack held) {
        if(Supplies.plain(held,Items.PAPER)){
            var flowers=items.stream().map(Garden::match).toList();
            if(flowers.contains(null)) {hint(p,"Fill all three spots with flowers first.");return;}
            for(var stack:items)if(!Supplies.plain(stack,stack.getItem())){hint(p,"Wrap plain stems only.");return;}
            var bouquet=Garden.create(flowers);
            if(bouquet.isEmpty())return;
            held.consume(1,p);
            clearContent();
            Desk.give(p,bouquet);
            var diary=ca.defnotean.pastelpetal.social.Social.diary(p);
            if(diary.increment("bouquets")==1)diary.remember("Wrapped my first hand-tied bouquet.");
            hint(p,"Tied with a bow  ·  Ready to share");
        } else if(held.is(Garden.BOUQUET)) {
            var stems=Garden.read(held);
            if(!isEmpty() || stems.size()!=3){hint(p,"Empty the vase before adding a bouquet.");return;}
            for(int i=0;i<3;i++) {
                spots[i]=vaseSpot(i).encoded();
                items.set(i,new ItemStack(stems.get(i).item()));
            }
            held.consume(1,p);
            setChanged();
        } else {
            int i=0;
            while(i<3 && !getItem(i).isEmpty())i++;
            if(i==3){hint(p,"Use paper to wrap all three flowers.");return;}
            if(Garden.match(held)==null || !Supplies.plain(held,held.getItem())){hint(p,"Add a plain flower from the Herbarium.");return;}
            spots[i]=vaseSpot(i).encoded();
            setItem(i,held.copyWithCount(1));
            held.consume(1,p);
            if(i==2)hint(p,"A full vase! Use paper to wrap a bouquet.");
        }
        WorldEffects.home(level, worldPosition, SoundEvents.ITEM_PICKUP,SoundSource.BLOCKS,.45f,1.02f);
    }
    void place(ServerPlayer p,ItemStack held,BlockHitResult hit) {
        if(held.isEmpty() || !stillValid(p))return;
        if(piece.kind().equals("vase")){arrange(p,held);return;}
        int slot=0;
        while(slot<items.size() && !getItem(slot).isEmpty())slot++;
        if(slot==items.size()){hint(p,"Tap with an empty hand to take something back.");return;}
        Point spot=point(hit);
        switch(piece.kind()) {
            case "flutter" -> {
                if(ButterflyNet.guest(held)==null){hint(p,"Bring a Butterfly Net with a visitor.");return;}
                spot=new Point(.5,.5);
            }
            case "tank" -> {
                var visitor=Lagoon.identify(held);
                if(visitor==null){hint(p,"Bring a bucket with a live fish, tadpole or axolotl.");return;}
                spot=defaultSpot(slot);
                Lagoon.welcome(p,visitor);
            }
            case "record" -> {
                var song=JukeboxSong.fromStack(held);
                if(song.isEmpty()){hint(p,"Place a music disc on the turntable.");return;}
                int id=level.registryAccess().lookupOrThrow(Registries.JUKEBOX_SONG).getId(song.get().value());
                if(id<0)return;
                level.levelEvent(LevelEvent.SOUND_PLAY_JUKEBOX_SONG,worldPosition,id);
            }
            case "frame","string" -> {
                if(!held.has(DataComponents.MAP_ID) && frameArt(held)==null){hint(p,"Try a print, pressed flower or keepsake card.");return;}
                if(piece.kind().equals("string")) {
                    slot=spot.x<.5?0:1;
                    if(!getItem(slot).isEmpty())slot=1-slot;
                }
                spot=defaultSpot(slot);
            }
            case "shelf" -> {
                slot=spot.x<.5?0:1;
                if(!getItem(slot).isEmpty())slot=1-slot;
                spot=defaultSpot(slot);
            }
            case "surface" -> {
                spot=new Point(Math.clamp(spot.x,.2,.8),Math.clamp(spot.z,.2,.8));
                int near=closest(spot);
                if(near>=0 && distance(near,spot)<.09) {hint(p,"Leave a little more space between items.");return;}
            }
            default -> {return;}
        }
        spots[slot]=spot.encoded();
        setItem(slot,held.copyWithCount(1));
        held.consume(1,p);
        if(!piece.kind().equals("record"))WorldEffects.home(level, worldPosition, SoundEvents.ITEM_PICKUP,SoundSource.BLOCKS,.45f,.8f);
    }
    void use(ServerPlayer p,BlockHitResult hit) {
        if(!stillValid(p))return;
        if(piece.kind().equals("storage")) {
            p.openMenu(new SimpleMenuProvider((id,inv,who) -> ChestMenu.threeRows(id,inv,this),
                Component.translatable(piece.block().getDescriptionId())));
            WorldEffects.home(level, worldPosition, SoundEvents.BARREL_OPEN,SoundSource.BLOCKS,.45f,1.2f);
            return;
        }
        int slot=closest(point(hit));
        if(slot<0) {
            hint(p,switch(piece.kind()) {
                case "record" -> "Bring a music disc to play.";
                case "tank" -> "Bring a bucket of fish.";
                case "flutter" -> "Bring a Butterfly Net with an insect.";
                case "frame","string" -> "Try a print, pressed flower or keepsake card.";
                case "vase" -> "Add up to three flowers. Use paper to wrap them.";
                default -> "Hold an item and tap where it should go.";
            });
            return;
        }
        if(piece.kind().equals("record"))level.levelEvent(LevelEvent.SOUND_STOP_JUKEBOX_SONG,worldPosition,0);
        Desk.give(p,removeItem(slot,1));
        WorldEffects.home(level, worldPosition, SoundEvents.ITEM_PICKUP,SoundSource.BLOCKS,.45f,1.2f);
    }
}
