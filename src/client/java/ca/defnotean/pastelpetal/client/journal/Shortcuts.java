package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.journal.Spread;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;

/** Choose defaults at registration. Existing key bindings are still loaded by Minecraft. */
public final class Shortcuts {
    private static final List<String> MAPPINGS=List.of("key.pastelpetal.journal","key.pastelpetal.camera","key.pastelpetal.open_backpack","key.pastelpetal.gift");
    private Shortcuts(){}
    public static int cameraDefault(){
        return FabricLoader.getInstance().isModLoaded("iris")?InputConstants.KEY_M:InputConstants.KEY_K;
    }
    public static int backpackDefault(){
        return FabricLoader.getInstance().isModLoaded("pantryforblockheads")?InputConstants.KEY_Z:InputConstants.KEY_B;
    }
    static String conflict(Options options,KeyMapping chosen){
        if(chosen.isUnbound())return "";
        for(var other:options.keyMappings)if(other!=chosen && other.getCategory()!=KeyMapping.Category.DEBUG && chosen.same(other))
            return Component.translatable(other.getName()).getString();
        return "";
    }
    static void gifts(Spread page,Options options){
        if(page.gifts+1>=page.entries.size())return;
        for(var key:options.keyMappings)if(key.getName().equals("key.pastelpetal.gift")){
            String code=key.isUnbound()?"Unassigned":key.getTranslatedKeyMessage().getString();
            String other=conflict(options,key);
            String issue=other.isEmpty()?"":"  ·  Also "+other;
            for(int i=0;i<2;i++){
                int n=page.gifts+i;
                var e=page.entries.get(n);
                String name=i==0?code:Component.translatable("key.sneak").getString()+" + "+code;
                page.entries.set(n,new Spread.Entry(e.icon(),e.label(),name+issue,e.meter(),e.enabled()));
            }
            return;
        }
    }
    static void describe(Spread page,Options options){
        if(page.controls<MAPPINGS.size() || page.controls>=page.entries.size())return;
        boolean shared=false;
        for(var key:options.keyMappings){
            int i=MAPPINGS.indexOf(key.getName());
            if(i<0)continue;
            var entry=page.entries.get(i);
            String other=conflict(options,key);
            String name=key.isUnbound()?"Unassigned":key.getTranslatedKeyMessage().getString();
            if(!other.isBlank()){shared=true;name+="  ·  Also "+other;}
            page.entries.set(i,new Spread.Entry(!other.isBlank()?"lock":key.isUnbound()?"note":"star",
                entry.label(),name,-1,false));
        }
        page.body=shared?"A key is shared with another action. In Key Binds, find PastelPetal and choose a free key.":
            "Find PastelPetal in Key Binds to change these shortcuts. Your choices stay on this device.";
    }
}
