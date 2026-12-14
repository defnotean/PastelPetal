package ca.defnotean.pastelpetal.nature;

import ca.defnotean.pastelpetal.social.Social;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;

public final class FieldWatch {
    private FieldWatch(){}
    public static void report(ServerPlayer p){
        var world=p.level();
        var box=p.getBoundingBox().inflate(24);
        int count=world.getEntitiesOfClass(Flutter.class,box).size()+world.getEntitiesOfClass(Woodlander.class,box).size();
        int terrain=0,clear=0;
        for(int x=-9;x<=9;x++)for(int z=-9;z<=9;z++){
            if(x*x+z*z<20)continue;
            var place=p.blockPosition().offset(x,0,z);
            var at=world.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,place);
            if(Math.abs(at.getY()-place.getY())>5 || !Outings.ground(world,at,false))continue;
            terrain++;
            if(world.getBrightness(LightLayer.SKY,at)>=8 && world.getNearestPlayer(at.getX()+.5,at.getY()+.5,at.getZ()+.5,3,false)==null)clear++;
        }
        System.out.println("Wild start terrain "+terrain+" / "+clear+", awake "+!p.isSleeping()+", ground "+p.onGround()+
            ", rain "+world.isRaining()+", available "+Outings.canVisit(p)+", wildlife "+!Social.diary(p).noWildlife+
            ", visitors "+count+", ground block "+world.getBlockState(p.blockPosition().below()));
        if(clear<12)throw new AssertionError("Expected nearby meadow habitat on the test seed, saw "+clear);
    }
}
