package ca.defnotean.pastelpetal.client.petalborn;

import ca.defnotean.pastelpetal.client.studio.Settings;
import ca.defnotean.pastelpetal.petalborn.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.player.Player;
import static ca.defnotean.pastelpetal.client.petalborn.Sculpt.*;

/** A sleeping cat and a leaping fox. Kept separate from the shared player model and its clothing. */
public final class WildShape {
    private static final WildShape[] SETS=new WildShape[32];
    private final Shape body, head, ears, paw, brush, tip, lashes, gaze, flame, sleeper;
    private final boolean cat;
    private final int color;
    private static WildShape get(int palette,boolean cat){
        int i=(palette&15)+(cat?16:0);
        if(SETS[i]==null)SETS[i]=new WildShape(palette&15,cat);
        return SETS[i];
    }
    private WildShape(int palette,boolean cat){
        this.cat=cat;
        color=palette;
        int style=Traits.Slot.COLOR.with(0,palette);
        int main=Traits.color(style,0),deep=Traits.color(style,-1),light=Traits.color(style,1);
        int pale=blend(main,WHITE,.54f),white=blend(light,WHITE,.68f);
        int sock=cat?deep:blend(INK,deep,.38f);
        var fur=new Sculpt();
        fur.box(main,0,0,0,cat?8.3f:7.1f,cat?6.9f:6.45f,11.8f);
        fur.box(pale,0,2,-1,6.3f,3.32f,8.7f);
        fur.box(white,0,.61f,-4.86f,7.52f,6.1f,3.2f);
        fur.box(white,0,2.13f,-5.72f,4.84f,4.92f,2.21f);
        fur.box(deep,0,-1,-4.45f,7.74f,1.32f,1.55f);
        fur.bead(GOLD,0,.4f,-6.72f,1.84f).bead(white,-.32f,.15f,-7.58f,.53f);
        if(cat)for(int k=-1;k<2;k++)fur.box(deep,0,-2.72f,k*2.9f+1,6.1f,1.6f,1.34f);
        body=fur.bake();
        var face=new Sculpt();
        face.box(main,0,0,0,9,7.44f,7.4f);
        face.box(pale,0,-3.43f,-.35f,6.97f,.84f,6.4f);
        for(int s:new int[]{-1,1}){
            face.box(white,s*3.4f,1.94f,-2.76f,3,2.99f,2.41f);
            face.box(pale,s*4.42f,1.33f,-1.76f,1.9f,1.98f,2.7f);
            face.box(main,s*4.56f,.24f,-1.72f,1.18f,1.36f,2.71f);
            face.box(ROSE,s*3.16f,1.68f,-3.98f,1.35f,.57f,.23f);
            if(cat){
                face.box(white,s*4,1.78f,-4.15f,3.15f,.177f,.18f);
                face.box(white,s*4.17f,2.43f,-4.16f,2.33f,.17f,.18f);
            }else{
                face.box(deep,s*3.33f,-1.83f,-3.77f,1.27f,.76f,.28f);
                face.box(white,s*2.6f,-1.25f,-3.78f,1.06f,.62f,.24f);
            }
        }
        face.box(white,0,2.14f,-3.61f,4.26f,2.99f,cat?2.41f:3.87f);
        float nose=cat?-4.88f:-5.6f;
        face.box(cat?ROSE:INK,0,1.39f,nose,1.51f,.97f,.74f);
        face.box(INK,0,2.03f,nose,.24f,.58f,.27f);
        face.box(INK,0,2.35f,nose,.93f,.2f,.23f);
        face.glow(true).star(light,0,-2.03f,-3.82f,1.8f);
        head=face.bake();
        var ear=new Sculpt();
        ear.box(main,0,-.91f,0,3.92f,2.62f,2.72f);
        ear.box(main,0,-2.57f,0,2.68f,1.52f,2.24f);
        ear.box(sock,0,-3.37f,0,1.51f,1.24f,2.33f);
        ear.box(ROSE,0,-1.1f,-1.42f,2.27f,2.24f,.24f);
        ear.box(pale,0,-2.45f,-1.15f,1.17f,1.1f,.21f);
        ears=ear.bake();
        var feet=new Sculpt();
        feet.box(main,0,.94f,0,2.59f,2.92f,2.85f);
        feet.box(sock,0,2.99f,0,2.07f,2.65f,2.19f);
        feet.box(cat?white:sock,0,4.43f,-.51f,2.33f,1.36f,3.13f);
        feet.box(cat?pale:deep,0,4.77f,-1.82f,2.36f,.72f,.65f);
        paw=feet.bake();
        float w=cat?2.21f:3.9f;
        brush=new Sculpt().box(main,0,0,1.49f,w,w,3.51f)
            .box(pale,0,w*.41f,1.53f,w*.78f,w*.27f,3.38f).bake();
        tip=new Sculpt().box(cat?deep:white,0,0,1.1f,w*.85f,w*.86f,2.63f)
            .box(cat?deep:light,0,0,2.98f,w*.58f,w*.59f,1.78f).bake();
        var open=new Sculpt();
        var closed=new Sculpt();
        for(int s:new int[]{-1,1}){
            open.box(INK,s*2.49f,.14f,-3.82f,1.24f,1.87f,.31f);
            open.box(deep,s*2.49f,.75f,-4.01f,.92f,.43f,.13f);
            open.bead(WHITE,s*2.64f,-.22f,-3.98f,.53f);
            closed.box(INK,s*2.48f,.4f,-3.91f,1.67f,.4f,.23f);
            closed.bead(INK,s*3.37f,.12f,-3.97f,.39f);
        }
        gaze=open.bake();lashes=closed.bake();
        flame=new Sculpt().glow(true).box(main,0,0,0,1.91f,2.14f,1.91f)
            .box(light,0,.23f,0,1.22f,1.62f,2.13f)
            .box(light,0,.42f,0,2.15f,1.06f,1.01f)
            .box(main,.24f,-1.44f,0,1.05f,1.43f,1.16f)
            .bead(light,-.21f,-2.51f,.12f,.8f).bake();
        sleeper=new Sculpt().glow(true).star(light,0,0,0,1.86f).bake();
    }

