package ca.defnotean.pastelpetal.client.mixin;

import ca.defnotean.pastelpetal.petalborn.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.world.effect.MobEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Local vision adapts to the light. It never installs, overwrites or removes a potion. */
@Mixin(LightmapRenderStateExtractor.class)
abstract class MoonSight {
    @Unique private float pastelpetal$vision;
    @Inject(method="extract",at=@At("TAIL"))
    private void pastelpetal$adjust(LightmapRenderState state,float delta,CallbackInfo info){
        if(!state.needsUpdate)return;
        var mc=Minecraft.getInstance();
        var p=mc.player;
        if(p==null || p.isSpectator() || mc.level==null || mc.getCameraEntity()!=p || p.hasEffect(MobEffects.BLINDNESS)
                || p.hasEffect(MobEffects.DARKNESS)){
            pastelpetal$vision=0;
            return;
        }
        long bits=Spirit.of(p);
        var o=Spirit.origin(bits);
        float maximum=0;
        if(o==Origin.FELINE)maximum=.97f;
        else if(o==Origin.CRYSTAL && !p.level().canSeeSky(p.blockPosition().above()))maximum=.84f;
        else if(o==Origin.MOTH && Spirit.has(bits,Spirit.TRAIL))maximum=.72f;
        else if(o==Origin.SIREN && p.isUnderWater())maximum=.76f;
        float desired=maximum*Math.clamp((13-p.level().getMaxLocalRawBrightness(p.blockPosition().above()))/8f,0f,1f);
        if(maximum==0)pastelpetal$vision=0;
        else pastelpetal$vision+=Math.clamp(desired-pastelpetal$vision,-.06f,.07f);
        state.nightVisionEffectIntensity=Math.max(state.nightVisionEffectIntensity,pastelpetal$vision);
    }
}
