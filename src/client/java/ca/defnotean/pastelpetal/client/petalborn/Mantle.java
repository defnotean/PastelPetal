package ca.defnotean.pastelpetal.client.petalborn;

import ca.defnotean.pastelpetal.petalborn.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import static ca.defnotean.pastelpetal.client.petalborn.Sculpt.*;
import static ca.defnotean.pastelpetal.petalborn.Spirit.*;

/** Each stage-three form has a fitted piece and its own articulated silhouette. */
final class Mantle {
    private static final Map<Integer,Mantle> CACHE=new LinkedHashMap<>(32,.75f,true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Integer,Mantle> e){return size()>48;}
    };
    private final Shape fitted, mobile;
    private final Origin origin;
    static void draw(PoseStack pose,SubmitNodeCollector out,AvatarRenderState state,long look,float time,float stride,int light){
        Origin o=origin(look);
        int color=Traits.Slot.COLOR.index(traits(look));
        int key=color*16+o.ordinal();
        var parts=CACHE.get(key);
        if(parts==null){
            parts=new Mantle(o,traits(look));
            CACHE.put(key,parts);
        }
        parts.fitted.draw(pose,out,light,state.outlineColor);
        parts.animate(pose,out,state,look,time,stride,light);
    }
    private Mantle(Origin o,int style){
        this.origin=o;
        int a=Traits.color(style,-1),b=Traits.color(style,0),c=Traits.color(style,1),d=blend(b,c,.53f);
        Sculpt body=new Sculpt(),piece=new Sculpt();
        switch(o){
            case FAIRY -> {
                body.box(b,0,8.92f,0,9,1.21f,5.17f);
                body.flower(c,GOLD,0,8.88f,-2.93f,.86f);
                piece.box(b,0,1.93f,0,3.55f,3.91f,.77f);
                piece.box(d,0,3.54f,0,3.24f,1.45f,.82f);
                piece.box(c,0,4.69f,0,1.69f,1.03f,.67f);
                piece.bead(WHITE,0,2.37f,.42f,.74f);
            }
            case FELINE -> {
                body.box(a,0,.75f,0,9.73f,2.12f,5.71f);
                body.box(b,0,1.95f,0,9.45f,1.23f,5.82f);
                body.glow(true).bead(GOLD,0,2.73f,-3.12f,1.54f).bead(c,0,2.91f,-3.86f,.65f);
                piece.box(a,0,4.61f,0,3.39f,9.58f,.75f);
                piece.box(b,0,9.47f,0,3.42f,1.48f,.81f);
                piece.glow(true).star(c,.44f,6.7f,.45f,2.41f);
                for(int i=-1;i<=1;i++)piece.box(c,i*1.22f,10.77f,0,.52f,1.47f,.69f);
            }
            case SIREN -> {
                body.box(a,0,10.58f,0,8.96f,2.92f,5.14f);
                for(int x=-2;x<=2;x++){
                    body.box(d,x*1.63f,10.51f+(x&1)*.72f,-2.72f,1.45f,1.56f,.44f);
                    body.bead(c,x*1.63f,9.38f,-2.64f,.71f);
                }
                body.glow(true).bead(c,0,1.23f,-2.76f,1.57f);
                for(int k=0;k<5;k++){
                    piece.box(k<3?b:d,0,k*1.2f,k*.69f,1.11f,1.39f,4.61f-.45f*k);
                    piece.bead(c,0,k*1.26f,k*.69f+1.33f,.82f);
                }
            }
            case SPRITE -> {
                body.box(a,0,.73f,0,9.64f,1.73f,5.41f);
                body.box(b,0,2.1f,-2.82f,6.94f,1.24f,.71f);
                body.bead(GOLD,0,3.1f,-2.83f,1.42f);
                piece.box(b,0,3.11f,0,2.89f,4.93f,.65f);
                piece.box(d,0,2.52f,0,1.72f,6.77f,.69f);
                piece.box(a,0,3.27f,.39f,.38f,4.92f,.16f);
                piece.flower(ROSE,c,0,1.47f,-.51f,.67f);
            }
            case CELESTIAL -> {
                body.box(a,0,9.2f,0,9.27f,1.23f,5.34f);
                body.box(GOLD,0,10.01f,0,9.33f,.41f,5.4f);
                body.glow(true).star(c,0,9.76f,-2.81f,2.55f);
                piece.bead(b,0,0,0,2.18f);
                piece.glow(true).box(c,0,0,0,3.77f,.46f,3.16f);
                piece.star(WHITE,.96f,-.75f,-.96f,1.32f);
            }
            case DREAM -> {
                body.box(b,0,8.46f,0,9.32f,1.61f,5.44f);
                body.box(c,0,9.31f,0,9.39f,.42f,5.62f);
                for(int s=-1;s<2;s+=2){
                    body.box(d,s*1.77f,8.61f,3.19f,2.52f,2.82f,1.21f);
                    body.bead(b,s*1.3f,8.72f,3.75f,1.67f);
                }
                body.glow(true).bead(c,0,8.52f,3.78f,1.71f);
                piece.box(d,0,2.72f,0,2.29f,5.47f,.54f);
                piece.box(b,.64f,2.77f,.27f,.63f,5.51f,.23f);
                piece.glow(true).star(c,0,4.39f,-.31f,1.54f);
            }
            case SUGAR -> {
                body.box(c,0,7.69f,-2.67f,6.62f,7.72f,.86f);
                body.box(d,0,11.92f,-2.61f,8.79f,2.13f,1.04f);
                body.box(b,0,8.62f,0,9.11f,1.66f,6.41f);
                for(int s=-1;s<2;s+=2)body.box(c,s*2.56f,2.06f,-2.54f,1.16f,4.37f,.85f);
                body.flower(b,GOLD,0,5.71f,-3.33f,.73f);
                piece.box(ROSE,0,1.43f,0,1.87f,1.73f,1.89f);
                piece.box(d,0,.23f,0,2.13f,1.01f,2.12f);
                piece.bead(c,0,-.54f,0,1.7f).bead(b,.1f,-1.27f,0,.84f);
            }
            case KITSUNE -> {
                body.box(a,0,8.93f,0,9.4f,3.17f,5.41f);
                body.box(b,0,8.76f,0,9.51f,1.51f,5.53f);
                body.box(c,0,8.86f,0,9.65f,.39f,5.8f);
                body.bead(GOLD,1.53f,8.86f,-3.19f,1.56f);
                piece.glow(true).bead(b,0,0,0,1.92f).bead(d,.46f,-1.37f,.11f,1.28f)
                    .bead(c,-.19f,-2.29f,0,.74f).box(WHITE,0,.12f,0,1.16f,1.61f,2.09f);
            }
            case HONEY -> {
                body.box(a,0,9.58f,0,9.61f,3.11f,5.61f);
                for(float y:new float[]{8.48f,10.44f})body.box(b,0,y,0,9.78f,.91f,5.72f);
                body.box(b,0,1.31f,0,9.78f,2.14f,5.24f);
                body.flower(WHITE,GOLD,-2.81f,1.64f,-2.83f,1.01f);
                piece.bead(b,0,.23f,0,1.94f);
                piece.box(a,0,.26f,0,.73f,2.07f,2.09f);
                piece.box(c,0,-1.03f,0,1.01f,.64f,3.56f);
                piece.bead(INK,-1.05f,0,-.41f,.44f);
            }
            case CRYSTAL -> {
                body.box(a,0,.97f,0,9.53f,1.51f,5.51f);
                for(int s=-1;s<2;s+=2)for(int k=0;k<3;k++){
                    float x=s*(1.74f+k*1.31f);
                    body.box(b,x,1.41f-k*.61f,-2.3f,1.27f,3.36f,.98f);
                    body.bead(d,x,3.17f-k*.63f,-2.42f,.92f);
                }
                body.glow(true).star(c,0,2.61f,-2.99f,2.57f);
                piece.box(b,0,0,0,1.42f,2.23f,1.45f);
                piece.glow(true).box(c,0,0,0,.79f,3.96f,.79f);
                piece.glow(false).box(d,.53f,0,-.57f,.54f,1.72f,.54f);
            }
            case CLOUD -> {
                for(int k=0;k<12;k++){
                    double t=k*Math.PI/6;
                    float x=4.1f*sine(t),z=2.67f*sine(t+Math.PI*.5),y=10.26f+(k&1);
                    body.box(b,x,y,z,2.73f,2.54f,2.63f);
                    body.box(k%2==0?WHITE:c,x,y-.82f,z,2.22f,1.88f,2.17f);
                }
                piece.box(b,0,0,0,.74f,1.41f,.74f);
                piece.bead(c,.06f,-.42f,-.29f,.47f);
            }
            case WITCH -> {
                body.box(a,0,1.21f,0,9.76f,2.16f,5.59f);
                body.box(b,0,1.83f,0,10.1f,1.56f,5.7f);
                body.box(a,0,9.48f,0,9.51f,1.38f,5.41f);
                body.flower(c,GOLD,0,2.33f,-2.97f,.98f);
                piece.box(c,0,.96f,0,.27f,2.28f,.27f);
                piece.box(b,0,3.32f,0,1.84f,1.97f,1.84f);
                piece.box(MINT,0,2.92f,0,1.89f,.83f,1.89f);
                piece.bead(GOLD,0,2.03f,0,1.13f);
                piece.glow(true).bead(WHITE,.45f,2.89f,-.91f,.54f);
            }
            case HUMAN -> {
                body.box(b,0,.76f,0,9.76f,1.58f,5.76f);
                body.box(d,0,1.62f,0,9.79f,.63f,5.92f);
                for(int j=0;j<9;j++)body.box(a,-3.61f+j*.89f,j*.91f+1.17f,-2.83f,1.71f,1.31f,.78f);
                body.star(c,-2.91f,1.72f,-3.35f,1.73f);
                piece.box(a,0,1.64f,0,4.27f,3.62f,1.61f);
                piece.box(b,0,.73f,0,4.42f,1.91f,1.93f);
                piece.bead(GOLD,0,1.49f,-.96f,.91f);
                piece.box(c,0,-.26f,0,2.74f,.5f,.46f);
                piece.box(ROSE,.89f,-.76f,0,.41f,.58f,.36f);
            }
            case MOTH -> {
                body.box(d,0,1.11f,0,9.79f,2.01f,5.67f);
                for(int j=-2;j<=2;j++)body.bead(c,1.67f*j,2.64f-Math.abs(j)*.53f,-2.63f,1.62f);
                body.glow(true).star(GOLD,0,2.55f,-3.43f,1.83f);
                piece.box(a,0,.45f,0,1.66f,.59f,1.7f);
                piece.box(b,0,1.51f,0,1.77f,1.58f,1.84f);
                piece.glow(true).box(c,0,1.48f,0,1.01f,1.54f,2.01f);
                piece.box(c,0,1.48f,0,2.03f,1.48f,.94f).bead(GOLD,0,2.69f,0,.84f);
            }
            case OTTER -> {
                body.box(a,0,1.29f,0,9.64f,2.13f,6.18f);
                body.box(b,0,1.49f,0,9.76f,1.26f,6.29f);
                body.bead(c,2.78f,1.62f,-3.45f,1.51f);
                piece.box(b,0,2.42f,0,2.59f,4.88f,.59f);
                piece.box(c,0,3.67f,0,2.63f,.79f,.73f);
            }
            case STAG -> {
                body.box(a,0,1.83f,0,9.27f,2.83f,5.44f);
                body.box(b,0,2.26f,0,9.41f,.83f,5.63f);
                body.glow(true).star(c,0,2.63f,-2.97f,3.11f);
                for(int j=0;j<7;j++){
                    piece.glow(j>=4).box(j==6?c:j<2?a:j<4?b:d,0,j*1.97f,0,1.56f,2.01f,.57f);
                }
                piece.star(c,0,13.74f,0,1.47f);
            }
        }
        fitted=body.bake();
        mobile=piece.bake();
    }

    private void animate(PoseStack pose,SubmitNodeCollector out,AvatarRenderState st,long look,float time,float stride,int light){
        int count=switch(origin){
            case FAIRY->8;
            case FELINE,SIREN,WITCH,SUGAR->2;
            case SPRITE,CRYSTAL,MOTH->4;
            case CELESTIAL,HONEY,KITSUNE->3;
            case DREAM->6;
            case CLOUD->9;
            case STAG->7;
            default->1;
        };
        boolean cast=has(look,CAST|CEREMONY|CHORUS);
        boolean still=ca.defnotean.pastelpetal.client.studio.Settings.preferences.simple();
        float pulse=cast&&!still?1:0;
        for(int k=0;k<count;k++){
            int sign=k%2==0?-1:1;
            float theta=6.2831853f*k/count;
            float bob=sine(time*.105+theta);
            float orbit=theta+time*.055f;
            pose.pushPose();
            switch(origin){
                case FAIRY -> {
                    move(pose,4.35f*sine(theta),9.48f,2.67f*sine(theta+1.571));
                    pose.rotate(Axis.YP,theta);
                    pose.rotate(Axis.XP,.39f+.096f*bob+.37f*pulse+.23f*stride);
                }
                case FELINE -> {
                    move(pose,sign*2.27f,1.61f,3.11f);
                    pose.rotate(Axis.XP,.19f+stride*.48f+.1f*sine(time*.071+sign));
                    pose.rotate(Axis.ZP,-sign*(.13f+.22f*pulse));
                }
                case SIREN -> {
                    move(pose,sign*4.31f,9.78f,0);
                    pose.rotate(Axis.ZP,-sign*(.51f+.22f*bob+.24f*pulse));
                    pose.rotate(Axis.XP,.39f+.42f*sine(time*(st.isInWater?.39:.091)+.61)*(.29f+st.swimAmount));
                }
                case SPRITE -> {
                    move(pose,(k-1.5f)*2.4f,1.12f,3.11f);
                    pose.rotate(Axis.XP,.42f+.27f*bob+.27f*pulse);
                    pose.rotate(Axis.ZP,.22f*(1.5f-k)+.1f*sine(time*.093+k));
                }
                case CELESTIAL -> {
                    float a=theta+time*.039f;
                    move(pose,sine(a)*10.7f,5.74f+4.8f*sine(a+.43),sine(a+1.57)*7.7f);
                    pose.rotate(Axis.ZP,.47f*sine(a));
                    pose.rotate(Axis.YP,a);
                    size(pose,.57f+k*.18f+pulse*.15f);
                }
                case DREAM -> {
                    move(pose,sign*1.3f,8.48f,3.67f);
                    for(int j=0;j<=k/2;j++){
                        pose.rotate(Axis.ZP,-sign*(.22f-.15f*j+.07f*sine(time*.17-j)));
                        pose.rotate(Axis.XP,j==0?.51f+.3f*stride:.23f*sine(time*.18-j*.9));
                        if(j<k/2)move(pose,0,5.3f,0);
                    }
                }
                case SUGAR -> {
                    move(pose,sign*(8.51f+.64f*bob),-.21f+1.12f*bob-pulse,-1.78f);
                    pose.rotate(Axis.ZP,sign*.19f*sine(time*.093));
                    pose.rotate(Axis.YP,time*.11f+theta);
                }
                case KITSUNE -> {
                    move(pose,9.83f*sine(orbit),4.25f+2.77f*sine(orbit*2.0),7.45f*sine(orbit+1.57));
                    pose.rotate(Axis.YP,orbit);
                    size(pose,.79f+.21f*sine(orbit*3)+.22f*pulse);
                }
                case HONEY -> {
                    float a=orbit+time*.047f;
                    move(pose,9.71f*sine(a),5.14f+3.34f*sine(a*2+time*.08),7.64f*sine(a+1.57));
                    pose.rotate(Axis.YP,a);
                    pose.rotate(Axis.ZP,.4f*sine(time*.31+k));
                    size(pose,.57f+.14f*pulse);
                }
                case CRYSTAL -> {
                    move(pose,sign*(7.11f+(k/2)*2.6f),-.35f+1.12f*bob-pulse,1.33f);
                    pose.rotate(Axis.ZP,sign*(.25f+.17f*k));
                    pose.rotate(Axis.YP,time*.14f);
                }
                case CLOUD -> {
                    float f=(time+15*k)%31/31;
                    move(pose,sine(theta)*5.71f,11.01f+f*7.12f,sine(theta+1.57)*4.73f);
                    size(pose,.3f+.75f*sine(f*Math.PI));
                }
                case WITCH -> {
                    move(pose,sign*3.56f,9.46f,-3.71f);
                    pose.rotate(Axis.XP,-.16f-.21f*stride);
                    pose.rotate(Axis.ZP,.13f*bob+.31f*sine(st.walkAnimationPos*.72)*stride);
                    pose.rotate(Axis.YP,.16f*sine(time*.119));
                }
                case HUMAN -> {
                    move(pose,3.16f,8.28f,-3.24f);
                    pose.rotate(Axis.XP,-.13f-.29f*stride);
                    pose.rotate(Axis.ZP,-.12f+.33f*sine(st.walkAnimationPos*.61)*stride+.051f*bob);
                }
                case MOTH -> {
                    float r=7.91f+.83f*bob;
                    move(pose,r*sine(orbit),10.69f+2.03f*bob-4.1f*pulse,r*sine(orbit+1.57));
                    pose.rotate(Axis.ZP,.11f*sine(orbit*3));
                }
                case OTTER -> {
                    move(pose,-2.43f,1.36f,3.31f);
                    pose.rotate(Axis.XP,.56f+.48f*stride+.37f*st.swimAmount);
                    for(int j=0;j<3;j++){
                        pose.rotate(Axis.ZP,.18f*sine(time*.14-.87*j));
                        pose.rotate(Axis.XP,.31f*sine(time*.25-j));
                        if(j<2){
                            mobile.draw(pose,out,light,st.outlineColor);
                            move(pose,0,4.74f,0);
                        }
                    }
                }
                case STAG -> {
                    move(pose,(k-3)*1.36f,1.73f,3.36f);
                    pose.rotate(Axis.XP,.27f+.091f*bob+stride*.49f);
                    pose.rotate(Axis.ZP,(3-k)*.057f+.116f*sine(time*.076+.48*k));
                    pose.scale(1,1.06f+.164f*bob+.23f*pulse,1);
                }
            }
            mobile.draw(pose,out,light,st.outlineColor);
            pose.popPose();
        }
    }
}
