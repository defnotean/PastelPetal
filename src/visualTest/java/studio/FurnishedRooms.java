package studio;

import ca.defnotean.pastelpetal.block.ModBlocks;
import ca.defnotean.pastelpetal.block.PastelColor;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.studio.FurnitureEntity;
import ca.defnotean.pastelpetal.studio.Workshop;
import ca.defnotean.pastelpetal.season.Showground;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Furnished examples built entirely in the disposable visual-test world. */
final class FurnishedRooms {
    private static final int ROSE=0,LILAC=1,MINT=2,APRICOT=3,CREAM=4,BLUE=5;
    private final ServerPlayer p;
    private final ServerLevel level;
    private final BlockPos corner;
    private final Set<BlockPos> furniture=new java.util.HashSet<>();

    FurnishedRooms(ServerPlayer p,BlockPos origin,int i) {
        this.p=p;
        level=p.level();
        corner=origin.offset((i%3-1)*19,13,(i/3-1)*19);
    }
    private BlockPos at(int x,int y,int z){return corner.offset(x,y,z);}
    private void put(Block block,int x,int y,int z){
        level.setBlock(at(x,y,z),block.defaultBlockState(),2);
    }
    private void furniture(Block block,int x,int y,int z,int color,Direction facing,Item... decor) {
        var pos=at(x,y,z);
        if(!furniture.add(pos))throw new AssertionError("Overlap at "+pos+" for "+block);
        BlockState state=block.defaultBlockState();
        if(state.hasProperty(PastelColor.COLOR))state=state.setValue(PastelColor.COLOR,PastelColor.byIndex(color));
        if(state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))state=state.setValue(BlockStateProperties.HORIZONTAL_FACING,facing);
        if(state.hasProperty(BlockStateProperties.OPEN))state=state.setValue(BlockStateProperties.OPEN,true);
        if(!level.setBlock(pos,state,2))throw new AssertionError("Could not place "+block);
        if(block instanceof BedBlock) {
            if(!furniture.add(pos.relative(facing)))throw new AssertionError("Bed needs a second tile");
            block.setPlacedBy(level,pos,state,p,new ItemStack(block));
        }
        if(decor.length>0){
            var shelf=(FurnitureEntity)level.getBlockEntity(pos);
            for(int i=0;i<decor.length;i++) {
                var held=new ItemStack(decor[i]);
                var click=Vec3.atBottomCenterOf(pos).add(i%2==0?-.22:.22,.9,i<2?-.21:.21);
                state.useItemOn(held,level,p,InteractionHand.MAIN_HAND,new BlockHitResult(click,Direction.UP,pos,false));
                if(!shelf.getItem(i).is(decor[i]))throw new AssertionError("Missing "+decor[i]+" on "+block);
            }
        }
    }
    private void add(String id,int x,int y,int z,int color,Item... items){
        furniture(Workshop.get(id).block(),x,y,z,color,Direction.NORTH,items);
    }
    private void ground(String id,int x,int z,int color){add(id,x,0,z,color);}
    private void face(String id,int x,int y,int z,int color,Direction dir){
        furniture(Workshop.get(id).block(),x,y,z,color,dir);
    }
    private void wall(String id,int x,int y,int color){add(id,x,y,5,color);}
    private void rug(int x,int z,int width,int depth,int color) {
        for(int a=x;a<x+width;a++)for(int b=z;b<z+depth;b++)ground("gingham_rug",a,b,color);
    }
    private void plant(int x,int y,int z,int cap) {
        for(int a=0;a<cap;a++)put(Blocks.CHERRY_LOG,x,y+a,z);
        for(int r=-2;r<=2;r++)for(int b=-2;b<=2;b++)for(int j=0;j<3;j++){
            if(Math.abs(r)+Math.abs(b)+j>4)continue;
            level.setBlock(at(x+r,y+cap-1+j,z+b),Blocks.CHERRY_LEAVES.defaultBlockState()
                .setValue(BlockStateProperties.PERSISTENT,true),2);
        }
    }
    private void room(Block floor,Block joist,String paper,int hue,int window) {
        for(int x=-5;x<=5;x++)for(int z=-3;z<=6;z++){
            put(floor,x,-1,z);
            if(z==6 || Math.abs(x)==5) for(int y=0;y<=4;y++)
                put((y==4||y==0||Math.abs(x)==5&&z%4==0)?joist:Blocks.SMOOTH_QUARTZ,x,y,z);
            if(z>=0)put(joist,x,4,z);
        }
        for(int x=-4;x<=4;x++){
            wall("wainscot",x,0,hue);
            boolean glass=Math.abs(window-x)<=1;
            for(int y=1;y<=3;y++){
                if(glass && y<=2)level.setBlock(at(x,y,6),Blocks.GLASS_PANE.defaultBlockState()
                    .setValue(BlockStateProperties.EAST,true).setValue(BlockStateProperties.WEST,true),2);
                else if(y==3)put(joist,x,3,5);
                else if(!paper.isEmpty())wall(paper,x,y,hue);
            }
            if(glass)put(joist,x,0,6);
        }
        for(int x=-7;x<=7;x++)for(int z=7;z<13;z++){
            put(Blocks.GRASS_BLOCK,x,-1,z);
            if(Math.floorMod(7*x+3*z,4)==0)put(Blocks.PINK_PETALS,x,0,z);
        }
        plant(-4,0,10,4);plant(4,0,11,4);
    }
    private void lights(int minX,int maxX,int color){
        for(int x=minX;x<=maxX;x++)wall("string_lights",x,2,color);
    }
    private void view(double x,double z,float yaw,float pitch) {
        p.teleportTo(level,corner.getX()+.5+x,corner.getY(),corner.getZ()+.5+z,Set.of(),yaw,pitch,false);
    }
    private void bedside() {
        room(Blocks.BIRCH_PLANKS,Blocks.CHERRY_PLANKS,"meadow_paper",ROSE,1);
        face("canopy_bed",0,0,3,ROSE,Direction.SOUTH);
        ground("nightstand",1,4,ROSE);add("scented_candles",1,1,4,CREAM);
        ground("reading_lamp",-1,4,APRICOT);
        ground("armoire",-2,4,ROSE);ground("flower_basket",-3,4,MINT);
        ground("dresser",2,4,APRICOT);
        add("bud_vase",2,1,4,CREAM,Items.POPPY,Items.PINK_TULIP,Items.OXEYE_DAISY);
        ground("monstera",3,4,MINT);ground("pet_bed",2,3,ROSE);
        ground("yarn_mouse",2,2,LILAC);
        rug(-1,2,3,1,ROSE);
        ground("pillow_pile",-2,2,CREAM);
        furniture(ModBlocks.BUNNY_PLUSHIE,-2,0,3,ROSE,Direction.NORTH);
        lights(0,2,ROSE);
        view(1.15,-1.1,11,8);
    }


    private void kitchen() {
        room(Blocks.STRIPPED_BIRCH_WOOD,Blocks.SPRUCE_PLANKS,"ceramic_tile",MINT,0);
        ground("fridge",3,4,MINT);ground("baking_station",2,4,CREAM);
        ground("kitchen_counter",1,4,MINT);ground("kitchen_sink",0,4,MINT);
        ground("kitchen_counter",-1,4,MINT);ground("kitchen_counter",-2,4,MINT);
        ground("monstera",-3,4,CREAM);
        add("cake_station",1,1,4,APRICOT);
        add("espresso_machine",-2,1,4,CREAM);
        add("bud_vase",-1,1,4,ROSE,Items.CORNFLOWER,Items.OXEYE_DAISY);
        add("utensil_rack",2,1,4,APRICOT);
        add("floating_shelf",2,2,4,CREAM,ModItems.BOBA_TEA,ModItems.MACARON_BOX);
        add("dining_table",0,0,2,APRICOT,ModItems.MATCHA_LATTE,ModItems.STRAWBERRY_CAKE,ModItems.BOBA_TEA);
        face("pouf",1,0,2,CREAM,Direction.WEST);face("pouf",-1,0,2,MINT,Direction.EAST);
        add("paper_lantern",0,3,2,APRICOT);
        ground("flower_basket",3,2,ROSE);
        view(-1.15,-1.25,-14,6);
    }
    private void snug() {
        room(Blocks.SPRUCE_PLANKS,Blocks.DARK_OAK_PLANKS,"star_paper",LILAC,-1);
        ground("sofa_left",1,4,LILAC);ground("sofa_middle",0,4,LILAC);ground("sofa_right",-1,4,LILAC);
        ground("fireplace",2,4,APRICOT);ground("bookcase",3,4,APRICOT);
        add("bookcase",3,1,4,APRICOT);add("scented_candles",2,1,4,CREAM);
        ground("reading_lamp",-2,4,CREAM);
        ground("monstera",-3,4,MINT);
        face("window_seat",-3,0,2,APRICOT,Direction.EAST);
        face("bookcase",-3,0,3,CREAM,Direction.EAST);
        add("music_box",-3,1,3,BLUE);
        face("bookcase",-3,0,1,CREAM,Direction.EAST);
        add("wish_lamp",-3,1,1,CREAM);
        ground("bean_bag",2,2,BLUE);
        add("coffee_table",0,0,2,APRICOT,ModItems.BOBA_TEA,ModItems.STAR_COOKIE,ModItems.STRAWBERRY);
        ground("gingham_rug",0,1,LILAC);
        ground("gingham_rug",1,1,LILAC);ground("gingham_rug",-1,1,LILAC);
        ground("gingham_rug",1,2,LILAC);ground("gingham_rug",-1,2,LILAC);
        ground("pillow_pile",1,3,CREAM);
        lights(-2,0,CREAM);
        view(.7,-1.4,8,11);
    }
    private void salon() {
        room(Blocks.CHERRY_PLANKS,Blocks.BIRCH_PLANKS,"gingham_paper",LILAC,2);
        ground("floor_mirror",3,4,CREAM);ground("vanity_table",0,4,LILAC);ground("pouf",0,3,ROSE);
        ground("dresser",1,4,ROSE);add("makeup_kit",1,1,4,ROSE);
        ground("dresser",-1,4,LILAC);add("jewelry_box",-1,1,4,CREAM);
        ground("armoire",-2,4,CREAM);
        ground("reading_lamp",2,4,ROSE);
        ground("monstera",-3,3,MINT);
        add("kitchen_counter",-2,0,2,CREAM);
        add("perfume_tray",-2,1,2,LILAC);
        ground("kitchen_counter",-1,2,CREAM);add("nail_bar",-1,1,2,ROSE);
        ground("pouf",-1,1,LILAC);
        rug(0,1,2,2,LILAC);
        ground("flower_basket",2,2,ROSE);
        add("neon_heart",0,2,4,ROSE);
        lights(1,3,ROSE);
        view(1.35,-1.25,18,8);
    }
    private void patio() {
        for(int x=-8;x<=8;x++)for(int z=-3;z<=12;z++){
            put(Blocks.GRASS_BLOCK,x,-1,z);
            if(Math.abs(x)>4 || z>5) {
                if(Math.floorMod(5*x+3*z,7)==0)put(Blocks.PINK_PETALS,x,0,z);
                if(Math.floorMod(7*x+2*z,9)==0)put(Blocks.DANDELION,x,0,z);
            }
        }
        for(int z=-3;z<9;z++) {
            put(Blocks.BIRCH_PLANKS,0,-1,z);
            if(z%3!=0)put(Blocks.BIRCH_PLANKS,z%2==0?-1:1,-1,z);
        }
        for(int x=-6;x<=6;x++)if(x!=0)put(Blocks.CHERRY_FENCE,x,0,7);
        plant(-4,0,5,5);plant(4,0,6,4);plant(3,0,10,5);plant(-3,0,11,4);
        for(int x=-8;x<=8;x++)for(int z=1;z<=12;z++) {
            if(Math.abs(x)<6 && z<10)continue;
            int height=2+Math.floorMod(x+2*z,2)+(z==12?1:0);
            for(int j=0;j<height;j++) {
                var block=j==height-1 && Math.floorMod(x+z,3)==1?Blocks.FLOWERING_AZALEA_LEAVES:Blocks.AZALEA_LEAVES;
                if(level.getBlockState(at(x,j,z)).isAir())
                    level.setBlock(at(x,j,z),block.defaultBlockState().setValue(BlockStateProperties.PERSISTENT,true),2);
            }
        }
        ground("flower_arch",0,5,CREAM);
        ground("rose_trellis",-1,5,MINT);ground("rose_trellis",1,5,MINT);
        ground("garden_swing",2,4,ROSE);
        ground("greenhouse",-2,5,MINT);ground("butterfly_house",-3,4,CREAM);
        ground("fountain",-1,3,BLUE);
        ground("flower_basket",1,3,ROSE);ground("flower_basket",-2,3,LILAC);
        ground("mailbox",3,3,ROSE);ground("picnic_basket",1,2,CREAM);
        ground("monstera",-3,2,MINT);
        ground("wish_lamp",-1,2,CREAM);
        ground("flower_basket",3,2,ROSE);
        ground("rose_trellis",3,5,MINT);ground("rose_trellis",-3,5,MINT);
        view(-.1,-1.2,-2,6);
    }


    private void cafe() {
        room(Blocks.BIRCH_PLANKS,Blocks.CHERRY_PLANKS,"gingham_paper",APRICOT,-2);
        ground("fridge",3,4,ROSE);
        for(int x=-2;x<=2;x++)ground("kitchen_counter",x,4,CREAM);
        add("espresso_machine",-1,1,4,ROSE);add("cake_station",1,1,4,APRICOT);
        add("bud_vase",-2,1,4,MINT,Items.POPPY,Items.WHITE_TULIP,Items.OXEYE_DAISY);
        add("scented_candles",0,1,4,ROSE);
        add("menu_board",0,2,4,APRICOT);
        add("floating_shelf",2,1,4,ROSE,ModItems.MATCHA_LATTE,ModItems.BOBA_TEA);
        add("display_case",2,1,2,CREAM,ModItems.STRAWBERRY_CAKE,ModItems.MACARON_BOX,ModItems.STAR_COOKIE);
        ground("kitchen_counter",2,2,ROSE);ground("kitchen_counter",1,2,ROSE);
        add("serving_tray",1,1,2,APRICOT,ModItems.BOBA_TEA,ModItems.MATCHA_LATTE);
        ground("cafe_register",0,2,ROSE);
        ground("flower_basket",-1,2,CREAM);
        add("dining_table",-2,0,2,MINT,ModItems.STRAWBERRY_CAKE,ModItems.BOBA_TEA);
        ground("pouf",-2,1,APRICOT);ground("monstera",-3,4,MINT);
        put(Blocks.CHERRY_PLANKS,2,3,3);put(Blocks.CHERRY_PLANKS,-2,3,3);
        add("paper_lantern",2,2,3,ROSE);add("paper_lantern",-2,2,3,APRICOT);
        lights(-3,-1,CREAM);
        view(1.05,-1.8,14,4);
    }
    private void study() {
        room(Blocks.DARK_OAK_PLANKS,Blocks.SPRUCE_PLANKS,"star_paper",BLUE,0);
        ground("gaming_desk",0,4,LILAC);
        ground("pouf",0,3,BLUE);
        ground("bookcase",-1,4,LILAC);
        add("aquarium",-1,1,4,MINT,Items.TROPICAL_FISH_BUCKET,Items.AXOLOTL_BUCKET);
        ground("writing_desk",1,4,BLUE);
        add("wall_calendar",1,2,4,ROSE);
        ground("reading_lamp",2,4,CREAM);ground("monstera",3,4,MINT);
        ground("bookcase",-2,4,LILAC);
        add("bookcase",-2,1,4,LILAC);add("wish_lamp",-2,2,4,CREAM);
        face("bookcase",-3,0,3,BLUE,Direction.EAST);
        furniture(Workshop.get("collectors_shelf").block(),-3,1,3,BLUE,Direction.EAST,ModItems.STAR_COOKIE,ModItems.BOBA_TEA);
        ground("bean_bag",-2,2,LILAC);
        ground("design_table",2,2,CREAM);
        ground("gingham_rug",0,2,BLUE);
        ground("gingham_rug",1,2,BLUE);
        ground("pillow_pile",-1,2,BLUE);
        add("neon_heart",-1,2,4,ROSE);add("scented_candles",-3,0,2,CREAM);
        add("floating_shelf",0,2,4,LILAC,ModItems.BUNNY_PLUSHIE,ModItems.BEAR_PLUSHIE);
        view(-.95,-1.15,-10,7.5f);
    }
    private void spa() {
        room(Blocks.CALCITE,Blocks.BIRCH_PLANKS,"ceramic_tile",BLUE,0);
        ground("bubble_bath",0,3,BLUE);ground("bubble_bath",1,3,BLUE);
        ground("kitchen_counter",0,4,CREAM);
        ground("kitchen_counter",1,4,CREAM);
        add("scented_candles",1,1,4,APRICOT);
        add("bath_oils",0,1,4,ROSE);
        ground("washbasin",-1,4,BLUE);ground("hamper",-2,4,MINT);
        add("towel_rail",-2,1,4,BLUE);add("floor_mirror",-3,0,4,CREAM);
        ground("monstera",2,4,MINT);ground("flower_basket",2,3,LILAC);
        ground("monstera",3,3,MINT);
        face("flower_basket",3,0,2,ROSE,Direction.WEST);
        add("floating_shelf",2,2,4,CREAM,ModItems.MACARON_BOX,ModItems.MATCHA_LATTE);
        ground("nightstand",-2,2,MINT);add("towels",-2,1,2,ROSE);
        put(Blocks.BIRCH_PLANKS,-2,3,4);add("paper_lantern",-2,2,4,CREAM);
        ground("pouf",-1,2,MINT);ground("gingham_rug",0,2,MINT);ground("gingham_rug",1,2,MINT);
        wall("linen_drapes",1,1,CREAM);wall("linen_drapes",-1,1,CREAM);
        lights(-1,1,MINT);
        view(-1.15,-1.1,-12,8);
    }
    void scene(int i){
        p.setPos(Vec3.atBottomCenterOf(at(0,0,1)));
        Showground.setTime(p,0,i==2||i==6?16400:5200);
        switch(i) {
            case 0 -> bedside();
            case 1 -> kitchen();
            case 2 -> snug();
            case 3 -> salon();
            case 4 -> patio();
            case 5 -> cafe();
            case 6 -> study();
            case 7 -> spa();
            default -> throw new AssertionError(i);
        }
        ca.defnotean.pastelpetal.journal.RoomChecks.check(i,level,furniture);
    }
}
