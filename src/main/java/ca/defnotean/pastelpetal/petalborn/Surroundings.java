package ca.defnotean.pastelpetal.petalborn;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** All garden targets are resolved on the server. Never load terrain for an ability. */
final class Surroundings {
    private Surroundings(){}
    static boolean loaded(ServerPlayer p,BlockPos q){
        return q!=null && p.level().isInWorldBounds(q) && p.level().getWorldBorder().isWithinBounds(q) && p.level().isLoaded(q);
    }
    static boolean writable(ServerPlayer p,BlockPos q){
        var level=p.level();
        return loaded(p,q) && p.mayBuild() && !p.isSpectator() && p.isAlive()
            && p.isWithinBlockInteractionRange(q,0) && p.mayInteract(level,q) && level.mayInteract(p,q);
    }
    static boolean sheltered(ServerPlayer p,BlockPos above){
        // A newly built roof enters the heightmap before the next sky-light update.
        var world=p.level();
        return !world.canSeeSky(above) || world.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            above.getX(),above.getZ())>above.getY();
    }
    static BlockPos point(ServerPlayer p){
        var h=p.pick(Math.min(6,p.blockInteractionRange()),1,false);
        if(h instanceof BlockHitResult b && b.getType()==HitResult.Type.BLOCK && loaded(p,b.getBlockPos()))return b.getBlockPos();
        return null;
    }
    static boolean plant(ServerPlayer p,BlockPos q,BlockState next){
        return writable(p,q) && p.level().getBlockState(q).isAir() && next.canSurvive(p.level(),q)
            && p.level().setBlockAndUpdate(q,next);
    }
    static boolean near(ServerPlayer p,BlockPos q,double radius){
        return loaded(p,q) && q.distToCenterSqr(p.position())<=radius*radius;
    }
}
