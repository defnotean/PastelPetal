package studio;

import ca.defnotean.pastelpetal.block.ModBlocks;
import ca.defnotean.pastelpetal.block.PastelColor;
import ca.defnotean.pastelpetal.entity.AbstractPastelPetEntity;
import ca.defnotean.pastelpetal.entity.ModEntities;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.nature.Garden;
import ca.defnotean.pastelpetal.season.Showground;
import ca.defnotean.pastelpetal.studio.FurnitureEntity;
import ca.defnotean.pastelpetal.studio.Workshop;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import static net.minecraft.world.level.block.Blocks.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

/** Shared layout for the disposable photo set and the separate Honeybell Cottage example world. */
final class FieldScenes {
    private final ServerPlayer p;
    private final ServerLevel level;
    private final BlockPos base;
    private final boolean cottageWorld;
    private final Random random=new Random(417);
    private final Set<BlockPos> pieces=new java.util.HashSet<>();
    private final List<AbstractPastelPetEntity> pets=new java.util.ArrayList<>();
    private FieldScenes(ServerPlayer p){
        this(p,p.blockPosition().above(9),false);
    }
    FieldScenes(ServerPlayer p,BlockPos origin,boolean cottageWorld){
        this.p=p;
        level=p.level();
        base=origin;
        this.cottageWorld=cottageWorld;
    }
    private BlockPos at(int x,int y,int z){return base.offset(x,y,z);}
    private void set(BlockState state,int x,int y,int z){
        level.setBlock(at(x,y,z),state,Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE|Block.UPDATE_SUPPRESS_DROPS);
    }
    private void put(Block block,int x,int y,int z){set(block.defaultBlockState(),x,y,z);}
    void feature(String id,int x,int y,int z,int tone,Item... decor) {
        BlockPos pos=at(x,y,z);
        if(!pieces.add(pos))throw new AssertionError("Clash at "+pos);
        var state=Workshop.get(id).block().defaultBlockState();
        if(state.hasProperty(PastelColor.COLOR))state=state.setValue(PastelColor.COLOR,PastelColor.byIndex(tone));
        if(state.hasProperty(OPEN))state=state.setValue(OPEN,!cottageWorld || !id.equals("pet_bowl") && !id.equals("kitchen_sink"));
        if(state.hasProperty(HORIZONTAL_FACING))state=state.setValue(HORIZONTAL_FACING,Direction.NORTH);
        set(state,x,y,z);
        if(decor.length>0){
            p.setPos(Vec3.atBottomCenterOf(at(x,0,z-1)));
            var shelf=(FurnitureEntity)level.getBlockEntity(pos);
            for(int i=0;i<decor.length;i++){
                var point=Vec3.atBottomCenterOf(pos).add(i%2==0?-.23:.23,.87,i<2?-.22:.22);
                state.useItemOn(new ItemStack(decor[i]),level,p,InteractionHand.MAIN_HAND,
                    new BlockHitResult(point,Direction.UP,pos,false));
                if(!shelf.getItem(i).is(decor[i]))throw new AssertionError("Failed to display "+decor[i]+" at "+pos);
            }
        }
    }
    private void stairs(Block block,int x,int y,int z,Direction dir){
        set(block.defaultBlockState().setValue(HORIZONTAL_FACING,dir),x,y,z);
    }
    private void lamp(int x,int y,int z){
        set(LANTERN.defaultBlockState().setValue(HANGING,true),x,y,z);
    }
    private void foliage(Block leaves,int x,int y,int z,double size){
        int m=(int)Math.ceil(size);
        var leaf=leaves.defaultBlockState().setValue(PERSISTENT,true);
        for(int a=-m;a<=m;a++)for(int b=-m;b<=m;b++)for(int d=-2;d<=2;d++)
            if(a*a+b*b+d*d*2.9<size*size+random.nextFloat()*2.5 && level.isEmptyBlock(at(x+a,y+d,z+b)))
                set(leaf,x+a,y+d,z+b);
    }
    void tree(int x,int z,int height,boolean pink) {
        Block trunk=pink?CHERRY_LOG:SPRUCE_LOG,leaf=pink?CHERRY_LEAVES:OAK_LEAVES;
        for(int i=0;i<=height;i++)put(trunk,x,i,z);
        for(int a=-1;a<=1;a+=2){
            int h=height-(a<0?1:2);
            set(trunk.defaultBlockState().setValue(AXIS,Direction.Axis.X),x+a,h,z);
            put(trunk,x+2*a,h,z);
            put(trunk,x+2*a,h+1,z);
            foliage(leaf,x+2*a,h+2,z,2.45);
        }
        foliage(leaf,x,height+2,z,2.7);
        foliage(leaf,x,height+1,z-2,2.1);
        foliage(leaf,x,height+1,z+2,2.35);
    }
    private void meadow(){
        for(int x=-26;x<=26;x++)for(int z=-18;z<=31;z++){
            int r=random.nextInt(45);
            if(cottageWorld && (z>23 || z< -15 || Math.abs(x)>20))continue;
            put(GRASS_BLOCK,x,-1,z);
            if(r<5)set(PINK_PETALS.defaultBlockState().setValue(FLOWER_AMOUNT,1+random.nextInt(4)),x,0,z);
            else if(r<9)put(SHORT_GRASS,x,0,z);
            else if(r<11)put(((BlockItem)Garden.all().get(random.nextInt(8)).item()).getBlock(),x,0,z);
            else if(r<13)put(List.of(OXEYE_DAISY,CORNFLOWER,AZURE_BLUET).get(random.nextInt(3)),x,0,z);
        }
        if(cottageWorld){
            for(int i=-19;i<=19;i+=5)if(i!=1)tree(i,22+random.nextInt(2),4+random.nextInt(4),i%2==1);
        }else for(int i=-23;i<=23;i+=5)tree(i,23+random.nextInt(6),3+random.nextInt(5),i%2==0);
        for(int x:new int[]{-19,19})for(int z=-13;z<23;z+=6)
            if(!cottageWorld || z!=-7)tree(x,z,4+random.nextInt(4),z%4==1);
        tree(8,6,5,true);tree(cottageWorld?14:12,14,6,false);tree(-13,11,6,true);tree(-9,20,6,false);
        tree(1,18,6,true);tree(-14,-3,5,true);
        if(cottageWorld)tree(14,-3,6,true);else tree(12,-6,6,true);
        for(int i=-23;i<25;i+=2)if(!cottageWorld || Math.abs(i)>4 && Math.abs(i)<20)foliage(OAK_LEAVES,i,1,23,2.33);
        for(int i=-12;i<22;i+=2)for(int a:new int[]{-17,17})if(!cottageWorld || Math.abs(i+7)>4)foliage(OAK_LEAVES,a,1,i,2.7);
        for(int x=-15;x<=14;x++){
            if(x>=-10 && x<=-1)continue;
            foliage(FLOWERING_AZALEA_LEAVES,x,0,14,1.6);
        }
        for(int z=cottageWorld?-15:-16;z<9;z++){
            int mid=(int)Math.round(-3.5+1.2*Math.sin((z+2)*.45));
            for(int j=-1;j<=1;j++) {
                int x=mid+j;
                put(AIR,x,0,z);
                put(random.nextInt(5)==0?COARSE_DIRT:DIRT_PATH,x,-1,z);
            }
        }
        for(int x=-12;x<=-6;x++)for(int z=-8;z<=4;z++){
            int v=(x+10)*(x+10)*2+(z+2)*(z+2);
            if(v>21+random.nextInt(4))continue;
            put(AIR,x,0,z);
            put(MOSS_BLOCK,x,-2,z);
            put(WATER,x,-1,z);
            if(v<18 && random.nextInt(7)==0)put(LILY_PAD,x,0,z);
        }
    }
    private void cottage(){
        final int mid=-5;
        for(int i=-5;i<=5;i++){
            int x=mid+i;
            for(int z=6;z<=16;z++){
                put(SPRUCE_PLANKS,x,-1,z);
                put(AIR,x,0,z);
                if(z<9)continue;
                for(int y=0;y<5;y++){
                    if(z==9 || z==16 || Math.abs(i)==5) {
                        boolean post=Math.abs(i)==5 || Math.abs(i)==1 && z==9;
                        boolean glass=(z==9 || z==16) && y>=1 && y<=2 && Math.abs(i)>1 && Math.abs(i)<5;
                        put(post?STRIPPED_SPRUCE_LOG:glass?GLASS:y==0||y==4?SPRUCE_PLANKS:CALCITE,x,y,z);
                    }
                }
                put(BIRCH_PLANKS,x,4,z);
            }
            for(int z=9;z<=16;z++)for(int y=5;y<=9-Math.abs(i);y++){
                boolean light=Math.abs(i)<2 && y<8 && y>=6;
                put(z==9 || z==16?light?GLASS:CHERRY_PLANKS:AIR,x,y,z);
            }
        }
        set(CHERRY_DOOR.defaultBlockState().setValue(HORIZONTAL_FACING,Direction.NORTH)
            .setValue(DOUBLE_BLOCK_HALF,DoubleBlockHalf.LOWER),mid,0,9);
        set(CHERRY_DOOR.defaultBlockState().setValue(HORIZONTAL_FACING,Direction.NORTH)
            .setValue(DOUBLE_BLOCK_HALF,DoubleBlockHalf.UPPER),mid,1,9);
        for(int i=-6;i<=6;i++)for(int z=8;z<=17;z++){
            int y=10-Math.abs(i);
            var trim=z==8 || z==17;
            if(i==0)put(trim?DARK_OAK_PLANKS:CHERRY_PLANKS,mid,y,z);
            else stairs(trim?DARK_OAK_STAIRS:CHERRY_STAIRS,mid+i,y,z,i>0?Direction.WEST:Direction.EAST);
        }
        for(int i=-5;i<=5;i++){
            int x=mid+i;
            stairs(SPRUCE_STAIRS,x,3,7,Direction.SOUTH);
            put(SPRUCE_PLANKS,x,3,8);
            if(Math.abs(i)==5||Math.abs(i)==1){
                for(int y=0;y<3;y++)put(SPRUCE_FENCE,x,y,7);
            }
            if(Math.abs(i)>=2 && Math.abs(i)<5) {
                feature("string_lights",x,2,8,3);
                feature("kitchen_counter",x,0,8,i<0?2:0);
                if(Math.abs(i)==3)lamp(x,2,7);
            }
        }
        feature("menu_board",mid,2,8,0);
        feature("wish_lamp",mid,5,8,3);
        for(int i=-2;i<=2;i++)set(SPRUCE_SLAB.defaultBlockState().setValue(SLAB_TYPE,SlabType.TOP),mid+i,4,8);
        for(int i:new int[]{-2,2})feature("rose_trellis",mid+i,5,8,2);
        feature("display_case",mid+3,1,8,4,ModItems.STRAWBERRY_CAKE,ModItems.STAR_COOKIE,ModItems.MACARON_BOX);
        feature("serving_tray",mid+2,1,8,0,ModItems.MATCHA_LATTE,ModItems.BOBA_TEA);
        feature("espresso_machine",mid+4,1,8,0);
        feature("cake_station",mid-4,1,8,4);
        feature("bud_vase",mid-2,1,8,0,Garden.all().get(0).item(),Items.PINK_TULIP,Items.LILY_OF_THE_VALLEY);
        feature("scented_candles",mid-3,1,8,3);
        for(int i=-4;i<=4;i++){
            if(cottageWorld && i==3)continue;
            feature("gingham_paper",mid+i,1,15,3);
            feature("wainscot",mid+i,0,15,2);
            if(i%3==0)put(GLOWSTONE,mid+i,3,14);
        }
        for(int i:new int[]{-5,5})feature("flower_basket",mid+i,0,6,1);
        feature("mailbox",mid+3,0,5,0);
        feature("butterfly_house",mid-4,0,4,3);
        feature("flower_arch",mid,0,5,4);
        for(int x=-10;x<=-1;x++)for(int z=1;z<=5;z++)
            if(x<=-7 || x>=-2) {
                if(!pieces.contains(at(x,0,z)))put(random.nextBoolean()?WHITE_TULIP:PINK_TULIP,x,0,z);
            } else {
                put(DIRT_PATH,x,-1,z);
                if(!pieces.contains(at(x,0,z)))put(AIR,x,0,z);
            }
    }
    private void garden(){
        for(int x=1;x<=11;x++){
            set(CHERRY_FENCE.defaultBlockState().setValue(WEST,true).setValue(EAST,true),x,0,10);
            if(x%4==1)put(LANTERN,x,1,10);
        }
        feature("greenhouse",0,0,8,2);
        feature("rose_trellis",1,0,8,1);
        feature("garden_swing",6,0,5,0);
        feature("fountain",3,0,7,5);
        feature("flower_basket",4,0,7,0);
        for(int x=4;x<=8;x++){
            put(STRIPPED_CHERRY_LOG,x,3,5);
            if(x==4||x==8)for(int i=0;i<3;i++)put(CHERRY_FENCE,x,i,5);
            else feature("string_lights",x,3,4,0);
        }
        for(int x=4;x<=8;x++)for(int z=4;z<=6;z++)
            set(FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(PERSISTENT,true),x,4,z);
        feature("paper_lantern",5,2,5,0);
        feature("wind_chimes",7,2,5,2);
        for(int x=1;x<=4;x++)for(int z=-1;z<=1;z++)feature("gingham_rug",x,0,z,0);
        feature("picnic_basket",5,0,0,3);
        feature("coffee_table",3,0,2,4,ModItems.STRAWBERRY_CAKE,ModItems.BOBA_TEA,ModItems.MACARON_BOX,ModItems.MATCHA_LATTE);
        feature("pillow_pile",4,0,2,1);
        feature("flower_basket",1,0,2,0);
        feature("yarn_mouse",0,0,-1,3);
        feature("squeaky_ball",6,0,-2,3);
        feature("pet_bed",4,0,-2,2);
        feature("pet_bowl",5,0,-2,5);
        for(int i=0;i<8;i++){
            put(((BlockItem)Garden.all().get(i).item()).getBlock(),i+1,0,9);
            put(((BlockItem)Garden.all().get(i).item()).getBlock(),8,0,i-3);
        }
        for(int x=-2;x<=0;x++)for(int z=-3;z<=0;z++){
            if(!pieces.contains(at(x,0,z)))put(AIR,x,0,z);
        }
        for(int x:new int[]{-13,8})for(int z=0;z<5;z++)put(GRASS_BLOCK,x,-1,z);
    }
    private void pet(int n,double x,double z,int color,int accessory,float turn){
        var kinds=List.of(ModEntities.CORGI_PUP,ModEntities.SAKURA_KITTY,ModEntities.PASTEL_BUNNY,
            ModEntities.PEACH_FOX,ModEntities.MOCHI_MOOSE);
        var pet=(AbstractPastelPetEntity)kinds.get(n).create(level,EntitySpawnReason.TRIGGERED);
        put(AIR,(int)Math.round(x),0,(int)Math.round(z));
        pet.setPos(Vec3.atBottomCenterOf(base).add(x,.02,z));
        pet.setPastelColor(PastelColor.byIndex(color));
        pet.tame(p);
        pet.accessory(accessory);
        pet.setNoAi(true);
        pet.setYRot(turn);pet.setYHeadRot(turn);pet.setYBodyRot(turn);
        if(!level.addFreshEntity(pet))throw new AssertionError("Unable to seat pet "+n);
        pets.add(pet);
    }
    void grounds(){
        meadow();
        cottage();
        garden();
    }
    void verify(){
        for(var pos:pieces)
            if(Workshop.piece(level.getBlockState(pos).getBlock())==null)throw new AssertionError("Missing furniture at "+pos.subtract(base));
    }
    private void build(){
        p.setPos(Vec3.atBottomCenterOf(at(-5,0,7)));
        grounds();
        pet(0,-.85,-.4,3,2,191);
        pet(1,2.2,2.2,4,4,196);
        pet(2,-2.5,.8,0,8,205);
        pet(3,5.5,3.3,3,6,205);
        pet(4,7,8,4,3,168);
        if(pieces.size()<50)throw new AssertionError("Incomplete garden");
        for(var drop:level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(base).inflate(24)))drop.discard();
    }
    private record Shot(String id,double x,double z,float yaw,float pitch,int time,int fov){}
    private void shoot(Shot s){
        Showground.setTime(p,31,s.time);
        p.teleportTo(level,base.getX()+.5+s.x,base.getY(),base.getZ()+.5+s.z,Set.of(),s.yaw,s.pitch,false);
        for(var pet:pets)if(!pet.isAlive() || pet.getY()<base.getY()-1)throw new AssertionError("Pet fell off the lawn");
        for(var pos:pieces)if(Workshop.piece(level.getBlockState(pos).getBlock())==null)
            throw new AssertionError("Lost piece at "+pos);
    }
    static void check(ClientGameTestContext ctx,TestSingleplayerContext game){
        ctx.runOnClient(mc->mc.gui.screen().onClose());
        ctx.waitTicks(14);
        int fov=ctx.computeOnClient(mc->mc.options.fov().get());
        double gamma=ctx.computeOnClient(mc->mc.options.gamma().get());
        boolean hidden=ctx.computeOnClient(mc->mc.gui.hud.isHidden());
        ctx.runOnClient(mc->{
            if(!mc.gui.hud.isHidden())mc.gui.hud.toggle();
            mc.options.gamma().set(.75);
        });
        try{
            var scene=game.getServer().computeOnServer(s->new FieldScenes(game.getConnection().getServerPlayer()));
            game.getServer().runOnServer(s->scene.build());
            for(var shot:List.of(
                new Shot("teahouse",1.5,-9.5,10,-8,3150,55),
                new Shot("porch",-4.5,1.3,3,2,6000,54),
                new Shot("cakes",-3.3,5.2,-21,6,6000,43),
                new Shot("gingham",.3,-4.9,-17,10,6100,48),
                new Shot("spring",2,-2.6,-14,2,6300,56),
                new Shot("crumbs",3.8,-.14,25,21,8500,45),
                new Shot("blossoms",-2,-4.5,-16,14,4450,38),
                new Shot("pebble",-.1,-2.8,17,24,9600,41),
                new Shot("amber",.8,-8.6,14,-10,12100,53),
                new Shot("fireflies",2.5,-5.7,-7,2,14920,63),
                new Shot("moondust",1.5,-10.5,12,-14,17500,64),
                new Shot("porchlight",-6.3,.3,-9,-4,19000,60)
            )){
                game.getServer().runOnServer(s->scene.shoot(shot));
                ctx.runOnClient(mc->mc.options.fov().set(shot.fov));
                ctx.waitTicks(13);
                game.getConnection().waitForChunksRender();
                ctx.waitTicks(14);ctx.takeScreenshot(shot.id);
            }
        } finally {
            ctx.runOnClient(mc->{
                if(mc.gui.hud.isHidden()!=hidden)mc.gui.hud.toggle();
                mc.options.fov().set(fov);mc.options.gamma().set(gamma);
            });
        }
    }
}
