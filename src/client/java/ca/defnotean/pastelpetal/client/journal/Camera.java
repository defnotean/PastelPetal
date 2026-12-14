package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.journal.PetalSounds;
import ca.defnotean.pastelpetal.photo.Prints;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.minecraft.client.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.saveddata.maps.MapId;

/** Input only. No network message can start a capture. */
public final class Camera {
    private Camera() {}
    static int theme;
    static boolean contrast,silent;
    static int mode=0,delay=0,pose=0;
    private static KeyMapping camera;
    static String cancelHint() {
        return camera==null || camera.isUnbound() ? "Open a menu to cancel" : camera.getTranslatedKeyMessage().getString()+" to cancel";
    }
    private static Shot shot;
    public static int magnification(){
        var mc=Minecraft.getInstance();
        if(mc==null || mc.gui==null || mc.level==null)return 1;
        if(mc.gui.screen() instanceof ViewfinderScreen finder)return finder.magnification();
        if(shot!=null && shot.world==mc.level && mc.gui.screen()==null && shot.remaining<=16)return shot.zoom;
        return 1;
    }
    private static final Map<Integer,Long> REQUEST=new HashMap<>();
    public static void preferences(ca.defnotean.pastelpetal.journal.Comfort.Preferences prefs) {
        theme=prefs.theme();
        contrast=prefs.contrast();
        silent=prefs.silent();
    }
    public static void register(KeyMapping.Category category) {
        camera=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.pastelpetal.camera",InputConstants.Type.KEYBOARD,Shortcuts.cameraDefault(),category));
        // Pointed-at creatures can have a label even with the HUD hidden. Only touch the current frame.
        LevelExtractionEvents.END_EXTRACTION.register(ctx->{
            if(shot==null && !(Minecraft.getInstance().gui.screen() instanceof ViewfinderScreen))return;
            for(var state:ctx.levelState().entityRenderStates){
                state.nameTag=null;
                state.scoreText=null;
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while(camera.consumeClick()) {
                if(shot!=null){shot.restore(mc);shot=null;}
                else if(mc.player!=null && mc.gui.screen()==null && mc.getConnection()!=null) open(mc);
            }
            if(shot!=null)shot.tick(mc);
        });
        ClientPlayNetworking.registerGlobalReceiver(Prints.Result.TYPE,(result,ctx)->{
            var mc=ctx.client();
            if(mc.gui.screen() instanceof CameraScreen screen)screen.message(result.message());
            else if(mc.player!=null)mc.gui.hud.setOverlayMessage(Component.literal(result.message()),false);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h,mc)->{
            if(shot!=null)shot.restore(mc);
            if(mc.gui.screen() instanceof ViewfinderScreen finder)finder.restore(true);
            shot=null;
            REQUEST.clear();theme=0;contrast=false;silent=false;
        });
    }
    public static void request(BlockPos pos,int slot,MapId id,ClientLevel level) {
        long tick=level.getGameTime();
        Long previous=REQUEST.get(id.id());
        if(previous!=null && tick>=previous && tick-previous<60)return;
        if(!ClientPlayNetworking.canSend(Prints.Frame.TYPE))return;
        if(REQUEST.size()>=512)REQUEST.clear();
        REQUEST.put(id.id(),tick);
        ClientPlayNetworking.send(new Prints.Frame(pos,slot));
    }
    static void open(Minecraft mc) {
        if(mc.player!=null && mc.level!=null && shot==null)mc.gui.setScreen(new CameraScreen(null));
    }
    static CameraType lens(){
        return switch(mode) {
            case 1 -> CameraType.THIRD_PERSON_FRONT;
            case 2 -> CameraType.THIRD_PERSON_BACK;
            default -> CameraType.FIRST_PERSON;
        };
    }
    static void cycleTimer(){delay=switch(delay){case 0->3;case 3->5;case 5->10;default->0;};}
    static void cyclePose(){
        pose=(pose+1)%Prints.POSES.size();
        if(mode==0)mode=1;
    }
    static void shoot(Minecraft mc) {
        if(mc.player==null || mc.level==null || shot!=null || !mc.player.isAlive())return;
        int walk=-1,zoom=1;
        if(mc.gui.screen() instanceof ViewfinderScreen finder){
            walk=finder.walkIndex();
            zoom=finder.magnification();
            finder.restore(false);
        }else if(!(mc.gui.screen() instanceof CameraScreen))return;
        shot=new Shot(mc,walk,zoom);
        mc.gui.setScreen(null);
    }
    static void sound(Minecraft mc,String cue) {
        if(!silent)mc.getSoundManager().play(SimpleSoundInstance.forUI(PetalSounds.get(cue),1f,.68f));
    }
    private static final class Shot {
        private final CameraType old;
        private final ClientLevel world;
        private final boolean hidden;
        private int remaining,waiting;
        private boolean dispatched;
        private final int walk,zoom;
        Shot(Minecraft mc,int walk,int zoom) {
            this.walk=walk;
            this.zoom=zoom;
            old=mc.options.getCameraType();
            hidden=mc.gui.hud.isHidden();
            world=mc.level;
            remaining=walk>=0 && delay==0?4:16+delay*20;
            mc.options.setCameraType(walk>=0?CameraType.FIRST_PERSON:lens());
        }
        void restore(Minecraft mc) {
            mc.options.setCameraType(old);
            if(mc.gui.hud.isHidden()!=hidden)mc.gui.hud.toggle();
        }
        void tick(Minecraft mc) {
            if(mc.level!=world || mc.player==null || !mc.player.isAlive() || mc.gui.screen()!=null || waiting>100) {
                restore(mc);shot=null;return;
            }
            if(dispatched){waiting++;return;}
            if(walk<0 && remaining==16 && pose!=0 && mode!=0 && ClientPlayNetworking.canSend(Prints.Pose.TYPE))
                ClientPlayNetworking.send(new Prints.Pose(pose));
            if(remaining>16 && (remaining-16)%20==0) {
                mc.gui.hud.setOverlayMessage(Component.literal("Photo in "+((remaining-16)/20)+"  ·  "+cancelHint()),false);
                sound(mc,"camera_timer");
            }
            if(remaining<=7 && !mc.gui.hud.isHidden())mc.gui.hud.toggle();
            if(--remaining>0)return;
            dispatched=true;
            sound(mc,"shutter");
            try {
                var subject=walk>=0?NatureWalk.focus(mc):null;
                Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(),image -> {
                    Film film=null;
                    try(image) {
                        film=Film.crop(image);
                        film.portrait=subject;
                        film.walkIndex=subject==null?walk:subject.ordinal();
                    }
                    catch(RuntimeException failure){ca.defnotean.pastelpetal.PastelPetalMod.LOGGER.warn("Failed to crop the game view",failure);}
                    Film ready=film;
                    mc.execute(()->finish(mc,ready));
                });
            } catch(RuntimeException failure) {
                ca.defnotean.pastelpetal.PastelPetalMod.LOGGER.warn("Could not read game view",failure);
                finish(mc,null);
            }
        }
        void finish(Minecraft mc,Film film) {
            if(shot!=this)return;
            restore(mc);shot=null;
            if(mc.level!=world || mc.player==null || !mc.player.isAlive() || mc.gui.screen()!=null)return;
            CameraScreen screen=new CameraScreen(film);
            mc.gui.setScreen(screen);
            if(film==null)screen.message("Could not take that photo");
        }
    }
}
