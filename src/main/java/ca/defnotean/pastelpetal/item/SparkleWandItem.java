package ca.defnotean.pastelpetal.item;

import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import ca.defnotean.pastelpetal.block.PastelColor;
import ca.defnotean.pastelpetal.entity.AbstractPastelPetEntity;
import ca.defnotean.pastelpetal.gameplay.CozyQuestManager;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class SparkleWandItem extends Item implements CozyTooltip {
    private static final int SAKURA_PINK = 0xFFB7D5;
    private static final int LAVENDER = 0xD4B5FF;

    public SparkleWandItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = context.getPlayer();

        if (level instanceof ServerLevel serverLevel) {
            Vec3 center = Vec3.atCenterOf(pos);
            boolean styled = state.hasProperty(PastelColor.COLOR);
            if (styled && player != null && player.isShiftKeyDown()
                    && state.hasProperty(ca.defnotean.pastelpetal.block.AbstractPastelBlock.FACING)) {
                if (!player.mayBuild() || !serverLevel.setBlock(pos,
                        state.rotate(net.minecraft.world.level.block.Rotation.CLOCKWISE_90), Block.UPDATE_ALL))
                    return InteractionResult.FAIL;
                playChime(serverLevel,center);
                return InteractionResult.SUCCESS;
            }
            if (styled) {
                PastelColor next = state.getValue(PastelColor.COLOR).next();
                if (player == null || !player.mayBuild() || !serverLevel.setBlock(
                        pos, state.setValue(PastelColor.COLOR, next), Block.UPDATE_ALL)) return InteractionResult.FAIL;
                spawnBurst(serverLevel, center, 8);
                if (player instanceof ServerPlayer serverPlayer) {
                    serverPlayer.sendOverlayMessage(
                        Component.literal("✦ Recolored to " + formatColorName(next)).withColor(colorHex(next))
                    );
                }
            } else {
                spawnBurst(serverLevel, center.add(0.0, 0.55, 0.0), 10);
            }
            playChime(serverLevel, center);
            if (styled && player instanceof ServerPlayer serverPlayer) {
                CozyQuestManager.recordProgress(serverPlayer, "bloom", 1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult interactLivingEntity(
        ItemStack stack,
        Player player,
        LivingEntity target,
        InteractionHand hand
    ) {
        if (target instanceof AbstractPastelPetEntity pet) {
            if (player instanceof ServerPlayer serverPlayer) {
                pet.performSparkleTrick(serverPlayer);
            }
            return InteractionResult.SUCCESS;
        }
        return super.interactLivingEntity(stack, player, target, hand);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel serverLevel) {
            castForwardSpiral(serverLevel, player);
            playChime(serverLevel, player.getEyePosition());
            if (player instanceof ServerPlayer serverPlayer) {
                triggerNearbyPetTricks(serverLevel, serverPlayer);
            }
            player.getCooldowns().addCooldown(player.getItemInHand(hand), 10);
        }
        return InteractionResult.SUCCESS;
    }

    private static void triggerNearbyPetTricks(ServerLevel level, ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        List<AbstractPastelPetEntity> nearbyPets = level.getEntitiesOfClass(
            AbstractPastelPetEntity.class,
            player.getBoundingBox().inflate(4.5),
            Entity::isAlive
        );
        for (AbstractPastelPetEntity pet : nearbyPets) {
            double distSq = pet.distanceToSqr(player);
            Vec3 toPet = pet.position().add(0.0, pet.getBbHeight() * 0.5, 0.0).subtract(eye);
            boolean inFront = toPet.lengthSqr() > 0.001 && look.dot(toPet.normalize()) > 0.2;
            if (distSq <= 6.25 || inFront) {
                pet.performSparkleTrick(player);
            }
        }
    }

    private static void castForwardSpiral(ServerLevel level, Player player) {
        Vec3 origin = player.getEyePosition().subtract(0.0, 0.15, 0.0);
        Vec3 look = player.getLookAngle().normalize();
        Vec3 upRef = Math.abs(look.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
        Vec3 right = look.cross(upRef).normalize();
        Vec3 up = right.cross(look).normalize();

        int steps = 18;
        for (int i = 0; i < steps; i++) {
            double t = (double) i / (steps - 1);
            double dist = 0.8 + t * 4.7;
            double angle = t * Math.PI * 4.0;
            double radius = 0.25 + t * 0.45;
            Vec3 p = origin
                .add(look.scale(dist))
                .add(right.scale(Math.cos(angle) * radius))
                .add(up.scale(Math.sin(angle) * radius));

            WorldEffects.particles(level, ParticleTypes.CHERRY_LEAVES, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.0);
            if (i % 2 == 0) {
                WorldEffects.particles(level, ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
            }
            if (i % 4 == 0) {
                WorldEffects.particles(level, ParticleTypes.HEART, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
            }
        }
    }

    private static void spawnBurst(ServerLevel level, Vec3 pos, int count) {
        WorldEffects.particles(level, ParticleTypes.HEART, pos.x, pos.y, pos.z, Math.max(2, count / 2), 0.35, 0.35, 0.35, 0.02);
        WorldEffects.particles(level, ParticleTypes.END_ROD, pos.x, pos.y, pos.z, count, 0.35, 0.35, 0.35, 0.03);
        WorldEffects.particles(level, ParticleTypes.CHERRY_LEAVES, pos.x, pos.y, pos.z, count, 0.4, 0.4, 0.4, 0.02);
    }

    private static void playChime(ServerLevel level, Vec3 pos) {
        float pitch = 1.05f + level.getRandom().nextFloat() * 0.3f;
        WorldEffects.sound(level, Comfort.Option.CELEBRATIONS, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, pitch);
    }

    private static String formatColorName(PastelColor color) {
        String raw = color.getSerializedName();
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
    }

    private static int colorHex(PastelColor color) {
        return switch (color) {
            case SAKURA -> 0xFFB7D5;
            case LAVENDER -> 0xD4B5FF;
            case MINT -> 0xB5F0D8;
            case PEACH -> 0xFFD1B3;
            case BUTTERCREAM -> 0xFFF2B2;
            case SKY -> 0xB5E2FF;
        };
    }

    @Override
    public void describe(ItemStack stack, Consumer<Component> tooltipAdder) {
        tooltipAdder.accept(
            Component.translatableWithFallback(
                "tooltip.pastelpetal.sparkle_wand.1",
                "Use on pastel decor to cycle its color!"
            ).withColor(SAKURA_PINK)
        );
        tooltipAdder.accept(
            Component.literal("Sneak and use on furniture to rotate.").withColor(LAVENDER)
        );
        tooltipAdder.accept(
            Component.translatableWithFallback(
                "tooltip.pastelpetal.sparkle_wand.2",
                "Sweep in air or click a pet for sparkle tricks!"
            ).withColor(LAVENDER)
        );
    }
}
