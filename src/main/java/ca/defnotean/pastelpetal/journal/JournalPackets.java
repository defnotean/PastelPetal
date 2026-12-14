package ca.defnotean.pastelpetal.journal;

import ca.defnotean.pastelpetal.PastelPetalMod;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class JournalPackets {
    public record Pick(int spread, int action, String text) implements CustomPacketPayload {
        public static final Type<Pick> TYPE = new Type<>(Identifier.fromNamespaceAndPath("pastelpetal", "pick"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Pick> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Pick::spread, ByteBufCodecs.VAR_INT, Pick::action,
            ByteBufCodecs.stringUtf8(180), Pick::text, Pick::new);
        @Override public Type<Pick> type() { return TYPE; }
    }

    public record Pages(String json) implements CustomPacketPayload {
        public static final Type<Pages> TYPE = new Type<>(Identifier.fromNamespaceAndPath("pastelpetal", "pages"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Pages> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(32000), Pages::json, Pages::new);
        @Override public Type<Pages> type() { return TYPE; }
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(Pick.TYPE, Pick.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Pages.TYPE, Pages.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Pick.TYPE, (packet, ctx) -> {
            try {
                Desk.select(ctx.player(), packet);
            } catch (RuntimeException failure) {
                Desk.dismiss(ctx.player());
                PastelPetalMod.LOGGER.error("Journal action failed", failure);
                ctx.player().sendSystemMessage(net.minecraft.network.chat.Component.literal("Could not open that page. Please reopen the journal."));
            }
        });
        Desk.register();
    }
}
