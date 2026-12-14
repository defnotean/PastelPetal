package ca.defnotean.pastelpetal.block;

import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Cozy pastel firefly lantern jar (light 14) that drifts ambient firefly and end-rod sparkles.
 */
public class FireflyJarBlock extends AbstractPastelBlock {
    private static final VoxelShape SHAPE = Shapes.or(
        Block.box(4.0, 0.0, 4.0, 12.0, 11.0, 12.0),
        Block.box(5.0, 11.0, 5.0, 11.0, 13.0, 11.0)
    );

    public FireflyJarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!WorldEffects.ambient(random)) return;
        if (random.nextInt(2) == 0) {
            double x = pos.getX() + 0.3 + random.nextDouble() * 0.4;
            double y = pos.getY() + 0.25 + random.nextDouble() * 0.55;
            double z = pos.getZ() + 0.3 + random.nextDouble() * 0.4;
            level.addParticle(ParticleTypes.FIREFLY, x, y, z, 0.0, 0.01, 0.0);
        }
        if (random.nextInt(4) == 0) {
            double x = pos.getX() + 0.2 + random.nextDouble() * 0.6;
            double y = pos.getY() + 0.3 + random.nextDouble() * 0.65;
            double z = pos.getZ() + 0.2 + random.nextDouble() * 0.6;
            level.addParticle(ParticleTypes.END_ROD, x, y, z, 0.0, 0.015, 0.0);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        BlockHitResult hit
    ) {
        if (level instanceof ServerLevel serverLevel) {
            double cx = pos.getX() + 0.5;
            double cy = pos.getY() + 0.55;
            double cz = pos.getZ() + 0.5;
            WorldEffects.particles(serverLevel, ParticleTypes.FIREFLY, cx, cy, cz, 8, 0.25, 0.25, 0.25, 0.02);
            WorldEffects.particles(serverLevel, ParticleTypes.END_ROD, cx, cy + 0.1, cz, 5, 0.2, 0.2, 0.2, 0.015);
            WorldEffects.sound(serverLevel, Comfort.Option.HOME, cx, cy, cz,
                SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.BLOCKS,
                0.6f,
                1.25f + serverLevel.getRandom().nextFloat() * 0.2f
            );
        }
        return InteractionResult.SUCCESS;
    }
}
