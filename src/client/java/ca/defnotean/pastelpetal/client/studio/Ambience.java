package ca.defnotean.pastelpetal.client.studio;

import ca.defnotean.pastelpetal.cafe.Recipes;
import ca.defnotean.pastelpetal.gameplay.CozyWorldEventManager.EventType;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.journal.Comfort.Option;
import ca.defnotean.pastelpetal.journal.PetalSounds;
import ca.defnotean.pastelpetal.season.SkyDates;
import ca.defnotean.pastelpetal.studio.*;
import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import static ca.defnotean.pastelpetal.client.studio.Settings.*;

/** Everything here is local. Sample a few blocks of loaded terrain, never walk a whole room. */
public final class Ambience {
    private Ambience(){}
    private static final Map<String,Long> NEXT=new HashMap<>();
    private static final RandomSource RNG=RandomSource.create();
    private static long acousticRest,particleWindow;
    private static int budget;
    public static void register() {
        FurnitureBlock.setAnimation(Ambience::home);
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(mc.level!=null && mc.player!=null && !mc.isPaused() && mc.level.dimension()==Level.OVERWORLD)
                outside(mc.level,mc.player.blockPosition(),mc.level.getGameTime());
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h,mc)->{
            NEXT.clear();acousticRest=particleWindow=0;budget=0;
        });
    }
    private static boolean drift(){return !preferences.simple() && volume(Option.DRIFT)>0;}
    private static boolean particle(long t) {
        if(!drift())return false;
        float amount=volume(Option.DRIFT);
        if(t<particleWindow || t-particleWindow>=20){particleWindow=t;budget=0;}
        if(budget>=8+amount*18 || RNG.nextFloat()>amount)return false;
        budget++;
        return true;
    }
    private static void cue(Level world,BlockPos pos,String key,int min,int jitter,Option source,float multiplier) {
        long now=world.getGameTime();
        float gain=volume(source);
        if(gain<=0 || acousticRest>now || NEXT.getOrDefault(key,0L)>now)return;
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.player.position().distanceToSqr(Vec3.atCenterOf(pos))>144)return;
        world.playLocalSound(pos,PetalSounds.get(key),SoundSource.AMBIENT,gain*multiplier,.91f+RNG.nextFloat()*.17f,false);
        NEXT.put(key,now+min+RNG.nextInt(jitter));
        acousticRest=now+60;
    }
    private static void outside(ClientLevel world,BlockPos origin,long t) {
        if(t%5!=0 || (!drift() && volume(Option.NATURE)==0))return;
        long clock=world.getOverworldClockTime();
        long tod=Math.floorMod(clock,24000L);
        boolean night=SkyDates.night(clock);
        boolean open=world.getBrightness(LightLayer.SKY,origin.above())>=11;
        var random=RNG;
        if(open && t%80==0 && volume(Option.NATURE)>0) {
            boolean wet=world.isRainingAt(origin);
            var biome=world.getBiome(origin);
            if(!wet && !biome.is(BiomeTags.IS_OCEAN)) {
                var p=origin.offset(random.nextInt(13)-6,1,random.nextInt(13)-6);
                if(night) {
                    if(biome.is(BiomeTags.IS_RIVER))cue(world,p,"frogs",300,460,Option.NATURE,.84f);
                    else cue(world,p,"crickets",260,320,Option.NATURE,.86f);
                } else if(tod<4700 || tod>23000 || biome.is(BiomeTags.IS_FOREST) && tod<11000)
                    cue(world,p,"birds",320,380,Option.NATURE,1f);
            }
        }
        var probe=new BlockPos.MutableBlockPos();
        for(int i=0;i<5;i++) {
            probe.set(origin.getX()+random.nextInt(17)-8,origin.getY()+random.nextInt(10)-3,origin.getZ()+random.nextInt(17)-8);
            if(!world.isLoaded(probe))continue;
            var state=world.getBlockState(probe);
            if(state.isAir())continue;
            if(world.getBrightness(LightLayer.SKY,probe.above())<9)continue;
            if(state.is(BlockTags.LEAVES)) {
                if(!night && random.nextInt(3)==0)cue(world,probe,"breeze",420,520,Option.NATURE,.71f);
                if((state.is(Blocks.CHERRY_LEAVES) || SkyDates.festival(clock)==0 || preferences.event(EventType.SAKURA_BREEZE))
                        && world.isEmptyBlock(probe.below()) && particle(t))
                    world.addParticle(ParticleTypes.CHERRY_LEAVES,probe.getX()+random.nextFloat(),probe.getY()-.03,probe.getZ()+random.nextFloat(),0,0,0);
            } else if(world.isWaterAt(probe)) {
                if(night && world.isEmptyBlock(probe.above()) && !world.getBiome(probe).is(BiomeTags.IS_OCEAN))
                    cue(world,probe,"frogs",340,320,Option.NATURE,.87f);
            } else if(state.is(BlockTags.FLOWERS)||state.is(Blocks.BEE_NEST)||state.is(Blocks.BEEHIVE)) {
                if(!night && !world.isRaining() && tod<12000)cue(world,probe,"buzz",210,320,Option.NATURE,.82f);
            } else if(night && !world.isRaining() && (state.is(Blocks.GRASS_BLOCK)||state.is(Blocks.MOSS_BLOCK)) &&
                world.isEmptyBlock(probe.above()) && random.nextBoolean() && particle(t)) {
                world.addParticle(ParticleTypes.FIREFLY,probe.getX()+random.nextFloat(),probe.getY()+1.35+random.nextFloat()*1.35,
                    probe.getZ()+random.nextFloat(),0,0,0);
            }
        }
        if(t%10==0 && drift())events(world,origin,t);
    }
    private static void events(ClientLevel world,BlockPos p,long t) {
        if(preferences.flags()>>10==0)return;
        for(int i=0;i<4;i++) {
            var pos=p.offset(RNG.nextInt(11)-5,RNG.nextInt(4),RNG.nextInt(11)-5);
            if(!world.isEmptyBlock(pos)||!particle(t))continue;
            var effect=preferences.event(EventType.SAKURA_BREEZE)?ParticleTypes.CHERRY_LEAVES:
                preferences.event(EventType.WISHING_STARFALL)?ParticleTypes.END_ROD:
                preferences.event(EventType.FIREFLY_FESTIVAL)?ParticleTypes.FIREFLY:
                (i%2==0?ParticleTypes.HEART:ParticleTypes.NOTE);
            world.addParticle(effect,pos.getX()+RNG.nextDouble(),pos.getY()+.3,pos.getZ()+RNG.nextDouble(),0,.012,0);
        }
    }
    private static void home(Workshop.Piece piece,BlockState state,Level world,BlockPos pos,RandomSource r) {
        if(piece.active() && !state.getValue(BlockStateProperties.OPEN))return;
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.player.position().distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)>144)return;
        double x=pos.getX()+.5,y=pos.getY(),z=pos.getZ()+.5;
        long now=world.getGameTime();
        var facing=state.getValue(FurnitureBlock.FACING);
        int dx=facing.getStepX(),dz=facing.getStepZ();
        switch(piece.id()) {
            case "fireplace" -> {
                cue(world,pos,"hearth",86,132,Option.HOME,.65f);
                if(particle(now))world.addParticle(r.nextInt(3)==0?ParticleTypes.SMOKE:ParticleTypes.SMALL_FLAME,
                    x+.22*dx+(r.nextDouble()-.5)*.56*dz,y+.35+r.nextDouble()*.2,z+.22*dz+(r.nextDouble()-.5)*.56*dx,0,.017,0);
            }
            case "scented_candles" -> {
                if(r.nextInt(3)==0 && particle(now))world.addParticle(ParticleTypes.SMOKE,x,y+.6,z,0,.009,0);
            }
            case "aquarium" -> {
                if(world.getBlockEntity(pos) instanceof FurnitureEntity f && !f.isEmpty() && particle(now))
                    world.addParticle(ParticleTypes.BUBBLE_POP,x+(.5-r.nextDouble())*.58,y+.86,z+(.5-r.nextDouble())*.43,0,.008,0);
            }
            case "espresso_machine","bubble_bath" -> {
                if(particle(now))world.addParticle(ParticleTypes.WHITE_SMOKE,x+dx*.14,y+(piece.kind().equals("bath")?.54:.91),z+dz*.14,0,.016,0);
            }
            case "wind_chimes" -> {
                boolean rain=world.isRainingAt(pos) || world.isRainingAt(pos.relative(facing));
                if(rain || world.getBrightness(LightLayer.SKY,pos)>=9 && r.nextInt(5)==0)
                    cue(world,pos,"chimes",rain?130:380,rain?150:400,Option.HOME,.79f);
            }
            case "fountain","kitchen_sink","washbasin" -> {
                boolean fountain=piece.id().equals("fountain");
                if(particle(now))world.addParticle(ParticleTypes.SPLASH,x+dx*.01,y+(fountain?.61:.9),z+dz*.01,0,.025,0);
                cue(world,pos,"stream",75,93,Option.HOME,.7f);
            }
            case "flower_arch","flower_basket","rose_trellis","greenhouse" -> {
                boolean dark=SkyDates.night(world.getOverworldClockTime());
                if(!dark && !world.isRaining() && world.getBrightness(LightLayer.SKY,pos.above())>=12)
                    cue(world,pos,"buzz",320,430,Option.NATURE,.76f);
                if(particle(now))world.addParticle(dark?ParticleTypes.FIREFLY:ParticleTypes.CHERRY_LEAVES,
                    x+r.nextDouble()-.5,y+(piece.id().equals("flower_arch")?1.62:1.04),z+r.nextDouble()-.5,0,0,0);
            }
            default -> {
                if((piece.kind().equals("surface")||piece.kind().equals("shelf")) && drift() &&
                        world.getBlockEntity(pos) instanceof FurnitureEntity f && !f.isEmpty()) {
                    for(int i=0;i<f.getContainerSize();i++) {
                        if(!warm(f.getItem(i)) || !particle(now))continue;
                        double u=f.x(i)-.5,v=f.z(i)-.5;
                        world.addParticle(ParticleTypes.WHITE_SMOKE,x-u*dz-v*dx,y+piece.top()/16+.29,z+u*dx-v*dz,0,.015,0);
                    }
                }
            }
        }
    }
    public static boolean warm(ItemStack stack) {
        if(stack.isEmpty())return false;
        if(stack.is(ModItems.MATCHA_LATTE) || stack.is(Recipes.BOOK.get("snowflake_cocoa").item()))return true;
        if(!stack.is(Recipes.DRINK))return false;
        var drink=Recipes.Design.read(stack);
        return drink!=null && (drink.keys().get(1).equals("coffee") || drink.keys().get(1).equals("tea"));
    }
}
