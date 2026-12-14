package ca.defnotean.pastelpetal.petalborn;

import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.journal.PetalSounds;
import ca.defnotean.pastelpetal.social.Social;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Personal cues stay with their player. Only the dance and placed instruments play at a location. */
final class MagicNotes {
    private MagicNotes() {}
    // Both answering phrases fit the same chord, even when two players pause between turns.
    private static final int[] POND = {0,4,7,9,7,0};
    private static final int[] GEM = {-5,0,4,7};

    static void ritual(ServerPlayer player) {
        play(player,player.position(),"wishing_pool",.52f,1);
    }

    static void gift(ServerPlayer player,Journey journey) {
        long now=journey.now(player);
        if(now<journey.nextNote)return;
        journey.nextNote=now+10;
        play(player,player.position(),"gift_"+journey.origin.id,.42f,1);
    }

    static void turn(ServerPlayer a,ServerPlayer b,Vec3 pad,int beat) {
        String note=beat==5?"pond_close":beat%2==0?"pond_bloom":"pond_answer";
        float pitch=transpose(POND[beat]);
        play(a,pad,note,.66f,pitch);
        play(b,pad,note,.66f,pitch);
    }

    static void ornament(ServerPlayer player,BlockPos spot,int kind) {
        WorldEffects.sound(player.level(),Comfort.Option.MAGIC,spot.getX()+.5,spot.getY()+.5,spot.getZ()+.5,
            PetalSounds.get(kind==5?"pond_close":kind==4?"shimmer":"gem_note"),SoundSource.BLOCKS,.52f,
            kind<4?transpose(GEM[kind]):1);
    }

    private static float transpose(int semitones) {
        return (float)Math.pow(2,semitones/12.0);
    }

    private static void play(ServerPlayer player,Vec3 pos,String key,float volume,float pitch) {
        float gain=Comfort.Option.MAGIC.strength(Social.diary(player).comfort);
        if(gain>0)player.connection.send(new ClientboundSoundPacket(PetalSounds.get(key),SoundSource.PLAYERS,
            pos.x,pos.y,pos.z,volume*gain,pitch,player.getRandom().nextLong()));
    }
}
