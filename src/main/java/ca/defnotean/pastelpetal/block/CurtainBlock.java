package ca.defnotean.pastelpetal.block;

import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Existing worlds default to the original closed drape. */
final class CurtainBlock extends PastelDecorBlock.Facing {
    private static final VoxelShape[] OPEN_SHAPES=createHorizontalShapes(Shapes.or(
        box(0,0,11,3.5,15,14),box(12.5,0,11,16,15,14),box(0,14,13,16,16,15)));
    CurtainBlock(Properties props) {
        super(ShapeKind.PASTEL_CURTAIN,props);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.OPEN,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BlockStateProperties.OPEN);
    }
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context) {
        return state.getValue(BlockStateProperties.OPEN) ? getHorizontalShape(OPEN_SHAPES,state)
            : super.getShape(state,level,pos,context);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit) {
        if(!player.mayBuild())return InteractionResult.FAIL;
        if(!level.isClientSide()) {
            level.setBlock(pos,state.cycle(BlockStateProperties.OPEN),Block.UPDATE_ALL);
            WorldEffects.home(level, pos, SoundEvents.BUNDLE_INSERT,SoundSource.BLOCKS,.6f,1.3f);
        }
        return InteractionResult.SUCCESS;
    }
}
