package ca.defnotean.pastelpetal.client.studio;

import ca.defnotean.pastelpetal.studio.Cinema;
import ca.defnotean.pastelpetal.studio.Workshop;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** The room and the journal sample the same frame from the world's monotonic tick clock. */
public record Projection(int film,long start) {
    private static final List<Identifier> SHEETS=IntStream.range(0,Cinema.FILMS.size())
        .mapToObj(i->Workshop.id("textures/gui/cinema/"+i+".png")).toList();
    private static final int W=160, H=90, X=12*(W+2), Y=16*(H+2);
    public static Projection parse(String s) {
        try {
            String[] pair=s.split("/",2);
            int id=Integer.parseInt(pair[0]);
            if(id<0 || id>=SHEETS.size())return null;
            return new Projection(id,pair.length==2?Long.parseLong(pair[1]):-1);
        } catch(IllegalArgumentException e){return null;}
    }
    public boolean active(long now) {
        return film>=0 && film<SHEETS.size() && start>=0 && now-start>=-40 && now-start<Cinema.DURATION;
    }
    private int frame(long now,boolean simple) {
        if(start<0)return switch(film){case 0->91;case 1->130;default->175;};
        int n=Math.clamp((now-start)*2/5,0,191);
        return simple?n/32*32+19:n;
    }
    public String caption(long now) {
        var shortFilm=Cinema.FILMS.get(film);
        if(start<0)return "";
        if(now<start)return "Starting in "+Math.ceilDiv(start-now,20);
        if(now-start>=Cinema.DURATION)return "The End  ·  "+shortFilm.name();
        return shortFilm.captions().get(frame(now,false)/32);
    }
    public void draw(GuiGraphicsExtractor g,long time,int x,int y,int width,int height,boolean simple) {
        int n=frame(time,simple);
        g.blit(GuiPipeline.TEXTURED,SHEETS.get(film),x,y,1+n%12*(W+2),1+n/12*(H+2),width,height,W,H,X,Y);
    }
    void submit(long now,PoseStack pose,SubmitNodeCollector queue,boolean simple) {
        if(!active(now))return;
        int n=frame(now,simple);
        float u=(1+n%12*(W+2))/(float)X,v=(1+n/12*(H+2))/(float)Y;
        queue.submitCustomGeometry(pose,RenderTypes.entityCutout(SHEETS.get(film)),(p,out)->{
            float dx=.46f,dy=dx*9/16,cy=.875f;
            quad(p,out,dx,cy+dy,u,v);
            quad(p,out,dx,cy-dy,u,v+H/(float)Y);
            quad(p,out,-dx,cy-dy,u+W/(float)X,v+H/(float)Y);
            quad(p,out,-dx,cy+dy,u+W/(float)X,v);
        });
    }
    private static void quad(PoseStack.Pose pose,VertexConsumer out,float x,float y,float u,float v) {
        out.addVertex(pose,x,y,.048f).setColor(0xffffffff).setUv(u,v)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xf000f0).setNormal(pose,0,0,-1);
    }
}
