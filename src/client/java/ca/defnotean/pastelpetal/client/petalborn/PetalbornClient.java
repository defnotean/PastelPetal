package ca.defnotean.pastelpetal.client.petalborn;

import ca.defnotean.pastelpetal.petalborn.Spirit;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;

public final class PetalbornClient {
    private PetalbornClient(){}
    public static void register(KeyMapping.Category category) {
        Apparitions.register();
        DiscoverySlip.register();
        var key=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.pastelpetal.gift",
            InputConstants.Type.KEYBOARD, InputConstants.KEY_V,category));
        PocketGuide.register(key);
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            boolean clicked=false;
            while(key.consumeClick())clicked=true;
            if(clicked && mc.gui.screen()==null && mc.player!=null && mc.player.isAlive()
                    && !mc.player.isSpectator() && mc.getConnection()!=null && ClientPlayNetworking.canSend(Spirit.Use.TYPE)){
                ClientPlayNetworking.send(new Spirit.Use(mc.options.keyShift.isDown() || mc.player.isShiftKeyDown()));
            }
        });
    }
}
