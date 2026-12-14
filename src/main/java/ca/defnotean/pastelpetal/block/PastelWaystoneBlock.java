package ca.defnotean.pastelpetal.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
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
 * Glowing pastel waystone shrine (light 11) that can be dyed and bound with a Waystone Charm.
 */
public class PastelWaystoneBlock extends AbstractPastelBlock {
    private static final VoxelShape SHAPE = Shapes.or(
        Block.box(2.0, 0.0, 2.0, 14.0, 3.0, 14.0),
        Block.box(4.0, 3.0, 4.0, 12.0, 13.0, 12.0),
        Block.box(3.0, 13.0, 3.0, 13.0, 16.0, 13.0)
    );

    public PastelWaystoneBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        BlockHitResult hit
    ) {
        if (!level.isClientSide()) {
            player.sendSystemMessage(
                Component.literal("[PastelPetal] Right-click with a Waystone Charm to bind this shrine!")
                    .withStyle(ChatFormatting.LIGHT_PURPLE)
            );
            spawnChimeParticles(level, pos);
        }
        return InteractionResult.SUCCESS;
    }
}
