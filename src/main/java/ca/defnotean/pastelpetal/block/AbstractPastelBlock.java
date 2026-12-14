package ca.defnotean.pastelpetal.block;

import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import ca.defnotean.pastelpetal.gameplay.CozyQuestManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Base class for dyeable pastel decor blocks with optional horizontal facing and chime particles.
 */
public abstract class AbstractPastelBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    protected AbstractPastelBlock(Properties properties) {
        super(properties);
        BlockState defaultState = this.stateDefinition.any().setValue(PastelColor.COLOR, PastelColor.SAKURA);
        if (this.hasFacing()) {
            defaultState = defaultState.setValue(FACING, Direction.NORTH);
        }
        this.registerDefaultState(defaultState);
    }

    /**
     * Override to return a compile-time constant {@code true} for horizontally oriented blocks.
     * Must not read subclass instance fields because it runs during {@link Block} construction.
     */
    protected boolean hasFacing() {
        return false;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PastelColor.COLOR);
        if (this.hasFacing()) {
            builder.add(FACING);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState();
        if (this.hasFacing()) {
            state = state.setValue(FACING, context.getHorizontalDirection().getOpposite());
        }
        return state;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        if (this.hasFacing()) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }
        return state;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        if (this.hasFacing()) {
            return state.rotate(mirror.getRotation(state.getValue(FACING)));
        }
        return state;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && placer instanceof ServerPlayer sp && !state.isAir()) {
            CozyQuestManager.recordProgress(sp, "decor", 1);
        }
    }

    @Override
    protected InteractionResult useItemOn(
        ItemStack stack,
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        InteractionHand hand,
        BlockHitResult hit
    ) {
        DyeColor dye = stack.get(DataComponents.DYE);
        if (stack.getItem() instanceof ca.defnotean.pastelpetal.item.SparkleWandItem)
            return InteractionResult.PASS;
        if (dye != null) {
            if (!player.mayBuild()) return InteractionResult.FAIL;
            PastelColor target = PastelColor.fromDye(dye);
            if (state.getValue(PastelColor.COLOR) != target) {
                if (!level.isClientSide()) {
                    level.setBlock(pos, state.setValue(PastelColor.COLOR, target), Block.UPDATE_ALL);
                    if (!player.isCreative()) {
                        stack.consume(1, player);
                    }
                    spawnChimeParticles(level, pos);
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    public static void spawnChimeParticles(Level level, BlockPos pos) {
        if (level instanceof ServerLevel serverLevel) {
            double cx = pos.getX() + 0.5;
            double cy = pos.getY() + 0.65;
            double cz = pos.getZ() + 0.5;
            WorldEffects.particles(serverLevel, ParticleTypes.HAPPY_VILLAGER, cx, cy, cz, 6, 0.28, 0.25, 0.28, 0.02);
            WorldEffects.particles(serverLevel, ParticleTypes.END_ROD, cx, cy + 0.08, cz, 4, 0.22, 0.22, 0.22, 0.01);
            WorldEffects.sound(serverLevel, Comfort.Option.HOME, cx,
                cy,
                cz,
                SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.BLOCKS,
                0.7f,
                1.1f + serverLevel.getRandom().nextFloat() * 0.2f
            );
        }
    }

    /**
     * Precomputes a 4-entry shape array indexed by {@link Direction#get2DDataValue()}
     * from a canonical {@link Direction#NORTH}-facing {@link VoxelShape}.
     */
    public static VoxelShape[] createHorizontalShapes(VoxelShape northShape) {
        VoxelShape[] shapes = new VoxelShape[4];
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            shapes[dir.get2DDataValue()] = rotateShapeFromNorth(dir, northShape);
        }
        return shapes;
    }

    public static VoxelShape getHorizontalShape(VoxelShape[] shapes, BlockState state) {
        return shapes[state.getValue(FACING).get2DDataValue()];
    }

    private static VoxelShape rotateShapeFromNorth(Direction target, VoxelShape northShape) {
        if (target == Direction.NORTH) {
            return northShape;
        }
        VoxelShape[] buffer = new VoxelShape[] { Shapes.empty() };
        northShape.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) -> {
            VoxelShape rotated = switch (target) {
                case EAST -> Shapes.box(1.0 - maxZ, minY, minX, 1.0 - minZ, maxY, maxX);
                case SOUTH -> Shapes.box(1.0 - maxX, minY, 1.0 - maxZ, 1.0 - minX, maxY, 1.0 - minZ);
                case WEST -> Shapes.box(minZ, minY, 1.0 - maxX, maxZ, maxY, 1.0 - minX);
                default -> Shapes.box(minX, minY, minZ, maxX, maxY, maxZ);
            };
            buffer[0] = Shapes.or(buffer[0], rotated);
        });
        return buffer[0];
    }
}
