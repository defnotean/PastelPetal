package ca.defnotean.pastelpetal.client.studio;

import ca.defnotean.pastelpetal.studio.Workshop;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Whitelisted journal illustrations used as display panels and crossed flower sprites. */
record PaperArt(Identifier texture,float x,float y,float z,float w,float h,float tilt,boolean plant) {
    static PaperArt framed(String id,boolean large,float x) {
        float size=large?.836f:.321f;
        return new PaperArt(Workshop.id("textures/gui/journal/"+id+".png"),x,large?.5f:.517f,large?.856f:.84f,
            size,size,0,false);
    }
    static PaperArt stem(String id,int i) {
        float side=i==0?-1:i==1?1:0;
        return new PaperArt(Workshop.id("textures/gui/journal/"+id+".png"),.5f+side*.126f,i==2?.696f:.619f,
            i==2?.438f:.52f,.47f,i==2?.66f:.56f,-side*.365f,true);
    }
    void submit(PoseStack pose,SubmitNodeCollector queue,int light){
        pose.pushPose();
        pose.translate(x-.5f,y,z-.5f);
        if(plant)pose.rotate(Axis.ZP,tilt);
        var skin=RenderTypes.entityCutout(texture);
        for(int i=0;i<(plant?2:1);i++){
            if(i==1)pose.rotate(Axis.YP,(float)Math.PI/2);
            queue.submitCustomGeometry(pose,skin,(p,b)->{
                point(p,b,w/2,h/2,0,0,light);
                point(p,b,w/2,-h/2,0,1,light);
                point(p,b,-w/2,-h/2,1,1,light);
                point(p,b,-w/2,h/2,1,0,light);
            });
        }
        pose.popPose();
    }
    private static void point(PoseStack.Pose p,VertexConsumer b,float x,float y,float u,float v,int light) {
        b.addVertex(p,x,y,0).setColor(0xffffffff).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light).setNormal(p,0,0,-1);
    }
}
