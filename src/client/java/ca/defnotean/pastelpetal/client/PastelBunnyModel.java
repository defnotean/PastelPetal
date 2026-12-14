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
 * 64x32 model for the Pastel Bunny companion with bouncing floppy ears, hops, and sit crouch.
 */
public class PastelBunnyModel extends EntityModel<PastelPetRenderState> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
        Identifier.fromNamespaceAndPath("pastelpetal", "pastel_bunny"),
        "main"
    );

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart earLeft;
    private final ModelPart earRight;
    private final ModelPart tail;
    private final ModelPart frontLegL;
    private final ModelPart frontLegR;
    private final ModelPart backLegL;
    private final ModelPart backLegR;

    public PastelBunnyModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.earLeft = this.head.getChild("ear_left");
        this.earRight = this.head.getChild("ear_right");
        this.tail = this.body.getChild("tail");
        this.frontLegL = root.getChild("front_leg_l");
        this.frontLegR = root.getChild("front_leg_r");
        this.backLegL = root.getChild("back_leg_l");
        this.backLegR = root.getChild("back_leg_r");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = root.addOrReplaceChild(
            "body",
            CubeListBuilder.create().texOffs(0, 0).addBox(-3.0f, -2.0f, -4.0f, 6, 5, 8),
            PartPose.offset(0.0f, 19.0f, 0.0f)
        );
        body.addOrReplaceChild(
            "ribbon",
            CubeListBuilder.create().texOffs(50, 6).addBox(-2.0f, -1.0f, -0.5f, 4, 2, 1),
            PartPose.offset(0.0f, -0.5f, -4.2f)
        );
        body.addOrReplaceChild(
            "tail",
            CubeListBuilder.create().texOffs(28, 10).addBox(-1.5f, -1.5f, 0.0f, 3, 3, 3),
            PartPose.offset(0.0f, 0.5f, 3.8f)
        );

        PartDefinition head = root.addOrReplaceChild(
            "head",
            CubeListBuilder.create().texOffs(28, 0).addBox(-3.0f, -5.0f, -5.0f, 6, 5, 5),
            PartPose.offset(0.0f, 18.0f, -3.5f)
        );
        head.addOrReplaceChild(
            "ear_left",
            CubeListBuilder.create().texOffs(50, 0).addBox(-1.0f, -5.0f, -0.5f, 2, 5, 1),
            PartPose.offsetAndRotation(1.8f, -4.5f, -1.5f, -0.15f, 0.0f, 0.25f)
        );
        head.addOrReplaceChild(
            "ear_right",
            CubeListBuilder.create().texOffs(56, 0).addBox(-1.0f, -5.0f, -0.5f, 2, 5, 1),
            PartPose.offsetAndRotation(-1.8f, -4.5f, -1.5f, -0.15f, 0.0f, -0.25f)
        );

        root.addOrReplaceChild(
            "front_leg_l",
            CubeListBuilder.create().texOffs(0, 14).addBox(-1.0f, 0.0f, -1.0f, 2, 3, 2),
            PartPose.offset(1.6f, 21.0f, -2.5f)
        );
        root.addOrReplaceChild(
            "front_leg_r",
            CubeListBuilder.create().texOffs(8, 14).addBox(-1.0f, 0.0f, -1.0f, 2, 3, 2),
            PartPose.offset(-1.6f, 21.0f, -2.5f)
        );
        root.addOrReplaceChild(
            "back_leg_l",
            CubeListBuilder.create().texOffs(16, 14).addBox(-1.0f, 0.0f, -1.5f, 2, 3, 3),
            PartPose.offset(2.0f, 21.0f, 2.0f)
        );
        root.addOrReplaceChild(
            "back_leg_r",
            CubeListBuilder.create().texOffs(26, 16).addBox(-1.0f, 0.0f, -1.5f, 2, 3, 3),
            PartPose.offset(-2.0f, 21.0f, 2.0f)
        );

        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(PastelPetRenderState state) {
        this.root().getAllParts().forEach(ModelPart::resetPose);

        this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
        this.head.xRot = state.xRot * Mth.DEG_TO_RAD;

        float earBob = Mth.sin(state.ageInTicks * 0.14f) * 0.08f;
        this.earLeft.zRot += earBob;
        this.earRight.zRot -= earBob;

        if (state.isSitting) {
            this.body.y += 1.5f;
            this.body.xRot = -0.18f;
            this.head.y += 1.2f;
            this.frontLegL.y += 0.8f;
            this.frontLegR.y += 0.8f;
            this.backLegL.xRot = -0.55f;
            this.backLegR.xRot = -0.55f;
            this.backLegL.y += 0.8f;
            this.backLegR.y += 0.8f;
        } else {
            float walkPos = state.walkAnimationPos;
            float walkSpeed = state.walkAnimationSpeed;
            float hopSwing = Mth.sin(walkPos * 0.85f) * 0.85f * walkSpeed;
            float hopLift = Math.abs(Mth.sin(walkPos * 0.85f)) * 1.1f * walkSpeed;

            this.body.y -= hopLift;
            this.head.y -= hopLift * 0.9f;
            this.frontLegL.xRot = hopSwing;
            this.frontLegR.xRot = hopSwing;
            this.backLegL.xRot = -hopSwing;
            this.backLegR.xRot = -hopSwing;
            this.earLeft.xRot -= hopLift * 0.2f;
            this.earRight.xRot -= hopLift * 0.2f;
        }

        this.tail.yRot = Mth.sin(state.ageInTicks * 0.2f) * 0.12f;
        PetMotion.apply(this.root(),state);
    }
}
