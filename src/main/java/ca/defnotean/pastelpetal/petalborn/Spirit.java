package ca.defnotean.pastelpetal.petalborn;

import ca.defnotean.pastelpetal.studio.Workshop;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Only appearance is shared with other players. Quest hints and controls are owner-only. */
public final class Spirit {
    private Spirit(){}
    public static final int FOX=1,CURL=2,BUDDY=4,FORM=8,FLY=16,CLIMB=32,TRAIL=64,
        STAR=128,CHORUS=256,CEREMONY=512,CAST=1024,WEAK=2048;
    private static final AttachmentType<Long> STYLE=AttachmentRegistry.create(Workshop.id("origin_look"),
        b->b.syncWith(ByteBufCodecs.VAR_LONG,AttachmentSyncPredicate.all()));
    public static long pack(Origin origin,int stage,int traits,int flags){
        if(origin==null || !Traits.valid(traits) || stage<1 || stage>5)return 0;
        return (origin.ordinal()+1L)|((long)stage<<5)|((long)traits<<8)|((long)(flags&4095)<<27);
    }
    public static long of(Player p){return p.getAttachedOrElse(STYLE,0L);}
    public static Origin origin(long look){return Origin.at((int)(look&31)-1);}
    public static int stage(long look){return (int)(look>>5)&7;}
    public static int butterfly(long look){return (int)(look>>39)&7;}
    public static Origin band(long look){return Origin.at((int)(look>>42&31)-1);}
    public static int traits(long look){return (int)(look>>8)&Traits.MASK;}
    public static boolean has(long look,int flag){return ((look>>27)&flag)!=0;}
    static void wear(ServerPlayer p,long look){
        if(of(p)==look)return;
        if(look!=0)p.setAttached(STYLE,look);else p.removeAttached(STYLE);
    }

    /** The server resolves the origin, target, inventory and cooldown from the current player. */
    public record Use(boolean alternate) implements CustomPacketPayload {
        public static final Type<Use> TYPE=new Type<>(Workshop.id("use_gift"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Use> CODEC=StreamCodec.composite(
            ByteBufCodecs.BOOL,Use::alternate,Use::new);
        @Override public Type<Use> type(){return TYPE;}
    }
    /** A personal milestone travels only to its owner. A zero stage means a newly discovered origin. */
    public record Milestone(int path,int stage) implements CustomPacketPayload {
        public static final Type<Milestone> TYPE=new Type<>(Workshop.id("origin_milestone"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Milestone> CODEC=StreamCodec.composite(
            ByteBufCodecs.VAR_INT,Milestone::path,ByteBufCodecs.VAR_INT,Milestone::stage,Milestone::new);
        @Override public Type<Milestone> type(){return TYPE;}
    }
    static void milestone(ServerPlayer p,Origin o,int stage){
        if(ServerPlayNetworking.canSend(p,Milestone.TYPE))ServerPlayNetworking.send(p,new Milestone(o.ordinal(),stage));
    }
    /** The local guide is sent privately. Chapter numbers are 1..4, 5 means the epilogue. */
    public record Guide(int path,int mode,int chapter,long gift,long extra) implements CustomPacketPayload {
        public static final Type<Guide> TYPE=new Type<>(Workshop.id("pinned_guide"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Guide> CODEC=StreamCodec.composite(
            ByteBufCodecs.VAR_INT,Guide::path,ByteBufCodecs.VAR_INT,Guide::mode,ByteBufCodecs.VAR_INT,Guide::chapter,
            ByteBufCodecs.VAR_LONG,Guide::gift,ByteBufCodecs.VAR_LONG,Guide::extra,Guide::new);
        @Override public Type<Guide> type(){return TYPE;}
    }
    static void guide(ServerPlayer p,Origin o,int mode,int chapter,long first,long second){
        if(ServerPlayNetworking.canSend(p,Guide.TYPE))
            ServerPlayNetworking.send(p,new Guide(o.ordinal(),mode,chapter,first,second));
    }
    public enum Scene {
        AWAKEN, SHIMMER, RIPPLE, SPORES, STARFALL, DREAM, FOXFIRE, ECHO, POLLEN,
        GEM, CLOUD, RAIN, SUN, SNOW, CHARM, LIGHTS, SKIP, ARCH, LILY, DUET, NOTE, SIGN
    }
    /** A transient scene, with no persistent entity and no terrain edits. */
    public record Glow(int actor,int kind,int variant,Vec3 start,Vec3 end,int ticks) implements CustomPacketPayload {
        public static final Type<Glow> TYPE=new Type<>(Workshop.id("glow_scene"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Glow> CODEC=StreamCodec.composite(
            ByteBufCodecs.VAR_INT,Glow::actor,ByteBufCodecs.VAR_INT,Glow::kind,ByteBufCodecs.VAR_INT,Glow::variant,Vec3.STREAM_CODEC,Glow::start,
            Vec3.STREAM_CODEC,Glow::end,ByteBufCodecs.VAR_INT,Glow::ticks,Glow::new);
        @Override public Type<Glow> type(){return TYPE;}
        public Scene scene(){return SCENES[Math.floorMod(kind,SCENES.length)];}
        private static final Scene[] SCENES=Scene.values();
    }
    static void register(){
        PayloadTypeRegistry.serverboundPlay().register(Use.TYPE,Use.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Glow.TYPE,Glow.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Milestone.TYPE,Milestone.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Guide.TYPE,Guide.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Use.TYPE,(packet,context)->Petalborn.use(context.player(),packet.alternate()));
    }
    static void scene(ServerPlayer p,Scene kind,int variant,Vec3 at,int ticks){
        scene(p,kind,variant,at,at,ticks);
    }
    static void scene(ServerPlayer p,Scene kind,int variant,Vec3 at,Vec3 end,int ticks){
        var event=new Glow(p.getId(),kind.ordinal(),variant,at,end,ticks);
        for(var viewer:p.level().players()) {
            if(viewer.position().distanceToSqr(at)>48*48 && viewer!=p)continue;
            if(viewer!=p && (p.isInvisibleTo(viewer) || p.isSpectator()))continue;
            if(ServerPlayNetworking.canSend(viewer,Glow.TYPE))ServerPlayNetworking.send(viewer,event);
        }
    }
    static void only(ServerPlayer p,Scene kind,int variant,Vec3 at,Vec3 end,int ticks){
        if(ServerPlayNetworking.canSend(p,Glow.TYPE))ServerPlayNetworking.send(p,new Glow(p.getId(),kind.ordinal(),variant,at,end,ticks));
    }
}
