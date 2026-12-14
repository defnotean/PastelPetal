package ca.defnotean.pastelpetal.entity;

import java.util.*;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Keep the real pet in its own chunk save. A player is not a serializable vehicle in 26.4. */
public final class PetCarry {
    private static final AttachmentType<Integer> HELD=AttachmentRegistry.create(
        Identifier.fromNamespaceAndPath("pastelpetal","held_pet"), settings -> settings.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));
    private static final Map<UUID,AbstractPastelPetEntity> IN_ARMS=new HashMap<>();
    public static int held(Player player) { return player.getAttachedOrElse(HELD,-1); }
    public static boolean isHeld(AbstractPastelPetEntity pet) {
        return pet.getOwnerReference()!=null && IN_ARMS.get(pet.getOwnerReference().getUUID())==pet;
    }
    static void register() {
        ServerLifecycleEvents.SERVER_STOPPING.register(server->IN_ARMS.clear());
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if(IN_ARMS.isEmpty())return;
            for(var e : List.copyOf(IN_ARMS.entrySet())) {
                ServerPlayer p=server.getPlayerList().getPlayer(e.getKey());
                var pet=e.getValue();
                if(p==null) { IN_ARMS.remove(e.getKey()); continue; }
                if(!p.isAlive() || p.isSpectator() || !pet.isAlive() || pet.isRemoved() || !pet.isOwnedBy(p)
                        || p.level()!=pet.level() || p.distanceToSqr(pet)>25 || p.isPassenger() || p.isFallFlying()
                        || p.isSleeping() || p.isInWater() || pet.isPassenger() || pet.isLeashed()) {
                    release(p);
                    continue;
                }
                if(p.isShiftKeyDown() && p.onGround())PetJournal.putDown(pet,p);
                if(isHeld(pet))place(p,pet);
            }
        });
    }
    static void hold(ServerPlayer p,AbstractPastelPetEntity pet) {
        IN_ARMS.put(p.getUUID(),pet);
        p.setAttached(HELD,pet.getId());
        place(p,pet);
        p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Sneak on clear ground to put your pet down."));
    }
    static void release(ServerPlayer p) {
        var pet=IN_ARMS.remove(p.getUUID());
        if(pet!=null){
            p.setAttached(HELD,-1);
            if(!pet.isRemoved() && pet.isAlive() && pet.isOwnedBy(p))PetJournal.track(pet,p,false);
        }
    }
    private static void place(ServerPlayer p,AbstractPastelPetEntity pet) {
        var aim=Vec3.directionFromRotation(0,p.yBodyRot);
        var at=p.position().add(aim.scale(.49)).add(0,p.isCrouching()?.58:.89,0);
        var box=pet.getBoundingBox().move(at.subtract(pet.position()));
        if(!p.level().noBlockCollision(pet,box)) at=p.position().add(0,.62,0);
        pet.setPos(at);
        if(p.tickCount%20==0)PetJournal.track(pet,p,false);
        pet.setDeltaMovement(Vec3.ZERO);
        pet.fallDistance=0;
        pet.setYRot(p.yBodyRot-50);
        pet.setYHeadRot(p.yBodyRot-30);
        pet.yBodyRot=p.yBodyRot-50;
    }
}
