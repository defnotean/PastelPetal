package ca.defnotean.pastelpetal.item;

import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import ca.defnotean.pastelpetal.block.ModBlocks;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class WaystoneCharmItem extends Item implements CozyTooltip {
    private static final String TAG_DIM = "WaystoneDim";
    private static final String TAG_X = "WaystoneX";
    private static final String TAG_Y = "WaystoneY";
    private static final String TAG_Z = "WaystoneZ";
    private static final int SAKURA_PINK = 0xFFB7D5;
    private static final int LAVENDER = 0xD4B5FF;
    private static final int COOLDOWN_TICKS = 200; // 10 seconds

    public WaystoneCharmItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(ModBlocks.PASTEL_WAYSTONE)) {
            return InteractionResult.PASS;
        }

        if (level instanceof ServerLevel serverLevel) {
            ItemStack stack = context.getItemInHand();
            String dimId = serverLevel.dimension().identifier().toString();
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
                tag.putString(TAG_DIM, dimId);
                tag.putInt(TAG_X, pos.getX());
                tag.putInt(TAG_Y, pos.getY());
                tag.putInt(TAG_Z, pos.getZ());
            });

            double cx = pos.getX() + 0.5;
            double cy = pos.getY() + 0.8;
            double cz = pos.getZ() + 0.5;
            WorldEffects.particles(serverLevel, ParticleTypes.END_ROD, cx, cy, cz, 12, 0.35, 0.4, 0.35, 0.03);
            WorldEffects.particles(serverLevel, ParticleTypes.CHERRY_LEAVES, cx, cy, cz, 10, 0.4, 0.35, 0.4, 0.02);
            WorldEffects.particles(serverLevel, ParticleTypes.HEART, cx, cy + 0.3, cz, 5, 0.3, 0.25, 0.3, 0.01);
            WorldEffects.sound(serverLevel, Comfort.Option.CELEBRATIONS, cx, cy, cz,
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0f, 1.25f
            );

            if (context.getPlayer() instanceof ServerPlayer serverPlayer) {
                serverPlayer.sendSystemMessage(
                    Component.literal(
                        "✧ Bound Waystone Charm to (" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ")!"
                    ).withColor(SAKURA_PINK)
                );
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        String dimStr = tag.getStringOr(TAG_DIM, "");
        if (dimStr.isEmpty()) {
            if (!level.isClientSide()) {
                player.sendSystemMessage(
                    Component.literal("✧ Right-click a Pastel Waystone to bind this charm!").withColor(LAVENDER)
                );
            }
            return InteractionResult.PASS;
        }

        if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }

        if (serverPlayer.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }

        Identifier dimIdentifier = Identifier.tryParse(dimStr);
        if (dimIdentifier == null) {
            serverPlayer.sendSystemMessage(Component.literal("Waystone dimension is invalid!").withColor(SAKURA_PINK));
            return InteractionResult.FAIL;
        }

        ResourceKey<Level> targetKey = ResourceKey.create(Registries.DIMENSION, dimIdentifier);
        ServerLevel targetLevel = serverLevel.getServer().getLevel(targetKey);
        if (targetLevel == null) {
            serverPlayer.sendSystemMessage(Component.literal("Bound dimension could not be found!").withColor(SAKURA_PINK));
            return InteractionResult.FAIL;
        }

        int bx = tag.getIntOr(TAG_X, 0);
        int by = tag.getIntOr(TAG_Y, 64);
        int bz = tag.getIntOr(TAG_Z, 0);
        BlockPos waystonePos = new BlockPos(bx, by, bz);

        if (!targetLevel.getWorldBorder().isWithinBounds(waystonePos)
                || !targetLevel.getBlockState(waystonePos).is(ModBlocks.PASTEL_WAYSTONE)) {
            serverPlayer.sendSystemMessage(Component.literal("Waystone unavailable. Bind your charm to another shrine."));
            return InteractionResult.FAIL;
        }
        var landing = SafeLanding.find(targetLevel, waystonePos, true);
        if (landing == null) {
            serverPlayer.sendSystemMessage(Component.literal("No safe landing. Clear space around the waystone."));
            return InteractionResult.FAIL;
        }
        double tx = landing.x, ty = landing.y, tz = landing.z;

        WorldEffects.particles(serverLevel,
            ParticleTypes.END_ROD,
            serverPlayer.getX(), serverPlayer.getY() + 1.0, serverPlayer.getZ(),
            10, 0.35, 0.4, 0.35, 0.02
        );
        WorldEffects.sound(serverLevel, Comfort.Option.CELEBRATIONS, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.05f
        );

        if (!serverPlayer.teleportTo(
            targetLevel,
            tx, ty, tz,
            Set.of(),
            serverPlayer.getYRot(),
            serverPlayer.getXRot(),
            true
        )) return InteractionResult.FAIL;
        serverPlayer.fallDistance = 0;
        serverPlayer.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);

        WorldEffects.particles(targetLevel, ParticleTypes.HEART, tx, ty + 1.0, tz, 10, 0.4, 0.4, 0.4, 0.02);
        WorldEffects.particles(targetLevel, ParticleTypes.END_ROD, tx, ty + 0.8, tz, 12, 0.4, 0.4, 0.4, 0.02);
        WorldEffects.sound(targetLevel, Comfort.Option.CELEBRATIONS, tx, ty, tz,
            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.3f
        );
        serverPlayer.sendOverlayMessage(
            Component.literal("✧ Returned to Pastel Waystone!").withColor(SAKURA_PINK)
        );
        return InteractionResult.SUCCESS;
    }

    @Override
    public void describe(ItemStack stack, Consumer<Component> tooltipAdder) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        String dimStr = tag.getStringOr(TAG_DIM, "");
        if (!dimStr.isEmpty()) {
            int x = tag.getIntOr(TAG_X, 0);
            int y = tag.getIntOr(TAG_Y, 0);
            int z = tag.getIntOr(TAG_Z, 0);
            tooltipAdder.accept(
                Component.literal("Bound Waystone: (" + x + ", " + y + ", " + z + ")").withColor(SAKURA_PINK)
            );
            tooltipAdder.accept(Component.literal("Dimension: " + dimStr).withColor(LAVENDER));
        } else {
            tooltipAdder.accept(
                Component.translatableWithFallback(
                    "tooltip.pastelpetal.waystone_charm.unbound",
                    "Right-click a Pastel Waystone to bind!"
                ).withColor(LAVENDER)
            );
        }
    }
}
