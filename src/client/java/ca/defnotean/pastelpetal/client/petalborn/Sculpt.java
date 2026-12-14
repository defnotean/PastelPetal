package ca.defnotean.pastelpetal.client.petalborn;

import ca.defnotean.pastelpetal.studio.Workshop;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Colored cuboids are baked together per hinge and material. All dimensions are in model pixels. */
final class Sculpt {
    static final int LIT=0xf000f0, GOLD=0xffffbb52, CREAM=0xffffedc9, WHITE=0xfffff7e5,
        INK=0xff3d253d, MINT=0xff6adbaf, ROSE=0xffff7b93, TEAL=0xff278882, LILAC=0xffca99f4;
    private static final Identifier WHITE_TEX=Workshop.id("textures/entity/cotton.png");
    private record Paint(int color,boolean luminous) {}
    record Piece(ModelPart model,int color,boolean luminous) {}
    record Shape(List<Piece> parts) {
        void draw(PoseStack pose,SubmitNodeCollector out,int light,int outline){
            for(var p:parts)out.submitModelPart(p.model,pose,RenderTypes.entityCutout(WHITE_TEX),p.luminous?LIT:light,
                OverlayTexture.NO_OVERLAY,null,p.color,outline);
        }
    }
    private final Map<Paint,CubeListBuilder> pieces=new LinkedHashMap<>();
    private boolean luminous;
    Sculpt glow(boolean value){luminous=value;return this;}
    Sculpt box(int c,float x,float y,float z,float w,float h,float d){
        pieces.computeIfAbsent(new Paint(c,luminous),k->CubeListBuilder.create()).texOffs(0,0)
            .addBox(x-w*.5f,y-h*.5f,z-d*.5f,w,h,d);
        return this;
    }
    Sculpt bead(int c,float x,float y,float z,float s){return box(c,x,y,z,s,s,s);}
    Sculpt star(int color,float x,float y,float z,float size){
        box(color,x,y,z,size*.32f,size,size*.3f);
        box(color,x,y,z,size*.84f,size*.28f,size*.32f);
        return this;
    }
    Sculpt flower(int main,int light,float x,float y,float z,float scale){
        star(main,x,y,z,scale*3);
        bead(light,x,y,z-.31f*scale,scale*1.03f);
        return this;
    }
    Shape bake(){
        List<Piece> result=new ArrayList<>(pieces.size());
        pieces.forEach((paint,cubes)->{
            MeshDefinition mesh=new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("pixels",cubes,PartPose.ZERO);
            result.add(new Piece(LayerDefinition.create(mesh,64,64).bakeRoot(),paint.color,paint.luminous));
        });
        return new Shape(List.copyOf(result));
    }
    static int blend(int first,int second,float factor){
        int rgb=0xff000000;
        for(int shift=0;shift<24;shift+=8){
            int a=(first>>>shift)&255,b=(second>>>shift)&255;
            rgb|=Math.round(a+(b-a)*factor)<<shift;
        }
        return rgb;
    }
    static float sine(double t){return (float)Math.sin(t);}
    static void move(PoseStack pose,float x,float y,float z){pose.translate(x/16f,y/16f,z/16f);}
    static void size(PoseStack pose,float scale){pose.scale(scale,scale,scale);}
}
