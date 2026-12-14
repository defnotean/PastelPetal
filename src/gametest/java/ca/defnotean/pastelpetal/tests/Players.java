package ca.defnotean.pastelpetal.tests;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;

/** A local connected game-test player. The vanilla in-level mock always reports Creative. */
public final class Players {
    private Players() {}
    private static int index;
    private static final java.util.Map<UUID,Connection> channels=new java.util.HashMap<>();
    public static void disconnect(ServerPlayer player) {
        Connection connection=channels.remove(player.getUUID());
        connection.disconnect(Component.literal("Going for tea"));
        connection.handleDisconnection();
    }
    public static ServerPlayer survival(GameTestHelper h) {
        return survival(h,new GameProfile(UUID.randomUUID(),"PetalTest"+(++index)));
    }
    public static ServerPlayer survival(GameTestHelper h,GameProfile profile) {
        return survival(h,profile,channel->{});
    }
    public static ServerPlayer survival(GameTestHelper h,GameProfile profile,
            java.util.function.Consumer<EmbeddedChannel> observe) {
        var level=h.getLevel();
        var server=level.getServer();
        var cookie=CommonListenerCookie.createInitial(profile,false);
        var p=new ServerPlayer(server,level,cookie.gameProfile(),cookie.clientInformation());
        // Like PrepareSpawnTask, load the saved NBT before placing a returning player.
        server.getPlayerList().loadPlayerData(new NameAndId(profile)).ifPresent(tag->
            p.load(TagValueInput.create(ProblemReporter.DISCARDING,level.registryAccess(),tag)));
        var connection=new Connection(PacketFlow.SERVERBOUND);
        observe.accept(new EmbeddedChannel(connection));
        channels.put(p.getUUID(),connection);
        server.getPlayerList().placeNewPlayer(connection,p,cookie);
        p.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        p.setGameMode(GameType.SURVIVAL);
        h.assertFalse(p.isCreative(),"A survival player is required");
        return p;
    }
}
