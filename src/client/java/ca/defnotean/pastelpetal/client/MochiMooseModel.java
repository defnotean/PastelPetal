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
 * 64x32 model for the Mochi Moose companion with blossom antlers, cozy scarf & bell, and gentle stride.
 */
public class MochiMooseModel extends EntityModel<PastelPetRenderState> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
        Identifier.fromNamespaceAndPath("pastelpetal", "mochi_moose"),
        "main"
    );

    private final ModelPart body;
    private final ModelPart scarf;
    private final ModelPart scarfTail;
    private final ModelPart bell;
    private final ModelPart tail;
    private final ModelPart head;
    private final ModelPart earLeft;
    private final ModelPart earRight;
    private final ModelPart legFl;
    private final ModelPart legFr;
    private final ModelPart legBl;
    private final ModelPart legBr;

    public MochiMooseModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.scarf = this.body.getChild("scarf");
        this.scarfTail = this.scarf.getChild("scarf_tail");
        this.bell = this.scarf.getChild("bell");
        this.tail = this.body.getChild("tail");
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
            CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, -3.0f, -5.0f, 8, 6, 10),
            PartPose.offset(0.0f, 15.0f, 0.0f)
        );
        PartDefinition scarf = body.addOrReplaceChild(
            "scarf",
            CubeListBuilder.create().texOffs(0, 16).addBox(-4.0f, -1.0f, -1.5f, 8, 2, 3),
            PartPose.offset(0.0f, -1.6f, -4.2f)
        );
        scarf.addOrReplaceChild(
            "scarf_tail",
            CubeListBuilder.create().texOffs(22, 16).addBox(-1.0f, 0.0f, -0.5f, 2, 4, 1),
            PartPose.offsetAndRotation(2.2f, 0.6f, -1.3f, -0.15f, 0.0f, 0.0f)
        );
        scarf.addOrReplaceChild(
            "bell",
            CubeListBuilder.create().texOffs(36, 20).addBox(-1.0f, 0.0f, -0.5f, 2, 2, 1),
            PartPose.offset(0.0f, 0.8f, -1.5f)
        );
        body.addOrReplaceChild(
            "tail",
            CubeListBuilder.create().texOffs(28, 16).addBox(-1.0f, -1.0f, 0.0f, 2, 2, 2),
            PartPose.offsetAndRotation(0.0f, -1.5f, 4.8f, 0.25f, 0.0f, 0.0f)
        );

        PartDefinition head = root.addOrReplaceChild(
            "head",
            CubeListBuilder.create().texOffs(36, 0).addBox(-3.5f, -5.0f, -5.0f, 7, 6, 6),
            PartPose.offset(0.0f, 12.5f, -4.5f)
        );
        head.addOrReplaceChild(
            "tuft",
            CubeListBuilder.create().texOffs(36, 23).addBox(-1.5f, -1.8f, -0.5f, 3, 2, 1),
            PartPose.offsetAndRotation(0.0f, -4.6f, -3.8f, -0.2f, 0.0f, 0.0f)
        );
        head.addOrReplaceChild(
            "muzzle",
            CubeListBuilder.create().texOffs(36, 12).addBox(-2.5f, -2.5f, -4.0f, 5, 4, 4),
            PartPose.offset(0.0f, 0.2f, -4.4f)
        );
        head.addOrReplaceChild(
            "ear_left",
            CubeListBuilder.create().texOffs(54, 12).addBox(0.0f, -1.0f, -0.5f, 3, 2, 1),
            PartPose.offsetAndRotation(3.2f, -3.2f, -1.5f, 0.0f, 0.0f, 0.25f)
        );
        head.addOrReplaceChild(
            "ear_right",
            CubeListBuilder.create().texOffs(54, 15).addBox(-3.0f, -1.0f, -0.5f, 3, 2, 1),
            PartPose.offsetAndRotation(-3.2f, -3.2f, -1.5f, 0.0f, 0.0f, -0.25f)
        );

        PartDefinition antlerBeamL = head.addOrReplaceChild(
            "antler_beam_l",
            CubeListBuilder.create().texOffs(54, 18).addBox(-1.0f, -3.0f, -0.5f, 2, 3, 1),
            PartPose.offsetAndRotation(1.9f, -4.8f, -2.0f, -0.12f, 0.0f, 0.35f)
        );
        antlerBeamL.addOrReplaceChild(
            "antler_palm_l",
            CubeListBuilder.create().texOffs(44, 20).addBox(-1.0f, -2.8f, -0.5f, 4, 3, 1),
            PartPose.offsetAndRotation(0.5f, -2.5f, 0.0f, 0.0f, 0.0f, 0.32f)
        );
        PartDefinition antlerBeamR = head.addOrReplaceChild(
            "antler_beam_r",
            CubeListBuilder.create().texOffs(54, 22).addBox(-1.0f, -3.0f, -0.5f, 2, 3, 1),
            PartPose.offsetAndRotation(-1.9f, -4.8f, -2.0f, -0.12f, 0.0f, -0.35f)
        );
        antlerBeamR.addOrReplaceChild(
            "antler_palm_r",
            CubeListBuilder.create().texOffs(44, 24).addBox(-3.0f, -2.8f, -0.5f, 4, 3, 1),
            PartPose.offsetAndRotation(-0.5f, -2.5f, 0.0f, 0.0f, 0.0f, -0.32f)
        );

        root.addOrReplaceChild(
            "leg_fl",
            CubeListBuilder.create().texOffs(0, 22).addBox(-1.0f, 0.0f, -1.0f, 2, 6, 2),
            PartPose.offset(2.4f, 18.0f, -3.5f)
        );
        root.addOrReplaceChild(
            "leg_fr",
            CubeListBuilder.create().texOffs(8, 22).addBox(-1.0f, 0.0f, -1.0f, 2, 6, 2),
            PartPose.offset(-2.4f, 18.0f, -3.5f)
        );
        root.addOrReplaceChild(
            "leg_bl",
            CubeListBuilder.create().texOffs(16, 22).addBox(-1.0f, 0.0f, -1.0f, 2, 6, 2),
            PartPose.offset(2.4f, 18.0f, 3.5f)
        );
        root.addOrReplaceChild(
            "leg_br",
            CubeListBuilder.create().texOffs(24, 22).addBox(-1.0f, 0.0f, -1.0f, 2, 6, 2),
            PartPose.offset(-2.4f, 18.0f, 3.5f)
        );

        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(PastelPetRenderState state) {
        this.root().getAllParts().forEach(ModelPart::resetPose);

        this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
        this.head.xRot = state.xRot * Mth.DEG_TO_RAD;
        this.head.zRot = Mth.sin(state.ageInTicks * 0.05f) * 0.05f;

        float earBob = Mth.sin(state.ageInTicks * 0.16f) * 0.07f;
        this.earLeft.zRot += earBob;
        this.earRight.zRot -= earBob;

        if (state.isSitting) {
            this.body.y += 3.0f;
            this.body.xRot = -0.15f;
            this.head.y += 2.6f;
            this.head.xRot += 0.10f;
            this.legFl.y += 3.2f;
            this.legFr.y += 3.2f;
            this.legFl.xRot = -1.15f;
            this.legFr.xRot = -1.15f;
            this.legBl.y += 3.2f;
            this.legBr.y += 3.2f;
            this.legBl.xRot = -1.25f;
            this.legBr.xRot = -1.25f;
            this.scarfTail.xRot += 0.12f;
        } else {
            float swing = Mth.cos(state.walkAnimationPos * 0.7f) * 0.75f * state.walkAnimationSpeed;
            this.legFl.xRot = swing;
            this.legBr.xRot = swing;
            this.legFr.xRot = -swing;
            this.legBl.xRot = -swing;

            float strideSway = Mth.sin(state.walkAnimationPos * 0.7f) * 0.14f * state.walkAnimationSpeed;
            this.scarfTail.xRot += Math.abs(strideSway);
            this.scarfTail.zRot = strideSway * 0.6f;
            this.bell.zRot = strideSway;
        }

        float bellSway = Mth.sin(state.ageInTicks * 0.12f) * 0.06f;
        this.bell.zRot += bellSway;
        this.tail.yRot = Mth.sin(state.ageInTicks * (state.isTamed ? 0.35f : 0.18f)) * 0.35f;
        PetMotion.apply(this.root(),state);
    }
}
