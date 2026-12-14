package ca.defnotean.pastelpetal.magic;

import ca.defnotean.pastelpetal.item.ModItems;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

public final class CozyPlayerEffects {
    private CozyPlayerEffects() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(CozyPlayerEffects::tickPlayers);
    }

    public static boolean floating(Player p) {
        return p.isAlive() && !p.isSpectator() && !p.onGround() && !p.getAbilities().flying
            && !p.isPassenger() && (p.getDeltaMovement().y<-.05 || p.fallDistance>0)
            && (p.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.FAIRY_WINGS)
                || p.getMainHandItem().is(ModItems.SAKURA_PARASOL) || p.getOffhandItem().is(ModItems.SAKURA_PARASOL));
    }

    private static void tickPlayers(MinecraftServer server) {
        for (ServerPlayer p:server.getPlayerList().getPlayers()) {
            if(!floating(p))continue;
            var current=p.getEffect(MobEffects.SLOW_FALLING);
            if(current==null || (!current.isInfiniteDuration() && current.getAmplifier()==0 && current.getDuration()<=10))
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,30,0,true,false,false));
        }
    }
}
