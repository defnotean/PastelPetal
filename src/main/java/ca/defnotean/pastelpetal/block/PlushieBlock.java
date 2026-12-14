package ca.defnotean.pastelpetal.block;

import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import ca.defnotean.pastelpetal.collection.Plushies;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
 * Huggable pastel plushie blocks that squeak softly and emit heart + note particles when patted.
 */
public class PlushieBlock extends AbstractPastelBlock {
    private static final VoxelShape[] SHAPES = createHorizontalShapes(
        Block.box(3.0, 0.0, 3.0, 13.0, 13.25, 13.0)
    );

    private final float basePitch;

    public PlushieBlock(float basePitch, Properties properties) {
        super(properties);
        this.basePitch = basePitch;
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
    protected InteractionResult useWithoutItem(
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        BlockHitResult hit
    ) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer sp && Plushies.squeeze(sp,this)) {
            double cx = pos.getX() + 0.5;
            double cy = pos.getY() + 0.85;
            double cz = pos.getZ() + 0.5;
            WorldEffects.particles(serverLevel, ParticleTypes.HEART, cx, cy, cz, 4, 0.25, 0.2, 0.25, 0.02);
            WorldEffects.particles(serverLevel, ParticleTypes.NOTE, cx, cy + 0.15, cz, 1, 0.08, 0.08, 0.08, 0.45);
            float pitch = this.basePitch + serverLevel.getRandom().nextFloat() * 0.2f;
            WorldEffects.sound(serverLevel, Comfort.Option.HOME, cx, pos.getY() + 0.5, cz, SoundEvents.NOTE_BLOCK_CHIME, SoundSource.BLOCKS, 0.65f, pitch);

        }
        return InteractionResult.SUCCESS;
    }
}
