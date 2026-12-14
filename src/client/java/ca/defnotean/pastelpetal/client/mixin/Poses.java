package ca.defnotean.pastelpetal.client.mixin;

import ca.defnotean.pastelpetal.entity.PetCarry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
abstract class Poses {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void pastelpetal$poses(AvatarRenderState state, CallbackInfo ci) {
        var level=Minecraft.getInstance().level;
        if (level==null || !(level.getEntity(state.id) instanceof Player p))return;
        PlayerModel model=(PlayerModel)(Object)this;
        if(p.getVehicle() instanceof ca.defnotean.pastelpetal.entity.SeatEntity seat) {
            var piece=ca.defnotean.pastelpetal.studio.Workshop.piece(level.getBlockState(seat.blockPosition()).getBlock());
            if(piece!=null && piece.seat()) {
                float breath=(float)Math.sin(state.ageInTicks*.082)*.023f;
                float lean=switch(piece.kind()) {
                    case "swing" -> (float)Math.sin(state.ageInTicks*.112)*.14f;
                    case "lounge" -> -.16f;
                    case "bath" -> -.10f;
                    default -> .04f;
                };
                model.body.xRot=lean+breath;
                model.leftArm.xRot=model.rightArm.xRot=-.55f+lean+breath;
                model.leftArm.zRot=-.16f;
                model.rightArm.zRot=.16f;
                if(piece.kind().equals("lounge") || piece.kind().equals("swing")) {
                    model.leftLeg.xRot=model.rightLeg.xRot=-1.52f+lean*.7f;
                    model.leftLeg.yRot=-.075f;
                    model.rightLeg.yRot=.075f;
                }
            }
        }
        ca.defnotean.pastelpetal.client.petalborn.OriginLayer.animate(p,model,state);
        ca.defnotean.pastelpetal.client.social.Movement.animate(p,model,state);
        if(PetCarry.held(p)>=0) {
            model.leftArm.xRot=model.rightArm.xRot=-1.19f;
            model.leftArm.yRot=.31f;
            model.rightArm.yRot=-.31f;
        }
    }
}
