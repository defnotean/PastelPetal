package ca.defnotean.pastelpetal.gameplay;

import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;

public final class EventPreview {
    private static CozyWorldEventManager.EventBeacon target;
    @SuppressWarnings("unchecked")
    public static void face(ServerPlayer player) {
        try {
            var field=CozyWorldEventManager.class.getDeclaredField("ACTIVE_BEACONS");
            field.setAccessible(true);
            var beacons=(List<CozyWorldEventManager.EventBeacon>)field.get(null);
            target=beacons.stream().filter(b->b.targetPlayerUuid().equals(player.getUUID()))
                .findFirst().orElseThrow(()->new AssertionError("No light within five seconds"));
            var delta=target.pos().subtract(player.position());
            float yaw=(float)Math.toDegrees(Math.atan2(-delta.x,delta.z));
            player.teleportTo(player.level(),player.getX(),player.getY(),player.getZ(),Set.of(),yaw,6f,false);
        } catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }
    public static void catchLight(ServerPlayer p) {
        var pos=target.pos();
        p.teleportTo(p.level(),pos.x,pos.y,pos.z,Set.of(),p.getYRot(),p.getXRot(),false);
    }
}
