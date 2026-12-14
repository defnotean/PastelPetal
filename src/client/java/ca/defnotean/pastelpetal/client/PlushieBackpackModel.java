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
 * 128x128 2x fine-voxel sculpted chibi plushie backpack model for player chest equipment.
 */
public class PlushieBackpackModel extends EntityModel<HumanoidRenderState> {
    public enum Variant {
        BUNNY("bunny"),
        FOX("fox"),
        BEAR("bear"),
        MOOSE("moose");

        public final String id;

        Variant(String id) {
            this.id = id;
        }
    }

    private final ModelPart pouch;
    private final ModelPart earLBase;
    private final ModelPart earRBase;
    private final ModelPart tailBase;

    public PlushieBackpackModel(ModelPart root) {
        super(root, RenderTypes::entityCutout);
        ModelPart body = root.getChild("body");
        this.pouch = body.getChild("pouch");
        this.earLBase = this.pouch.hasChild("ear_l_base") ? this.pouch.getChild("ear_l_base") : null;
        this.earRBase = this.pouch.hasChild("ear_r_base") ? this.pouch.getChild("ear_r_base") : null;
        this.tailBase = this.pouch.hasChild("tail_base") ? this.pouch.getChild("tail_base") : null;
    }

    public static ModelLayerLocation layerLocation(Variant v) {
        return new ModelLayerLocation(Identifier.fromNamespaceAndPath("pastelpetal", v.id + "_backpack"), "main");
    }

