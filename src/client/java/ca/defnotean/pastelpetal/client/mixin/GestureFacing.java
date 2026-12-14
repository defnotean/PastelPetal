package ca.defnotean.pastelpetal.client.mixin;

import ca.defnotean.pastelpetal.client.social.Movement;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
abstract class GestureFacing {
    @Inject(method="setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",at=@At("TAIL"))
    private void pastelpetal$spacing(AvatarRenderState state,com.mojang.blaze3d.vertex.PoseStack matrices,
            float yaw,float scale,CallbackInfo ci) {
        var level=net.minecraft.client.Minecraft.getInstance().level;
        if(level!=null && level.getEntity(state.id) instanceof Player player)Movement.spacing(player,state,matrices);
    }
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",at=@At("TAIL"))
    private void pastelpetal$face(Avatar avatar,AvatarRenderState state,float time,CallbackInfo ci) {
        if(avatar instanceof Player p) Movement.direction(p,state);
    }
}
