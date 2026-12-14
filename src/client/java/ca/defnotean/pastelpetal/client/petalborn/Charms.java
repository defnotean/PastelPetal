package ca.defnotean.pastelpetal.client.petalborn;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import static ca.defnotean.pastelpetal.client.petalborn.Sculpt.*;

/** World-space ornaments. Unlike player bones their positive Y points upwards. */
final class Charms {
    private Charms(){}
    static final int BLUE=0xff66ceff, ICE=0xffd2fff9, PLUM=0xff9c528f, LEAF=0xff7dd681,
        SUN=0xffffdf82, FLAME=0xffff8c48;
    static final Shape NOTE=new Sculpt().box(CREAM,.2f,-.21f,0,.46f,2.84f,.36f)
        .box(ROSE,1.14f,1.01f,0,1.62f,.67f,.64f).box(GOLD,-.34f,-1.47f,0,1.52f,1.01f,.91f).bake();
    static final Shape FIRE=new Sculpt().bead(FLAME,0,0,0,2.65f).box(GOLD,0,.14f,0,1.53f,2.07f,2.87f)
        .box(SUN,.32f,1.66f,0,1.66f,2.01f,1.34f).bead(CREAM,-.38f,2.82f,0,1.01f).bake();
    static final Shape PUFF=new Sculpt().box(ICE,0,0,0,13.91f,3.72f,9.31f)
        .box(WHITE,-2.12f,2.11f,0,5.26f,3.99f,7.21f).box(WHITE,3.23f,1.09f,.45f,5.67f,3.62f,7.78f)
        .box(WHITE,-6.74f,.65f,.2f,4.91f,2.84f,5.8f).box(CREAM,6.61f,.33f,.21f,5.45f,3.18f,5.72f)
        .box(ICE,1.21f,0,4.91f,8.56f,2.86f,3.56f).box(WHITE,1.01f,0,-4.82f,8.26f,2.94f,3.26f).bake();
    static final Shape SUNNY=new Sculpt().bead(SUN,0,0,0,5.46f).star(GOLD,0,0,0,10.11f)
        .box(CREAM,0,0,0,2.18f,2.19f,8.73f).bake();
    static final Shape PEBBLE=new Sculpt().box(0xff775d86,0,0,0,3.63f,1.08f,2.11f)
        .box(0xffbea6bc,0,.32f,0,2.77f,.83f,2.18f).bead(WHITE,-.73f,.62f,.72f,.64f).bake();
    static final Shape RAIN=new Sculpt().box(BLUE,0,0,0,.53f,2.53f,.56f).bake();
    static final Shape STAR=new Sculpt().star(CREAM,0,0,0,2.86f).box(WHITE,0,0,0,.56f,.61f,1.71f).bake();
    static final Shape SPORE=new Sculpt().bead(GOLD,0,0,0,1.31f).bake();
    static final Shape BUD=new Sculpt().bead(ROSE,0,1.4f,0,2.81f).bead(WHITE,0,2.53f,0,1.73f).bake();
    static final Shape BASE=new Sculpt().box(TEAL,0,.3f,0,10.71f,.61f,15.11f)
        .box(TEAL,0,.26f,0,15.21f,.54f,9.76f).box(MINT,0,.71f,0,10.47f,.31f,14.77f)
        .box(MINT,0,.69f,0,14.91f,.32f,9.39f).box(LEAF,0,.98f,0,1.15f,.21f,13.02f).bake();
    static final Shape PETAL=new Sculpt().box(ROSE,0,0,1.75f,3.21f,.87f,3.55f)
        .box(0xffffb5c2,0,.44f,3.28f,2.34f,.88f,2.18f)
        .box(CREAM,0,.91f,4.32f,1.18f,.92f,1.11f).bake();
    static final Shape HEART=new Sculpt().box(ROSE,0,0,0,3.21f,1.42f,.71f)
        .box(ROSE,0,-1,0,1.84f,1.2f,.78f).bead(ROSE,0,-1.76f,0,.91f)
        .bead(ROSE,-1,1,0,1.26f).bead(ROSE,1,1,0,1.26f).bead(CREAM,.94f,1.07f,.27f,.67f).bake();
    static final Shape[] MUSHROOM={cap(PLUM),cap(GOLD)};
    static final Shape[] SPARKS=new Shape[16], DOTS=new Shape[16];
    static final Shape[] GEMS=new Shape[4];
    static {
        for(int i=0;i<16;i++){
            int c=ca.defnotean.pastelpetal.petalborn.Traits.color(i<<15,0);
            SPARKS[i]=new Sculpt().star(c,0,0,0,3.51f).box(WHITE,0,0,0,.76f,.79f,1.36f).bake();
            DOTS[i]=new Sculpt().bead(c,0,0,0,1.21f).bake();
        }
        int[] cols={LILAC,MINT,BLUE,GOLD};
        for(int i=0;i<4;i++)GEMS[i]=new Sculpt().box(cols[i],0,0,0,2.61f,3.27f,2.61f)
            .box(blend(cols[i],WHITE,.54f),0,0,0,1.45f,5.11f,1.45f)
            .bead(WHITE,.61f,.87f,1.19f,.8f).bake();
    }
    private static Shape cap(int top){
        return new Sculpt().box(CREAM,0,1.47f,0,1.84f,3.14f,1.84f)
            .box(top,0,3.11f,0,4.61f,1.52f,4.47f).box(top,0,4.2f,0,3.14f,1.26f,3.21f)
            .bead(WHITE,.94f,4.14f,1.32f,1.16f).bead(WHITE,-.72f,3.37f,-1.94f,.93f).bake();
    }
    static final int BEE=8;
    static final Shape[] INSECT=new Shape[9];
    static final Shape[][] WING=new Shape[9][2];

