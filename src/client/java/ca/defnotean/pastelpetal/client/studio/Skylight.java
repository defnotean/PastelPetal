package ca.defnotean.pastelpetal.client.studio;

import ca.defnotean.pastelpetal.gameplay.CozyWorldEventManager.EventType;
import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.season.SkyDates;
import ca.defnotean.pastelpetal.studio.Workshop;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.FogType;
import static java.lang.Math.*;

/** Draw folded, softly lit ribbons and short-lived trails behind nearby terrain.
 * Only immutable, frame-local values pass between extraction and drawing. */
public final class Skylight {
    private static final Identifier VEIL=Workshop.id("textures/sky/veil.png");
    private static final Identifier TRAIL=Workshop.id("textures/sky/meteor.png");
    private static final java.util.List<Identifier> SIGNS=java.util.stream.IntStream.range(0,8)
        .mapToObj(i->Workshop.id("textures/gui/journal/stars/sky_"+i+".png")).toList();
    private record Night(long clock,float amount,boolean quiet,boolean stars,boolean guide) {}
    private static final RenderStateDataKey<Night> NIGHT=RenderStateDataKey.create();
    private Skylight(){}
    public static void register() {
        LevelExtractionEvents.END_EXTRACTION.register(ctx->{
            var level=ctx.level();
            var prefs=Settings.preferences;
            float amount=level.dimension()==Level.OVERWORLD ? Settings.volume(Comfort.Option.SKY):0;
            var scene=new Night(level.getOverworldClockTime(),amount,prefs.simple(),prefs.event(EventType.WISHING_STARFALL),prefs.guideStars());
            ((FabricRenderState)ctx.levelState()).setData(NIGHT,scene);
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(Skylight::render);
    }
    private static void render(LevelSubmitContext ctx) {
        var state=ctx.levelState();
        var night=((FabricRenderState)state).getData(NIGHT);
        if(night==null || night.amount<=0)return;
        var sky=state.skyRenderState;
        var camera=state.cameraRenderState;
        if(sky.skybox!=DimensionType.Skybox.OVERWORLD || sky.starBrightness<=.01f
                || camera.fogType!=FogType.NONE || camera.fogData==null)return;
        float clarity=min(1f,sky.starBrightness*2)*max(0,sky.rainBrightness);
        if(clarity<.025f)return;
        float radius=clamp(camera.fogData.renderDistanceStart*.965f,24f,384f);
        long tick=state.gameTime;
        double now=tick+state.worldPartialTicks;
        if(SkyDates.lights(night.clock)) {
            double phase=night.quiet?0:(tick%144000L+state.worldPartialTicks)/144000*(PI*2);
            float alpha=(.10f+.88f*night.amount)*min(1f,1.4f*clarity);
            ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(),RenderTypes.entityTranslucentEmissive(VEIL),(pose,buf)->{
                for(int band=0;band<2;band++) {
                    float power=alpha*(band==0?1f:.76f);
                    for(int i=0;i<128;i++) {
                        edge(pose,buf,i,phase,band,radius,power,true);
                        edge(pose,buf,i+1,phase,band,radius,power,false);
                    }
                }
            });
        }
        if(night.guide && SkyDates.night(night.clock)) {
            for(int i=0;i<SIGNS.size();i++) {
                double azimuth=-i*PI/4;
                float alpha=clarity*(.54f+.46f*night.amount);
                ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(),RenderTypes.entityTranslucentEmissive(SIGNS.get(i)),(pose,buf)->{
                    vertex(pose,buf,azimuth+.24,.72,radius*.92f,0,0,alpha);
                    vertex(pose,buf,azimuth+.24,.4,radius*.92f,0,1,alpha);
                    vertex(pose,buf,azimuth-.24,.4,radius*.92f,1,1,alpha);
                    vertex(pose,buf,azimuth-.24,.72,radius*.92f,1,0,alpha);
                });
            }
        }
        if(night.quiet)return;
        boolean display=night.stars || SkyDates.shower(night.clock);
        int interval=display?114:460;
        long index=tick/interval;
        double travel=(now-index*interval)/45;
        if(travel<0 || travel>=1)return;
        double angle=index*2.39996323+.47;
        double rise=.57+sin(index*1.61)*.18;
        float alpha=(float)(sin(PI*travel)*(.5+night.amount*.5)*clarity);
        ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(),RenderTypes.entityTranslucentEmissive(TRAIL),(pose,buf)->{
            double p=angle-.90*travel,lat=rise-.38*travel;
            trail(pose,buf,p,lat,radius,alpha,0,0);
            trail(pose,buf,p,lat,radius,alpha,0,1);
            trail(pose,buf,p,lat,radius,alpha,1,1);
            trail(pose,buf,p,lat,radius,alpha,1,0);
        });
    }
    private static void edge(PoseStack.Pose pose,VertexConsumer b,int n,double time,int band,float r,float alpha,boolean first) {
        double a=2*PI*n/128;
        double f=a+time*3+band*2;
        double bend=sin(3*f+1.5*sin(4*a+time*74)+.6*cos(7*a-time*53));
        double lat=.21+.24*band+.087*bend+.063*sin(6*a-time*66)+.026*cos(16*a+time*143);
        double h=.5+.19*sin(4*a+time*99)+.07*bend;
        double intensity=.77+.18*sin(3*a-time*33+band*2)+.05*cos(a*14-time*172);
        float power=(float)(alpha*intensity);
        float u=n/128f;
        double dr=a+.056*sin(f*3+time*57);
        if(first)vertex(pose,b,dr,lat+h,r,u,0,power);
        vertex(pose,b,a,lat,r,u,1,power);
        if(!first)vertex(pose,b,dr,lat+h,r,u,0,power);
    }
    private static void trail(PoseStack.Pose pose,VertexConsumer b,double p,double lat,float r,float alpha,float x,float y) {
        double lon=p+(1-x)*.265+(y-.5)*.018;
        double up=lat+(1-x)*.13-(y-.5)*.05;
        vertex(pose,b,lon,up,r*.95f,x,y,alpha);
    }
    private static void vertex(PoseStack.Pose p,VertexConsumer b,double a,double lat,float r,float u,float v,float opacity) {
        double d=cos(lat)*r;
        b.addVertex(p,(float)(sin(a)*d),(float)sin(lat)*r,(float)(cos(a)*d))
            .setColor(255,255,255,(int)(255*opacity)).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(0xf000f0).setNormal(p,0,1,0);
    }
}
