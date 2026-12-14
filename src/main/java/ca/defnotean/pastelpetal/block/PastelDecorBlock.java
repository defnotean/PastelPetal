package ca.defnotean.pastelpetal.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Dyeable pastel furniture and accent blocks with tailored {@link VoxelShape} silhouettes.
 */
public class PastelDecorBlock extends AbstractPastelBlock {
    public enum ShapeKind {
        CAFE_TABLE(Shapes.or(
            Block.box(1.0, 13.0, 1.0, 15.0, 16.0, 15.0),
            Block.box(6.0, 2.0, 6.0, 10.0, 13.0, 10.0),
            Block.box(3.0, 0.0, 3.0, 13.0, 2.0, 13.0)
        )),
        PICNIC_BLANKET(Block.box(0.0, 0.0, 0.0, 16.0, 1.0, 16.0)),
        FLOWER_BOX(Block.box(1.0, 0.0, 4.0, 15.0, 8.0, 12.0)),
        PASTEL_CURTAIN(Block.box(0.0, 0.0, 13.0, 16.0, 16.0, 16.0));

        private final VoxelShape shape;
        private final VoxelShape[] horizontalShapes;

        ShapeKind(VoxelShape northShape) {
            this.shape = northShape;
            this.horizontalShapes = createHorizontalShapes(northShape);
        }
    }

    protected final ShapeKind shapeKind;

    public PastelDecorBlock(ShapeKind shapeKind, Properties properties) {
        super(properties);
        this.shapeKind = shapeKind;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shapeKind.shape;
    }

    /**
     * Horizontal-facing variant for {@code flower_box} and {@code pastel_curtain}.
     */
    public static class Facing extends PastelDecorBlock {
        public Facing(ShapeKind shapeKind, Properties properties) {
            super(shapeKind, properties);
        }

        @Override
        protected boolean hasFacing() {
            return true;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return getHorizontalShape(this.shapeKind.horizontalShapes, state);
        }
    }
}
