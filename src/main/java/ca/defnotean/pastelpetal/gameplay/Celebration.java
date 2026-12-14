package ca.defnotean.pastelpetal.gameplay;

import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.social.Social;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** A short burst for known recipients. Snapshot each listener's settings once per burst. */
public final class Celebration {
    private record Viewer(ServerPlayer player,float sound,float particles,boolean chat) {}
    private final ServerPlayer actor;
    private final List<Viewer> viewers=new ArrayList<>();

    private Celebration(ServerPlayer actor) { this.actor=actor; }
    private void add(ServerPlayer p) {
        var d=Social.diary(p);
        float sound=Comfort.Option.CELEBRATIONS.strength(d.comfort);
        float particles=d.simple?0:Math.min(sound,Comfort.Option.DRIFT.strength(d.comfort));
        viewers.add(new Viewer(p,sound,particles,p==actor || (!d.social.quiet && sound>0)));
    }

    public static Celebration personal(ServerPlayer who) {
        var result=new Celebration(who);
        result.add(who);
        return result;
    }
    public static Celebration pair(ServerPlayer a,ServerPlayer b) {
        var result=personal(a);
        if(b!=a && b.level()==a.level())result.add(b);
        return result;
    }
    static Celebration emote(ServerPlayer actor,double distance) {
        var result=personal(actor);
        var sender=Social.book(actor);
        for(var viewer:actor.level().players()) {
            if(viewer==actor || actor.distanceToSqr(viewer)>distance*distance || sender.muted.contains(viewer.getStringUUID()))continue;
            var settings=Social.book(viewer);
            if(settings.allows(settings.emotes,actor.getStringUUID()))result.add(viewer);
        }
        return result;
    }
    public void sendParticles(ParticleOptions kind,double x,double y,double z,int count,double dx,double dy,double dz,double speed) {
        for(var viewer:viewers) {
            WorldEffects.particlesFor(viewer.player,viewer.particles,kind,x,y,z,count,dx,dy,dz,speed);
        }
    }
    public void sound(SoundEvent sound,float gain,float pitch) {
        long seed=actor.getRandom().nextLong();
        for(var viewer:viewers)if(viewer.sound>0) {
            viewer.player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),
                SoundSource.PLAYERS,actor.getX(),actor.getY(),actor.getZ(),gain*viewer.sound,pitch,seed));
        }
    }
    void announce(Component chat) {
        for(var viewer:viewers)if(viewer.chat)viewer.player.sendSystemMessage(chat);
    }
}
