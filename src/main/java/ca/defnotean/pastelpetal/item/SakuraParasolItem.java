package ca.defnotean.pastelpetal.item;

import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Graceful sakura parasol that grants gentle descent while held and performs a petal twirl on use.
 */
public class SakuraParasolItem extends Item implements CozyTooltip {
    private static final int TWIRL_COOLDOWN_TICKS = 200;
    private static final int SPEED_DURATION_TICKS = 100;
    private static final int SAKURA_PINK = 0xFFB7D5;
    private static final int LAVENDER = 0xD4B5FF;

    public SakuraParasolItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            sp.getCooldowns().addCooldown(stack, TWIRL_COOLDOWN_TICKS);

            ServerLevel serverLevel = sp.level();
            WorldEffects.particles(serverLevel,
                ParticleTypes.CHERRY_LEAVES,
                sp.getX(),
                sp.getY() + 1.35,
                sp.getZ(),
                24,
                0.75,
                0.45,
                0.75,
                0.04
            );
            WorldEffects.particles(serverLevel,
                ParticleTypes.END_ROD,
                sp.getX(),
                sp.getY() + 1.25,
                sp.getZ(),
                10,
                0.5,
                0.35,
                0.5,
                0.02
            );
            WorldEffects.sound(serverLevel, Comfort.Option.CELEBRATIONS, sp.getX(),
                sp.getY(),
                sp.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS,
                0.95f,
                1.35f
            );

            sp.addEffect(new MobEffectInstance(MobEffects.SPEED, SPEED_DURATION_TICKS, 0, true, false));
            sp.sendOverlayMessage(
                Component.literal("✿ Sakura Parasol Twirl! ✿").withColor(SAKURA_PINK)
            );
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void describe(ItemStack stack, Consumer<Component> tooltipAdder) {
        tooltipAdder.accept(
            Component.translatableWithFallback(
                "tooltip.pastelpetal.sakura_parasol.1",
                "Hold to float gently like a falling blossom!"
            ).withColor(SAKURA_PINK)
        );
        tooltipAdder.accept(
            Component.translatableWithFallback(
                "tooltip.pastelpetal.sakura_parasol.2",
                "Right-click for a petal breeze speed twirl!"
            ).withColor(LAVENDER)
        );
    }
}
