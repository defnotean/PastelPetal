package ca.defnotean.pastelpetal.network;

import ca.defnotean.pastelpetal.PastelPetalMod;
import ca.defnotean.pastelpetal.item.PlushieBackpackItem;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * Custom serverbound/clientbound play payloads for PastelPetal.
 */
public final class ModNetworking {
    private ModNetworking() {
    }

    public record OpenBackpackPayload() implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<OpenBackpackPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(PastelPetalMod.MOD_ID, "open_backpack"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenBackpackPayload> STREAM_CODEC =
            StreamCodec.unit(new OpenBackpackPayload());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(OpenBackpackPayload.TYPE, OpenBackpackPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(OpenBackpackPayload.TYPE, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayer sp = context.player();
                if (!sp.isAlive() || sp.isSpectator() || sp.isRemoved() || sp.containerMenu!=sp.inventoryMenu) return;
                if (!PlushieBackpackItem.openWornBackpack(sp)) {
                    PlushieBackpackItem.openBackpackSlotMenu(sp);
                }
            });
        });
    }
}
