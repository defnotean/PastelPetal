package ca.defnotean.pastelpetal.item;

import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import ca.defnotean.pastelpetal.magic.AuraManager;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class SparkleCharmItem extends Item implements CozyTooltip {
    private static final int SAKURA_PINK = 0xFFB7D5;
    private static final int LAVENDER = 0xD4B5FF;

    public SparkleCharmItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            String nextMode = AuraManager.cycleAura(serverPlayer);

            serverPlayer.sendOverlayMessage(
                Component.literal("✦ Sparkle Aura: " + AuraManager.displayName(nextMode)).withColor(SAKURA_PINK)
            );
            WorldEffects.sound(serverPlayer.level(), Comfort.Option.CELEBRATIONS, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS,
                0.85f,
                1.25f
            );
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void describe(ItemStack stack, Consumer<Component> tooltipAdder) {
        tooltipAdder.accept(
            Component.translatableWithFallback(
                "tooltip.pastelpetal.sparkle_charm",
                "Use to cycle your personal pastel aura!"
            ).withColor(LAVENDER)
        );
    }
}
