package ca.defnotean.pastelpetal.block;

import ca.defnotean.pastelpetal.entity.ModEntities;
import ca.defnotean.pastelpetal.entity.SeatEntity;
import ca.defnotean.pastelpetal.gameplay.CozyHomeSystem;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Sittable pastel sofa and chair blocks that mount players onto a {@link SeatEntity}.
 */
public class SeatBlock extends AbstractPastelBlock {
    public enum SeatStyle {
        SOFA(
            createHorizontalShapes(Shapes.or(
                Block.box(0.0, 0.0, 1.0, 16.0, 9.5, 16.0),
                Block.box(0.0, 9.5, 12.0, 16.0, 16.0, 16.0)
            )),
            0.58
        ),
        CHAIR(
            createHorizontalShapes(Shapes.or(
                Block.box(2.0, 0.0, 2.0, 14.0, 9.5, 14.0),
                Block.box(2.0, 9.5, 12.0, 14.0, 16.0, 14.0)
            )),
            0.58
        );

        private final VoxelShape[] shapes;
        private final double seatYOffset;

        SeatStyle(VoxelShape[] shapes, double seatYOffset) {
            this.shapes = shapes;
            this.seatYOffset = seatYOffset;
        }
    }

    private final SeatStyle style;

    public SeatBlock(SeatStyle style, Properties properties) {
        super(properties);
        this.style = style;
    }

    @Override
    protected boolean hasFacing() {
        return true;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getHorizontalShape(this.style.shapes, state);
    }

    @Override
    protected InteractionResult useWithoutItem(
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        BlockHitResult hit
    ) {
        return sit(state, level, pos, player, this.style.seatYOffset);
    }

    public static InteractionResult sit(BlockState state, Level level, BlockPos pos, Player player, double height) {
        if (player.isShiftKeyDown() || player.isPassenger()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            List<SeatEntity> existing = level.getEntitiesOfClass(SeatEntity.class, new AABB(pos));
            for (SeatEntity seat : existing) {
                if (seat.mobile()) continue;
                if (!seat.getPassengers().isEmpty()) {
                    return InteractionResult.CONSUME;
                }
                seat.discard();
            }
            SeatEntity seat = ModEntities.SEAT.create(level, EntitySpawnReason.TRIGGERED);
            if (seat == null) {
                return InteractionResult.PASS;
            }
            seat.setPos(pos.getX() + 0.5, pos.getY() + height, pos.getZ() + 0.5);
            seat.setYRot(state.getValue(FACING).toYRot());
            if (!level.addFreshEntity(seat)) return InteractionResult.FAIL;
            if (!player.startRiding(seat)) {
                seat.discard();
                return InteractionResult.FAIL;
            }
            if (player instanceof ServerPlayer sp) {
                CozyHomeSystem.onPlayerSeated(sp);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
