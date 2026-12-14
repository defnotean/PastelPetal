package ca.defnotean.pastelpetal.client;

import ca.defnotean.pastelpetal.entity.CorgiPupEntity;
import ca.defnotean.pastelpetal.entity.MochiMooseEntity;
import ca.defnotean.pastelpetal.entity.ModEntities;
import ca.defnotean.pastelpetal.entity.PastelBunnyEntity;
import ca.defnotean.pastelpetal.entity.PeachFoxEntity;
import ca.defnotean.pastelpetal.entity.SakuraKittyEntity;
import ca.defnotean.pastelpetal.entity.SeatEntity;
import ca.defnotean.pastelpetal.entity.StarFairyEntity;
import ca.defnotean.pastelpetal.item.ModItems;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Registers client model layers, entity renderers, and wearable wing/backpack rendering.
 */
public final class ModClientRenderers {
    private static final Identifier FAIRY_WINGS_TEXTURE = Identifier.fromNamespaceAndPath(
        "pastelpetal",
        "textures/entity/fairy_wings_layer.png"
    );

    private ModClientRenderers() {
    }

    public static void register() {
        ModelLayerRegistry.registerModelLayer(PastelBunnyModel.LAYER_LOCATION, PastelBunnyModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(CorgiPupModel.LAYER_LOCATION, CorgiPupModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(SakuraKittyModel.LAYER_LOCATION, SakuraKittyModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(StarFairyModel.LAYER_LOCATION, StarFairyModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(PeachFoxModel.LAYER_LOCATION, PeachFoxModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(MochiMooseModel.LAYER_LOCATION, MochiMooseModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(FairyWingsModel.LAYER_LOCATION, FairyWingsModel::createBodyLayer);
        for (PlushieBackpackModel.Variant variant : PlushieBackpackModel.Variant.values()) {
            ModelLayerRegistry.registerModelLayer(
                PlushieBackpackModel.layerLocation(variant),
                () -> PlushieBackpackModel.createBodyLayer(variant)
            );
        }

        Registry.register(
            BuiltInClientRegistries.ENTITY_RENDERER,
            BuiltInRegistries.ENTITY_TYPE.getKey(ModEntities.SEAT),
            (EntityRendererProvider<SeatEntity>) NoopRenderer::new
        );
        Registry.register(
            BuiltInClientRegistries.ENTITY_RENDERER,
            BuiltInRegistries.ENTITY_TYPE.getKey(ModEntities.PASTEL_BUNNY),
            (EntityRendererProvider<PastelBunnyEntity>) ctx -> new PastelPetRenderer<>(
                ctx,
                new PastelBunnyModel(ctx.bakeLayer(PastelBunnyModel.LAYER_LOCATION)),
                0.35f,
                "pastel_bunny"
            )
        );
        Registry.register(
            BuiltInClientRegistries.ENTITY_RENDERER,
            BuiltInRegistries.ENTITY_TYPE.getKey(ModEntities.CORGI_PUP),
            (EntityRendererProvider<CorgiPupEntity>) ctx -> new PastelPetRenderer<>(
                ctx,
                new CorgiPupModel(ctx.bakeLayer(CorgiPupModel.LAYER_LOCATION)),
                0.4f,
                "corgi_pup"
            )
        );
        Registry.register(
            BuiltInClientRegistries.ENTITY_RENDERER,
            BuiltInRegistries.ENTITY_TYPE.getKey(ModEntities.SAKURA_KITTY),
            (EntityRendererProvider<SakuraKittyEntity>) ctx -> new PastelPetRenderer<>(
                ctx,
                new SakuraKittyModel(ctx.bakeLayer(SakuraKittyModel.LAYER_LOCATION)),
                0.35f,
                "sakura_kitty"
            )
        );
        Registry.register(
            BuiltInClientRegistries.ENTITY_RENDERER,
            BuiltInRegistries.ENTITY_TYPE.getKey(ModEntities.STAR_FAIRY),
            (EntityRendererProvider<StarFairyEntity>) ctx -> new PastelPetRenderer<>(
                ctx,
                new StarFairyModel(ctx.bakeLayer(StarFairyModel.LAYER_LOCATION)),
                0.25f,
                "star_fairy"
            )
        );
        Registry.register(
            BuiltInClientRegistries.ENTITY_RENDERER,
            BuiltInRegistries.ENTITY_TYPE.getKey(ModEntities.PEACH_FOX),
            (EntityRendererProvider<PeachFoxEntity>) ctx -> new PastelPetRenderer<>(
                ctx,
                new PeachFoxModel(ctx.bakeLayer(PeachFoxModel.LAYER_LOCATION)),
                0.4f,
                "peach_fox"
            )
        );
        Registry.register(
            BuiltInClientRegistries.ENTITY_RENDERER,
            BuiltInRegistries.ENTITY_TYPE.getKey(ModEntities.MOCHI_MOOSE),
            (EntityRendererProvider<MochiMooseEntity>) ctx -> new PastelPetRenderer<>(
                ctx,
                new MochiMooseModel(ctx.bakeLayer(MochiMooseModel.LAYER_LOCATION)),
                0.55f,
                "mochi_moose"
            )
        );

        ArmorRenderer.register(context -> {
            FairyWingsModel wingModel = new FairyWingsModel(context.bakeLayer(FairyWingsModel.LAYER_LOCATION));
            return (matrices, collector, stack, state, slot, light, contextModel) -> {
                if (slot == EquipmentSlot.CHEST) {
                    ArmorRenderer.submitTransformCopyingModel(
                        contextModel,
                        state,
                        wingModel,
                        state,
                        true,
                        collector,
                        matrices,
                        RenderTypes.entityTranslucent(FAIRY_WINGS_TEXTURE),
                        light,
                        OverlayTexture.NO_OVERLAY,
                        state.outlineColor
                    );
                }
            };
        }, ModItems.FAIRY_WINGS);

        LivingEntityRenderLayerRegistrationCallback.EVENT.register(
            (entityType, entityRenderer, registrationHelper, context) -> {
                if (entityRenderer instanceof AvatarRenderer<?> avatarRenderer) {
                    registrationHelper.register(new ca.defnotean.pastelpetal.client.fashion.OutfitLayer(avatarRenderer));
                    registrationHelper.register(new ca.defnotean.pastelpetal.client.petalborn.OriginLayer(avatarRenderer));
                    registrationHelper.register(new PlushieBackpackRenderLayer(avatarRenderer, context));
                }
            }
        );
    }
}
