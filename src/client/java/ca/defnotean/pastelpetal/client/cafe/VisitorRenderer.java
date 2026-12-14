package ca.defnotean.pastelpetal.client.cafe;

import ca.defnotean.pastelpetal.cafe.Visitor;
import ca.defnotean.pastelpetal.studio.Workshop;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Original bobbing woodland regulars, with floppy ears, a satchel and an occasional wave. */
public final class VisitorRenderer extends MobRenderer<Visitor,VisitorRenderer.State,VisitorRenderer.Model> {
    private static final ModelLayerLocation LAYER=new ModelLayerLocation(Workshop.id("visitor"),"main");
    private static final Identifier[] SKINS=new Identifier[Visitor.NAMES.size()];
    public static void register() {
        for(int i=0;i<SKINS.length;i++)SKINS[i]=Workshop.id("textures/entity/visitor_"+i+".png");
        ModelLayerRegistry.registerModelLayer(LAYER,Model::layer);
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER,BuiltInRegistries.ENTITY_TYPE.getKey(Visitor.TYPE),
            (EntityRendererProvider<Visitor>)VisitorRenderer::new);
    }
    public static final class State extends LivingEntityRenderState {int style;}
    private VisitorRenderer(EntityRendererProvider.Context context) {super(context,new Model(context.bakeLayer(LAYER)),.34f);}
    @Override public State createRenderState() {return new State();}
    @Override public void extractRenderState(Visitor visitor,State state,float tick) {
        super.extractRenderState(visitor,state,tick);state.style=visitor.style();
    }
    @Override public Identifier getTextureLocation(State state) {return SKINS[state.style];}

    public static final class Model extends EntityModel<State> {
        private final ModelPart head,chest,armL,armR;
        Model(ModelPart root) {
            super(root);head=root.getChild("head");chest=root.getChild("coat");
            armL=chest.getChild("left");armR=chest.getChild("right");
        }
        private static CubeListBuilder cuboid(int u,int v,float x,float y,float z,int w,int h,int l) {
            return CubeListBuilder.create().texOffs(u,v).addBox(x,y,z,w,h,l);
        }
        static LayerDefinition layer() {
            var mesh=new MeshDefinition();
            var root=mesh.getRoot();
            var head=root.addOrReplaceChild("head",cuboid(0,0,-6,-5,-5,12,10,10),PartPose.offset(0,8,-.6f));
            for(int side:new int[]{1,-1}) {
                var name=Integer.toString(side);
                head.addOrReplaceChild("long"+name,cuboid(0,38,-1.5f,-7,-1,3,7,2),
                    PartPose.offsetAndRotation(3.5f*side,-4,0,.14f,0,.14f*side));
                head.addOrReplaceChild("short"+name,cuboid(14,38,-2,-3,-1,4,3,2),
                    PartPose.offsetAndRotation(4*side,-4,-1,0,0,.23f*side));
                head.addOrReplaceChild("tip"+name,cuboid(14,38,-1,-4,-1,2,2,2),
                    PartPose.offsetAndRotation(4*side,-4,-1,0,0,.23f*side));
                head.addOrReplaceChild("antler"+name,cuboid(30,22,-.5f,-5,-.5f,1,5,1)
                    .texOffs(30,22).addBox(side>0?0:-2,-3,0,2,1,1),
                    PartPose.offsetAndRotation(2.2f*side,-4,1,0,0,.2f*side));
                root.addOrReplaceChild("shoe"+name,cuboid(30,22,-1.5f,0,-2.5f,3,4,4),PartPose.offset(2*side,20,0));
            }
            head.addOrReplaceChild("beret",cuboid(32,49,-5,-7,-4,9,2,7).texOffs(52,48).addBox(-2,-8,-1,2,1,2),
                PartPose.offsetAndRotation(0,0,0,0,0,-.18f));
            head.addOrReplaceChild("ribbon",cuboid(28,38,-2,-1,0,2,2,1).texOffs(28,38).addBox(1,-1,0,2,2,1)
                .texOffs(52,48).addBox(0,-.5f,-.3f,1,1,1),PartPose.offsetAndRotation(-4,-4,-5.3f,0,0,-.2f));
            var body=root.addOrReplaceChild("coat",cuboid(0,21,-4,0,-3,8,8,6),PartPose.offset(0,12,0));
            body.addOrReplaceChild("satchel",cuboid(0,49,-3,0,-1,6,5,2),PartPose.offsetAndRotation(1,3,-3.2f,0,0,.1f));
            body.addOrReplaceChild("left",cuboid(48,21,-1.5f,0,-1.5f,3,6,3),PartPose.offset(5,1,0));
            body.addOrReplaceChild("right",cuboid(48,21,-1.5f,0,-1.5f,3,6,3),PartPose.offset(-5,1,0));
            return LayerDefinition.create(mesh,64,64);
        }
        @Override public void setupAnim(State state) {
            super.setupAnim(state);
            int id=state.style;
            float time=state.ageInTicks+id*11;
            float wave=Mth.sin(time*.11f);
            head.xRot=Math.clamp(state.xRot*Mth.DEG_TO_RAD,-.55f,.48f)+wave*.035f;
            head.yRot=Math.clamp(state.yRot*Mth.DEG_TO_RAD,-.91f,.91f);
            head.zRot=Mth.sin(time*.041f)*.07f;
            head.y+=.13f*wave;chest.y+=.1f*wave;
            for(int side:new int[]{-1,1}) {
                var ear=head.getChild("long"+side);
                ear.visible=id==0;
                ear.zRot+=side*Mth.sin(time*.15f)*.066f;
                head.getChild("short"+side).visible=id!=0;
                head.getChild("tip"+side).visible=id==1 || id==2 || id==6;
                head.getChild("antler"+side).visible=id==5;
                root().getChild("shoe"+side).xRot=Mth.cos(state.walkAnimationPos*.8f)*state.walkAnimationSpeed*side;
            }
            head.getChild("beret").visible=id==3 || id==6;
            head.getChild("ribbon").visible=id==0 || id==2 || id==5;
            chest.getChild("satchel").visible=id==1 || id==6;
            armL.zRot=-.16f+wave*.03f;armR.zRot=.16f-wave*.03f;
            armL.xRot=-.15f+wave*.09f;
            float greeting=Math.clamp(1f-Math.abs((time%160)-29)/25f,0,1);
            armR.xRot=-.26f-greeting*1.1f;
            armR.zRot+=greeting*(1.65f+.31f*Mth.sin(time*.49f));
        }
    }
}
