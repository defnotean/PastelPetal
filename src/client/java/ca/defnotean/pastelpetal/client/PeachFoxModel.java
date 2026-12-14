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
 * 64x32 model for the Peach Fox companion with perky ears, fluffy curled tail, and cozy resting pose.
 */
public class PeachFoxModel extends EntityModel<PastelPetRenderState> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
        Identifier.fromNamespaceAndPath("pastelpetal", "peach_fox"),
        "main"
    );

    private final ModelPart body;
    private final ModelPart tail;
    private final ModelPart tailTip;
    private final ModelPart head;
    private final ModelPart earLeft;
    private final ModelPart earRight;
    private final ModelPart legFl;
    private final ModelPart legFr;
    private final ModelPart legBl;
    private final ModelPart legBr;

    public PeachFoxModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.tail = this.body.getChild("tail");
        this.tailTip = this.tail.getChild("tail_tip");
        this.head = root.getChild("head");
        this.earLeft = this.head.getChild("ear_left");
        this.earRight = this.head.getChild("ear_right");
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
            CubeListBuilder.create().texOffs(0, 0).addBox(-3.0f, -2.5f, -4.5f, 6, 5, 9),
            PartPose.offset(0.0f, 18.5f, 0.0f)
        );
        body.addOrReplaceChild(
            "chest_ruff",
            CubeListBuilder.create().texOffs(38, 10).addBox(-2.5f, -1.0f, -1.5f, 5, 3, 2),
            PartPose.offset(0.0f, -0.4f, -3.9f)
        );
        body.addOrReplaceChild(
            "ribbon",
            CubeListBuilder.create().texOffs(0, 14).addBox(-3.0f, -1.0f, -1.0f, 6, 2, 2),
            PartPose.offset(0.0f, -1.7f, -4.1f)
        );
        PartDefinition tail = body.addOrReplaceChild(
            "tail",
            CubeListBuilder.create().texOffs(0, 18).addBox(-2.0f, -2.0f, 0.0f, 4, 4, 7),
            PartPose.offsetAndRotation(0.0f, -0.8f, 4.0f, 0.22f, 0.0f, 0.0f)
        );
        tail.addOrReplaceChild(
            "tail_tip",
            CubeListBuilder.create().texOffs(22, 18).addBox(-1.5f, -1.5f, 0.0f, 3, 3, 3),
            PartPose.offsetAndRotation(0.0f, 0.0f, 6.5f, 0.12f, 0.0f, 0.0f)
        );

        PartDefinition head = root.addOrReplaceChild(
            "head",
            CubeListBuilder.create().texOffs(30, 0).addBox(-3.0f, -4.5f, -4.5f, 6, 5, 5),
            PartPose.offset(0.0f, 17.5f, -3.8f)
        );
        head.addOrReplaceChild(
            "snout",
            CubeListBuilder.create().texOffs(52, 0).addBox(-1.5f, -1.8f, -3.0f, 3, 2, 3),
            PartPose.offset(0.0f, 0.3f, -4.2f)
        );
        PartDefinition earLeft = head.addOrReplaceChild(
            "ear_left",
            CubeListBuilder.create().texOffs(52, 5).addBox(-1.0f, -3.0f, -0.5f, 2, 3, 1),
            PartPose.offsetAndRotation(2.0f, -4.2f, -1.6f, 0.0f, 0.0f, 0.16f)
        );
        earLeft.addOrReplaceChild(
            "ear_tip_left",
            CubeListBuilder.create().texOffs(30, 10).addBox(-0.5f, -1.0f, -0.5f, 1, 1, 1),
            PartPose.offset(0.0f, -3.0f, 0.0f)
        );
        PartDefinition earRight = head.addOrReplaceChild(
            "ear_right",
            CubeListBuilder.create().texOffs(58, 5).addBox(-1.0f, -3.0f, -0.5f, 2, 3, 1),
            PartPose.offsetAndRotation(-2.0f, -4.2f, -1.6f, 0.0f, 0.0f, -0.16f)
        );
        earRight.addOrReplaceChild(
            "ear_tip_right",
            CubeListBuilder.create().texOffs(34, 10).addBox(-0.5f, -1.0f, -0.5f, 1, 1, 1),
            PartPose.offset(0.0f, -3.0f, 0.0f)
        );

        root.addOrReplaceChild(
            "leg_fl",
            CubeListBuilder.create().texOffs(34, 18).addBox(-1.0f, 0.0f, -1.0f, 2, 4, 2),
            PartPose.offset(1.8f, 20.0f, -3.0f)
        );
        root.addOrReplaceChild(
            "leg_fr",
            CubeListBuilder.create().texOffs(42, 18).addBox(-1.0f, 0.0f, -1.0f, 2, 4, 2),
            PartPose.offset(-1.8f, 20.0f, -3.0f)
        );
        root.addOrReplaceChild(
            "leg_bl",
            CubeListBuilder.create().texOffs(50, 18).addBox(-1.0f, 0.0f, -1.0f, 2, 4, 2),
            PartPose.offset(1.8f, 20.0f, 3.0f)
        );
        root.addOrReplaceChild(
            "leg_br",
            CubeListBuilder.create().texOffs(34, 24).addBox(-1.0f, 0.0f, -1.0f, 2, 4, 2),
            PartPose.offset(-1.8f, 20.0f, 3.0f)
        );

        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(PastelPetRenderState state) {
        this.root().getAllParts().forEach(ModelPart::resetPose);

        this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
        this.head.xRot = state.xRot * Mth.DEG_TO_RAD;
        this.head.zRot = Mth.sin(state.ageInTicks * 0.07f) * 0.08f;

        float earTwitch = Mth.sin(state.ageInTicks * 0.22f) * 0.06f;
        this.earLeft.zRot += earTwitch;
        this.earRight.zRot -= Mth.sin(state.ageInTicks * 0.19f + 1.1f) * 0.06f;

        if (state.isSitting) {
            this.body.y += 2.2f;
            this.body.xRot = -0.18f;
            this.head.y += 1.6f;
            this.head.xRot += 0.12f;
            this.legFl.y += 1.6f;
            this.legFr.y += 1.6f;
            this.legFl.xRot = -0.95f;
            this.legFr.xRot = -0.95f;
            this.legBl.y += 1.8f;
            this.legBr.y += 1.8f;
            this.legBl.xRot = -1.15f;
            this.legBr.xRot = -1.15f;

            // Curl the fluffy tail cozy around the fox's side when resting
            this.tail.xRot = -0.12f;
            this.tail.yRot = 1.05f + Mth.sin(state.ageInTicks * 0.08f) * 0.08f;
            this.tailTip.yRot = 0.72f + Mth.sin(state.ageInTicks * 0.08f - 0.6f) * 0.10f;
        } else {
            float swing = Mth.cos(state.walkAnimationPos * 0.85f) * 0.82f * state.walkAnimationSpeed;
            this.legFl.xRot = swing;
            this.legBr.xRot = swing;
            this.legFr.xRot = -swing;
            this.legBl.xRot = -swing;

            float trotBob = Math.abs(Mth.sin(state.walkAnimationPos * 0.85f)) * 0.45f * state.walkAnimationSpeed;
            this.body.y -= trotBob;
            this.head.y -= trotBob * 0.8f;

            float wagSpeed = state.isTamed ? 0.35f : 0.18f;
            float wagAmp = state.isTamed ? 0.42f : 0.22f;
            this.tail.yRot = Mth.sin(state.ageInTicks * wagSpeed) * wagAmp;
            this.tail.xRot += Mth.sin(state.walkAnimationPos * 0.85f) * 0.12f * state.walkAnimationSpeed;
            this.tailTip.yRot = Mth.sin(state.ageInTicks * wagSpeed - 0.7f) * (wagAmp * 0.55f);
        }
        PetMotion.apply(this.root(),state);
    }
}
