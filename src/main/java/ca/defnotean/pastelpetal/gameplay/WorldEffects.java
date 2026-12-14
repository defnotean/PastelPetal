package ca.defnotean.pastelpetal.gameplay;

import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.journal.Comfort.Option;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** Position-based effects for objects shared by players with different comfort settings. */
public final class WorldEffects {
    private WorldEffects(){}
    // Only the logical client uses this value, including in an integrated server process.
    private static volatile float ambient=.5f;
    public static void localSettings(Comfort.Preferences prefs){
        ambient=prefs.simple()?0:Option.DRIFT.strength(prefs.flags());
    }
    public static boolean ambient(RandomSource random){
        float gain=ambient;
        return gain==1 || (gain>0 && random.nextBoolean());
    }

    public static void particles(ServerLevel level,ParticleOptions type,double x,double y,double z,
                                 int count,double dx,double dy,double dz,double speed){
        for(var viewer:level.players()){
            if(viewer.distanceToSqr(x,y,z)>32*32)continue;
            var p=CozyProfileManager.existing(viewer.getStringUUID());
            if(p!=null && p.diary.simple)continue;
            float strength=Option.DRIFT.strength(p==null?0:p.diary.comfort);
            particlesFor(viewer,strength,type,x,y,z,count,dx,dy,dz,speed);
        }
    }

    static void particlesFor(ServerPlayer viewer,float strength,ParticleOptions type,double x,double y,double z,
                             int count,double dx,double dy,double dz,double speed){
        if(strength<=0 || count<=0)return;
        int n=Math.max(1,Math.round(count*strength));
        // An effect centered on the viewer can fill the entire first-person view. Float it above
        // their head. It stays visible in third person and to nearby players.
        double u=viewer.getX()-x,v=viewer.getZ()-z;
        if(u*u+v*v<.75 && Math.abs(y-viewer.getEyeY())<1.05){
            y=viewer.getEyeY()+.82;
            dy=Math.min(.12,dy);
            dx=Math.min(.32,dx);
            dz=Math.min(.32,dz);
        }
        viewer.level().sendParticles(viewer,type,false,false,x,y,z,n,dx,dy,dz,speed);
    }

    public static void creature(Entity animal,SoundEvent sound,float volume,float pitch){
        if(!animal.isSilent())sound(animal.level(),Option.NATURE,animal.getX(),animal.getY(),animal.getZ(),
            sound,animal.getSoundSource(),volume,pitch);
    }
    public static void home(Level level,BlockPos pos,SoundEvent sound,SoundSource source,float volume,float pitch){
        home(level,pos,BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),source,volume,pitch);
    }
    public static void home(Level level,BlockPos pos,Holder<SoundEvent> sound,SoundSource source,float volume,float pitch){
        sound(level,Option.HOME,pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5,sound,source,volume,pitch);
    }
    public static void sound(Level level,Option option,double x,double y,double z,SoundEvent sound,
                             SoundSource source,float volume,float pitch){
        sound(level,option,x,y,z,BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),source,volume,pitch);
    }
    public static void sound(Level level,Option option,double x,double y,double z,Holder<SoundEvent> sound,
                             SoundSource source,float volume,float pitch){
        if(!(level instanceof ServerLevel world))return;
        double range=sound.value().getRange(volume);
        long seed=java.util.concurrent.ThreadLocalRandom.current().nextLong();
        for(var viewer:world.players()){
            if(viewer.distanceToSqr(x,y,z)>range*range)continue;
            var profile=CozyProfileManager.existing(viewer.getStringUUID());
            float gain=option.strength(profile==null?0:profile.diary.comfort);
            if(gain>0)viewer.connection.send(new ClientboundSoundPacket(sound,source,x,y,z,volume*gain,pitch,seed));
        }
    }
}
