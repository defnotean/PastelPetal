package ca.defnotean.pastelpetal.client;

import ca.defnotean.pastelpetal.entity.PetLife;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.*;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

final class PetDetailLayer<M extends EntityModel<PastelPetRenderState>> extends RenderLayer<PastelPetRenderState,M> {
    private static final Identifier CLOTH=Identifier.fromNamespaceAndPath("pastelpetal","textures/entity/cotton.png");
    private static final int[] COLORS={0,0xffed628a,0xff60bea9,0xff7553b5,0xffec6693,0xff7bccee,0xffb597e8,0xffecaf49,0xffb32954,0xffffd557};
    private static final int[] DOTS={0,0xffffeeda,0xff9e675e,0xffe64e71,0xff92e5ff,0xffffdb75};
    private record Detail(boolean head,int tone,ModelPart part) {}
    // Twig, cut end, two leaves and one tiny blossom. It follows the muzzle through every head turn.
    private static final List<Detail> TWIG=List.of(
        bake(true,0xff895332,CubeListBuilder.create().texOffs(0,0)
            .addBox(-5.28f,.09f,-7.16f,10.45f,.8f,.82f)
            .addBox(3.55f,-.83f,-7.01f,.58f,1.12f,.53f)),
        bake(true,0xffe7b479,CubeListBuilder.create().texOffs(0,0)
            .addBox(-5.32f,.18f,-7.07f,.09f,.62f,.64f)
            .addBox(5.11f,.18f,-7.07f,.1f,.62f,.64f)
            .addBox(-3.8f,.02f,-7.2f,.34f,.91f,.91f)),
        bake(true,0xff77c782,CubeListBuilder.create().texOffs(0,0)
            .addBox(4,-1.12f,-6.95f,1.46f,.55f,.57f)
            .addBox(2.83f,-1.34f,-6.83f,.98f,.82f,.44f)),
        bake(true,0xffff9bb8,CubeListBuilder.create().texOffs(0,0)
            .addBox(3.48f,-2.04f,-7.27f,.67f,1.69f,.48f)
            .addBox(2.93f,-1.52f,-7.3f,1.79f,.67f,.51f)),
        bake(true,0xffffde74,CubeListBuilder.create().texOffs(0,0)
            .addBox(3.5f,-1.52f,-7.48f,.64f,.64f,.32f)));
    private final String kind;
    private final Map<Integer,List<Detail>> cache=new HashMap<>();
    PetDetailLayer(RenderLayerParent<PastelPetRenderState,M> parent,String kind) {super(parent);this.kind=kind;}