    private static PartDefinition addBoxPart(
        PartDefinition parent,
        String name,
        int u,
        int v,
        float x,
        float y,
        float z,
        int w,
        int h,
        int d,
        PartPose pose
    ) {
        return parent.addOrReplaceChild(
            name,
            CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d),
            pose
        );
    }

    public static LayerDefinition createBodyLayer(Variant v) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Mirrors HumanoidModel's "body" child so ArmorRenderer.submitTransformCopyingModel inherits crouch/lean.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        // Scale 0.5f on pouch so 2 model units = 1 Minecraft pixel (128x128 fine-voxel UV).
        PartDefinition pouch = body.addOrReplaceChild("pouch", CubeListBuilder.create(), PartPose.ZERO.withScale(0.5f));

        addBoxPart(pouch, "body_core", 0, 0, -6.0f, 9.0f, 4.0f, 12, 10, 8, PartPose.ZERO);
        addBoxPart(pouch, "body_bevel", 40, 0, -7.0f, 10.0f, 5.0f, 14, 8, 6, PartPose.ZERO);
        addBoxPart(pouch, "plush_head", 0, 18, -6.0f, 1.0f, 5.5f, 12, 9, 8, PartPose.ZERO);
        addBoxPart(pouch, "head_crown", 40, 18, -5.0f, 0.0f, 6.5f, 10, 2, 6, PartPose.ZERO);
        addBoxPart(pouch, "pocket", 80, 0, -4.5f, 12.5f, 11.5f, 9, 6, 2, PartPose.ZERO);
        addBoxPart(pouch, "strap_l", 80, 10, 4.4f, 0.4f, -4.4f, 2, 18, 10, PartPose.ZERO);
        addBoxPart(pouch, "strap_r", 104, 10, -6.4f, 0.4f, -4.4f, 2, 18, 10, PartPose.ZERO);
        addBoxPart(pouch, "arm_l", 0, 36, -1.5f, 0.0f, -1.5f, 3, 5, 3,
            PartPose.offsetAndRotation(6.3f, 10.5f, 10.2f, -0.35f, 0.0f, 0.35f));
        addBoxPart(pouch, "arm_r", 12, 36, -1.5f, 0.0f, -1.5f, 3, 5, 3,
            PartPose.offsetAndRotation(-6.3f, 10.5f, 10.2f, -0.35f, 0.0f, -0.35f));
        addBoxPart(pouch, "foot_l", 24, 36, -1.5f, -1.5f, 0.0f, 3, 3, 3,
            PartPose.offsetAndRotation(3.8f, 18.2f, 10.5f, -0.15f, -0.2f, 0.0f));
        addBoxPart(pouch, "foot_r", 36, 36, -1.5f, -1.5f, 0.0f, 3, 3, 3,
            PartPose.offsetAndRotation(-3.8f, 18.2f, 10.5f, -0.15f, 0.2f, 0.0f));

        switch (v) {
            case BUNNY -> {
                addBoxPart(pouch, "cheeks", 0, 60, -7.0f, 5.5f, 6.5f, 14, 4, 6, PartPose.ZERO);
                PartDefinition earLBase = addBoxPart(pouch, "ear_l_base", 0, 48, -1.5f, -6.0f, -1.0f, 3, 6, 2,
                    PartPose.offsetAndRotation(3.5f, 1.5f, 10.5f, -0.15f, 0.0f, 0.35f));
                addBoxPart(earLBase, "ear_l_flop", 10, 48, -1.5f, -5.0f, -1.0f, 3, 5, 2,
                    PartPose.offsetAndRotation(0.0f, -5.5f, 0.0f, -0.25f, 0.0f, 0.85f));
                PartDefinition earRBase = addBoxPart(pouch, "ear_r_base", 20, 48, -1.5f, -6.0f, -1.0f, 3, 6, 2,
                    PartPose.offsetAndRotation(-3.5f, 1.5f, 10.5f, -0.15f, 0.0f, -0.35f));
                addBoxPart(earRBase, "ear_r_flop", 30, 48, -1.5f, -5.0f, -1.0f, 3, 5, 2,
                    PartPose.offsetAndRotation(0.0f, -5.5f, 0.0f, -0.25f, 0.0f, -0.85f));
                addBoxPart(pouch, "bow", 40, 48, -2.5f, -1.0f, -0.5f, 5, 2, 1,
                    PartPose.offset(0.0f, 10.5f, 13.0f));
            }
            case FOX -> {
                addBoxPart(pouch, "cheeks", 0, 48, -7.0f, 5.5f, 6.5f, 14, 4, 6, PartPose.ZERO);
                addBoxPart(pouch, "snout", 40, 48, -2.0f, 6.2f, 12.8f, 4, 3, 2, PartPose.ZERO);
                PartDefinition earLBase = addBoxPart(pouch, "ear_l_base", 52, 48, -2.0f, -4.0f, -1.0f, 4, 4, 2,
                    PartPose.offsetAndRotation(3.8f, 1.5f, 10.5f, -0.12f, 0.0f, 0.22f));
                addBoxPart(earLBase, "ear_l_tip", 64, 48, -1.0f, -2.0f, -1.0f, 2, 2, 2,
                    PartPose.offset(0.0f, -4.0f, 0.0f));
                PartDefinition earRBase = addBoxPart(pouch, "ear_r_base", 72, 48, -2.0f, -4.0f, -1.0f, 4, 4, 2,
                    PartPose.offsetAndRotation(-3.8f, 1.5f, 10.5f, -0.12f, 0.0f, -0.22f));
                addBoxPart(earRBase, "ear_r_tip", 84, 48, -1.0f, -2.0f, -1.0f, 2, 2, 2,
                    PartPose.offset(0.0f, -4.0f, 0.0f));
                addBoxPart(pouch, "hair_bow", 92, 48, -2.0f, -1.0f, -0.5f, 4, 2, 1,
                    PartPose.offsetAndRotation(3.2f, 1.8f, 13.2f, 0.0f, 0.0f, 0.28f));
                PartDefinition tailBase = addBoxPart(pouch, "tail_base", 0, 60, -1.5f, -1.5f, 0.0f, 3, 3, 6,
                    PartPose.offsetAndRotation(5.2f, 16.5f, 10.5f, -0.35f, 0.65f, 0.0f));
                addBoxPart(tailBase, "tail_tip", 18, 60, -1.5f, -1.5f, 0.0f, 3, 3, 3,
                    PartPose.offsetAndRotation(0.0f, 0.0f, 5.5f, 0.25f, 0.25f, 0.0f));
            }
            case BEAR -> {
                addBoxPart(pouch, "snout", 0, 48, -2.5f, 5.8f, 12.8f, 5, 3, 2, PartPose.ZERO);
                addBoxPart(pouch, "ear_l", 14, 48, -2.0f, -4.0f, -1.0f, 4, 4, 2,
                    PartPose.offsetAndRotation(4.4f, 1.5f, 10.5f, -0.10f, 0.0f, 0.25f));
                addBoxPart(pouch, "ear_r", 26, 48, -2.0f, -4.0f, -1.0f, 4, 4, 2,
                    PartPose.offsetAndRotation(-4.4f, 1.5f, 10.5f, -0.10f, 0.0f, -0.25f));
                addBoxPart(pouch, "bow", 38, 48, -3.0f, 9.2f, 12.2f, 6, 3, 2, PartPose.ZERO);
            }
            case MOOSE -> {
                addBoxPart(pouch, "muzzle", 0, 48, -3.5f, 5.5f, 12.4f, 7, 4, 3, PartPose.ZERO);
                addBoxPart(pouch, "ear_l", 20, 48, 0.0f, -1.0f, -1.0f, 4, 2, 2,
                    PartPose.offsetAndRotation(6.0f, 3.8f, 10.5f, 0.0f, 0.0f, 0.25f));
                addBoxPart(pouch, "ear_r", 32, 48, -4.0f, -1.0f, -1.0f, 4, 2, 2,
                    PartPose.offsetAndRotation(-6.0f, 3.8f, 10.5f, 0.0f, 0.0f, -0.25f));
                PartDefinition antlerLBeam = addBoxPart(pouch, "antler_l_beam", 44, 48, -1.0f, -4.0f, -1.0f, 2, 4, 2,
                    PartPose.offsetAndRotation(3.4f, 1.2f, 10.5f, -0.15f, 0.0f, 0.32f));
                addBoxPart(antlerLBeam, "antler_l_palm", 52, 48, -1.0f, -4.0f, -1.0f, 6, 4, 2,
                    PartPose.offsetAndRotation(1.2f, -3.5f, 0.0f, 0.0f, 0.0f, 0.28f));
                PartDefinition antlerRBeam = addBoxPart(pouch, "antler_r_beam", 68, 48, -1.0f, -4.0f, -1.0f, 2, 4, 2,
                    PartPose.offsetAndRotation(-3.4f, 1.2f, 10.5f, -0.15f, 0.0f, -0.32f));
                addBoxPart(antlerRBeam, "antler_r_palm", 76, 48, -5.0f, -4.0f, -1.0f, 6, 4, 2,
                    PartPose.offsetAndRotation(-1.2f, -3.5f, 0.0f, 0.0f, 0.0f, -0.28f));
                addBoxPart(antlerRBeam, "blossom", 92, 48, -1.5f, -1.5f, -0.5f, 3, 3, 1,
                    PartPose.offset(0.8f, -0.5f, 1.0f));
                addBoxPart(pouch, "scarf", 0, 60, -6.5f, 8.8f, 4.8f, 13, 3, 9, PartPose.ZERO);
                addBoxPart(pouch, "scarf_tail", 44, 60, -1.5f, 0.0f, -0.5f, 3, 5, 1,
                    PartPose.offsetAndRotation(2.8f, 11.4f, 13.0f, -0.10f, 0.0f, -0.08f));
            }
        }

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        // Only reset pouch pose so the copied player body transform (crouch/lean) is preserved,
        // while restoring scale = 0.5f cleanly.
        this.pouch.resetPose();

        float walkBob = Math.abs(Mth.sin(state.walkAnimationPos * 0.6662f)) * state.walkAnimationSpeed;
        this.pouch.y -= walkBob * 0.45f;
        this.pouch.xRot += walkBob * 0.06f;
        this.pouch.zRot += Mth.cos(state.walkAnimationPos * 0.6662f) * state.walkAnimationSpeed * 0.03f;

        if (this.earLBase != null) {
            this.earLBase.resetPose();
            this.earLBase.xRot += Mth.sin(state.ageInTicks * 0.14f) * 0.05f + walkBob * 0.10f;
            this.earLBase.zRot += Mth.sin(state.ageInTicks * 0.11f) * 0.04f;
        }
        if (this.earRBase != null) {
            this.earRBase.resetPose();
            this.earRBase.xRot += Mth.sin(state.ageInTicks * 0.14f + 0.6f) * 0.05f + walkBob * 0.10f;
            this.earRBase.zRot -= Mth.sin(state.ageInTicks * 0.11f + 0.6f) * 0.04f;
        }
        if (this.tailBase != null) {
            this.tailBase.resetPose();
            this.tailBase.yRot += Mth.sin(state.ageInTicks * 0.22f) * 0.18f;
            this.tailBase.xRot += walkBob * 0.12f;
        }
    }
}
