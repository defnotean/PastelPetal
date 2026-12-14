package ca.defnotean.pastelpetal.client.petalborn;

import ca.defnotean.pastelpetal.client.studio.Settings;
import ca.defnotean.pastelpetal.petalborn.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.player.Player;
import static ca.defnotean.pastelpetal.client.petalborn.Sculpt.*;
import static ca.defnotean.pastelpetal.client.petalborn.Plumage.Part.*;
import static ca.defnotean.pastelpetal.petalborn.Spirit.*;

/** Hinged accessories in the world, the lookbook, the journal and the mirror. */
public final class OriginLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    public OriginLayer(RenderLayerParent<AvatarRenderState,PlayerModel> parent){super(parent);}

    // Only the journal's render state sees the sample. Never change the tracked player.
    private static final RenderStateDataKey<Long> SAMPLE=RenderStateDataKey.create();
    public static void tryOn(AvatarRenderState mirror,long appearance){
        ((FabricRenderState)mirror).setData(SAMPLE,appearance);
    }
    static long look(AvatarRenderState state,Player player){
        Long sample=((FabricRenderState)state).getData(SAMPLE);
        return sample!=null?sample:Spirit.of(player);
    }

    private static int ofSlot(Traits.Slot slot,int style){return slot.index(style);}
    private static boolean still(){return Settings.preferences.simple();}
    @Override public void submit(PoseStack pose,SubmitNodeCollector out,int light,AvatarRenderState st,float a,float b){
        var level=Minecraft.getInstance().level;
        if(level==null || st.isInvisible || st.isSpectator || !(level.getEntity(st.id) instanceof Player player))return;
        long look=look(st,player);
        Origin origin=Spirit.origin(look);
        if(origin==null)return;
        if(Spirit.band(look)!=null)FriendshipBand.draw(pose,out,light,st.outlineColor,getParentModel().rightArm,player,st.skin.model());
        int style=traits(look);
        boolean special=has(look,FORM);
        if(!special && (style&32767)==0)return;
        boolean quiet=still();
        float time=quiet?0:st.ageInTicks;
        float stride=quiet?0:Math.min(1,st.walkAnimationSpeed);
        int edge=st.outlineColor;
        var body=getParentModel();
        int ears=ofSlot(Traits.Slot.EARS,style),antlers=ofSlot(Traits.Slot.ANTLERS,style);
        int wings=ofSlot(Traits.Slot.WINGS,style),marks=ofSlot(Traits.Slot.MARKS,style);
        pose.pushPose();
        body.head.translateAndRotate(pose);
        for(int s=-1;s<2;s+=2){
            if(ears!=0){
                pose.pushPose();
                boolean side=ears==3 || ears==5 || ears==6;
                move(pose,(side?4.03f:2.98f)*s,side?-4.48f:-7.93f,side?.12f:-.82f);
                float flick=quiet?0:(float)Math.pow(Math.max(0,sine(time*.13+s*4)),20);
                pose.rotate(Axis.ZP,s*((side?-.32f:.24f)+.34f*flick));
                pose.rotate(Axis.XP,side?0:-stride*.15f+sine(time*.071)*.047f);
                Plumage.get(EAR,ears,style,s).draw(pose,out,light,edge);
                pose.popPose();
            }
            if(antlers!=0){
                pose.pushPose();
                move(pose,(antlers==1?1.28f:2.24f)*s,-8.29f,1.38f);
                pose.rotate(Axis.ZP,s*(.11f+sine(time*.075)*.025f));
                Plumage.get(ANTLERS,antlers,style,s).draw(pose,out,light,edge);
                pose.popPose();
            }
            if(marks!=0)Plumage.get(MARKS,marks,style,s).draw(pose,out,light,edge);
        }
        if(stage(look)==5){
            pose.pushPose();
            float lift=antlers>1?15.78f:ears==2 || ears==7?14.32f:12.88f;
            move(pose,0,-lift+.56f*sine(time*.08),0);
            pose.rotate(Axis.YP,time*.018f);
            Plumage.get(CROWN,0,style,1).draw(pose,out,LIT,edge);
            pose.popPose();
        }
        pose.popPose();
        pose.pushPose();
        body.body.translateAndRotate(pose);
        if(wings!=0 && !st.isFallFlying){
            boolean spread=has(look,FLY|CAST|CEREMONY);
            float wave=sine(time*(wings==2?.64:spread?.43:.153));
            float angle=quiet?.46f:(spread?.37f:.46f)+wave*(spread?.31f:.17f)+stride*.1f;
            for(int s=-1;s<2;s+=2){
                pose.pushPose();
                move(pose,s*1.91f,4,3.01f);
                pose.rotate(Axis.YP,-s*angle);
                pose.rotate(Axis.ZP,s*(.028f+wave*.063f+stride*.12f));
                if(special)size(pose,1.16f);
                Plumage.get(WING,wings,style,s).draw(pose,out,light,edge);
                pose.popPose();
            }
        }
        int tail=ofSlot(Traits.Slot.TAIL,style);
        if(tail!=0)tail(pose,out,st,style,tail,time,stride,light,edge,special);
        if(special)Mantle.draw(pose,out,st,look,time,stride,light);
        pose.popPose();
    }

    private static void tail(PoseStack pose,SubmitNodeCollector out,AvatarRenderState state,int style,
                             int kind,float time,float stride,int light,int edge,boolean special){
        int count=kind==3?3:kind==7?2:1;
        int joints=switch(kind){case 1->5;case 4,5->4;case 6->1;default->3;};
        float swim=state.swimAmount;
        var base=Plumage.get(TAIL,kind,style,1);
        var end=Plumage.get(TIP,kind,style,1);
        for(int n=0;n<count;n++){
            float side=n-(count-1)*.5f;
            pose.pushPose();
            move(pose,side*1.62f,10.61f,3.19f);
            float yaw=side*(kind==7?.98f:.63f)+.19f*sine(time*.112+n*.3)+.1f*stride*sine(state.walkAnimationPos*.63);
            float lean=switch(kind){
                case 1->1.33f;
                case 2,3->1.78f-.43f*Math.abs(side);
                case 5->.89f;
                case 6->1.13f;
                case 7->.49f;
                default->.85f;
            };
            if(swim>0 && kind!=7)lean+=(.26f-lean)*swim;
            pose.rotate(Axis.YP,yaw);
            pose.rotate(Axis.XP,lean+stride*.16f);
            if(kind==5 && special)size(pose,1.12f+.11f*swim);
            for(int j=0;j<joints;j++){
                float curve=switch(kind){
                    case 1->j<2?-.49f:.69f;
                    case 2,3->.11f;
                    case 5->j==0?-.13f:j==2?.16f:0;
                    default->-.05f;
                };
                float wave=sine(time*(swim>.1?.37:.125)-j*.81+side*.93);
                pose.rotate(Axis.XP,curve+wave*(swim>.1?.22f:.081f));
                pose.rotate(Axis.ZP,(kind==7?.23f:.11f)*wave);
                (j+1<joints?base:end).draw(pose,out,light,edge);
                move(pose,0,3,0);
            }
            pose.popPose();
        }
    }
    /** Never steer a camera, override equipment use or alter locomotion. */
    public static void animate(Player player,PlayerModel m,AvatarRenderState st){
        long look=look(st,player);
        Origin origin=Spirit.origin(look);
        if(origin==null || st.isFallFlying || player.isPassenger() || player.isSleeping() || player.isUsingItem())return;
        boolean quiet=still();
        float t=quiet?0:st.ageInTicks;
        float swim=st.swimAmount;
        if(origin==Origin.SIREN && swim>.01f && st.isInWater){
            float wave=sine(t*.32);
            float kick=-.12f+.51f*sine(t*.32-1.32);
            float spread=.24f+.52f*(1+wave);
            m.body.xRot=lerp(m.body.xRot,.155f*wave,swim);
            m.leftLeg.xRot=lerp(m.leftLeg.xRot,kick,swim);
            m.rightLeg.xRot=lerp(m.rightLeg.xRot,kick,swim);
            m.leftLeg.yRot=m.rightLeg.yRot=0;
            m.leftLeg.zRot=m.rightLeg.zRot=0;
            m.leftArm.xRot=lerp(m.leftArm.xRot,-2.06f-.81f*sine(t*.32+.62),swim);
            m.rightArm.xRot=m.leftArm.xRot;
            m.leftArm.yRot=m.rightArm.yRot=0;
            m.leftArm.zRot=-swim*spread;
            m.rightArm.zRot=swim*spread;
        }else if(origin==Origin.FELINE && has(look,CLIMB)){
            float paw=sine(t*.51);
            m.leftArm.xRot=-2.32f+paw*.55f;
            m.rightArm.xRot=-2.32f-paw*.55f;
            m.leftLeg.xRot=-.35f-.48f*paw;
            m.rightLeg.xRot=-.35f+.48f*paw;
        }else if(has(look,FLY) && !player.onGround() && swim==0 && !st.isInWater){
            float fold=origin==Origin.CLOUD?.89f:origin==Origin.STAG?.47f:1.21f;
            m.leftArm.zRot=-fold+.067f*sine(t*.23);
            m.rightArm.zRot=-m.leftArm.zRot;
            m.leftArm.xRot=m.rightArm.xRot=origin==Origin.STAG?-.71f:-.31f;
            m.leftLeg.xRot=.36f+.16f*sine(t*.22);
            m.rightLeg.xRot=origin==Origin.STAG?-.68f:.055f+.16f*sine(t*.22+.7);
        }else if(has(look,CEREMONY) && swim==0 && st.walkAnimationSpeed<.12f){
            m.leftArm.zRot=-.68f+.07f*sine(t*.15);
            m.rightArm.zRot=-m.leftArm.zRot;
            m.leftArm.xRot=m.rightArm.xRot=-.82f+.09f*sine(t*.15);
        }else if(has(look,CAST) && swim==0 && !player.isSwinging()){
            m.rightArm.xRot=-1.31f+.19f*sine(t*.29);
            m.rightArm.zRot=.27f;
        }
    }
    private static float lerp(float a,float b,float t){return a+(b-a)*t;}
}
