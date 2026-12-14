package studio;

import ca.defnotean.pastelpetal.block.PastelColor;
import ca.defnotean.pastelpetal.client.journal.JournalScreen;
import ca.defnotean.pastelpetal.client.journal.WildStart;
import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.nature.Garden;
import ca.defnotean.pastelpetal.season.Showground;
import ca.defnotean.pastelpetal.studio.FurnitureEntity;
import ca.defnotean.pastelpetal.studio.Workshop;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.*;
import static net.minecraft.core.Direction.NORTH;
import static net.minecraft.core.Direction.SOUTH;
import static net.minecraft.core.Direction.WEST;
import static net.minecraft.core.Direction.EAST;
import static net.minecraft.world.level.block.Blocks.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

/** Shared tools for writing Survival samples inside a new, isolated client test world. */
abstract class SampleLot {
    abstract void build();
    abstract void verify();
    static final BlockPos BASE=new BlockPos(-42,65,-32);
    static final BlockPos LANDING=BASE.offset(-2,0,-14);
    final ServerLevel level;
    final ServerPlayer player;
    final FieldScenes layout;
    final Random rng=new Random(2611);
    SampleLot(ServerPlayer player){
        this.player=player;level=player.level();
        layout=new FieldScenes(player,BASE,true);
    }
    static void need(boolean ok,String line){if(!ok)throw new AssertionError(line);}
    static BlockPos at(int x,int y,int z){return BASE.offset(x,y,z);}
    void state(int x,int y,int z,BlockState next){
        level.setBlock(at(x,y,z),next,Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE|Block.UPDATE_SUPPRESS_DROPS);
    }
    void block(int x,int y,int z,Block next){state(x,y,z,next.defaultBlockState());}
    void fill(int x0,int y0,int z0,int x1,int y1,int z1,Block next){
        for(int x=x0;x<=x1;x++)for(int y=y0;y<=y1;y++)for(int z=z0;z<=z1;z++)block(x,y,z,next);
    }
    void piece(int x,int y,int z,String id,int color,Direction facing){
        layout.feature(id,x,y,z,color);
        var old=level.getBlockState(at(x,y,z));
        if(old.hasProperty(HORIZONTAL_FACING) && old.getValue(HORIZONTAL_FACING)!=facing)
            state(x,y,z,old.setValue(HORIZONTAL_FACING,facing));
    }
    void piece(int x,int y,int z,String id,int color){piece(x,y,z,id,color,NORTH);}
    void fillContainer(int x,int y,int z,ItemStack... supplies){
        var box=(Container)level.getBlockEntity(at(x,y,z));
        need(box!=null && box.getContainerSize()>=supplies.length,"Storage at "+at(x,y,z));
        for(int i=0;i<supplies.length;i++)box.setItem(i,supplies[i]);
        box.setChanged();
    }
    static ItemStack item(Item kind,int count){return new ItemStack(kind,count);}
    void sign(int x,int y,int z,Block wood,Direction face,String... lines){
        state(x,y,z,wood.defaultBlockState().setValue(HORIZONTAL_FACING,face));
        var entity=(SignBlockEntity)level.getBlockEntity(at(x,y,z));
        List<Component> words=new ArrayList<>();
        for(String line:lines)words.add(Component.literal(line));
        while(words.size()<4)words.add(Component.empty());
        entity.setText(new SignText(List.copyOf(words),List.copyOf(words),DyeColor.BLACK,false),SignTextSlot.FRONT);
        entity.setWaxed(true);
        entity.setChanged();
    }
    void light(int x,int y,int z){
        block(x,y,z,STRIPPED_SPRUCE_LOG);
        block(x,y+1,z,SPRUCE_FENCE);
        block(x,y+2,z,LANTERN);
    }
    void hanging(int x,int y,int z){
        state(x,y,z,LANTERN.defaultBlockState().setValue(HANGING,true));
    }
    void stairs(int x,int y,int z,Block material,Direction dir){
        state(x,y,z,material.defaultBlockState().setValue(HORIZONTAL_FACING,dir));
    }
    void road(int x,int z){
        block(x,0,z,AIR);
        block(x,-1,z,rng.nextInt(7)==0?COARSE_DIRT:DIRT_PATH);
    }
    /** Ease the meadow back into the original generated hills at its edges. */
    void terrace(){
        for(int x=-28;x<=28;x++)for(int z=-23;z<=31;z++){
            var pos=at(x,0,z);
            int surface=level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,pos).getY()-BASE.getY();
            int top=level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE,pos).getY()-BASE.getY();
            double t=Math.max(Math.abs(x)-20,Math.abs(z-4)-19)/8.0;
            t=Math.max(0,Math.min(1,t));
            if(t==1)continue;
            int goal=(int)Math.round(t*t*(3-2*t)*surface);
            if(goal==surface && t>0)continue;
            need(Math.abs(surface)<12 && top<14,"Terrain changed near "+pos);
            fill(x,goal,z,x,Math.max(goal+1,top),z,AIR);
            fill(x,Math.min(goal-3,surface-1),z,x,goal-2,z,DIRT);
            block(x,goal-1,z,GRASS_BLOCK);
            if(t>0 && rng.nextInt(8)==0)block(x,goal,z,SHORT_GRASS);
        }
    }
    static void move(ServerPlayer p,double x,double z,double y,float yaw,float pitch){
        p.teleportTo(p.level(),BASE.getX()+x+.5,BASE.getY()+y,BASE.getZ()+z+.5,Set.of(),yaw,pitch,false);
    }
    private static void icon(ClientGameTestContext ctx,Path save,String key,int lens,int yaw,int pitch){
        var written=new java.util.concurrent.atomic.AtomicBoolean();
        boolean hidden=ctx.computeOnClient(mc->mc.gui.hud.isHidden());
        var fov=ctx.computeOnClient(mc->mc.options.fov().get());
        try{
            ctx.runOnClient(mc->{
                if(!hidden)mc.gui.hud.toggle();
                mc.options.fov().set(lens);
                mc.player.setYRot(yaw);mc.player.setXRot(pitch);
            });
            ctx.waitTicks(15);
            ctx.runOnClient(mc->net.minecraft.client.Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(),image->{
                try(image;var out=new com.mojang.blaze3d.platform.NativeImage(64,64,false)){
                    int side=Math.min(image.getWidth(),image.getHeight());
                    image.resizeSubRectTo((image.getWidth()-side)/2,(image.getHeight()-side)/2,side,side,out);
                    out.writeToFile(save.resolve(key+"-icon.png"));
                    written.set(true);
                }catch(IOException e){throw new AssertionError(e);}
            }));
            ctx.waitFor(mc->written.get(),60);
        }finally{
            ctx.runOnClient(mc->{
                if(mc.gui.hud.isHidden()!=hidden)mc.gui.hud.toggle();
                mc.options.fov().set(fov);
            });
        }
    }
    static void generate(ClientGameTestContext ctx,String name,String key,java.util.function.Function<ServerPlayer,SampleLot> factory,int lens,int yaw,int pitch){
        var builder=ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(state->{
            WildStart.settings(state);
            state.setName(name);
        });
        Path save;
        try(var world=builder.create()){
            save=world.getWorldSave().getSaveDirectory().toAbsolutePath().normalize();
            need(System.getenv("PETAL_QA_DESKTOP")!=null && save.getParent().equals(Path.of("saves").toAbsolutePath().normalize())
                && save.getFileName().toString().startsWith(name),"Only build a separate sample world inside QA");
            world.getConnection().waitForChunksDownload();
            ctx.waitTicks(25);
            SampleLot sample=world.getServer().computeOnServer(s->factory.apply(world.getConnection().getServerPlayer()));
            world.getServer().runOnServer(s->sample.build());
            ctx.waitTicks(25);world.getConnection().waitForChunksRender();ctx.waitTicks(20);
            ctx.takeScreenshot("construction");
            icon(ctx,save,key,lens,yaw,pitch);
            world.getServer().runOnServer(s->{
                sample.verify();
                s.saveEverything(true,true,true);
            });
        }
        try{
            Files.writeString(Path.of(key+"-world.txt"),save.getFileName().toString());
        }catch(IOException e){throw new AssertionError(e);}
        System.out.println(name+" generation completed");
    }
}
