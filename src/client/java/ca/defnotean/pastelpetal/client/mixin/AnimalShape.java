package ca.defnotean.pastelpetal.client.mixin;

import ca.defnotean.pastelpetal.client.petalborn.WildShape;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replace only the currently transformed avatar. Vanilla still handles its name, leash and shadows. */
@Mixin(LivingEntityRenderer.class)
abstract class AnimalShape extends EntityRenderer<LivingEntity,LivingEntityRenderState> {
    protected AnimalShape(EntityRendererProvider.Context context){super(context);}
    @Inject(method="submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at=@At("HEAD"),cancellable=true)
    private void pastelpetal$shape(LivingEntityRenderState state,PoseStack pose,SubmitNodeCollector out,
                                   CameraRenderState camera,CallbackInfo callback){
        if(state instanceof AvatarRenderState avatar && WildShape.replace(avatar,pose,out)){
            super.submit(state,pose,out,camera);
            callback.cancel();
        }
    }
}
