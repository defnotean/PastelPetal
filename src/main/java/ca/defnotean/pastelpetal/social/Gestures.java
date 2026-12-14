package ca.defnotean.pastelpetal.social;

import ca.defnotean.pastelpetal.entity.ModEntities;
import ca.defnotean.pastelpetal.entity.PetCarry;
import ca.defnotean.pastelpetal.entity.SeatEntity;
import ca.defnotean.pastelpetal.studio.Workshop;
import java.util.*;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A single shared clock for both halves of a gesture. Neither player grants persistent control. */
public final class Gestures {
    private Gestures() {}
    public enum Pair {
        HUG("Hug","A short hug",66,2.1),
        FIVE("High five","Put your hands up",42,2.6),
        HANDS("Hold hands","Walk side by side",1200,2.7),
        DANCE("Dance together","A synchronized dance",240,4.5),
        RIDE("Piggyback","The sender carries you. Sneak to get down",1200,2.5);
        public final String label,note;
        final int duration;
        final double range;
        Pair(String label,String note,int duration,double range) {
            this.label=label;this.note=note;this.duration=duration;this.range=range;
        }
    }
    public record Pose(String name,int partner,int role,long since,int duration) {
        static final Pose NONE=new Pose("",-1,0,0,0);
        static final StreamCodec<FriendlyByteBuf,Pose> CODEC=StreamCodec.composite(
            ByteBufCodecs.stringUtf8(24),Pose::name,ByteBufCodecs.VAR_INT,Pose::partner,
            ByteBufCodecs.VAR_INT,Pose::role,ByteBufCodecs.VAR_LONG,Pose::since,ByteBufCodecs.VAR_INT,Pose::duration,Pose::new);
        public boolean active() {return !name.isEmpty();}
    }
    private static final AttachmentType<Pose> POSE=AttachmentRegistry.create(
        Workshop.id("gesture"), settings -> settings.syncWith(Pose.CODEC, AttachmentSyncPredicate.all()));
    private record Moment(UUID first,UUID second,Pair pair,int until,SeatEntity seat) {}
    private static final Map<UUID,Moment> ACTIVE=new HashMap<>();
    private static final Set<Moment> RUNNING=new LinkedHashSet<>();
    private static final Map<UUID,Integer> SOLO=new HashMap<>();
    public static Pose pose(Player p) {return p.getAttachedOrElse(POSE,Pose.NONE);}
    public static boolean busy(Player p) {return ACTIVE.containsKey(p.getUUID());}
    public static void register() {
        ServerPlayConnectionEvents.DISCONNECT.register((h,s) -> stop(h.getPlayer()));
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
            for(Moment m:List.copyOf(RUNNING))finish(s,m);
            ACTIVE.clear();RUNNING.clear();SOLO.clear();
        });
        ServerTickEvents.END_SERVER_TICK.register(Gestures::tick);
    }
    public static void solo(ServerPlayer p,String name,int duration) {
        if(busy(p) || !p.isAlive() || p.isSpectator() || duration<=0 || name.length()>24)return;
        SOLO.put(p.getUUID(),p.level().getServer().getTickCount()+duration);
        p.setAttached(POSE,new Pose(name,-1,0,p.level().getGameTime(),duration));
    }
    private static boolean ready(Player p) {
        return p.isAlive() && !p.isRemoved() && !p.isSpectator() && !p.isSleeping() && !p.isSwimming()
            && PetCarry.held(p)<0 && !p.isShiftKeyDown();
    }
    static String begin(ServerPlayer a,ServerPlayer b,Pair pair) {
        if(!Social.near(a,b,pair.range) || !a.hasLineOfSight(b))return "Come a little closer first";
        if(!ready(a) || !ready(b) || busy(a) || busy(b) || a.isPassenger() || b.isPassenger())
            return "Stand up and put pets down first";
        SeatEntity seat=null;
        if(pair==Pair.RIDE) {
            Vec3 position=back(a);
            if(!a.onGround() || !clear(a,position))return "Find open ground with headroom";
            seat=ModEntities.SEAT.create(a.level(),EntitySpawnReason.TRIGGERED);
            if(seat==null)return "Unable to start the ride";
            seat.forPiggyback();
            seat.setPos(position);
            if(!a.level().addFreshEntity(seat)||!b.startRiding(seat)) {
                seat.discard();return "Unable to start the ride";
            }
        }
        int now=a.level().getServer().getTickCount();
        Moment moment=new Moment(a.getUUID(),b.getUUID(),pair,now+pair.duration,seat);
        RUNNING.add(moment);
        for(ServerPlayer p:List.of(a,b)) {
            SOLO.remove(p.getUUID());
            ACTIVE.put(p.getUUID(),moment);
            p.setAttached(POSE,new Pose(pair.name(),p==a?b.getId():a.getId(),p==a?0:1,a.level().getGameTime(),pair.duration));
        }
        Social.activity(a,b,pair==Pair.DANCE?"dance":pair==Pair.FIVE?"high_five":"gesture");
        for(var p:List.of(a,b))Social.notify(p,pair.label+"  ·  Sneak to stop");
        return null;
    }
    public static void stop(ServerPlayer p) {
        Moment m=ACTIVE.get(p.getUUID());
        if(m!=null)finish(p.level().getServer(),m);
        if(SOLO.remove(p.getUUID())!=null)p.removeAttached(POSE);
    }
    public static boolean validSeat(SeatEntity seat) {
        for(var m:RUNNING)if(m.seat==seat)return true;
        return false;
    }
    private static Vec3 back(ServerPlayer p) {
        double heading=Math.toRadians(p.getYRot());
        return p.position().add(.42*Math.sin(heading)+.12*Math.cos(heading),1.12,
            -.42*Math.cos(heading)+.12*Math.sin(heading));
    }
    private static boolean clear(ServerPlayer p,Vec3 pos) {
        var volume=new AABB(pos.x-.31,pos.y,pos.z-.31,pos.x+.31,pos.y+1.79,pos.z+.31);
        return p.level().getWorldBorder().isWithinBounds(volume) && p.level().noCollision(volume)
            && !p.isInWater() && !p.getAbilities().flying && !p.isFallFlying() && !p.isPassenger();
    }
    private static void finish(MinecraftServer server,Moment m) {
        if(!RUNNING.remove(m))return;
        for(UUID id:List.of(m.first,m.second)) {
            ACTIVE.remove(id);
            var player=server.getPlayerList().getPlayer(id);
            if(player!=null) {
                player.removeAttached(POSE);
                if(m.seat!=null && player.getVehicle()==m.seat)player.stopRiding();
            }
        }
        if(m.seat!=null && !m.seat.isRemoved())m.seat.discard();
    }
    private static void tick(MinecraftServer server) {
        int now=server.getTickCount();
        SOLO.entrySet().removeIf(e -> {
            var p=server.getPlayerList().getPlayer(e.getKey());
            if(p!=null && !p.isRemoved() && !p.isShiftKeyDown() && p.isAlive() && e.getValue()-now>0)return false;
            if(p!=null)p.removeAttached(POSE);
            return true;
        });
        if(RUNNING.isEmpty())return;
        for(Moment m:List.copyOf(RUNNING)) {
            var a=server.getPlayerList().getPlayer(m.first);
            var b=server.getPlayerList().getPlayer(m.second);
            if(a==null || b==null || !ready(a) || !ready(b) || m.until-now<=0 || !Social.near(a,b,m.pair.range+.4)
                || !pose(a).active() || !pose(b).active() || a.isPassenger() || (m.seat==null && b.isPassenger())) {
                finish(server,m);continue;
            }
            if(m.seat!=null) {
                var pos=back(a);
                if(m.seat.isRemoved() || b.getVehicle()!=m.seat || a.fallDistance>1.5 || !clear(a,pos)) {
                    finish(server,m);continue;
                }
                m.seat.setPos(pos);m.seat.setYRot(a.getYRot());m.seat.positionRider(b);
            }
            int age=m.pair.duration-(m.until-now);
            if(age==14 || (age>14 && age%44==0 && m.pair==Pair.DANCE)) {
                Vec3 point=a.position().add(b.position()).scale(.5).add(0,1.88,0);
                ca.defnotean.pastelpetal.gameplay.Celebration.pair(a,b).sendParticles(m.pair==Pair.HUG?ParticleTypes.HEART:ParticleTypes.END_ROD,
                    point.x,point.y,point.z,5,.24,.14,.24,.015);
            }
        }
    }
}
