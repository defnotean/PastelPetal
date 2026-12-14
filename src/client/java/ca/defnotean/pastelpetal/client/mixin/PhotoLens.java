package ca.defnotean.pastelpetal.client.mixin;

import ca.defnotean.pastelpetal.client.journal.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Change the field of view for these frames only. Never write options or resize the game. */
@Mixin(net.minecraft.client.Camera.class)
abstract class PhotoLens {
    @Inject(method="calculateFov",at=@At("RETURN"),cancellable=true)
    private void pastelpetal$zoom(float partial, CallbackInfoReturnable<Float> result){
        int zoom=Camera.magnification();
        if(zoom<=1)return;
        float degrees=result.getReturnValue();
        if(degrees>0 && degrees<179){
            double tangent=Math.tan(Math.toRadians(degrees*.5));
            result.setReturnValue((float)Math.toDegrees(2*Math.atan(tangent/zoom)));
        }
    }
}
