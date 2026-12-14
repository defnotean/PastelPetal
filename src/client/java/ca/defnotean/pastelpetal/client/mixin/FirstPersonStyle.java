package ca.defnotean.pastelpetal.client.mixin;

import ca.defnotean.pastelpetal.client.fashion.OutfitLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
abstract class FirstPersonStyle {
    @Inject(method = "submitHand", at = @At("TAIL"))
    private void pastelpetal$wearStyle(PoseStack pose, SubmitNodeCollector out, int light, Identifier skin, ModelPart arm,
                                      boolean visibleSleeve, CallbackInfo ci) {
        OutfitLayer.firstPerson(pose,out,light,arm);
    }
}
