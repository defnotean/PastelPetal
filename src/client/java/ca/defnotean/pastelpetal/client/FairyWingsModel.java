package ca.defnotean.pastelpetal.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * 64x32 wearable player chest wing model matching the fairy_wings_layer.png UV contract.
 */
public class FairyWingsModel extends EntityModel<HumanoidRenderState> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
        Identifier.fromNamespaceAndPath("pastelpetal", "fairy_wings"),
        "main"
    );

    private final ModelPart wingLeft;
    private final ModelPart wingRight;

    public FairyWingsModel(ModelPart root) {
        super(root, RenderTypes::entityTranslucent);
        ModelPart body = root.getChild("body");
        this.wingLeft = body.getChild("wing_left");
        this.wingRight = body.getChild("wing_right");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Mirrors HumanoidModel's "body" child so ArmorRenderer.submitTransformCopyingModel copies player torso motion.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        body.addOrReplaceChild(
            "wing_left",
            CubeListBuilder.create().texOffs(0, 0).addBox(0.0f, -4.0f, 0.0f, 12, 14, 1),
            PartPose.offsetAndRotation(1.5f, 4.0f, 2.2f, 0.08f, -0.4f, 0.0f)
        );
        body.addOrReplaceChild(
            "wing_right",
            CubeListBuilder.create().texOffs(26, 0).addBox(-12.0f, -4.0f, 0.0f, 12, 14, 1),
            PartPose.offsetAndRotation(-1.5f, 4.0f, 2.2f, 0.08f, 0.4f, 0.0f)
        );

        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        // Only reset wing poses so the copied player body transform (crouch/lean) is preserved.
        this.wingLeft.resetPose();
        this.wingRight.resetPose();

        float flutterSpeed = 0.22f + state.walkAnimationSpeed * 0.45f;
        float flutterAmplitude = 0.22f + state.walkAnimationSpeed * 0.35f;
        float flap = Mth.sin(state.ageInTicks * flutterSpeed) * flutterAmplitude;

        this.wingLeft.yRot -= flap;
        this.wingRight.yRot += flap;
    }
}
