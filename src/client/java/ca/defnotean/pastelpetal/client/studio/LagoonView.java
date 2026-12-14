package ca.defnotean.pastelpetal.client.studio;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.CommonColors;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.fish.*;
import net.minecraft.world.item.*;

/** Miniature swimming render states use existing game renderers. No spawned client entities or simulated AI. */
record LagoonView(LivingEntityRenderState fish,float scale,float x,float y,float z,float yaw) {
    static LagoonView extract(ItemStack bucket,int slot,float x,float z,int light,long tick,float fraction) {
        LivingEntityRenderState state;
        float size;
        if(bucket.is(Items.AXOLOTL_BUCKET)) {
            var a=new AxolotlRenderState();
            a.entityType=EntityTypes.AXOLOTL;
            a.variant=bucket.getOrDefault(DataComponents.AXOLOTL_VARIANT,Axolotl.Variant.DEFAULT);
            a.inWaterFactor=1;a.movingFactor=.83f;
            state=a;size=.20f;
        } else if(bucket.is(Items.TROPICAL_FISH_BUCKET)) {
            var a=new TropicalFishRenderState();
            a.entityType=EntityTypes.TROPICAL_FISH;
            a.pattern=bucket.getOrDefault(DataComponents.TROPICAL_FISH_PATTERN,TropicalFish.Pattern.KOB);
            var palette=CommonColors.TEXTURE_TINT_COLORS;
            a.baseColor=palette.pick(bucket.getOrDefault(DataComponents.TROPICAL_FISH_BASE_COLOR,DyeColor.WHITE));
            a.patternColor=palette.pick(bucket.getOrDefault(DataComponents.TROPICAL_FISH_PATTERN_COLOR,DyeColor.ORANGE));
            state=a;size=.34f;
        } else if(bucket.is(Items.SALMON_BUCKET)) {
            var a=new SalmonRenderState();
            a.entityType=EntityTypes.SALMON;
            a.variant=bucket.getOrDefault(DataComponents.SALMON_SIZE,Salmon.Variant.DEFAULT);
            state=a;size=switch(a.variant){case SMALL -> .205f; case LARGE -> .17f; default -> .192f;};
        } else if(bucket.is(Items.PUFFERFISH_BUCKET)) {
            var a=new PufferfishRenderState();
            a.entityType=EntityTypes.PUFFERFISH;
            a.puffState=1;state=a;size=.322f;
        } else if(bucket.is(Items.TADPOLE_BUCKET)) {
            state=new LivingEntityRenderState();state.entityType=EntityTypes.TADPOLE;size=.44f;
        } else if(bucket.is(Items.COD_BUCKET)) {
            state=new LivingEntityRenderState();state.entityType=EntityTypes.COD;size=.28f;
        } else return null;
        float time=Settings.preferences.simple()?0:(tick%24000L)+fraction;
        double phase=time/(23.0+slot*2.5)+slot*2.17;
        state.pose=Pose.STANDING;state.isInWater=true;
        state.scale=state.ageScale=1;
        state.lightCoords=light;
        state.ageInTicks=time*.72f+slot*153;
        // Ellipses with tangent-aligned yaw give each resident its own strip of water.
        float dx=(float)Math.sin(phase),dz=(float)Math.cos(phase);
        float yaw=(float)Math.atan2(dz,-dx*.46);
        return new LagoonView(state,size,x+.068f*dx,(slot<2?.585f:.742f)+.024f*(float)Math.sin(phase*1.7),z+.032f*dz,yaw);
    }
    private static final net.minecraft.resources.Identifier GLASS=
        ca.defnotean.pastelpetal.studio.Workshop.id("textures/gui/lagoon.png");
    static void glass(PoseStack pose,SubmitNodeCollector queue,long tick,int light) {
        int frame=Settings.preferences.simple()?0:Math.floorMod(tick/3,24);
        float u=frame%6/6f+.0014f,v=frame/6*.25f+.004f;
        for(int i=0;i<3;i++) {
            pose.pushPose();
            pose.rotate(Axis.YP,(i==1?1:i==2?-1:0)*(float)Math.PI/2);
            float dx=i==0?.44f:.377f,z=i==0?-.399f:-.48f;
            queue.submitCustomGeometry(pose,net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(GLASS),(p,out)->{
                for(int corner=0;corner<4;corner++) {
                    boolean first=corner<2,top=corner==0||corner==3;
                    out.addVertex(p,first?dx:-dx,top?.934f:.51f,z).setColor(0xffffffff)
                        .setUv(first?u:u+.164f,top?v:v+.242f)
                        .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p,0,0,-1);
                }
            });
            pose.popPose();
        }
    }
    void submit(PoseStack pose,SubmitNodeCollector queue,CameraRenderState camera) {
        pose.pushPose();
        pose.translate(x-.5f,y,z-.5f);
        pose.rotate(Axis.YP,yaw);
        pose.scale(scale,scale,scale);
        var renderer=Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(fish);
        renderer.submit(fish,pose,queue,camera);
        pose.popPose();
    }
}
