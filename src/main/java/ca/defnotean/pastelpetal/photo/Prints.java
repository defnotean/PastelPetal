package ca.defnotean.pastelpetal.photo;

import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.social.*;
import ca.defnotean.pastelpetal.studio.FurnitureEntity;
import ca.defnotean.pastelpetal.studio.Workshop;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.*;
import net.minecraft.world.phys.Vec3;

/** Only explicit prints leave the client. The server never requests a screenshot or a file. */
public final class Prints {
    public static final int SIZE=128*128;
    public static final List<String> POSES=List.of("natural","wave","heart","cheer","blush","star","tea","twirl");
    public static Item CAMERA;
    private static final List<Item> COST=List.of(Items.PAPER,Items.INK_SAC);
    private static final Map<UUID,Integer> NEXT=new HashMap<>(),NEXT_POSE=new HashMap<>();
    private static final Map<UUID,Limiter> QUERIES=new HashMap<>();
    private Prints() {}
    public record Photo(int id,String by,String title,long day) {
        public boolean valid(){return id>=0 && by!=null && by.length()<=64 && title!=null && title.length()<=96 && day>=0;}
    }
    public record Develop(byte[] colors,String caption) implements CustomPacketPayload {
        public static final Type<Develop> TYPE=new Type<>(Workshop.id("develop"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Develop> CODEC=StreamCodec.composite(
            ByteBufCodecs.fixedSizeByteArray(SIZE),Develop::colors,ByteBufCodecs.stringUtf8(48),Develop::caption,Develop::new);
        @Override public Type<Develop> type(){return TYPE;}
    }
    public record Pose(int index) implements CustomPacketPayload {
        public static final Type<Pose> TYPE=new Type<>(Workshop.id("camera_pose"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Pose> CODEC=StreamCodec.composite(ByteBufCodecs.VAR_INT,Pose::index,Pose::new);
        @Override public Type<Pose> type(){return TYPE;}
    }
    public record Frame(BlockPos pos,int slot) implements CustomPacketPayload {
        public static final Type<Frame> TYPE=new Type<>(Workshop.id("view_frame"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Frame> CODEC=StreamCodec.composite(
            BlockPos.STREAM_CODEC,Frame::pos,ByteBufCodecs.VAR_INT,Frame::slot,Frame::new);
        @Override public Type<Frame> type(){return TYPE;}
    }
    public record Result(String message) implements CustomPacketPayload {
        public static final Type<Result> TYPE=new Type<>(Workshop.id("print_result"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Result> CODEC=StreamCodec.composite(
            ByteBufCodecs.stringUtf8(100),Result::message,Result::new);
        @Override public Type<Result> type(){return TYPE;}
    }
    private static final class Limiter {
        int start,used;
        boolean allow(int now){if(now-start>=20){start=now;used=0;}return ++used<=8;}
    }
    public static void register() {
        var key=ResourceKey.create(Registries.ITEM,Workshop.id("pocket_camera"));
        CAMERA=Registry.register(BuiltInRegistries.ITEM,key,new Item(new Item.Properties().setId(key).stacksTo(1)) {
            @Override public InteractionResult use(Level world,Player player,InteractionHand hand){
                if(player instanceof ServerPlayer p)Desk.open(p,Albums::open);
                return InteractionResult.SUCCESS;
            }
        });
        PayloadTypeRegistry.serverboundPlay().register(Develop.TYPE,Develop.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Pose.TYPE,Pose.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Frame.TYPE,Frame.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Result.TYPE,Result.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Develop.TYPE,(pkt,ctx)->{
            var p=ctx.player();
            String response=develop(p,pkt.colors(),pkt.caption());
            ServerPlayNetworking.send(p,new Result(response==null?"Printed to your inventory":response));
        });
        ServerPlayNetworking.registerGlobalReceiver(Pose.TYPE,(pkt,ctx)->{
            var p=ctx.player();int i=pkt.index();
            int now=p.level().getServer().getTickCount();
            if(i<=0 || i>=POSES.size() || NEXT_POSE.getOrDefault(p.getUUID(),now)-now>0)return;
            NEXT_POSE.put(p.getUUID(),now+20);
            Gestures.solo(p,POSES.get(i),54);
        });
        ServerPlayNetworking.registerGlobalReceiver(Frame.TYPE,(pkt,ctx)->{
            var p=ctx.player();
            if(!QUERIES.computeIfAbsent(p.getUUID(),id->new Limiter()).allow(p.level().getServer().getTickCount()))return;
            queryFrame(p,pkt.pos(),pkt.slot());
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s->{NEXT.clear();NEXT_POSE.clear();QUERIES.clear();});
        ServerPlayConnectionEvents.DISCONNECT.register((handler,s)->{
            var id=handler.getPlayer().getUUID();NEXT.remove(id);NEXT_POSE.remove(id);QUERIES.remove(id);
        });
    }
    public static String develop(ServerPlayer p,byte[] colors,String title) {
        int now=p.level().getServer().getTickCount();
        if(!p.isAlive() || p.isSpectator() || colors.length!=SIZE || p.containerMenu!=p.inventoryMenu)return "Close other menus first";
        if(NEXT.getOrDefault(p.getUUID(),now)-now>0)return "Let the ink dry a moment";
        NEXT.put(p.getUUID(),now+10);
        for(byte pixel:colors)if(MapColor.getColorFromPackedId(pixel&255)==0)return "Invalid print colors";
        int slot=p.getInventory().getFreeSlot();
        if(slot<0)return "Leave an empty slot for your print";
        if(!Supplies.take(p,COST))return "Bring one paper and one ink sac";
        var level=p.level();
        var data=MapItemSavedData.createFresh(0,0,(byte)0,false,false,level.dimension()).locked();
        System.arraycopy(colors,0,data.colors,0,SIZE);
        data.setDirty();
        MapId id=level.getFreeMapId();
        level.setMapData(id,data);
        String cleaned=Desk.clean(title,48);
        var photo=new Photo(id.id(),p.getPlainTextName(),cleaned.isEmpty()?"A little moment":cleaned,Social.day(p));
        var stack=new ItemStack(Items.FILLED_MAP);
        stack.set(DataComponents.MAP_ID,id);
        stack.set(DataComponents.ITEM_NAME,Component.literal(photo.title).withColor(0xffc4d9));
        stack.set(DataComponents.LORE,new ItemLore(List.of(Component.literal("Photograph by "+photo.by).withColor(0xffdfb2))));
        p.getInventory().setItem(slot,stack);
        p.getInventory().setChanged();
        var diary=Social.diary(p);
        diary.prints.addFirst(photo);
        while(diary.prints.size()>40)diary.prints.removeLast();
        if(diary.increment("photos")==1)diary.remember("Printed my first postcard.");
        NEXT.put(p.getUUID(),now+60);
        show(p,id);
        return null;
    }
    static boolean show(ServerPlayer p,MapId id) {
        var data=p.level().getMapData(id);
        if(data==null || data.colors.length!=SIZE)return false;
        p.connection.send(new ClientboundMapItemDataPacket(id,data.scale,data.locked,List.of(),
            new MapItemSavedData.MapPatch(0,0,128,128,data.colors.clone())));
        return true;
    }
    public static boolean queryFrame(ServerPlayer p,BlockPos pos,int slot) {
        if(Vec3.atCenterOf(pos).distanceToSqr(p.position())>40*40 || !p.level().isLoaded(pos)
            || !(p.level().getBlockEntity(pos) instanceof FurnitureEntity f)
            || !(f.piece().kind().equals("frame") || f.piece().kind().equals("string"))
            || slot<0 || slot>=f.getContainerSize())return false;
        var map=f.getItem(slot).get(DataComponents.MAP_ID);
        return map!=null && show(p,map);
    }
}
