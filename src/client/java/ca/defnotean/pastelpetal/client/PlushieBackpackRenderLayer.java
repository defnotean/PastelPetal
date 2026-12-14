package ca.defnotean.pastelpetal.client;

import ca.defnotean.pastelpetal.gameplay.ModAttachments;
import ca.defnotean.pastelpetal.item.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Renders the player's equipped plushie backpack from the synced backpack attachment.
 */
public class PlushieBackpackRenderLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private record BackpackVisual(PlushieBackpackModel model, Identifier texture) {
    }

    private final Map<Item, BackpackVisual> visuals;

    public PlushieBackpackRenderLayer(
        RenderLayerParent<AvatarRenderState, PlayerModel> parent,
        EntityRendererProvider.Context ctx
    ) {
        super(parent);
        this.visuals = Map.of(
            ModItems.BUNNY_BACKPACK, createVisual(ctx, PlushieBackpackModel.Variant.BUNNY),
            ModItems.FOX_BACKPACK, createVisual(ctx, PlushieBackpackModel.Variant.FOX),
            ModItems.BEAR_BACKPACK, createVisual(ctx, PlushieBackpackModel.Variant.BEAR),
            ModItems.MOOSE_BACKPACK, createVisual(ctx, PlushieBackpackModel.Variant.MOOSE)
        );
    }

    private static BackpackVisual createVisual(
        EntityRendererProvider.Context ctx,
        PlushieBackpackModel.Variant variant
    ) {
        PlushieBackpackModel model = new PlushieBackpackModel(
            ctx.bakeLayer(PlushieBackpackModel.layerLocation(variant))
        );
        Identifier texture = Identifier.fromNamespaceAndPath(
            "pastelpetal",
            "textures/entity/" + variant.id + "_backpack_layer.png"
        );
        return new BackpackVisual(model, texture);
    }

    @Override
    public void submit(
        PoseStack matrices,
        SubmitNodeCollector collector,
        int light,
        AvatarRenderState state,
        float limbAngle,
        float limbDistance
    ) {
        if (state.isInvisible) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity entity = mc.level.getEntity(state.id);
        if (!(entity instanceof Player player) || entity.isInvisible()) {
            return;
        }

        ItemStack backpack = ModAttachments.appearance(player);
        if (backpack.isEmpty()) {
            return;
        }
        BackpackVisual visual = this.visuals.get(backpack.getItem());
        if (visual == null) {
            return;
        }

        ArmorRenderer.submitTransformCopyingModel(
            this.getParentModel(),
            state,
            visual.model(),
            state,
            true,
            collector,
            matrices,
            RenderTypes.entityCutout(visual.texture()),
            light,
            OverlayTexture.NO_OVERLAY,
            state.outlineColor
        );
    }
}
