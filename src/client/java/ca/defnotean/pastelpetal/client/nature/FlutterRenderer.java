package ca.defnotean.pastelpetal.client.nature;

import ca.defnotean.pastelpetal.client.studio.Settings;
import ca.defnotean.pastelpetal.nature.*;
import ca.defnotean.pastelpetal.studio.Workshop;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** The same hinged, two-sided wings are used in flight and in the tabletop house. */
public final class FlutterRenderer extends EntityRenderer<Flutter,FlutterRenderer.State> {
    private static final List<Identifier> SKINS=FieldKind.WINGS.stream()
        .map(k->Workshop.id("textures/entity/field/"+k.id()+".png")).toList();
    public static void register(){
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER,BuiltInRegistries.ENTITY_TYPE.getKey(Flutter.TYPE),
            (EntityRendererProvider<Flutter>)FlutterRenderer::new);
    }
    public static final class State extends EntityRenderState {
        FieldKind kind;float yaw,offset;
    }
    private FlutterRenderer(EntityRendererProvider.Context context){super(context);}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(Flutter bug,State s,float delta) {
        super.extractRenderState(bug,s,delta);s.kind=bug.kind();
        s.yaw=bug.getYRot(delta);s.offset=bug.getId()%97;
    }
    @Override public void submit(State s,PoseStack pose,SubmitNodeCollector queue,CameraRenderState camera) {
        draw(s.kind,s.ageInTicks+s.offset,s.lightCoords,pose,queue,false,s.yaw);
        super.submit(s,pose,queue,camera);
    }
    public static void draw(FieldKind kind,float age,int light,PoseStack pose,SubmitNodeCollector queue,boolean house,float yaw) {
        var skin=RenderTypes.entityCutout(SKINS.get(kind.ordinal()));
        boolean still=Settings.preferences.simple();
        float t=still?0:age;
        boolean tiny=kind==FieldKind.LANTERN || kind==FieldKind.LADY;
        float scale=house?.0147f:tiny?.016f:.0195f;
        float wave=Mth.sin(t*.09f);
        float fold=still?.25f:.4f+.54f*Mth.sin(t*(tiny?.78f:kind.ordinal()<4?.48f:.31f));
        float bounce=wave*(house?.072f:.044f);
        int glow=kind==FieldKind.LANTERN?0xf000f0:kind==FieldKind.MOON?light|0x90:light;
        pose.pushPose();
        pose.translate(house?.059f*Mth.cos(.052f*t):0,(house?.53f:.204f)+bounce,house?.048f*wave:0);
        pose.rotate(Axis.YP,house?.58f*wave:(180-yaw)*Mth.DEG_TO_RAD);
        pose.rotate(Axis.XP,(house?1.18f:.81f)+wave*.125f);
        pose.scale(scale,scale,scale);
        for(int side:new int[]{-1,1}) {
            pose.pushPose();
            pose.rotate(Axis.ZP,fold*side);
            queue.submitCustomGeometry(pose,skin,(p,b)->{
                for(int i=0;i<4;i++) {
                    int corner=side<0?3-i:i;
                    boolean outer=corner==1||corner==2,top=corner>1;
                    point(p,b,outer?20*side:0,0,top?-14:10,outer?20:0,top?0:24,glow);
                }
            });
            pose.popPose();
        }
        for(int i=0;i<2;i++) {
            pose.pushPose();
            pose.rotate(Axis.ZP,i*Mth.HALF_PI);
            queue.submitCustomGeometry(pose,skin,(p,b)->{
                point(p,b,-5,.1f,10,21,24,glow);
                point(p,b,5,.1f,10,31,24,glow);
                point(p,b,5,.1f,-14,31,0,glow);
                point(p,b,-5,.1f,-14,21,0,glow);
            });
            pose.popPose();
        }
        pose.popPose();
    }
    private static void point(PoseStack.Pose p,VertexConsumer b,float x,float y,float z,float u,float v,int light) {
        b.addVertex(p,x,y,z).setColor(0xffffffff).setUv(u/32,v/32).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light).setNormal(0,1,0);
    }
}
