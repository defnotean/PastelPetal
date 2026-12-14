package ca.defnotean.pastelpetal.client.petalborn;

import ca.defnotean.pastelpetal.client.studio.Settings;
import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.petalborn.*;
import ca.defnotean.pastelpetal.studio.FurnitureEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import static ca.defnotean.pastelpetal.client.petalborn.Sculpt.*;

/** Every visitor sees their own gem. The lanterns and notes share a single server clock. */
public record PoolLight(int tint,int stage,float time,int song,float age,boolean still,float drift) {
    private static final Shape[] CRYSTALS=new Shape[16];
    private static final Shape[] LANTERNS=new Shape[4];
    static {
        for(int i=0;i<16;i++){
            int style=Traits.Slot.COLOR.with(0,i);
            int c=Traits.color(style,0),shade=Traits.color(style,-1),shine=Traits.color(style,1);
            CRYSTALS[i]=new Sculpt()
                .box(shade,0,-.42f,0,2.38f,4.1f,2.38f).box(c,0,0,0,3.42f,2.8f,3.42f)
                .box(shade,0,-.92f,0,3.44f,1.05f,3.44f)
                .box(c,0,1.88f,0,2.5f,1.2f,2.5f).box(shine,0,3,0,1.18f,1.14f,1.18f)
                .box(shine,0,-2.81f,0,1.28f,.86f,1.28f).box(GOLD,0,-.15f,0,3.73f,.41f,3.73f)
                .box(shine,-.72f,.78f,0,.77f,1.25f,3.54f).box(WHITE,0,.94f,.63f,3.54f,.67f,.66f)
                .bead(WHITE,-.72f,1.73f,-1.03f,.57f).bake();
        }
        int[] colors={ROSE,LILAC,Charms.BLUE,GOLD};
        for(int i=0;i<4;i++){
            int edge=colors[i],paper=blend(edge,CREAM,.4f),ink=blend(edge,INK,.52f);
            Sculpt lamp=new Sculpt()
                .box(paper,0,0,0,5.38f,5.65f,5.38f).box(edge,0,0,0,4.28f,6.85f,4.28f)
                .box(ink,0,-3.56f,0,4.44f,.46f,4.44f).box(ink,0,3.51f,0,4.44f,.42f,4.44f)
                .box(GOLD,0,-3.98f,0,3.4f,.47f,3.4f).box(GOLD,0,3.98f,0,3.4f,.47f,3.4f)
                .box(ink,0,-4.98f,0,.41f,1.78f,.41f).bead(GOLD,0,-5.95f,0,1.2f)
                .box(edge,0,-7.34f,0,1.06f,1.86f,1.06f)
                .bead(CREAM,0,4.68f,0,1.28f);
            for(int side:new int[]{-1,1}){
                lamp.box(edge,0,2.43f*side,0,5.46f,.56f,5.46f);
                for(int z:new int[]{-1,1})lamp.box(edge,2.51f*side,0,2.51f*z,.47f,4.51f,.47f);
                float front=side*2.71f;
                switch(i){
                    case 0 -> {
                        lamp.box(WHITE,0,0,front,1.33f,3.42f,.41f).box(WHITE,0,0,front,3.4f,1.36f,.48f);
                        lamp.bead(GOLD,0,0,front+side*.24f,1.07f);
                    }
                    case 1 -> {
                        for(int wing:new int[]{-1,1}){
                            lamp.box(WHITE,wing*1.06f,.62f,front,1.29f,1.71f,.35f);
                            lamp.bead(WHITE,wing*.91f,-.86f,front,.98f);
                        }
                        lamp.box(ink,0,0,front,.6f,2.54f,.41f);
                    }
                    case 2 -> lamp.box(WHITE,0,0,front,.71f,3.93f,.45f)
                        .box(WHITE,0,0,front,3.55f,.67f,.43f).box(WHITE,0,0,front,1.69f,1.67f,.48f);
                    default -> {
                        lamp.box(WHITE,0,.31f,front,3.46f,1.24f,.41f)
                            .box(WHITE,0,-.62f,front,2.09f,.78f,.43f).bead(WHITE,0,-1.36f,front,.82f);
                        for(int tip:new int[]{-1,1})lamp.box(WHITE,tip*1.03f,1.18f,front,1.12f,.71f,.42f);
                    }
                }
                lamp.box(WHITE,front,0,0,.33f,3.07f,.68f).box(WHITE,front,0,0,.37f,.72f,2.71f);
            }
            LANTERNS[i]=lamp.bake();
        }
    }
    public static PoolLight read(FurnitureEntity f,float tick){
        var level=f.getLevel();
        var viewer=Minecraft.getInstance().player;
        if(level==null || viewer==null || !level.isEmptyBlock(f.getBlockPos().above()))return null;
        long look=Spirit.of(viewer),now=level.getGameTime();
        int tint=look==0?5:Traits.Slot.COLOR.index(Spirit.traits(look));
        boolean still=Settings.preferences.simple();
        float t=still?11:(now%24000)+tick+(f.getBlockPos().asLong()&255);
        float age=now-f.started()+tick;
        int song=age>=0 && age<WishingPool.DURATION && f.selection()<=255?f.selection():-1;
        return new PoolLight(tint,Spirit.stage(look),t,song,age,still,Settings.volume(Comfort.Option.DRIFT));
    }
    private static float ease(float t){
        t=Math.clamp(t,0,1);
        return t*t*(3-2*t);
    }
    public void draw(PoseStack pose,SubmitNodeCollector out){
        float bounce=still?0:sine(time*.064)*.052f;
        pose.pushPose();
        pose.translate(0,1.045+bounce,0);
        pose.rotate(Axis.YP,time*.03141593f);
        CRYSTALS[tint].draw(pose,out,LIT,0);
        pose.popPose();
        for(int i=0;i<stage;i++){
            double angle=time*.024+i*(Math.PI*2/stage);
            pose.pushPose();
            pose.translate(.335*Math.cos(angle),.957+.104*sine(angle*2)+bounce,.335*Math.sin(angle));
            size(pose,.5f);
            Charms.STAR.draw(pose,out,LIT,0);
            pose.popPose();
        }
        if(song<0)return;
        for(int i=0;i<4;i++){
            float elapsed=age-i*WishingPool.BEAT;
            if(elapsed<0)break;
            double angle=i*Math.PI*.5+.295+(still?0:.068*sine(age*.052));
            float spread=still?.9f:.9f*ease(elapsed/28);
            float y=still?1.58f+.208f*i:1.045f+ease(elapsed/38)*.68f+elapsed*.0048f
                +.1f*sine(elapsed*.105)+(i%2)*.17f+.39f*ease((age-109)/34);
            float s=still?.94f:ease(elapsed/14)*ease((WishingPool.DURATION-age)/18);
            if(s<.001f)continue;
            pose.pushPose();
            pose.translate(Math.cos(angle)*spread,y,Math.sin(angle)*spread);
            pose.rotate(Axis.YP,(float)(still?0:.49*Math.cos(elapsed*.056)));
            size(pose,s);
            LANTERNS[WishingPool.wish(song,i)].draw(pose,out,LIT,0);
            if(!still && drift>0 && elapsed>18){
                for(int k=0;k<(drift>.65f?3:1);k++){
                    float pct=(elapsed+11*k)%32/32;
                    float sparkle=sine(Math.PI*pct);
                    if(sparkle<.001f)continue;
                    pose.pushPose();
                    pose.translate(.14*sine(pct*8+i),-.35-pct*.48,.12*sine(pct*10+k));
                    size(pose,sparkle*.54f);
                    Charms.STAR.draw(pose,out,LIT,0);
                    pose.popPose();
                }
            }
            pose.popPose();
        }
    }
}
