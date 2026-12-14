package ca.defnotean.pastelpetal.client.studio;

import ca.defnotean.pastelpetal.studio.FurnitureBlock;
import ca.defnotean.pastelpetal.studio.FurnitureEntity;
import ca.defnotean.pastelpetal.studio.Workshop;
import ca.defnotean.pastelpetal.client.petalborn.PoolLight;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;

public final class DisplayRenderer implements BlockEntityRenderer<FurnitureEntity,DisplayRenderer.State> {
    public static void register() {
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
            BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(Workshop.INVENTORY),
            (BlockEntityRendererProvider<FurnitureEntity,State>) DisplayRenderer::new);
    }
    public static final class State extends BlockEntityRenderState {
        float angle;
        Projection movie;
        PoolLight pool;
        ca.defnotean.pastelpetal.nature.FieldKind butterfly;
        float age;
        long tick;
        final List<PaperArt> panels=new ArrayList<>(3);
        final List<LagoonView> swimmers=new ArrayList<>(4);
        final List<Miniature> displayed=new ArrayList<>(4);
    }
    private record Miniature(ItemStackRenderState item,MapRenderState map,float x,float y,float z,float size,float angle) {}
    private final ItemModelResolver resolver;
    private DisplayRenderer(BlockEntityRendererProvider.Context context) {resolver=context.itemModelResolver();}
    @Override public State createRenderState() {return new State();}
    @Override public int getViewDistance() {return 36;}
    @Override public boolean shouldRender(FurnitureEntity entity,Vec3 camera) {
        if(!BlockEntityRenderer.super.shouldRender(entity,camera))return false;
        if(entity.piece().kind().equals("movie") && entity.getLevel()!=null)
            return new Projection(entity.selection(),entity.started()).active(entity.getLevel().getGameTime());
        if(entity.piece().kind().equals("wishes"))return Vec3.atCenterOf(entity.getBlockPos()).distanceToSqr(camera)<=400;
        return entity.piece().display() && !entity.isEmpty();
    }
    @Override public void extractRenderState(FurnitureEntity entity,State state,float tick,Vec3 camera,ModelFeatureRenderer.CrumblingOverlay crack) {
        BlockEntityRenderer.super.extractRenderState(entity,state,tick,camera,crack);
        state.displayed.clear();
        state.swimmers.clear();
        state.panels.clear();
        state.movie=null;
        state.pool=null;
        state.butterfly=null;
        var level=entity.getLevel();
        Workshop.Piece piece=entity.piece();
        if(level==null)return;
        state.angle=-entity.getBlockState().getValue(FurnitureBlock.FACING).get2DDataValue()*(float)Math.PI/2+(float)Math.PI;
        if(piece.kind().equals("movie")) {
            state.movie=new Projection(entity.selection(),entity.started());
            state.tick=level.getGameTime();
            return;
        }
        if(piece.kind().equals("wishes")){
            state.pool=PoolLight.read(entity,tick);
            return;
        }
        if(!piece.display())return;
        state.tick=level.getGameTime();
        for(int i=0;i<entity.getContainerSize();i++) {
            ItemStack stack=entity.getItem(i);
            if(stack.isEmpty())continue;
            float x=entity.x(i),z=entity.z(i),y=(float)piece.top()/16;
            if((piece.kind().equals("frame") || piece.kind().equals("string")) && stack.has(DataComponents.MAP_ID)) {
                var data=MapItem.getSavedData(stack,level);
                if(data==null && level instanceof net.minecraft.client.multiplayer.ClientLevel world)
                    ca.defnotean.pastelpetal.client.journal.Camera.request(entity.getBlockPos(),i,stack.get(DataComponents.MAP_ID),world);
                if(data!=null) {
                    var map=new MapRenderState();
                    Minecraft.getInstance().getMapRenderer().extractRenderState(stack.get(DataComponents.MAP_ID),data,map);
                    boolean full=piece.kind().equals("frame");
                    state.displayed.add(new Miniature(null,map,x,full?.5f:.517f,full?.856f:.84f,full?.84f:.321f,0));
                }
                continue;
            }
            if(piece.kind().equals("frame") || piece.kind().equals("string")) {
                String art=FurnitureEntity.frameArt(stack);
                if(art!=null)state.panels.add(PaperArt.framed(art,piece.kind().equals("frame"),x));
                continue;
            }
            if(piece.kind().equals("vase")) {
                var stem=ca.defnotean.pastelpetal.nature.Garden.match(stack);
                if(stem!=null)state.panels.add(PaperArt.stem(stem.sprite(),i));
                continue;
            }
            if(piece.kind().equals("flutter")) {
                state.butterfly=ca.defnotean.pastelpetal.nature.ButterflyNet.guest(stack);
                state.age=(level.getGameTime()%24000)+tick+(entity.getBlockPos().asLong()&63);
                continue;
            }
            if(piece.kind().equals("tank")) {
                var fish=LagoonView.extract(stack,i,x,z,state.lightCoords,level.getGameTime(),tick);
                if(fish!=null)state.swimmers.add(fish);
                continue;
            }
            var rendered=new ItemStackRenderState();
            resolver.updateForTopItem(rendered,stack,ItemDisplayContext.FIXED,level,null,i);
            var bounds=rendered.getModelBoundingBox();
            double longest=Math.max(bounds.getXsize(),Math.max(bounds.getYsize(),bounds.getZsize()));
            if(!(longest>.001) || !Double.isFinite(longest))continue;
            float size=(float)Math.min(1.7,.31/longest);
            x-=(float)((bounds.maxX+bounds.minX)*.5*size);
            z-=(float)((bounds.maxZ+bounds.minZ)*.5*size);
            state.displayed.add(new Miniature(rendered,null,x,y+.004f-(float)bounds.minY*size,z,size,0));
        }
    }
    @Override public void submit(State state,PoseStack pose,SubmitNodeCollector queue,CameraRenderState camera) {
        if(state.displayed.isEmpty() && state.panels.isEmpty() && state.swimmers.isEmpty() && state.movie==null && state.butterfly==null && state.pool==null)return;
        pose.pushPose();
        pose.translate(.5,0,.5);
        pose.rotate(Axis.YP,state.angle);
        if(state.pool!=null)state.pool.draw(pose,queue);
        if(state.movie!=null)state.movie.submit(state.tick,pose,queue,Settings.preferences.simple());
        if(state.butterfly!=null)ca.defnotean.pastelpetal.client.nature.FlutterRenderer.draw(
            state.butterfly,state.age,state.lightCoords,pose,queue,true,0);
        for(PaperArt panel:state.panels)panel.submit(pose,queue,state.lightCoords);
        for(LagoonView fish:state.swimmers)fish.submit(pose,queue,camera);
        if(!state.swimmers.isEmpty())LagoonView.glass(pose,queue,state.tick,state.lightCoords);
        for(Miniature m:state.displayed) {
            pose.pushPose();
            pose.translate(m.x-.5f,m.y,m.z-.5f);
            if(m.map!=null) {
                // Local -Z faces the viewer. Map coordinates start in the upper left.
                pose.rotate(Axis.ZP,(float)Math.PI);
                float scale=m.size/128f;
                pose.scale(scale,scale,scale);
                pose.translate(-64,-64,0);
                Minecraft.getInstance().getMapRenderer().submit(m.map,pose,queue,true,state.lightCoords);
            } else {
                pose.rotate(Axis.YP,m.angle);
                pose.scale(m.size,m.size,m.size);
                m.item.submit(pose,queue,state.lightCoords,OverlayTexture.NO_OVERLAY,0);
            }
            pose.popPose();
        }
        pose.popPose();
    }
}
