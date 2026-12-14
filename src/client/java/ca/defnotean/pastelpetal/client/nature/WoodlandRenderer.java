package ca.defnotean.pastelpetal.client.nature;

import ca.defnotean.pastelpetal.client.studio.Settings;
import ca.defnotean.pastelpetal.nature.*;
import ca.defnotean.pastelpetal.studio.Workshop;
import java.util.List;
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

public final class WoodlandRenderer extends MobRenderer<Woodlander,WoodlandRenderer.State,WoodlandRenderer.Model> {
    private static final ModelLayerLocation LAYER=new ModelLayerLocation(Workshop.id("woodlander"),"main");
    private static final List<Identifier> SKINS=FieldKind.WOODS.stream().map(k->Workshop.id("textures/entity/field/"+k.id()+".png")).toList();
    public static void register(){
        ModelLayerRegistry.registerModelLayer(LAYER,Model::layer);
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER,BuiltInRegistries.ENTITY_TYPE.getKey(Woodlander.TYPE),
            (EntityRendererProvider<Woodlander>)WoodlandRenderer::new);
    }
    public static final class State extends LivingEntityRenderState {FieldKind kind;}
    private WoodlandRenderer(EntityRendererProvider.Context context){super(context,new Model(context.bakeLayer(LAYER)),.21f);}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(Woodlander pet,State s,float delta){
        super.extractRenderState(pet,s,delta);s.kind=pet.kind();
        s.scale*=switch(s.kind){case MOUSE -> .69f;case HEDGEHOG->.85f;case SQUIRREL ->.93f;default->1;};
    }
    @Override public Identifier getTextureLocation(State s){return SKINS.get(FieldKind.WOODS.indexOf(s.kind));}

    static final class Model extends EntityModel<State>{
        private final ModelPart head,body;
        Model(ModelPart root){super(root);head=root.getChild("head");body=root.getChild("body");}
        private static CubeListBuilder box(int u,int v,float x,float y,float z,int a,int b,int c){
            return CubeListBuilder.create().texOffs(u,v).addBox(x,y,z,a,b,c);
        }
        static LayerDefinition layer(){
            var mesh=new MeshDefinition();var root=mesh.getRoot();
            var head=root.addOrReplaceChild("head",box(0,0,-4,-3.5f,-5,8,7,6),PartPose.offset(0,17.7f,-2.3f));
            head.addOrReplaceChild("nose",box(31,0,-2,0,-2,4,2,3),PartPose.offset(0,1,-4.4f));
            for(int side:new int[]{-1,1}) {
                head.addOrReplaceChild("ear"+side,box(30,8,-1.5f,-3,-1,3,4,2),PartPose.offsetAndRotation(side*2.8f,-3,-1.4f,0,0,side*.25f));
                for(int pair:new int[]{-1,1})root.addOrReplaceChild("leg"+side+pair,box(0,32,-1,0,-2,2,3,3),
                    PartPose.offset(side*2.32f,21,pair>0?4:-1.7f));
            }
            var body=root.addOrReplaceChild("body",box(0,16,-3.5f,-3,-4,7,6,8),PartPose.offset(0,19,1.5f));
            body.addOrReplaceChild("plume",box(32,18,-3,-9,0,6,10,5),
                PartPose.offsetAndRotation(0,1.4f,3.1f,-.26f,0,0));
            body.addOrReplaceChild("tail",box(16,34,-.5f,-.5f,0,1,1,5),
                PartPose.offsetAndRotation(0,1.1f,3.8f,-.28f,0,0))
                .addOrReplaceChild("tip",box(16,34,-.5f,-.5f,0,1,1,4),PartPose.offsetAndRotation(0,0,4,-.65f,-.73f,0));
            body.addOrReplaceChild("tuft",box(30,8,-1.5f,-1.5f,-1,3,3,4),PartPose.offsetAndRotation(0,.8f,3.5f,-.2f,0,0));
            var spines=body.addOrReplaceChild("spines",box(32,18,-4,-3.5f,-4,8,6,8),PartPose.ZERO);
            for(int row=0;row<3;row++)for(int k=-1;k<=1;k++)
                spines.addOrReplaceChild("quill"+row+k,box(28,36,-1,-2,-1,2,3,2),
                    PartPose.offsetAndRotation(k*2.47f,-3,-2+2.4f*row,-.45f,0,k*.25f));
            return LayerDefinition.create(mesh,64,64);
        }
        @Override public void setupAnim(State s){
            super.setupAnim(s);
            var kind=s.kind;
            float t=Settings.preferences.simple()?0:s.ageInTicks;
            float wiggle=Mth.sin(t*.148f);
            float sniff=Math.max(0,Mth.cos(t*.091f))*(.16f+Mth.sin(t*.5f)*.08f);
            head.xRot=Math.clamp(s.xRot*Mth.DEG_TO_RAD,-.53f,.47f)+sniff;
            head.yRot=Math.clamp(s.yRot*Mth.DEG_TO_RAD,-.83f,.83f);
            head.zRot=Mth.sin(t*.048f)*.044f;
            head.y+=wiggle*.11f+(kind==FieldKind.HEDGEHOG?1.3f:0);
            body.y+=wiggle*.09f;
            head.getChild("nose").z+=kind==FieldKind.BADGER||kind==FieldKind.HEDGEHOG?-.71f:.34f;
            for(int side:new int[]{-1,1}){
                var ear=head.getChild("ear"+side);
                ear.y+=kind==FieldKind.HEDGEHOG?2:kind==FieldKind.BADGER?1:0;
                ear.zRot+=side*(Math.max(0,Mth.sin(.216f*t)-.79f)+(kind==FieldKind.MOUSE?.52f:0));
                for(int pair:new int[]{-1,1})root().getChild("leg"+side+pair).xRot=
                    Mth.cos(s.walkAnimationPos*1.51f)*s.walkAnimationSpeed*pair*side;
            }
            body.getChild("plume").visible=kind==FieldKind.SQUIRREL;
            body.getChild("plume").zRot=.22f*wiggle;
            body.getChild("plume").xRot+=.12f*wiggle;
            body.getChild("tail").visible=kind==FieldKind.MOUSE;
            body.getChild("tail").yRot=wiggle*.4f;
            body.getChild("tuft").visible=kind==FieldKind.BADGER;
            body.getChild("spines").visible=kind==FieldKind.HEDGEHOG;
        }
    }
}
