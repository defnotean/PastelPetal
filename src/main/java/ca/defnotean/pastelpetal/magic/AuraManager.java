package ca.defnotean.pastelpetal.magic;

import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.studio.Workshop;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Only visible effects are synchronized. Each viewer chooses their own particle intensity. */
public final class AuraManager {
    public static final String MODE_OFF = "off";
    public static final String MODE_CHERRY = "cherry";
    public static final String MODE_HEARTS = "hearts";
    public static final String MODE_STARS = "stars";
    public static final String MODE_FIREFLIES = "fireflies";
    public static final String MODE_PASTEL_HALO = "pastel_halo";

    public static final List<String> MODES = List.of(
        MODE_OFF,
        MODE_CHERRY,
        MODE_HEARTS,
        MODE_STARS,
        MODE_FIREFLIES,
        MODE_PASTEL_HALO
    );

    private static final AttachmentType<Integer> STYLE=AttachmentRegistry.create(
        Workshop.id("aura"), settings -> settings.copyOnDeath()
            .syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));
    private AuraManager() {}
    public static void register(){
        ServerPlayConnectionEvents.JOIN.register((handler,sender,server)->sync(handler.getPlayer()));
    }
    public static int visible(Player player){return player.getAttachedOrElse(STYLE,0);}
    public static String getAura(Player player){
        int id=visible(player)>>>6;
        return id<MODES.size()?MODES.get(id):MODE_OFF;
    }
    public static void sync(ServerPlayer p){
        var book=CozyProfileManager.get(p).diary;
        int id=book.aura==null?0:Math.max(0,MODES.indexOf(book.aura));
        int scent=book.perfume>=1 && book.perfume<=32 && book.discoveries.contains("scent:"+(book.perfume-1))?book.perfume:0;
        int effects=(id<<6)|scent;
        if(visible(p)!=effects)p.setAttached(STYLE,effects);
    }
    public static void choose(ServerPlayer player,String mode) {
        String normalized=mode==null?MODE_OFF:mode.toLowerCase(Locale.ROOT);
        CozyProfileManager.get(player).diary.aura=MODES.contains(normalized)?normalized:MODE_OFF;
        sync(player);
        CozyProfileManager.markDirty();
    }
    public static String cycleAura(ServerPlayer p){
        String next=MODES.get((MODES.indexOf(getAura(p))+1)%MODES.size());
        choose(p,next);
        return next;
    }

    public static String displayName(String mode) {
        return switch (mode == null ? MODE_OFF : mode.toLowerCase(Locale.ROOT)) {
            case MODE_CHERRY -> "Cherry Blossom";
            case MODE_HEARTS -> "Sweet Hearts";
            case MODE_STARS -> "Starlight";
            case MODE_FIREFLIES -> "Firefly Glow";
            case MODE_PASTEL_HALO -> "Pastel Halo";
            default -> "Off";
        };
    }
}