    static {
        int[] wings={ROSE,BLUE,GOLD,MINT,PLUM,ICE,SUN,0xfff34459,ICE};
        int[] flecks={CREAM,ICE,FLAME,LEAF,LILAC,MINT,GOLD,INK,WHITE};
        for(int id=0;id<=BEE;id++){
            boolean bee=id==BEE;
            var body=new Sculpt();
            if(bee){
                body.box(GOLD,0,0,0,3.62f,3.11f,4.51f);
                body.box(INK,0,0,1.36f,3.71f,3.17f,.92f);
                body.box(INK,0,0,-.32f,3.71f,3.17f,.74f);
                body.box(SUN,0,-.18f,-1.73f,3.88f,2.74f,1.72f);
            }else if(id==7){
                body.box(INK,0,0,0,2.87f,1.84f,3.12f);
                body.bead(INK,0,.17f,-1.31f,1.92f);
                for(int s:new int[]{-1,1}){
                    body.box(wings[id],s*.82f,.78f,.14f,1.38f,1.22f,2.59f);
                    body.bead(INK,s*.92f,1.32f,.39f,.57f);
                }
            }else{
                body.box(INK,0,0,0,.81f,.88f,2.98f);
                body.bead(INK,0,.11f,-1.56f,1.03f);
                if(id==6)body.glow(true).bead(SUN,0,0,1.18f,1.27f);
            }
            for(int s=-1;s<2;s+=2){
                if(bee){
                    body.bead(INK,s*1.11f,.12f,-2.61f,.71f);
                    body.bead(ROSE,s*1.31f,-.46f,-2.59f,.48f);
                    body.box(INK,s*.93f,1.46f,-1.64f,.32f,1.26f,.42f);
                    body.bead(GOLD,s*.93f,2.16f,-1.68f,.52f);
                    body.bead(0xffaf6135,s*.89f,-1.76f,.79f,.84f);
                }else if(id!=7){
                    body.box(INK,s*.51f,.72f,-1.65f,.29f,1.31f,.26f);
                    body.bead(GOLD,s*.61f,1.39f,-1.76f,.36f);
                }
                int color=wings[id],tip=flecks[id];
                var wing=new Sculpt();
                if(id>=6){
                    wing.box(id==7?CREAM:ICE,s*1.57f,0,-.49f,2.99f,.35f,1.78f);
                    wing.box(WHITE,s*2.78f,0,-.64f,1.74f,.37f,1.16f);
                }else{
                    wing.box(INK,s*1.88f,0,-.81f,3.52f,.32f,2.64f);
                    wing.box(color,s*1.75f,.03f,-.73f,3.11f,.46f,2.28f);
                    wing.box(color,s*2.88f,.04f,-2.16f,1.94f,.51f,1.34f);
                    wing.box(color,s*1.81f,0,1.43f,2.46f,.42f,1.86f);
                    wing.bead(tip,s*2.48f,.06f,-1.19f,1.12f);
                    wing.bead(tip,s*2.05f,.03f,1.46f,.88f);
                    wing.bead(WHITE,s*3.21f,.21f,-2.43f,.54f);
                    if(id==5 || id==0)wing.box(tip,s*2.49f,0,2.62f,.68f,.39f,id==5?2.35f:1.57f);
                }
                WING[id][(s+1)/2]=wing.bake();
            }
            INSECT[id]=body.bake();
        }
    }

    static void fly(PoseStack pose,SubmitNodeCollector out,int id,float time,float yaw,float scale,boolean still){
        pose.pushPose();
        size(pose,scale);
        pose.rotate(Axis.YP,yaw);
        pose.rotate(Axis.XP,still?.15f:.17f+.12f*sine(time*.28));
        INSECT[id].draw(pose,out,LIT,0);
        float angle=still?.54f:id==BEE?.42f+.51f*sine(time*1.42):.61f+.73f*sine(time*(id>=6?1.11:.63));
        for(int side=-1;side<2;side+=2){
            pose.pushPose();
            move(pose,(id>=7?1.14f:.25f)*side,id==7?1.19f:id==BEE?1.42f:.31f,.09f);
            pose.rotate(Axis.ZP,side*angle);
            WING[id][(side+1)/2].draw(pose,out,LIT,0);
            pose.popPose();
        }
        pose.popPose();
    }
}
