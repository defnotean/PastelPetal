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
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Glowing, non-colliding string of pastel fairy lights that twinkles with gentle sparkles.
 */
public class FairyLightsBlock extends AbstractPastelBlock {
    private static final VoxelShape[] SHAPES = createHorizontalShapes(
        Block.box(0.0, 10.0, 13.0, 16.0, 16.0, 16.0)
    );

    public FairyLightsBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean hasFacing() {
        return true;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getHorizontalShape(SHAPES, state);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!WorldEffects.ambient(random)) return;
        if (random.nextInt(3) == 0) {
            double x = pos.getX() + 0.15 + random.nextDouble() * 0.7;
            double y = pos.getY() + 0.62 + random.nextDouble() * 0.3;
            double z = pos.getZ() + 0.15 + random.nextDouble() * 0.7;
            level.addParticle(
                random.nextBoolean() ? ParticleTypes.END_ROD : ParticleTypes.GLOW,
                x, y, z,
                0.0, -0.008, 0.0
            );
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
            double cy = pos.getY() + 0.78;
            double cz = pos.getZ() + 0.5;
            WorldEffects.particles(serverLevel, ParticleTypes.END_ROD, cx, cy, cz, 8, 0.35, 0.15, 0.35, 0.02);
            WorldEffects.particles(serverLevel, ParticleTypes.WAX_ON, cx, cy, cz, 6, 0.35, 0.15, 0.35, 0.01);
            WorldEffects.sound(serverLevel, Comfort.Option.HOME, cx, cy, cz,
                SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.BLOCKS,
                0.55f,
                1.35f + serverLevel.getRandom().nextFloat() * 0.25f
            );
        }
        return InteractionResult.SUCCESS;
    }
}
