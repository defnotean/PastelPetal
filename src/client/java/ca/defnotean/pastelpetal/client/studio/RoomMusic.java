package ca.defnotean.pastelpetal.client.studio;

import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.journal.PetalSounds;
import ca.defnotean.pastelpetal.studio.*;
import ca.defnotean.pastelpetal.petalborn.WishingPool;
import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientBlockEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** At most one local soundtrack at a time, even in a room full of players winding up boxes. */
public final class RoomMusic {
    private static final Map<FurnitureEntity,Player> MEDIA=new IdentityHashMap<>();
    private static final int[] SEMITONES={0,2,4,5,7,9,11,12};
    private static final RandomSource RANDOM=RandomSource.create();
    private static Player current;
    private static final class Player {
        final FurnitureEntity entity;
        long started=Long.MIN_VALUE, last=Long.MIN_VALUE;
        SimpleSoundInstance playing;
        Player(FurnitureEntity entity){this.entity=entity;}
        void stop(Minecraft mc) {
            if(playing!=null)mc.getSoundManager().stop(playing);
            playing=null;
            if(current==this)current=null;
        }
        void play(Minecraft mc,String key,float pitch,float volume) {
            if(playing!=null && !key.equals("ivory"))mc.getSoundManager().stop(playing);
            playing=new SimpleSoundInstance(PetalSounds.get(key),SoundSource.RECORDS,volume,pitch,RANDOM,entity.getBlockPos());
            mc.getSoundManager().play(playing);
        }
        void tick(Minecraft mc,long now,float volume) {
            if(entity.started()!=started) {
                stop(mc);
                last=-1;
                started=entity.started();
            }
            int selection=entity.selection();
            boolean movie=entity.piece().kind().equals("movie");
            long elapsed=now-started;
            boolean pool=entity.piece().kind().equals("wishes");
            if(pool)volume=Settings.volume(Comfort.Option.MAGIC)*.48f;
            int limit=pool?256:movie?Cinema.FILMS.size():MusicBox.CUSTOM+1;
            if(elapsed<0 || selection<0 || selection>=limit ||
                elapsed>=(pool?4*WishingPool.BEAT:movie?Cinema.DURATION:MusicBox.duration(selection,entity.melody())) ||
                volume<=0 || entity.isRemoved() || entity.getLevel()!=mc.level ||
                Vec3.atCenterOf(entity.getBlockPos()).distanceToSqr(mc.player.position())>144) {
                stop(mc);
                return;
            }
            if(last>=elapsed)return;
            if(current!=null && current!=this)return;
            if(pool) {
                int slot=(int)(elapsed/WishingPool.BEAT);
                if(elapsed%WishingPool.BEAT<3 && (last<0 || last/WishingPool.BEAT!=slot)) {
                    current=this;
                    int note=switch(WishingPool.wish(selection,slot)){case 1->2;case 2->4;case 3->5;default->0;};
                    play(mc,"gem_note",pitch(note),volume);
                }
            } else if(!movie && selection==MusicBox.CUSTOM) {
                int index=(int)(elapsed/8);
                String melody=entity.melody();
                if(index<melody.length() && (last<0 || last/8!=index)){
                    int note=MusicBox.KEYS.indexOf(melody.charAt(index));
                    if(note>=0 && note<8) {
                        current=this;
                        play(mc,"ivory",pitch(note),volume);
                    }
                }
            } else if(last<0 && elapsed<=20) {
                current=this;
                play(mc,movie?"overture_"+selection:MusicBox.TRACKS.get(selection),1f,volume);
            }
            last=elapsed;
        }
    }
    private RoomMusic(){}
    private static float pitch(int note){return (float)Math.pow(2,SEMITONES[note]/12.0);}
    public static void testNote(Minecraft mc,int note) {
        float volume=Settings.volume(Comfort.Option.MUSIC);
        if(note>=0 && note<8 && volume>0)
            mc.getSoundManager().play(new SimpleSoundInstance(PetalSounds.get("ivory").value().location(),SoundSource.RECORDS,volume,pitch(note),RANDOM,false,0,net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE,0,0,0,true));
    }
    public static void register() {
        ClientBlockEntityEvents.BLOCK_ENTITY_LOAD.register((entity,level)->{
            if(entity instanceof FurnitureEntity f && f.piece().player())MEDIA.put(f,new Player(f));
        });
        ClientBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((entity,level)->{
            if(entity instanceof FurnitureEntity f) {
                Player old=MEDIA.remove(f);
                if(old!=null)old.stop(Minecraft.getInstance());
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->{
            if(current!=null)current.stop(mc);
            MEDIA.clear();
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(mc.level==null || mc.player==null || mc.isPaused() || MEDIA.isEmpty())return;
            float volume=Settings.volume(Comfort.Option.MUSIC);
            long t=mc.level.getGameTime();
            for(var player:MEDIA.values())if(player==current || player.entity.selection()>=0)
                player.tick(mc,t,volume);
        });
    }
}
