package ca.defnotean.pastelpetal.client.fashion;

import ca.defnotean.pastelpetal.fashion.Salon;
import ca.defnotean.pastelpetal.client.studio.Settings;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;
import static ca.defnotean.pastelpetal.client.fashion.Tailor.*;

public final class OutfitLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier COTTON = Identifier.fromNamespaceAndPath("pastelpetal","textures/entity/cotton.png");
    private static final Map<String, List<Piece>> CACHE = new LinkedHashMap<>(64,.75f,true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String,List<Piece>> eldest) { return size()>64; }
    };
    public OutfitLayer(RenderLayerParent<AvatarRenderState,PlayerModel> parent) { super(parent); }

    private static List<Piece> pieces(Player p, boolean slim) {
        String look=Salon.worn(p);
        if(look.isEmpty()) return List.of();
        return CACHE.computeIfAbsent((slim?"s":"w")+look,k->Tailor.make(look,slim));
    }

    @Override public void submit(PoseStack matrices,SubmitNodeCollector out,int light,AvatarRenderState state,float a,float b) {
        var level = Minecraft.getInstance().level;
        if (level==null || state.isInvisible || state.isSpectator || !(level.getEntity(state.id) instanceof Player p)) return;
        PlayerModel m=getParentModel();
        boolean reduced=(Settings.preferences.style()&32)!=0;
        float amount=reduced?0:Math.min(1,state.walkAnimationSpeed);
        float time=reduced?0:state.ageInTicks;
        float stride=(float)Math.sin(state.walkAnimationPos*.72f)*amount;
        for(var piece:pieces(p,state.skin.model()==PlayerModelType.SLIM)) {
            ModelPart bone=switch (piece.fabric().joint()) {
                case HEAD -> m.head;
                case BODY -> m.body;
                case LEFT -> m.leftArm;
                case RIGHT -> m.rightArm;
                case FOOT_L -> m.leftLeg;
                case FOOT_R -> m.rightLeg;
            };
            matrices.pushPose();
            bone.translateAndRotate(matrices);
            int motion=piece.fabric().sway();
            if (motion!=0) {
                float wave=reduced?0:(float)Math.sin(time*.12f+motion)*.034f+stride*.08f;
                switch(Math.abs(motion)){
                    case 1 -> matrices.rotate(Axis.ZP,wave);
                    case 3 -> matrices.rotate(Axis.YP,wave*.73f);
                    case 5 -> {
                        float opening=.39f+.3f*(float)Math.sin(time*.16f)+.15f*amount;
                        matrices.translate(0,0,.21875f);
                        matrices.rotate(Axis.YP,-Math.signum(motion)*opening);
                        matrices.translate(0,0,-.21875f);
                    }
                    case 6 -> {
                        matrices.translate(0,.65f,.22f);
                        matrices.rotate(Axis.YP,.18f*(float)Math.sin(time*.09f)+stride*.17f);
                        matrices.rotate(Axis.XP,-Math.abs(stride)*.13f);
                        matrices.translate(0,-.65f,-.22f);
                    }
                    case 7 -> {
                        matrices.rotate(Axis.ZP,wave*2.32f-.086f*Math.signum(motion));
                        matrices.rotate(Axis.XP,.14f+.44f*amount+wave);
                    }
                    default -> matrices.rotate(Axis.XP,.085f+wave+.25f*amount);
                }
            }
            submitPiece(matrices,out,light,piece,state.outlineColor);
            matrices.popPose();
        }
    }

    public static void firstPerson(PoseStack matrices,SubmitNodeCollector out,int light,ModelPart arm) {
        var p = Minecraft.getInstance().player;
        if (p==null || p.isInvisible() || p.isSpectator()) return;
        ca.defnotean.pastelpetal.client.petalborn.FriendshipBand.draw(matrices,out,light,0,arm,p,p.getSkin().model());
        Joint joint=arm.x>0 ? Joint.LEFT : Joint.RIGHT;
        for (var piece:pieces(p,p.getSkin().model()==PlayerModelType.SLIM)) {
            if (piece.fabric().joint()!=joint) continue;
            matrices.pushPose();
            arm.translateAndRotate(matrices);
            submitPiece(matrices,out,light,piece,0);
            matrices.popPose();
        }
    }

    private static void submitPiece(PoseStack matrices,SubmitNodeCollector out,int light,Piece p,int outline) {
        out.submitModelPart(p.part(),matrices,RenderTypes.entityCutout(COTTON),light,OverlayTexture.NO_OVERLAY,null,p.fabric().color(),outline);
    }
}
