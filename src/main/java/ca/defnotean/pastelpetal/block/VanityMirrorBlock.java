package ca.defnotean.pastelpetal.block;

import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.journal.Journal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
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

/** The original vanity keeps its block state and opens the full fitting mirror. */
public class VanityMirrorBlock extends AbstractPastelBlock {
    private static final VoxelShape[] SHAPES = createHorizontalShapes(Shapes.or(
        Block.box(0.0, 0.0, 1.0, 16.0, 15.0, 15.0),
        Block.box(1.5, 15.0, 10.0, 14.5, 24.0, 15.0)
    ));

    public VanityMirrorBlock(Properties properties) {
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
    protected InteractionResult useWithoutItem(
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        BlockHitResult hit
    ) {
        if (player instanceof ServerPlayer sp) Desk.open(sp,Journal::vanity);
        return InteractionResult.SUCCESS;
    }
}
