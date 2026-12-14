package ca.defnotean.pastelpetal.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * 64x32 translucent model for the Star Fairy companion with floating halo and fluttering fairy wings.
 */
public class StarFairyModel extends EntityModel<PastelPetRenderState> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
        Identifier.fromNamespaceAndPath("pastelpetal", "star_fairy"),
        "main"
    );

    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart armLeft;
    private final ModelPart armRight;
    private final ModelPart wingLeft;
    private final ModelPart wingRight;
    private final ModelPart halo;

    public StarFairyModel(ModelPart root) {
        super(root, RenderTypes::entityTranslucent);
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.armLeft = this.body.getChild("arm_left");
        this.armRight = this.body.getChild("arm_right");
        this.wingLeft = this.body.getChild("wing_left");
        this.wingRight = this.body.getChild("wing_right");
        this.halo = this.head.getChild("halo");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition head = root.addOrReplaceChild(
            "head",
            CubeListBuilder.create().texOffs(0, 0).addBox(-2.5f, -5.0f, -2.5f, 5, 5, 5),
            PartPose.offset(0.0f, 14.5f, 0.0f)
        );
        head.addOrReplaceChild(
            "halo",
            CubeListBuilder.create().texOffs(28, 11).addBox(-2.0f, -2.0f, -0.5f, 4, 2, 1),
            PartPose.offsetAndRotation(0.0f, -6.2f, 0.0f, 1.35f, 0.0f, 0.0f)
        );

        PartDefinition body = root.addOrReplaceChild(
            "body",
            CubeListBuilder.create().texOffs(20, 0).addBox(-2.0f, 0.0f, -1.5f, 4, 5, 3),
            PartPose.offset(0.0f, 14.5f, 0.0f)
        );
        body.addOrReplaceChild(
            "arm_left",
            CubeListBuilder.create().texOffs(34, 0).addBox(-0.5f, 0.0f, -0.5f, 1, 4, 1),
            PartPose.offsetAndRotation(2.5f, 0.5f, 0.0f, -0.35f, 0.0f, -0.15f)
        );
        body.addOrReplaceChild(
            "arm_right",
            CubeListBuilder.create().texOffs(38, 0).addBox(-0.5f, 0.0f, -0.5f, 1, 4, 1),
            PartPose.offsetAndRotation(-2.5f, 0.5f, 0.0f, -0.35f, 0.0f, 0.15f)
        );
        body.addOrReplaceChild(
            "wing_left",
            CubeListBuilder.create().texOffs(0, 11).addBox(0.0f, -4.0f, 0.0f, 6, 8, 1),
            PartPose.offsetAndRotation(1.0f, 2.0f, 1.5f, 0.0f, -0.45f, 0.0f)
        );
        body.addOrReplaceChild(
            "wing_right",
            CubeListBuilder.create().texOffs(14, 11).addBox(-6.0f, -4.0f, 0.0f, 6, 8, 1),
            PartPose.offsetAndRotation(-1.0f, 2.0f, 1.5f, 0.0f, 0.45f, 0.0f)
        );

        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(PastelPetRenderState state) {
        this.root().getAllParts().forEach(ModelPart::resetPose);

        this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
        this.head.xRot = state.xRot * Mth.DEG_TO_RAD;

        float hover = Mth.sin(state.ageInTicks * 0.14f) * 0.9f;
        this.head.y += hover;
        this.body.y += hover;
        this.halo.y -= hover * 0.25f;
        this.halo.yRot = state.ageInTicks * 0.05f;

        float flap = Mth.sin(state.flapTime) * 0.45f;
        this.wingLeft.yRot -= flap;
        this.wingRight.yRot += flap;

        float armWave = Mth.sin(state.ageInTicks * 0.16f) * 0.15f;
        this.armLeft.xRot += armWave;
        this.armRight.xRot -= armWave;
        if (!state.isSitting) {
            this.body.xRot = Math.min(0.35f, state.walkAnimationSpeed * 0.4f);
        }
        PetMotion.apply(this.root(),state);
    }
}
