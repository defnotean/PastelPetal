package ca.defnotean.pastelpetal.client.studio;

import ca.defnotean.pastelpetal.season.Board;
import ca.defnotean.pastelpetal.season.PlayPiece;
import ca.defnotean.pastelpetal.studio.Workshop;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

public final class PlayRenderer extends EntityRenderer<PlayPiece,PlayRenderer.State> {
    private static final String ROOT="textures/gui/journal/";
    private static final Identifier MAT=Workshop.id(ROOT+"festival/tiles/mat.png");
    private static final Identifier ACTIVE=Workshop.id(ROOT+"festival/tiles/active.png");
    private static final List<Identifier> GLYPHS=Board.Glyph.ALL.stream().map(g->Workshop.id(ROOT+g.icon()+".png")).toList();
    private static final int[] COLORS={0xffff94ae,0xff84edc0,0xffffda82,0xffba95ef,0xff88ceff,0xffffb592,0xffffffff,0xff6cb9a0,0xffddf5ff};

    public static void register() {
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER,BuiltInRegistries.ENTITY_TYPE.getKey(PlayPiece.TYPE),
            (EntityRendererProvider<PlayPiece>)PlayRenderer::new);
    }
    private PlayRenderer(EntityRendererProvider.Context context){super(context);}
    public static final class State extends EntityRenderState {
        Board.Tile tile;
        boolean reduced;
    }
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(PlayPiece piece,State state,float tick) {
        super.extractRenderState(piece,state,tick);
        state.tile=piece.face();state.reduced=Settings.preferences.simple();
    }
    @Override public void submit(State s,PoseStack pose,SubmitNodeCollector queue,CameraRenderState camera) {
        boolean lit=s.tile.color()==Board.Color.LIT;
        int color=COLORS[s.tile.color().ordinal()];
        float d=.468f;
        queue.submitCustomGeometry(pose,RenderTypes.entityCutout(lit?ACTIVE:MAT),(p,b)->{
            for(int side=0;side<2;side++) {
                float y=side==0?.024f:.058f;
                int tint=side==0?0xff834969:color;
                point(p,b,-d,y,d,0,1,tint,1);
                point(p,b,d,y,d,1,1,tint,1);
                point(p,b,d,y,-d,1,0,tint,1);
                point(p,b,-d,y,-d,0,0,tint,1);
            }
        });
        boolean raised=lit || s.tile.color()==Board.Color.SELECTED;
        float size=raised?.43f:s.tile.color()==Board.Color.DONE?.26f:.355f;
        float wave=s.reduced?0:.042f*(float)Math.sin(s.ageInTicks/6f+s.x*.7+s.z);
        pose.pushPose();
        pose.translate(0,raised?.69f+wave:.51f+wave,0);
        pose.rotate(camera.orientation);
        queue.submitCustomGeometry(pose,RenderTypes.entityCutout(GLYPHS.get(s.tile.glyph().ordinal())),(p,b)->{
            point(p,b,-size,size,0,0,0,0xffffffff,0);
            point(p,b,-size,-size,0,0,1,0xffffffff,0);
            point(p,b,size,-size,0,1,1,0xffffffff,0);
            point(p,b,size,size,0,1,0,0xffffffff,0);
        });
        pose.popPose();
        super.submit(s,pose,queue,camera);
    }
    private static void point(PoseStack.Pose p,VertexConsumer out,float x,float y,float z,float u,float v,int tint,int up) {
        out.addVertex(p,x,y,z).setColor(tint).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(0xf000f0).setNormal(p,0,up,1-up);
    }
}
