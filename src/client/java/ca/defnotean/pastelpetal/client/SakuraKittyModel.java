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
 * 64x32 model for the Sakura Kitty companion with dainty walk, upright swaying tail, and cozy sit pose.
 */
public class SakuraKittyModel extends EntityModel<PastelPetRenderState> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
        Identifier.fromNamespaceAndPath("pastelpetal", "sakura_kitty"),
        "main"
    );

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart legFl;
    private final ModelPart legFr;
    private final ModelPart legBl;
    private final ModelPart legBr;

    public SakuraKittyModel(ModelPart root) {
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
            CubeListBuilder.create().texOffs(0, 0).addBox(-3.0f, -2.5f, -4.5f, 6, 5, 9),
            PartPose.offset(0.0f, 19.0f, 0.0f)
        );
        PartDefinition collar = body.addOrReplaceChild(
            "collar",
            CubeListBuilder.create().texOffs(30, 10).addBox(-3.0f, -1.0f, -1.0f, 6, 2, 2),
            PartPose.offset(0.0f, -1.2f, -4.2f)
        );
        collar.addOrReplaceChild(
            "bell",
            CubeListBuilder.create().texOffs(46, 10).addBox(-1.0f, 0.0f, -1.0f, 2, 2, 1),
            PartPose.offset(0.0f, 0.5f, -0.6f)
        );
        body.addOrReplaceChild(
            "tail",
            CubeListBuilder.create().texOffs(32, 15).addBox(-1.0f, -1.0f, 0.0f, 2, 2, 6),
            PartPose.offsetAndRotation(0.0f, -1.5f, 4.2f, 0.65f, 0.0f, 0.0f)
        );

        PartDefinition head = root.addOrReplaceChild(
            "head",
            CubeListBuilder.create().texOffs(30, 0).addBox(-3.0f, -4.0f, -5.0f, 6, 5, 5),
            PartPose.offset(0.0f, 17.5f, -3.8f)
        );
        head.addOrReplaceChild(
            "ear_left",
            CubeListBuilder.create().texOffs(52, 0).addBox(-1.0f, -2.0f, -0.5f, 2, 2, 1),
            PartPose.offset(1.9f, -4.0f, -1.8f)
        );
        head.addOrReplaceChild(
            "ear_right",
            CubeListBuilder.create().texOffs(58, 0).addBox(-1.0f, -2.0f, -0.5f, 2, 2, 1),
            PartPose.offset(-1.9f, -4.0f, -1.8f)
        );

        root.addOrReplaceChild(
            "leg_fl",
            CubeListBuilder.create().texOffs(0, 15).addBox(-1.0f, 0.0f, -1.0f, 2, 3, 2),
            PartPose.offset(1.8f, 21.0f, -3.0f)
        );
        root.addOrReplaceChild(
            "leg_fr",
            CubeListBuilder.create().texOffs(8, 15).addBox(-1.0f, 0.0f, -1.0f, 2, 3, 2),
            PartPose.offset(-1.8f, 21.0f, -3.0f)
        );
        root.addOrReplaceChild(
            "leg_bl",
            CubeListBuilder.create().texOffs(16, 15).addBox(-1.0f, 0.0f, -1.0f, 2, 3, 2),
            PartPose.offset(1.8f, 21.0f, 3.0f)
        );
        root.addOrReplaceChild(
            "leg_br",
            CubeListBuilder.create().texOffs(24, 15).addBox(-1.0f, 0.0f, -1.0f, 2, 3, 2),
            PartPose.offset(-1.8f, 21.0f, 3.0f)
        );

        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(PastelPetRenderState state) {
        this.root().getAllParts().forEach(ModelPart::resetPose);

        this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
        this.head.xRot = state.xRot * Mth.DEG_TO_RAD;

        if (state.isSitting) {
            this.body.y += 1.6f;
            this.body.xRot = -0.35f;
            this.head.y += 0.5f;
            this.legBl.xRot = -0.8f;
            this.legBr.xRot = -0.8f;
            this.legBl.y += 1.0f;
            this.legBr.y += 1.0f;
            this.tail.xRot = 0.2f;
        } else {
            float swing = Mth.cos(state.walkAnimationPos * 0.75f) * 0.65f * state.walkAnimationSpeed;
            this.legFl.xRot = swing;
            this.legBr.xRot = swing;
            this.legFr.xRot = -swing;
            this.legBl.xRot = -swing;
            this.tail.xRot += Mth.sin(state.ageInTicks * 0.12f) * 0.08f;
        }

        this.tail.yRot = Mth.sin(state.ageInTicks * 0.14f) * 0.35f;
        PetMotion.apply(this.root(),state);
    }
}
