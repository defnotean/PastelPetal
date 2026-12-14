package ca.defnotean.pastelpetal.nature;

import ca.defnotean.pastelpetal.gameplay.Supplies;
import ca.defnotean.pastelpetal.season.*;
import ca.defnotean.pastelpetal.social.Social;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.tags.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;

import static ca.defnotean.pastelpetal.nature.FieldKind.*;

final class Outings {
    private Outings(){}
    static void register(){
        ServerTickEvents.END_SERVER_TICK.register(s->{
            if(s.getTickCount()%40!=0)return;
            var level=s.overworld();
            if(level.isRaining() || !level.getGameRules().get(GameRules.SPAWN_MOBS))return;
            // Spread the work over players and make at most two spawns per pass.
            int attempts=0,success=0;
            int size=level.players().size();
            if(size==0)return;
            int first=level.getRandom().nextInt(size);
            for(int i=0;i<size && attempts<6 && success<2;i++) {
                var p=level.players().get((first+i)%size);
                if(level.getRandom().nextInt(10)!=0 || !canVisit(p) || Social.diary(p).noWildlife || FestivalGames.playing(p)
                    || !p.onGround() || p.isSleeping() || p.isPassenger() || !level.canSeeSky(p.blockPosition().above()))continue;
                attempts++;
                if(roam(p))success++;
            }
        });
    }
    static boolean canVisit(ServerPlayer p){
        return p.isAlive() && !p.isRemoved() && !p.isSpectator() && p.level().dimension()==Level.OVERWORLD;
    }
    private static int count(ServerPlayer p,int range){
        AABB box=p.getBoundingBox().inflate(range);
        return p.level().getEntitiesOfClass(Flutter.class,box).size()+p.level().getEntitiesOfClass(Woodlander.class,box).size();
    }
    private static FieldKind choose(ServerLevel world,BlockPos spot) {
        var biome=world.getBiome(spot);
        boolean wood=biome.is(BiomeTags.IS_FOREST)||biome.is(BiomeTags.IS_TAIGA);
        boolean reeds=biome.is(BiomeTags.IS_RIVER)||biome.is(BiomeTags.IS_BEACH);
        for(var dir:Direction.Plane.HORIZONTAL) {
            var check=spot.relative(dir,2);
            if(!world.isLoaded(check))continue;
            wood|=world.getBlockState(check.above(2)).is(BlockTags.LEAVES);
            reeds|=world.getFluidState(check.below()).is(FluidTags.SUPPORTS_LILY_PAD);
        }
        long clock=world.getOverworldClockTime();
        int pick=world.getRandom().nextInt(6);
        if(Math.floorMod(clock,24000)>=11500 && Math.floorMod(clock,24000)<14800 && wood)return BADGER;
        if(SkyDates.night(clock)) {
            if(reeds && pick<5)return LANTERN;
            if(wood)return pick<3?MOUSE:DUSK;
            return pick<3?MOON:HEDGEHOG;
        }
        if(reeds && pick<5)return AZURE;
        if(wood)return pick<4?SQUIRREL:CLOVER;
        return switch(pick%3){case 0->ROSE;case 1->AMBER;default->LADY;};
    }
    static boolean ground(ServerLevel world,BlockPos at,boolean garden) {
        if(!world.isLoaded(at) || !world.getWorldBorder().isWithinBounds(at) || world.isOutsideBuildHeight(at.above()))return false;
        var base=world.getBlockState(at.below());
        var foot=world.getBlockState(at);
        if(!base.isFaceSturdy(world,at.below(),Direction.UP) || !base.getFluidState().isEmpty())return false;
        if(garden) {
            if(base.is(Blocks.MAGMA_BLOCK) || base.is(Blocks.CACTUS) || base.is(Blocks.CAMPFIRE) || base.is(Blocks.SOUL_CAMPFIRE))return false;
        // In 26.4 the dirt tag excludes grass, podzol and moss, even on a natural meadow.
        } else if(!base.is(BlockTags.SUBSTRATE_OVERWORLD) && !base.is(Blocks.SAND))return false;
        return (foot.isAir() || foot.is(BlockTags.SMALL_FLOWERS) || foot.is(Blocks.SHORT_GRASS) || foot.is(Blocks.PINK_PETALS))
            && world.isEmptyBlock(at.above()) && world.noCollision(new AABB(at).deflate(.03));
    }
    static boolean space(ServerPlayer p){return count(p,14)<6;}
    static boolean roam(ServerPlayer p) {
        if(!canVisit(p) || count(p,24)>=3)return false;
        var w=p.level();
        var r=w.getRandom();
        for(int i=0;i<7;i++){
            int dx=r.nextInt(19)-9,dz=r.nextInt(19)-9;
            if(dx*dx+dz*dz<20)continue;
            var place=p.blockPosition().offset(dx,0,dz);
            if(!w.isLoaded(place))continue;
            var at=w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,place);
            if(Math.abs(at.getY()-place.getY())>5 || !ground(w,at,false) || w.getBrightness(LightLayer.SKY,at)<8
                || w.getNearestPlayer(at.getX()+.5,at.getY()+.5,at.getZ()+.5,3,false)!=null)continue;
            return spawn(w,at,choose(w,at))!=null;
        }
        return false;
    }
    static Entity spawn(ServerLevel w,BlockPos pos,FieldKind kind) {
        var center=Vec3.atBottomCenterOf(pos);
        return kind.winged()?Flutter.visit(w,center.add(0,.85,0),kind):Woodlander.visit(w,kind,center);
    }
    static BlockPos opening(ServerPlayer p) {
        var look=p.getDirection();
        for(int i=0;i<4;i++,look=look.getClockWise())for(int distance:new int[]{2,3})for(int dy:new int[]{0,1,-1}){
            var at=p.blockPosition().relative(look,distance).offset(0,dy,0);
            if(ground(p.level(),at,true) && p.level().getEntitiesOfClass(Entity.class,new AABB(at).inflate(.05,.3,.05),
                e->e instanceof Flutter || e instanceof Woodlander || e.isPushable()).isEmpty())return at;
        }
        return null;
    }
    static String invite(ServerPlayer p,FieldKind kind) {
        if(!canVisit(p))return "Try a garden in the Overworld";
        var diary=Social.diary(p);
        long now=p.level().getGameTime();
        if(now<diary.nextWild && diary.nextWild-now<=200)return "Give them a few seconds";
        if(count(p,14)>=6)return "Many visitors here already";
        if(!Supplies.enough(p,List.of(kind.favorite)))return "Bring their favorite";
        var where=opening(p);
        if(where==null)return "Make a clear space nearby";
        var visitor=spawn(p.level(),where,kind);
        if(visitor==null)return "Find an open space";
        if(!Supplies.take(p,List.of(kind.favorite))){visitor.discard();return "Bring their favorite";}
        visitor.setYRot(p.getYRot()+180);
        diary.nextWild=now+200;
        return null;
    }
}
