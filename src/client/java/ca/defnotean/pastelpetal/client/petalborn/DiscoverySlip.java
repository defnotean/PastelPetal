package ca.defnotean.pastelpetal.client.petalborn;

import ca.defnotean.pastelpetal.client.studio.Settings;
import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.petalborn.*;
import ca.defnotean.pastelpetal.studio.Workshop;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

/** Small, temporary progress receipt. A gift's action-bar hint can never erase it. */
final class DiscoverySlip {
    private static final List<Identifier> SEALS=Origin.ALL.stream()
        .map(o->Workshop.id("textures/gui/journal/"+o.seal()+".png")).toList();
    private static final int DURATION=75;
    private static Spirit.Milestone current,waiting;
    private static int remaining;
    private DiscoverySlip() {}
    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(Spirit.Milestone.TYPE,(notice,context)->{
            if(Origin.at(notice.path())==null || notice.stage()<0 || notice.stage()>5 || quiet())return;
            // Two chapters can be found during a single swim. Show the resulting stage only.
            if(current!=null && current.path()!=notice.path() && remaining>0){
                waiting=notice;
                return;
            }
            current=notice;
            remaining=DURATION;
        });
        ClientPlayConnectionEvents.DISCONNECT.register((conn,mc)->clear());
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(current==null)return;
            if(quiet() || mc.level==null){clear();return;}
            if(mc.gui.screen()!=null || mc.isPaused())return;
            if(--remaining<=0){current=waiting;waiting=null;remaining=DURATION;}
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,Workshop.id("origin_growth"),DiscoverySlip::draw);
    }
    private static boolean quiet(){return Settings.volume(Comfort.Option.CELEBRATIONS)<=0;}
    private static void clear(){current=waiting=null;remaining=0;}
    private static void draw(GuiGraphicsExtractor g){
        var mc=Minecraft.getInstance();
        if(current==null || remaining<=0){PocketGuide.draw(g,SEALS);return;}
        if(mc.player==null || mc.player.isSpectator() || mc.gui.screen()!=null
            || mc.getDebugOverlay().showDebugScreen() || g.guiHeight()<130 || g.guiWidth()<245)return;
        var o=Origin.at(current.path());
        int stage=current.stage();
        var font=mc.font;
        String label=stage==0?"Hidden path found":Origin.STAGES.get(stage-1)+"  "+stage+" / 5";
        int w=Math.max(font.width(label),font.width(o.title))+37;
        int x=7,y=7;
        if(!Settings.preferences.simple())y-=Math.max(0,4-Math.min(DURATION-remaining,remaining));
        int tint=Traits.color(Traits.preset(o,false),0);
        g.fill(x,y+2,x+w,y+27,0xcf241a30);
        g.fill(x+2,y,x+w-2,y+2,0xcf241a30);
        g.fill(x+2,y+27,x+w-2,y+29,0xcf241a30);
        g.fill(x+1,y+4,x+2,y+25,tint);
        g.blit(GuiPipeline.TEXTURED,SEALS.get(o.ordinal()),x+4,y+4,0,0,21,21,21,21);
        g.text(font,o.title,x+28,y+5,0xfffffbec,false);
        g.text(font,label,x+28,y+16,0xffffd59a,false);
        if(stage>0){
            int len=(w-8)/5;
            for(int i=0;i<5;i++)g.fill(x+4+i*len,y+27,x+2+(i+1)*len,y+28,i<stage?tint:0xff785b71);
        }
    }
}
