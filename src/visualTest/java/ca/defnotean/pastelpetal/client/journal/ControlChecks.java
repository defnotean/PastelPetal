package ca.defnotean.pastelpetal.client.journal;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Arrays;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;

/** Run only in an isolated test profile. Interact with Minecraft's own binding screen. */
public final class ControlChecks {
    public static int cameraKey(){return FabricLoader.getInstance().isModLoaded("iris")?InputConstants.KEY_M:InputConstants.KEY_K;}
    public static int backpackKey(){return FabricLoader.getInstance().isModLoaded("pantryforblockheads")?InputConstants.KEY_Z:InputConstants.KEY_B;}
    private static KeyMapping key(Minecraft mc,String name){
        return Arrays.stream(mc.options.keyMappings).filter(k->k.getName().equals("key.pastelpetal."+name)).findFirst().orElseThrow();
    }
    private static void bind(ClientGameTestContext ctx,int code){
        ctx.clickScreenButton("Change shortcuts");
        ctx.waitForScreen(KeyBindsScreen.class);ctx.waitTicks(4);
        ctx.runOnClient(mc->((KeyBindsScreen)mc.gui.screen()).selectedKey=key(mc,"camera"));
        ctx.getInput().pressKey(code);
        ctx.waitTicks(6);
        ctx.runOnClient(mc->mc.gui.screen().onClose());
        ctx.waitForScreen(JournalScreen.class);
        ctx.waitTicks(6);
        ctx.runOnClient(mc->{
            if(!key(mc,"camera").matches(InputConstants.Type.KEYBOARD.getOrCreate(code)))throw new AssertionError("Rebind failed");
        });
    }
    public static void exercise(ClientGameTestContext ctx){
        ctx.runOnClient(mc->{
            for(var name:new String[]{"journal","camera","open_backpack","gift"}){
                var mapping=key(mc,name);
                int expected=switch(name){case "journal"->InputConstants.KEY_J;case "camera"->cameraKey();case "gift"->InputConstants.KEY_V;default->backpackKey();};
                var other=Shortcuts.conflict(mc.options,mapping);
                if(mapping.getDefaultKey().getValue()!=expected || !mapping.isDefault() || !other.isBlank())
                    throw new AssertionError("Conflict for "+name+" with "+other+" at "+mapping.getTranslatedKeyMessage().getString());
            }
        });
        ctx.takeScreenshot("shortcuts");
        try{
            bind(ctx,InputConstants.KEY_J);
            ctx.takeScreenshot("keyconflict");
            ctx.runOnClient(mc->{
                var s=(JournalScreen)mc.gui.screen();
                if(!s.getNarrationMessage().getString().contains("shared") || Shortcuts.conflict(mc.options,key(mc,"camera")).isBlank())
                    throw new AssertionError("Missing conflict notice");
            });
            bind(ctx,InputConstants.KEY_Y);
            ctx.takeScreenshot("keychanged");
            ctx.runOnClient(mc->mc.gui.screen().onClose());ctx.waitTicks(5);
            ctx.getInput().pressKey(InputConstants.KEY_Y);ctx.waitForScreen(CameraScreen.class);
            ctx.waitTicks(4);ctx.takeScreenshot("rebound");
        }finally{
            ctx.runOnClient(mc->{
                var mapping=key(mc,"camera");
                mapping.setKey(mapping.getDefaultKey());
                KeyMapping.resetMapping();
                mc.options.save();
            });
        }
    }
}
