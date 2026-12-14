package ca.defnotean.pastelpetal.client;

import ca.defnotean.pastelpetal.network.ModNetworking.OpenBackpackPayload;
import ca.defnotean.pastelpetal.item.CozyTooltip;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.TooltipDisplay;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class PastelPetalClient implements ClientModInitializer {
    private static final KeyMapping.Category PASTEL_KEY_CATEGORY = KeyMapping.Category.register(
        Identifier.fromNamespaceAndPath("pastelpetal", "keys")
    );

    private static KeyMapping openBackpackKey;

    @Override
    public void onInitializeClient() {
        ItemTooltipCallback.EVENT.register((stack,context,flags,lines)->{
            if (stack.getItem() instanceof CozyTooltip details &&
                    !stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY,TooltipDisplay.DEFAULT).hideTooltip())
                details.describe(stack,lines::add);
        });
        ModClientRenderers.register();
        ca.defnotean.pastelpetal.client.studio.Trails.register();
        ca.defnotean.pastelpetal.client.nature.FlutterRenderer.register();
        ca.defnotean.pastelpetal.client.nature.WoodlandRenderer.register();
        ca.defnotean.pastelpetal.client.studio.Settings.register();
        ca.defnotean.pastelpetal.client.studio.Skylight.register();
        ca.defnotean.pastelpetal.client.studio.Ambience.register();
        ca.defnotean.pastelpetal.client.studio.PlayRenderer.register();
        ca.defnotean.pastelpetal.client.studio.RoomMusic.register();
        ca.defnotean.pastelpetal.client.studio.DisplayRenderer.register();
        ca.defnotean.pastelpetal.client.cafe.VisitorRenderer.register();
        ca.defnotean.pastelpetal.client.journal.JournalScreen.register(PASTEL_KEY_CATEGORY);
        ca.defnotean.pastelpetal.client.journal.Camera.register(PASTEL_KEY_CATEGORY);
        ca.defnotean.pastelpetal.client.petalborn.PetalbornClient.register(PASTEL_KEY_CATEGORY);
        openBackpackKey = KeyMappingHelper.registerKeyMapping(
            new KeyMapping(
                "key.pastelpetal.open_backpack",
                InputConstants.Type.KEYBOARD,
                ca.defnotean.pastelpetal.client.journal.Shortcuts.backpackDefault(),
                PASTEL_KEY_CATEGORY
            )
        );
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openBackpackKey.consumeClick()) {
                if (client.player != null && client.getConnection() != null && client.gui.screen()==null
                        && client.player.isAlive() && !client.player.isSpectator()
                        && ClientPlayNetworking.canSend(OpenBackpackPayload.TYPE)) {
                    ClientPlayNetworking.send(new OpenBackpackPayload());
                }
            }
        });
    }
}
