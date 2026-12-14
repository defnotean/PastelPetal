package ca.defnotean.pastelpetal.social;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import ca.defnotean.pastelpetal.fashion.*;

public final class MockCircle {
    private static ServerPlayer friend;
    public static ServerPlayer friend() {return friend;}
    public static void join(ServerPlayer p) {
        var level=p.level();
        var server=level.getServer();
        var cookie=CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(),"Luna"),false);
        var connection=new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        friend=new ServerPlayer(server,level,cookie.gameProfile(),cookie.clientInformation());
        server.getPlayerList().placeNewPlayer(connection,friend,cookie);
        friend.setGameMode(GameType.SURVIVAL);
        var at=Vec3.atBottomCenterOf(p.blockPosition());
        p.teleportTo(level,at.x,at.y,at.z,java.util.Set.of(),0f,-8f,false);
        friend.teleportTo(level,at.x+1.15,at.y,at.z,java.util.Set.of(),0f,0f,false);
        friend.setYBodyRot(0);friend.setYHeadRot(0);
        Salon.wear(p,Look.SETS.get(0));
        Salon.wear(friend,Look.SETS.get(4));
        Social.book(friend).frame=2;
        Social.diary(p).collect("frame:1");
        Social.book(p).frame=1;
        String err=Invitations.send(friend,p,"Become friends","Make a new friend in this world.",Social::befriend);
        if(err!=null)throw new AssertionError(err);
    }
    public static void patches(ServerPlayer p,int bits){
        if(!Social.mutual(p,friend))throw new AssertionError("Friendship required");
        var me=ca.defnotean.pastelpetal.gameplay.CozyProfileManager.get(p);
        var them=ca.defnotean.pastelpetal.gameplay.CozyProfileManager.get(friend);
        for(var patch:FriendshipQuilt.PATCHES)if((bits&1<<patch.ordinal())!=0)
            FriendshipQuilt.record(me,them,patch.key,9L*patch.ordinal());
    }
    public static void perform(ServerPlayer p,int index) {
        if(!Social.mutual(p,friend))throw new AssertionError("No consent");
        Gestures.stop(p);
        var pair=Gestures.Pair.values()[index];
        String reason=Gestures.begin(p,friend,pair);
        if(reason!=null)throw new AssertionError(reason);
    }
}
