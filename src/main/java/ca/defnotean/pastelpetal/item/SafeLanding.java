package ca.defnotean.pastelpetal.item;

import ca.defnotean.pastelpetal.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SafeLanding {
    private SafeLanding() {}

    public static Vec3 find(ServerLevel level, BlockPos center, boolean waystone) {
        if (waystone && safe(level, center.above(), true)) return Vec3.atBottomCenterOf(center.above());
        for (int dy : new int[]{0, 1, -1}) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos feet = center.relative(d).offset(0, dy, 0);
                if (safe(level, feet, false)) return Vec3.atBottomCenterOf(feet);
            }
        }
        return null;
    }

    public static boolean canStand(ServerLevel level, BlockPos feet) {
        return safe(level, feet, false);
    }

    private static boolean safe(ServerLevel level, BlockPos feet, boolean onWaystone) {
        if (feet.getY() <= level.getMinY() || feet.getY() + 1 > level.getMaxY()
                || !level.isLoaded(feet) || !level.getWorldBorder().isWithinBounds(feet)) return false;
        BlockPos below = feet.below();
        var floor = level.getBlockState(below);
        if (!(floor.isFaceSturdy(level, below, Direction.UP) || (onWaystone && floor.is(ModBlocks.PASTEL_WAYSTONE)))
                || !floor.getFluidState().isEmpty() || floor.is(Blocks.MAGMA_BLOCK)
                || floor.is(Blocks.CAMPFIRE) || floor.is(Blocks.SOUL_CAMPFIRE)
                || floor.is(Blocks.CACTUS) || floor.is(Blocks.POWDER_SNOW)) return false;
        if (!level.getBlockState(feet).isAir() || !level.getBlockState(feet.above()).isAir()) return false;
        Vec3 p = Vec3.atBottomCenterOf(feet);
        AABB body = new AABB(p.x - .31, p.y, p.z - .31, p.x + .31, p.y + 1.81, p.z + .31);
        return level.getWorldBorder().isWithinBounds(body) && level.noCollision(body);
    }
}
