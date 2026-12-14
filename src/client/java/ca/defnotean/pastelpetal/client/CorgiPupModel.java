package ca.defnotean.pastelpetal.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * 64x32 model for the Corgi Pup companion with stubby trotting legs, happy tail wag, and cute head tilts.
 */
public class CorgiPupModel extends EntityModel<PastelPetRenderState> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
        Identifier.fromNamespaceAndPath("pastelpetal", "corgi_pup"),
        "main"
    );

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart legFl;
    private final ModelPart legFr;
    private final ModelPart legBl;
    private final ModelPart legBr;

    public CorgiPupModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.tail = this.body.getChild("tail");
        this.legFl = root.getChild("leg_fl");
        this.legFr = root.getChild("leg_fr");
        this.legBl = root.getChild("leg_bl");
        this.legBr = root.getChild("leg_br");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = root.addOrReplaceChild(
            "body",
            CubeListBuilder.create().texOffs(0, 0).addBox(-3.5f, -3.0f, -5.0f, 7, 5, 10),
            PartPose.offset(0.0f, 19.5f, 0.0f)
        );
        body.addOrReplaceChild(
            "bandana",
            CubeListBuilder.create().texOffs(0, 16).addBox(-4.0f, -1.0f, -1.0f, 8, 3, 2),
            PartPose.offset(0.0f, -1.5f, -4.6f)
        );
        body.addOrReplaceChild(
            "tail",
            CubeListBuilder.create().texOffs(52, 16).addBox(-1.0f, -1.0f, 0.0f, 2, 2, 2),
            PartPose.offsetAndRotation(0.0f, -2.0f, 4.8f, 0.35f, 0.0f, 0.0f)
        );

        PartDefinition head = root.addOrReplaceChild(
            "head",
            CubeListBuilder.create().texOffs(34, 0).addBox(-3.5f, -5.0f, -5.0f, 7, 6, 5),
            PartPose.offset(0.0f, 18.0f, -4.0f)
        );
        head.addOrReplaceChild(
            "snout",
            CubeListBuilder.create().texOffs(34, 11).addBox(-1.5f, -2.0f, -2.0f, 3, 2, 2),
            PartPose.offset(0.0f, 0.5f, -5.0f)
        );
        head.addOrReplaceChild(
            "ear_left",
            CubeListBuilder.create().texOffs(44, 11).addBox(-1.5f, -3.0f, -0.5f, 3, 3, 1),
            PartPose.offsetAndRotation(2.2f, -4.8f, -1.8f, 0.0f, 0.0f, 0.14f)
        );
        head.addOrReplaceChild(
            "ear_right",
            CubeListBuilder.create().texOffs(52, 11).addBox(-1.5f, -3.0f, -0.5f, 3, 3, 1),
            PartPose.offsetAndRotation(-2.2f, -4.8f, -1.8f, 0.0f, 0.0f, -0.14f)
        );

        root.addOrReplaceChild(
            "leg_fl",
            CubeListBuilder.create().texOffs(20, 16).addBox(-1.0f, 0.0f, -1.0f, 2, 3, 2),
            PartPose.offset(2.0f, 21.0f, -3.5f)
        );
        root.addOrReplaceChild(
            "leg_fr",
            CubeListBuilder.create().texOffs(28, 16).addBox(-1.0f, 0.0f, -1.0f, 2, 3, 2),
            PartPose.offset(-2.0f, 21.0f, -3.5f)
        );
        root.addOrReplaceChild(
            "leg_bl",
            CubeListBuilder.create().texOffs(36, 16).addBox(-1.0f, 0.0f, -1.0f, 2, 3, 2),
            PartPose.offset(2.0f, 21.0f, 3.5f)
        );
        root.addOrReplaceChild(
            "leg_br",
            CubeListBuilder.create().texOffs(44, 16).addBox(-1.0f, 0.0f, -1.0f, 2, 3, 2),
            PartPose.offset(-2.0f, 21.0f, 3.5f)
        );

        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(PastelPetRenderState state) {
        this.root().getAllParts().forEach(ModelPart::resetPose);

        this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
        this.head.xRot = state.xRot * Mth.DEG_TO_RAD;
        this.head.zRot = Mth.sin(state.ageInTicks * 0.06f) * 0.07f;

        if (state.isSitting) {
            this.body.y += 1.4f;
            this.body.xRot = -0.25f;
            this.head.y += 0.6f;
            this.legBl.xRot = -0.75f;
            this.legBr.xRot = -0.75f;
            this.legBl.y += 1.0f;
            this.legBr.y += 1.0f;
            this.legFl.xRot = -0.1f;
            this.legFr.xRot = -0.1f;
        } else {
            float swing = Mth.cos(state.walkAnimationPos * 0.9f) * 0.85f * state.walkAnimationSpeed;
            this.legFl.xRot = swing;
            this.legBr.xRot = swing;
            this.legFr.xRot = -swing;
            this.legBl.xRot = -swing;
        }

        float wagSpeed = state.isTamed ? 0.55f : 0.25f;
        float wagAmp = state.isTamed ? 0.55f : 0.25f;
        this.tail.yRot = Mth.sin(state.ageInTicks * wagSpeed) * wagAmp;
        PetMotion.apply(this.root(),state);
    }
}