    @Override public void submit(PoseStack pose,SubmitNodeCollector out,int light,PastelPetRenderState s,float a,float b) {
        if(s.isInvisible) return;
        if(s.activity==PetLife.TWIG && kind.equals("corgi_pup")) draw(pose,out,light,s,TWIG);
        if(s.accessory!=0 || s.coat!=0)
            draw(pose,out,light,s,cache.computeIfAbsent(s.accessory*10+s.coat,key->cut(s.accessory,s.coat)));
    }
    private void draw(PoseStack pose,SubmitNodeCollector out,int light,PastelPetRenderState s,List<Detail> parts){
        for(var d:parts) {
            pose.pushPose();
            getParentModel().root().translateAndRotate(pose);
            getParentModel().root().getChild(d.head?"head":"body").translateAndRotate(pose);
            out.submitModelPart(d.part,pose,RenderTypes.entityCutout(CLOTH),light,OverlayTexture.NO_OVERLAY,null,d.tone,s.outlineColor);
            pose.popPose();
        }
    }
    private static Detail bake(boolean head, int color,CubeListBuilder boxes) {
        MeshDefinition mesh=new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("shape",boxes,PartPose.ZERO);
        return new Detail(head,color,LayerDefinition.create(mesh,64,64).bakeRoot());
    }
    private List<Detail> cut(int style,int coat) {
        boolean fairy=kind.equals("star_fairy"),bunny=kind.equals("pastel_bunny");
        float width=switch(kind) {case "corgi_pup" -> 7; case "mochi_moose" -> 8; case "star_fairy" -> 4; default -> 6;};
        float y=fairy?0:bunny?-2:width>=7?-3:-2.5f;
        float length=fairy?3:bunny?8:width>=7?10:9;
        float neck=-length/2;
        float forehead=kind.equals("sakura_kitty")?-4:kind.equals("peach_fox")?-4.5f:-5;
        float front=fairy?-2.5f:kind.equals("peach_fox")?-4.5f:-5;
        var details=new ArrayList<Detail>();
        if(coat>0) {
            var dots=CubeListBuilder.create().texOffs(0,0);
            for(int side:new int[]{-1,1}) {
                float edge=side*width/2-.07f;
                if(coat==3) {
                    for(int i=-1;i<=1;i++) dots.addBox(edge,y+1+Math.abs(i==0?1:0),-.5f+i,.15f,2,1);
                } else {
                    for(int i=0;i<3;i++) {
                        dots.addBox(edge,y+(i%2)*.67f,neck+(i+1)*length/4,.16f,coat==2?3:1,coat==2?.65f:.94f);
                    }
                }
            }
            if(coat==2)for(int k=-1;k<=1;k++)dots.addBox(-width/2,y-.1f,k*length/4,width,.13f,.62f);
            details.add(bake(false,DOTS[coat],dots));
            var mask=CubeListBuilder.create().texOffs(0,0);
            if(coat>=4) {
                mask.addBox(-.24f,forehead+.02f,front-.1f,.48f,1.62f,.19f);
                mask.addBox(-.82f,forehead+.55f,front-.12f,1.64f,.44f,.2f);
            } else if(coat==2) {
                for(int k=-1;k<=1;k++) mask.addBox(k*1.28f-.28f,forehead,front-.12f,.56f,1.06f,.2f);
            } else {
                for(int side:new int[]{-1,1})for(int k=0;k<2;k++)
                    mask.addBox(side*(1.75f+k*.45f)-.14f,forehead+4.04f-k*.19f,front-.1f,.3f,.31f,.22f);
            }
            details.add(bake(true,DOTS[coat],mask));
        }
        if(style==0)return details;
        var cloth=CubeListBuilder.create().texOffs(0,0);
        var piping=CubeListBuilder.create().texOffs(0,0);
        boolean bow=style==4 || style==5;
        if(bow) {
            float by=forehead-1.41f;
            cloth.addBox(-2.24f,by,front+.16f,1.8f,2,1.1f);
            cloth.addBox(.44f,by,front+.16f,1.8f,2,1.1f);
            piping.addBox(-.57f,by+.44f,front,1.14f,1.16f,1.4f);
            for(int s:new int[]{-1,1}){
                piping.addBox(s*1.28f-.44f,by+.89f,front+.07f,.88f,.21f,.17f);
                cloth.addBox(s*1.47f-.39f,by+1.46f,front+.14f,.78f,1.03f,.36f);
            }
        } else if(style<=3 || style==8) {
            cloth.addBox(-width/2-.25f,y-.25f,neck-.19f,width+.5f,5.5f,style==8?2.03f:1.25f);
            piping.addBox(-.73f,y+3.71f,neck-1.11f,1.46f,1.71f,1.24f);
            if(style==8) {
                cloth.addBox(width/2-.06f,y+1,neck+1.5f,.77f,1.82f,3.35f);
                for(int k=0;k<2;k++)piping.addBox(width/2+.24f,y+.94f,neck+3.74f+.68f*k,.54f,1.94f,.32f);
            }else{
                for(int s:new int[]{-1,1}){
                    piping.addBox(s*(width/2+.24f)-.18f,y+1.83f,neck,.38f,1.14f,.87f);
                    cloth.addBox(s*(width/2+.32f)-.1f,y+2.26f,neck+.12f,.24f,.31f,.68f);
                }
            }
        } else {
            cloth.addBox(-width/2-.34f,y-.29f,neck+.33f,width+.68f,4.29f,length-.83f);
            for (int k=0;k<2;k++)
                piping.addBox(-width/2-.39f,y-.35f,neck+.57f+k*(length-2),width+.78f,4.42f,.6f);
            if(style==9) {
                cloth.addBox(-width/2-.48f,y-1.08f,neck-.16f,width+.96f,2.67f,2.44f);
                float hw=fairy?5:kind.equals("mochi_moose")||kind.equals("corgi_pup")?7:6;
                float len=kind.equals("mochi_moose")?6:5;
                var hood=CubeListBuilder.create().texOffs(0,0)
                    .addBox(-hw/2-.29f,forehead-.36f,front-.38f,hw+.58f,.59f,len+.49f)
                    .addBox(-hw/2-.34f,forehead+.18f,front-.17f,.42f,3.89f,len+.17f)
                    .addBox(hw/2-.08f,forehead+.18f,front-.17f,.42f,3.89f,len+.17f);
                details.add(bake(true,COLORS[style],hood));
                details.add(bake(true,0xfffff5bb,CubeListBuilder.create().texOffs(0,0)
                    .addBox(-hw/2-.46f,forehead-.28f,front-.88f,hw+.92f,.44f,1.11f)));
            }
            if(style==7) piping.addBox(-.63f,y-.42f,0,1.26f,.35f,1.26f);
            for(int s:new int[]{-1,1}) {
                float edge=s*(width/2+.37f)-.12f;
                piping.addBox(edge,y+2.97f,neck+.56f,.24f,.37f,length-.99f);
                if(!fairy){
                    piping.addBox(edge,y+.93f,-.71f,.26f,1.46f,1.53f);
                    cloth.addBox(edge-.05f,y+.86f,-.53f,.36f,.46f,1.23f);
                }
            }
        }
        details.add(bake(bow,COLORS[style],cloth));
        details.add(bake(bow,style<=3?0xffffce62:0xfffff1d7,piping));
        return details;
    }
}