    /** A false result leaves the vanilla renderer completely in charge. */
    public static boolean replace(AvatarRenderState state,PoseStack pose,SubmitNodeCollector out){
        if(state.isInvisible || state.isSpectator || state.isFallFlying)return false;
        var level=Minecraft.getInstance().level;
        if(level==null || !(level.getEntity(state.id) instanceof Player player) || player.isSleeping() || player.isPassenger())return false;
        long look=OriginLayer.look(state,player);
        boolean cat=Spirit.has(look,Spirit.CURL);
        if(!cat && !Spirit.has(look,Spirit.FOX))return false;
        var model=get(Traits.Slot.COLOR.index(Spirit.traits(look)),cat);
        boolean still=Settings.preferences.simple();
        float time=still?0:state.ageInTicks;
        float stride=still?0:Math.min(1,state.walkAnimationSpeed*1.31f);
        float gait=state.walkAnimationPos*.75f;
        pose.pushPose();
        pose.rotateDegrees(Axis.YP,180-state.bodyRot);
        float scale=state.scale*(cat?.86f:.96f);
        pose.scale(-scale,-scale,scale);
        boolean leap=!still && !cat && !player.onGround() && !state.isInWater;
        boolean crest=Spirit.stage(look)>=5 && (Spirit.traits(look)&32767)!=0;
        model.draw(pose,out,state.lightCoords,state.outlineColor,time,stride,gait,leap,
            state.yRot,state.xRot,Spirit.has(look,Spirit.FORM),crest);
        pose.popPose();
        return true;
    }
    static void echo(PoseStack pose,SubmitNodeCollector out,int palette,float time,float gait,float scale){
        pose.pushPose();
        pose.scale(-scale,-scale,scale);
        get(palette,false).draw(pose,out,LIT,0,time,.67f,gait,false,0,0,false,false);
        pose.popPose();
    }

