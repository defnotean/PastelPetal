package ca.defnotean.pastelpetal.journal;

import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.studio.Workshop;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** A player's sensory preferences belong to that player, including on shared servers. */
public final class Comfort {
    private Comfort() {}
    public enum Option {
        NATURE("Wildlife sounds","pets, birds and frogs","pets"),
        HOME("Home sounds","decor, rain and fires","house"),
        MUSIC("Melodies","music boxes and films","note"),
        DRIFT("Gentle particles","sparkles and steam","flower"),
        SKY("Night sky","stars and auroras","star"),
        CELEBRATIONS("Celebrations","rewards and emotes","gift"),
        MAGIC("Origin sounds","gifts, duets and charms","star");
        public final String title,tip,icon;
        Option(String title,String tip,String icon){this.title=title;this.tip=tip;this.icon=icon;}
        public int setting(int flags) {return Math.min(2,flags >> (ordinal()*2) & 3);}
        public float strength(int flags){return switch(setting(flags)){case 2->0;case 1->1f;default->.5f;};}
        public void next(Diary diary) {
            int shift=ordinal()*2;
            diary.comfort=(diary.comfort & ~(3<<shift)) | (((setting(diary.comfort)+1)%3)<<shift);
        }
    }
    private static final int EFFECT_BITS=2*Option.values().length;
    private static final int EFFECT_MASK=(1<<EFFECT_BITS)-1;
    public record Preferences(int flags,int style,long stickers) implements CustomPacketPayload {
        public static final Type<Preferences> TYPE=new Type<>(Workshop.id("comfort"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Preferences> CODEC=StreamCodec.composite(
            ByteBufCodecs.VAR_INT,Preferences::flags,ByteBufCodecs.VAR_INT,Preferences::style,ByteBufCodecs.VAR_LONG,Preferences::stickers,Preferences::new);
        @Override public Type<Preferences> type(){return TYPE;}
        public int theme(){return style&7;}
        public boolean contrast(){return (style&8)!=0;}
        public boolean silent(){return (style&16)!=0;}
        public boolean guideStars(){return (style&64)!=0;}
        public boolean simple(){return (style&32)!=0;}
        public boolean storyFrame(int id){return id>=0 && id<16 && (style & (1<<(16+id)))!=0;}
        public boolean souvenir(int id) {return id>=0 && id<8 && (style & (1<<(8+id)))!=0;}
        public boolean event(ca.defnotean.pastelpetal.gameplay.CozyWorldEventManager.EventType type) {
            return (flags>>>EFFECT_BITS)==type.ordinal()+1;
        }
    }
    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(Preferences.TYPE,Preferences.CODEC);
        ServerPlayConnectionEvents.JOIN.register((h,sender,s)->sync(h.getPlayer()));
    }
    public static void sync(ServerPlayer player) {
        if(!ServerPlayNetworking.canSend(player,Preferences.TYPE))return;
        var d=CozyProfileManager.get(player).diary;
        int style=d.theme&7 | (d.contrast?8:0) | (d.silent?16:0) | (d.simple?32:0) | (d.guideStars?64:0);
        style |= DayTrips.frames(d)<<8;
        style |= ca.defnotean.pastelpetal.petalborn.Epilogue.frames(d)<<16;
        var event=ca.defnotean.pastelpetal.gameplay.CozyWorldEventManager.getActiveEvent();
        int sky=event==null?0:event.ordinal()+1;
        d.lastStickers=ca.defnotean.pastelpetal.collection.CardBook.mask(d);
        ServerPlayNetworking.send(player,new Preferences((d.comfort&EFFECT_MASK) | (sky<<EFFECT_BITS),style,d.lastStickers));
    }
    static void open(Desk d) {
        var diary=d.diary();
        d.page("Atmosphere","meadow","Just for you",
            "Tap to switch between Soft, Full and Off. Minecraft’s own volume and particle settings still apply.","In this world");
        for(var option:Option.values()) {
            String mode=switch(option.setting(diary.comfort)){case 2->"Off";case 1->"Full";default->"Soft";};
            d.button(option.icon,option.title,mode+"  ·  "+option.tip,()->{
                option.next(diary);d.changed();sync(d.player());
            });
        }
        d.button("date","World event notices",diary.quietEvents?"Hidden":"Show timer and messages",()->{
            diary.quietEvents=!diary.quietEvents;d.changed();
            ca.defnotean.pastelpetal.gameplay.CozyWorldEventManager.syncVisibility(d.player());
        });
        d.button("lock","Quiet mode","Mute optional effects and alerts",()->{
            diary.comfort=EFFECT_MASK & 0xaaaaaaaa;diary.quietEvents=true;
            ca.defnotean.pastelpetal.gameplay.CozyWorldEventManager.syncVisibility(d.player());
            d.changed();sync(d.player());
            d.say("Optional effects off");
        });
        d.button("flower","Restore defaults","Soft effects and event notices",()->{
            diary.comfort=0;diary.quietEvents=false;d.changed();sync(d.player());
            ca.defnotean.pastelpetal.gameplay.CozyWorldEventManager.syncVisibility(d.player());
        });
    }
}
