package ca.defnotean.pastelpetal.client.social;

import ca.defnotean.pastelpetal.social.Gestures;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Presentation only. Gestures never turn a player's camera or change movement input. */
public final class Movement {
    private Movement() {}
    private static float time(Player p,Gestures.Pose pose,AvatarRenderState state) {
        return Math.clamp((float)(p.level().getGameTime()-pose.since())+(state.ageInTicks%1f),0,pose.duration());
    }
    private static float fade(float t,float length) {
        float x=Math.clamp(Math.min(t,length-t)/7f,0,1);
        return x*x*(3-2*x);
    }
    public static void direction(Player p,AvatarRenderState state) {
        var pose=Gestures.pose(p);
        if(!pose.active())return;
        float t=time(p,pose,state);
        float a=fade(t,pose.duration());
        if(pose.partner()>=0 && p.level().getEntity(pose.partner()) instanceof Player friend) {
            double dx=friend.getX()-p.getX(),dz=friend.getZ()-p.getZ();
            float yaw=(float)Math.toDegrees(Math.atan2(-dx,dz));
            switch(pose.name()) {
                case "FIVE","HUG","DANCE" -> {
                    state.bodyRot+=a*Mth.wrapDegrees(yaw-state.bodyRot);
                    state.yRot*=1-a;state.xRot*=1-a;
                }
                case "RIDE" -> {
                    if(pose.role()==1){state.bodyRot=friend.getYRot();state.yRot*=1-a;}
                }
            }
        }
        if(pose.name().equals("twirl")) {
            float x=t/pose.duration();
            state.bodyRot+=360*x*x*(3-2*x);
        }
    }
    public static void spacing(Player p,AvatarRenderState state,com.mojang.blaze3d.vertex.PoseStack matrices) {
        var pose=Gestures.pose(p);
        if(!pose.name().equals("HUG") && !pose.name().equals("FIVE"))return;
        if(!(p.level().getEntity(pose.partner()) instanceof Player partner))return;
        float t=time(p,pose,state);
        boolean hug=pose.name().equals("HUG");
        float near=hug?.54f:1.47f;
        double delta=Math.hypot(p.getX()-partner.getX(),p.getZ()-partner.getZ());
        double reach=Math.clamp((delta-near)*.5,-.08,hug?.59:.35);
        float ease=fade(t,pose.duration());
        matrices.translate(hug?.083*ease:0,0,-reach*ease);
    }
    public static void animate(Player p,PlayerModel model,AvatarRenderState state) {
        var pose=Gestures.pose(p);
        if(!pose.active())return;
        float t=time(p,pose,state);
        float weight=fade(t,pose.duration());
        if(weight==0)return;
        float wave=Mth.sin(t*.32f);
        float opposite=pose.role()==0?1:-1;
        float lx=0,ly=0,lz=0,rx=0,ry=0,rz=0,tilt=0,nod=0;
        switch(pose.name()) {
            case "HUG" -> {
                float close=Math.clamp((t-7)/11,0,1);
                lx=rx=-1.52f+opposite*.15f;
                ly=-.43f+.52f*close;ry=-ly;
                lz=-.2f;rz=.2f;tilt=.17f*opposite;nod=.08f;
                float lean=weight*.12f;
                model.body.xRot+=lean;
                model.head.z-=lean*8;
            }
            case "FIVE" -> {
                float clap=Math.clamp(1-Math.abs(t-18)/8f,0,1);
                float lift=-2.68f+.91f*clap;
                if(pose.role()==0) {
                    rx=lift;rz=.28f*(1-clap);
                    model.rightArm.z-=1.5f*clap*weight;
                } else {
                    lx=lift;lz=-.28f*(1-clap);
                    model.leftArm.z-=1.5f*clap*weight;
                }
                tilt=.06f*opposite;
            }
            case "HANDS" -> {
                if(!(p.level().getEntity(pose.partner()) instanceof Player other))return;
                double yaw=Math.toRadians(state.bodyRot);
                double dx=other.getX()-p.getX(),dz=other.getZ()-p.getZ();
                double side=dx*Math.cos(yaw)+dz*Math.sin(yaw);
                float stretch=(float)Math.clamp((Math.abs(side)-.46)*1.03,.28,1.34);
                float reach=(float)Math.clamp(-(dz*Math.cos(yaw)-dx*Math.sin(yaw))*.8,-1.1,1.1);
                if(side>0){lx=reach;lz=-stretch;rx=0;}
                else{rx=reach;rz=stretch;lx=0;}
                tilt=side>0?-.06f:.06f;
            }
            case "DANCE" -> {
                float beat=wave*opposite;
                lx=-1.5f-beat*.54f;rx=-1.5f+beat*.54f;
                lz=-.8f+beat*.37f;rz=.8f+beat*.37f;
                tilt=.14f*beat;
                float step=weight*beat*.27f;
                model.body.zRot=step*.45f;
                model.leftLeg.xRot=step;model.rightLeg.xRot=-step;
                model.leftLeg.zRot=-Math.max(0,step);model.rightLeg.zRot=-Math.min(0,step);
                model.head.x+=1.45f*beat*weight;
            }
            case "RIDE" -> {
                if(pose.role()==0){lx=rx=.82f;ly=.29f;ry=-.29f;model.body.xRot+=weight*.13f;}
                else {lx=rx=-1.39f;ly=.16f;ry=-.16f;tilt=.1f;
                    model.leftLeg.zRot=-.55f;model.rightLeg.zRot=.55f;}
            }
            case "heart" -> {lx=rx=-1.35f;ly=.49f;ry=-.49f;tilt=.12f;}
            case "twirl" -> {lx=rx=-.42f;lz=-1.45f;rz=1.45f;tilt=.09f;}
            case "cheer" -> {lx=rx=-2.78f-.23f*wave;lz=-.48f;rz=.48f;nod=.12f*wave;}
            case "blush" -> {lx=rx=-2.21f;ly=.38f;ry=-.38f;tilt=.24f;nod=.14f;}
            case "star" -> {lx=-2.48f;rx=-1.7f;lz=-.74f;rz=.47f;tilt=-.17f;}
            case "wave" -> {rx=-2.72f;rz=.48f+.38f*Mth.sin(t*.53f);tilt=.09f;}
            case "tea" -> {rx=-1.59f-.44f*wave;ry=-.39f;nod=-.08f+.11f*wave;}
            default -> {return;}
        }
        model.head.zRot+=tilt*weight;model.head.xRot+=nod*weight;
        model.leftArm.xRot=Mth.lerp(weight,model.leftArm.xRot,lx);
        model.leftArm.yRot=Mth.lerp(weight,model.leftArm.yRot,ly);
        model.leftArm.zRot=Mth.lerp(weight,model.leftArm.zRot,lz);
        model.rightArm.xRot=Mth.lerp(weight,model.rightArm.xRot,rx);
        model.rightArm.yRot=Mth.lerp(weight,model.rightArm.yRot,ry);
        model.rightArm.zRot=Mth.lerp(weight,model.rightArm.zRot,rz);
    }
}