    private void draw(PoseStack pose,SubmitNodeCollector out,int light,int edge,float time,float walk,float gait,
                      boolean leap,float yaw,float pitch,boolean radiant,boolean crown){
        float breath=sine(time*.119)*.168f;
        float bounce=Math.abs(sine(gait))*walk*.86f;
        float height=cat?-3.66f-breath:-7.04f-bounce-breath*.57f;
        if(leap)height-=.74f;
        pose.pushPose();
        move(pose,0,height,cat?.47f:0);
        pose.rotate(Axis.XP,leap?-.16f:cat?0:walk*.061f*sine(gait*2));
        if(cat)pose.rotate(Axis.YP,.66f);
        body.draw(pose,out,light,edge);
        for(int s:new int[]{-1,1}){
            for(int front:new int[]{-1,1}){
                pose.pushPose();
                move(pose,2.17f*s,cat?.96f:1.88f,3.71f*front);
                float reach=leap?.98f:walk*.93f*sine(gait+front*s*1.571);
                pose.rotate(Axis.XP,cat?-1.36f:leap?reach*front:reach);
                if(cat)pose.rotate(Axis.YP,-.4f);
                paw.draw(pose,out,light,edge);
                pose.popPose();
            }
        }
        pose.pushPose();
        move(pose,cat?3.1f:0,cat?-.27f:-3.75f-breath,-5.18f);
        pose.rotate(Axis.YP,cat?-1.03f:Math.clamp(yaw*.0137f,-.81f,.81f));
        pose.rotate(Axis.XP,cat?.16f:Math.clamp(pitch*.0107f,-.54f,.64f));
        pose.rotate(Axis.ZP,cat?.14f:(1-walk)*.095f*sine(time*.053));
        head.draw(pose,out,light,edge);
        (cat || time%83>79?lashes:gaze).draw(pose,out,light,edge);
        for(int s:new int[]{-1,1}){
            pose.pushPose();
            move(pose,s*3.25f,-3.09f,.2f);
            float flick=(float)Math.pow(Math.max(0,sine(time*.119+s*3.51)),18);
            pose.rotate(Axis.ZP,s*((cat?.42f:.17f)+flick*.4f));
            pose.rotate(Axis.XP,leap?-.53f:walk*-.21f);
            ears.draw(pose,out,light,edge);
            pose.popPose();
        }
        if(crown){
            pose.pushPose();
            move(pose,0,-8.32f+breath,-.34f);
            size(pose,1.53f);
            sleeper.draw(pose,out,LIT,0);
            pose.popPose();
        }
        pose.popPose();
        int fan=cat?0:radiant?2:1;
        for(int i=-fan;i<=fan;i++){
            pose.pushPose();
            move(pose,cat?1.54f:1.07f*i,cat?1.61f:-.26f,5.27f);
            pose.rotate(Axis.YP,cat?.76f:.47f*i+.15f*sine(time*.13));
            pose.rotate(Axis.XP,cat?.04f:leap?.1f:.45f-.11f*Math.abs(i)+.09f*sine(time*.183+i));
            if(i!=0)size(pose,.89f);
            for(int j=0;j<(cat?6:3);j++){
                if(cat)pose.rotate(Axis.YP,(j<3?.52f:.29f)+.037f*sine(time*.071+j*.5));
                else pose.rotate(Axis.XP,.082f+.105f*sine(time*.161-.71*j+i));
                brush.draw(pose,out,light,edge);
                move(pose,0,0,2.98f);
            }
            if(cat)pose.rotate(Axis.YP,.61f);
            tip.draw(pose,out,light,edge);
            pose.popPose();
        }
        for(int i=0;i<(cat?2:radiant?5:3);i++){
            pose.pushPose();
            float a=time*.051f+i*6.28318f/(radiant?5:3);
            if(cat){
                float t=((time+31*i)%62)/62;
                move(pose,7+2.3f*sine(t*2.6),-8-t*5,-7);
                size(pose,.52f+.65f*sine(t*Math.PI));
            }else{
                move(pose,(float)Math.cos(a)*9,-7+1.1f*sine(a*2),sine(a)*8);
                pose.rotate(Axis.YP,a);
                size(pose,.78f+.1f*sine(a*5));
            }
            (cat?sleeper:flame).draw(pose,out,LIT,0);
            pose.popPose();
        }
        pose.popPose();
    }
}
