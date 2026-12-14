package ca.defnotean.pastelpetal.client.petalborn;

import ca.defnotean.pastelpetal.client.studio.Settings;
import ca.defnotean.pastelpetal.petalborn.*;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Optional, owner-only field note. Timers follow world ticks and freeze with the game. */
final class PocketGuide {
    private PocketGuide(){}
    private static KeyMapping gift;
    static Spirit.Guide guide;
    static void register(KeyMapping binding){
        gift=binding;
        ClientPlayNetworking.registerGlobalReceiver(Spirit.Guide.TYPE,(state,context)->{
            boolean valid=Origin.at(state.path())!=null && state.chapter()>=0 && state.chapter()<=5
                && state.mode()>0 && state.mode()<=3;
            guide=valid?state:null;
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h,mc)->guide=null);
    }
    private static String action(Origin o,boolean alt,long look){
        return switch(o){
            case FAIRY -> alt?"Wildflower":"Flutter";
            case FELINE -> alt?"Moon song":Spirit.has(look,Spirit.CURL)?"Stretch":"Curl up";
            case SIREN -> alt?"Current":"Ripple song";
            case SPRITE -> alt?"Tend plant":"Mushrooms";
            case CELESTIAL -> alt?"Wish":"Trace sky";
            case DREAM -> alt?"Dream":"Butterfly";
            case SUGAR -> alt?"Enchant":"Kitchen";
            case KITSUNE -> alt?"Doubles":Spirit.has(look,Spirit.FOX)?"Return / pounce":"Fox form";
            case HONEY -> alt?"Honey":"Bee / pollen";
            case CRYSTAL -> alt?"Cut glass":"Gem chime";
            case CLOUD -> alt?"Weather":"Cloud step";
            case WITCH -> alt?"Bless plant":"Herb basket";
            case HUMAN -> alt?"Sew":"Workbench";
            case MOTH -> alt?"Light trail":"Trailhead";
            case OTTER -> alt?"Skip stone":"Slide / dive";
            case STAG -> alt?"Aurora":"Bound";
        };
    }
    static String goal(Origin o,int chapter){
        if(chapter<=0 || chapter>5)return "";
        if(chapter==5)return "Frame  ·  "+Epilogue.of(o).frame();
        return o.leaves.get(chapter-1).summary();
    }
    static String timer(long until,long now){
        if(until<=now || until-now>48000)return "";
        return Math.ceilDiv(until-now,20L)+"s";
    }
    private static String fit(Font font,String text,int width){
        if(font.width(text)<=width)return text;
        return font.plainSubstrByWidth(text,Math.max(0,width-font.width("...")))+"...";
    }
    private static void line(GuiGraphicsExtractor g,Font font,int x,int y,int right,String key,String action,
                             String clock,int ink){
        int space=right-x;
        String label=fit(font,key,Math.min(64,space/2));
        int end=x+font.width(label);
        g.text(font,label,x,y,ink,false);
        boolean slow=!clock.isEmpty();
        if(slow){
            int at=right-font.width(clock);
            g.text(font,clock,at,y,0xffffda86,false);
            right=at-4;
        }
        g.text(font,fit(font,action,right-end-5),end+5,y,slow?0xffdfcbd7:0xfffff9ec,false);
    }
    static void draw(GuiGraphicsExtractor g,List<Identifier> seals){
        var mc=Minecraft.getInstance();
        if(guide==null || mc.player==null || mc.level==null || mc.player.isSleeping() || mc.player.isSpectator()
            || mc.gui.screen()!=null || mc.gui.hud.isHidden() || mc.getDebugOverlay().showDebugScreen()
            || g.guiWidth()<280 || g.guiHeight()<156)return;
        long look=Spirit.of(mc.player);
        Origin o=Spirit.origin(look);
        if(o==null || o.ordinal()!=guide.path())return;
        boolean keys=(guide.mode()&1)!=0;
        String note=(guide.mode()&2)==0?"":goal(o,guide.chapter());
        boolean clue=!note.isEmpty();
        if(!clue && !keys)return;
        var font=mc.font;
        long now=mc.level.getGameTime();
        String key=gift.isUnbound()?"Gift 1":gift.getTranslatedKeyMessage().getString();
        String sneak=gift.isUnbound()?"Gift 2":Component.translatable("key.sneak").getString()+" + "+key;
        String first=action(o,false,look),second=action(o,true,look);
        String one=timer(guide.gift(),now),two=timer(guide.extra(),now);
        int label=keys?Math.max(font.width(key)+font.width(first),font.width(sneak)+font.width(second))+31:0;
        int w=Math.min(g.guiWidth()/2-8,Math.max(label,font.width(note))+36);
        int h=(keys?29:0)+(clue?keys?14:20:0);
        int x=7,y=7,edge=x+w-6,left=x+28;
        int shade=Settings.preferences.contrast()?0xff18101e:0xd9251a30;
        int color=Traits.color(Spirit.traits(look),0),light=Traits.color(Spirit.traits(look),1);
        g.fill(x,y+2,x+w,y+h-2,shade);
        g.fill(x+2,y,x+w-2,y+2,shade);
        g.fill(x+2,y+h-2,x+w-2,y+h,shade);
        g.fill(x,y+3,x+2,y+h-3,color);
        int size=keys?20:16;
        g.blit(GuiPipeline.TEXTURED,seals.get(o.ordinal()),x+4,y+(keys?4:2),0,0,size,size,size,size);
        if(keys){
            line(g,font,left,y+5,edge,key,first,one,light);
            line(g,font,left,y+16,edge,sneak,second,two,light);
        }
        if(clue){
            if(keys)g.fill(left,y+27,edge,y+28,0x55786684);
            if(keys)for(int i=0;i<5;i++){
                int bead=x+5+i*4;
                g.fill(bead,y+33,bead+3,y+36,i<Spirit.stage(look)?color:0xff785b71);
            }
            g.text(font,fit(font,note,edge-left),left,y+(keys?31:6),light,false);
        }
    }
}
