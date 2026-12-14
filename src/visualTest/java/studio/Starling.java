package studio;

import ca.defnotean.pastelpetal.cafe.Blend;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.season.Showground;
import ca.defnotean.pastelpetal.studio.FurnitureEntity;
import ca.defnotean.pastelpetal.studio.Workshop;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import static net.minecraft.core.Direction.NORTH;
import static net.minecraft.core.Direction.SOUTH;
import static net.minecraft.core.Direction.WEST;
import static net.minecraft.core.Direction.EAST;
import static net.minecraft.world.level.block.Blocks.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

/** A second optional Survival start. All the activities use normal mod features. */
final class Starling extends SampleLot {
    static final String NAME="Starling Station";
    static final int AISLE=-2;
    static final List<BlockPos> TICKETS=List.of(at(-4,1,-10),at(-10,1,-4),at(12,2,8),at(6,1,-6));
    static final List<String> BYLINE=List.of("Mallow","Clover","Pip","Juniper");
    static final List<Blend.Pair> POSTCARDS=List.of(Blend.Pair.MEADOW,Blend.Pair.WISH,Blend.Pair.RAIN,Blend.Pair.TRAIN);
    static final List<String> SONG=List.of("Blossom","Star","Butterfly","Heart");
    Starling(ServerPlayer p){super(p);}
    static void generate(ClientGameTestContext ctx){
        generate(ctx,NAME,"starling",Starling::new,53,0,-16);
    }
    private void slab(int x,int y,int z,Block material,boolean high){
        state(x,y,z,material.defaultBlockState().setValue(SLAB_TYPE,high?SlabType.TOP:SlabType.BOTTOM));
    }
    private void pot(int x,int y,int z){
        block(x,y,z,rng.nextBoolean()?POTTED_PINK_TULIP:POTTED_AZURE_BLUET);
    }
    private void bush(int x,int y,int z,Block material){
        state(x,y,z,material.defaultBlockState().setValue(PERSISTENT,true));
    }
    private void post(int x,int y,int z){
        block(x,y,z,CHISELED_TUFF_BRICKS);
        fill(x,y+1,z,x,y+2,z,SPRUCE_FENCE);
        block(x,y+3,z,OCHRE_FROGLIGHT);
        slab(x,y+4,z,DARK_PRISMARINE_SLAB,false);
    }
    private void chalk(int x,int y,int z,Direction face,String... lines){
        sign(x,y,z,BIRCH_WALL_SIGN,face,lines);
    }
    private void book(BlockPos at,String title,String author,Direction face,List<String> pages){
        level.setBlock(at,LECTERN.defaultBlockState().setValue(HORIZONTAL_FACING,face).setValue(LecternBlock.HAS_BOOK,true),
            Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE|Block.UPDATE_SUPPRESS_DROPS);
        var lectern=(LecternBlockEntity)level.getBlockEntity(at);
        var letter=new ItemStack(Items.WRITTEN_BOOK);
        letter.set(DataComponents.WRITTEN_BOOK_CONTENT,new WrittenBookContent(Filterable.passThrough(title),author,0,
            pages.stream().map(line->Filterable.<Component>passThrough(Component.literal(line))).toList(),true));
        lectern.setBook(letter);
        lectern.setChanged();
    }
    private void ticket(int index,Direction face,String... pages){
        String title="Ticket "+(index+1)+" of 4";
        String author=BYLINE.get(index);
        var list=new ArrayList<>(List.of(pages));
        list.set(0,title+"\n"+author+"\n\n"+list.getFirst());
        book(TICKETS.get(index),title,author,face,list);
    }
    // The books prompt actual recipes. The correct name on each glass picks one note.
    private void letters(){
        block(-4,0,-10,STRIPPED_CHERRY_LOG);
        sign(-4,0,-11,CHERRY_WALL_SIGN,NORTH,"Starling","Station","","Read me!");
        ticket(0,NORTH,
            "The last train grew roots. Juniper and I put a café inside. Will you pour the first round?\n\nTurn the page.",
            "Your first glass\n\nClimb the gold steps. In either pink fridge take one glass bottle, a strawberry and a fern. Take milk from the mint fridge.",
            "Use the pink machine. Pick Mixing counter. Tap Strawberry twice and Matcha twice. Keep Milk. Choose Review, then Make blend.",
            "A lantern song\n\nRead the drink name. Remember its note.\n\nMeadow Kiss\n   > Blossom\nSunday Jam\n   > Heart\n\nNext ticket in the clock house.",
            "Just here to mix?\n\nTake any ingredients. Try all 15 pairs. J > Cookbook > Tasting book keeps your first glass of each pair.",
            "Two players?\n\nTake one counter each. Both tills start with drinks. Read the book between them for a way to mix together.");
        block(-10,0,-4,STRIPPED_BIRCH_LOG);
        ticket(1,EAST,
            "I kept the clock at ten past five. At that hour the sky is half leaf, half violet.\n\nCan you put those colors in tea?",
            "Use a bottle, a fern, glow berries and sugar cane.\n\nPour Matcha and Twilight twice each. Pick Tea. Draw a circle on the glass to swirl.",
            "Your second note\n\nClover Nectar\n   > Butterfly\nViolet Wish\n   > Star\n\nPip hid ticket 3 by the driver's seat. Look for the yellow lamp at the end of the car.");
        ticket(2,WEST,
            "I drummed on the windows until the frogs sang back.\n\nPour me a storm of strawberries and stars. I like bubbles!",
            "Try Strawberry and Twilight in Soda.\n\nBring sugar for the fizz. Pick Shake or drag side to side on the full glass. Cocoa beans make boba pearls.",
            "Your third note\n\nRain Dance\n   > Butterfly\nPicnic Punch\n   > Blossom\n\nTake the steps down to the lily pond. Juniper left one last ticket.");
        block(6,0,-6,STRIPPED_CHERRY_LOG);
        ticket(3,WEST,
            "I planted an apple tree by the track. When I came back, the branches were full of stars.\n\nSave the last tea for me.",
            "Pour Apple three times and Twilight once. Choose Tea. Try Star sugar with one extra glow berry.\n\nBring your four notes back to the pond.",
            "Your fourth note\n\nWindow Seat\n   > Star\nLast Stop\n   > Heart\n\nUse the Wishing Pool empty-handed. Pick Wish lanterns. Play your notes in ticket order.",
            "Watch the lights rise. That was the whistle our train used to sing.\n\nI packed a picnic for two. Look for the barrel under the striped umbrella.\n\nWith love,\nJuniper");
        book(at(-2,2,10),"On the house","Maple",NORTH,List.of(
            "On the house\n\nPink fridge for ingredients and bottles. Mint fridge for milk. Make your own blend or try a guest's usual.",
            "Claim a till and ring its bell. The two tills start with just drinks. To serve a usual, follow the stars on Mix by hand.",
            "One thank-you note per guest. Collect six to earn House Barista. Missing someone? Ring again after serving an order.",
            "With a friend\n\nUse Drink studio. Hold one drink each in two different flavors. Open J > Cookbook > Mix together. Stay close.",
            "Your friend accepts under Friends > Invitations. You each keep your own cup, base and topping. Swap places and try a new finish!",
            "Four tickets\n\nFirst, the book by the path. Then the clock house, the driver's seat and the pond. Make each order. The drink name gives you a note."));
    }

    private static final Block ROSE=CONCRETE.pick(DyeColor.PINK), CREAM=SMOOTH_SANDSTONE, BERRY=DYED_TERRACOTTA.pick(DyeColor.RED);
    private static final Block TEAL=CUT_COPPER.waxed().oxidized();
    private void landscape(){
        terrace();
        Block[] flowers={PINK_TULIP,AZURE_BLUET,OXEYE_DAISY,CORNFLOWER,ALLIUM,WHITE_TULIP};
        for(int x=-19;x<=19;x++)for(int z=-14;z<=22;z++){
            int n=rng.nextInt(50);
            if(n<4)block(x,0,z,flowers[rng.nextInt(flowers.length)]);
            else if(n<11)state(x,0,z,PINK_PETALS.defaultBlockState().setValue(FLOWER_AMOUNT,1+rng.nextInt(4)));
            else if(n<16)block(x,0,z,SHORT_GRASS);
        }
        for(int x:new int[]{-17,-7,2,9,17})layout.tree(x,18+rng.nextInt(4),5+rng.nextInt(3),x!=2);
        layout.tree(-17,-13,6,true);
        layout.tree(13,-14,5,true);
        layout.tree(-19,1,6,false);
        layout.tree(18,15,6,false);
        // The paths keep the arrival corridor free of collision, including the join to the platform.
        for(int x=-5;x<=1;x++)for(int z=-15;z<=0;z++){
            block(x,0,z,AIR);
            int t=Math.abs(x-AISLE);
            if(t<2)block(x,-1,z,(x==AISLE && z%4==0)?HONEYCOMB_BLOCK:rng.nextInt(3)==0?CALCITE:SMOOTH_SANDSTONE);
            else if(t==2)block(x,-1,z,BRICKS);
            else if(z%4==0)block(x,0,z,PINK_TULIP);
        }
        for(int x=-9;x<=17;x++)for(int z=-5;z<=-3;z++){
            block(x,0,z,AIR);block(x,-1,z,z==-4?BIRCH_PLANKS:CHERRY_PLANKS);
        }
        for(int x:new int[]{-5,1}){
            post(x,0,-7);
            if(x==1)piece(x,0,-12,"flower_basket",4);
            for(int z=-13;z<=-6;z++)if(level.getBlockState(at(x,0,z)).isAir() && z%2==0){
                state(x,0,z,PINK_PETALS.defaultBlockState().setValue(FLOWER_AMOUNT,4));
            }
        }
        piece(-5,0,-12,"flower_basket",3);
        piece(1,0,-10,"festival_board",4);
        piece(1,0,-9,"flower_basket",2);
        for(int x=-17;x<=17;x++)for(int z=0;z<=4;z++){
            block(x,0,z,AIR);block(x,-1,z,z%2==0?POLISHED_ANDESITE:STONE_BRICKS);
        }
        for(int x=-17;x<=18;x++)for(int z=5;z<=11;z++){
            block(x,0,z,AIR);
            block(x,-1,z,z==6 || z==10?POLISHED_BLACKSTONE:x%2==0?DARK_OAK_PLANKS:GRAVEL);
        }
        for(int x=-15;x<=7;x++)for(int z=0;z<=4;z++){
            block(x,0,z,z==4?HONEYCOMB_BLOCK:z==0?BRICKS:Math.floorMod(x+z,2)==0?SMOOTH_SANDSTONE:CUT_SANDSTONE);
        }
        for(int x=-4;x<=0;x++){
            stairs(x,0,-1,BAMBOO_STAIRS,SOUTH);
            block(x,0,1,x==-2?HONEYCOMB_BLOCK:CHERRY_PLANKS);
        }
        for(int z=1;z<=3;z++){
            stairs(8,0,z,BRICK_STAIRS,WEST);stairs(-16,0,z,BRICK_STAIRS,EAST);
        }
        for(int x:new int[]{-15,-6,2,7}){
            flowerPost(x);
        }
        for(int x=-15;x<=7;x++){
            slab(x,5,0,CHERRY_SLAB,false);
            if(x==-15 || x==-6 || x==2 || x==7)continue;
            if((x&1)==0)hanging(x,4,0);
            else piece(x,4,0,"string_lights",x%3==0?0:4);
        }
        for(int x=-5;x<=1;x++){
            block(x,5,0,STRIPPED_CHERRY_LOG);
            slab(x,6,0,CHERRY_SLAB,false);
        }
        badge();
        for(int x:new int[]{-14,-12,-10,-8}){
            piece(x,1,2,"window_seat",x==-10?2:0,NORTH);
            piece(x,1,1,"coffee_table",4,SOUTH);
            if(x==-12 || x==-8)piece(x,2,1,"bud_vase",0);
        }
        piece(-7,1,1,"monstera",1);
        piece(3,1,1,"flower_basket",4);
        piece(4,1,1,"garden_swing",2,NORTH);
        piece(6,1,1,"flower_basket",0);
    }

    /** The tram has two usable counters, on either side of a three-wide entrance. */
    private void bar(int side){
        int syrup=AISLE+side*2, brew=AISLE+side*3, dairy=AISLE+side*4, till=AISLE+side*6;
        int accent=side<0?0:2;
        piece(syrup,2,10,"fridge",0);
        fillContainer(syrup,2,10,
            item(Items.GLASS_BOTTLE,32),item(ModItems.STRAWBERRY,18),item(Items.FERN,18),
            item(Items.COCOA_BEANS,32),item(Items.HONEY_BOTTLE,16),item(Items.APPLE,18),
            item(Items.GLOW_BERRIES,24),item(Items.SUGAR_CANE,20),item(Items.SUGAR,20),
            item(Items.SWEET_BERRIES,16),item(Items.WHEAT,16),item(Items.EGG,8),
            item(Items.PAPER,16),item(Items.COOKIE,6));
        piece(brew,2,10,"kitchen_counter",4);
        piece(brew,3,10,"espresso_machine",0);
        piece(dairy,2,10,"fridge",2);
        ItemStack[] milk=new ItemStack[18];
        Arrays.setAll(milk,i->new ItemStack(Items.MILK_BUCKET));
        fillContainer(dairy,2,10,milk);
        chalk(syrup,4,10,NORTH,"","Ingredients","and bottles","");
        chalk(dairy,4,10,NORTH,"","Milk","and cream","");
        int table=AISLE+side*5;
        piece(table,2,10,"kitchen_counter",accent);
        layout.feature("serving_tray",table,3,10,accent,ModItems.STRAWBERRY_CAKE,ModItems.MACARON_BOX);
        piece(till,2,10,"cafe_register",accent);
        piece(till,4,10,"menu_board",4);
        var unit=(FurnitureEntity)level.getBlockEntity(at(till,2,10));
        var settings=new CompoundTag();
        settings.putString("Menu","drink");
        settings.putString("CafeName",side<0?"The Rose Window":"The Mint Window");
        unit.counter().read(TagValueInput.create(ProblemReporter.DISCARDING,level.registryAccess(),settings));
        unit.setChanged();
        piece(AISLE+side*7,2,10,"baking_station",4);
        piece(AISLE+side*8,2,10,"kitchen_sink",accent);
        piece(AISLE+side*9,2,10,"display_case",accent);
        piece(AISLE+side*7,4,10,"utensil_rack",4);
        piece(AISLE+side*10,2,10,"monstera",2);
        int tableX=AISLE+side*6;
        piece(tableX,2,6,"dining_table",4);
        layout.feature("serving_tray",tableX,3,6,4,ModItems.STAR_COOKIE);
        piece(tableX-1,2,6,"window_seat",accent,EAST);
        piece(tableX+1,2,6,"window_seat",accent,WEST);
        piece(tableX,2,7,"gingham_rug",accent);
        piece(AISLE+side*10,2,6,"window_seat",1,SOUTH);
        piece(AISLE+side*11,2,6,"window_seat",5,SOUTH);
        piece(AISLE+side*9,2,6,"flower_basket",4);
    }

    private void carriage(){
        // The wheels sit at track level. A low step midway along the body meets the tiled platform.
        for(int x=-15;x<=15;x++){
            fill(x,1,5,x,1,11,STRIPPED_DARK_OAK_LOG);
            fill(x,1,6,x,1,10,BIRCH_PLANKS);
            for(int z:new int[]{7,9})block(x,1,z,x%4==0?STRIPPED_CHERRY_LOG:CHERRY_PLANKS);
            block(x,1,8,Math.floorMod(x+2,4)==0?HONEYCOMB_BLOCK:SMOOTH_SANDSTONE);
            if(Math.abs(x)<=13)fill(x,0,6,x,0,10,POLISHED_DEEPSLATE);
            for(int z:new int[]{5,11}){
                boolean boarding=z==5 && x>=-3 && x<=-1;
                boolean pier=(x+1)%4==0 || x==-4 || x==0 || Math.abs(x)==15;
                block(x,1,z,BERRY);
                block(x,2,z,ROSE);
                block(x,3,z,pier?CREAM:GLASS);
                block(x,4,z,pier || z==11?CREAM:GLASS);
                block(x,5,z,CHERRY_PLANKS);
                if(boarding){
                    fill(x,2,z,x,4,z,AIR);
                    stairs(x,1,z,CHERRY_STAIRS,SOUTH);
                }else if(z==5 && (x==-4 || x==0)){
                    fill(x,2,z,x,5,z,STRIPPED_CHERRY_LOG);
                    chalk(x,3,4,NORTH,"","Welcome aboard","Mix a drink","");
                }else if(z==5){
                    if(x%4==0)block(x,1,z,CHISELED_COPPER.waxed().unaffected());
                    if(Math.abs(x)>5){
                        slab(x,2,4,CHERRY_SLAB,true);
                        if(x%3==0)pot(x,3,4);
                    }
                }
            }
            for(int z=5;z<=11;z++){
                if(z==5 || z==11)stairs(x,6,z,CUT_COPPER_STAIRS.waxed().oxidized(),z==5?SOUTH:NORTH);
                else block(x,6,z,TEAL);
            }
            if(x%4==0){
                fill(x,6,7,x,6,9,PEARLESCENT_FROGLIGHT);
                for(int z:new int[]{6,10})piece(x,5,z,"string_lights",4,z==6?SOUTH:NORTH);
            }
            if(Math.abs(x)<14)for(int z=7;z<=9;z++)slab(x,7,z,DARK_PRISMARINE_SLAB,false);
        }
        for(int wheel:new int[]{-13,-10,10,13})for(int z:new int[]{5,11}){
            for(int x=wheel-1;x<=wheel+1;x++)block(x,0,z,CONCRETE.pick(DyeColor.BLACK));
            state(wheel,0,z,POLISHED_BASALT.defaultBlockState().setValue(AXIS,Direction.Axis.Z));
            block(wheel,1,z,POLISHED_BLACKSTONE_BRICKS);
        }
        for(int s:new int[]{-1,1}){
            int x=16*s;
            Direction out=s==1?EAST:WEST;
            fill(x,1,6,x,1,10,BERRY);
            fill(x,2,6,x,2,10,ROSE);
            fill(x,3,6,x,4,10,GLASS);
            for(int z:new int[]{6,8,10})fill(x,3,z,x,4,z,CREAM);
            fill(x,5,6,x,5,10,CHERRY_PLANKS);
            fill(x,6,6,x,6,10,TEAL);
            for(int z=6;z<=10;z++){
                block(x+s,1,z,POLISHED_BLACKSTONE_BRICKS);
                block(x+s,2,z,z==7 || z==9?OCHRE_FROGLIGHT:BERRY);
                slab(x+s,3,z,CHERRY_SLAB,false);
            }
            block(x+s,5,8,DARK_PRISMARINE);
            for(int z:new int[]{6,10})slab(x+s,5,z,CUT_COPPER_SLAB.waxed().unaffected(),true);
            chalk(x+2*s,5,8,out,"","Starling","No. 7","");
            bar(s);
        }
        // Half-round clerestory, brass vents and the conductor's lamp.
        for(int x:new int[]{-11,10}){
            fill(x-1,7,7,x+1,7,9,CUT_COPPER.waxed().unaffected());
            for(int z:new int[]{7,9})for(int dx=-1;dx<=1;dx++)slab(x+dx,8,z,CUT_COPPER_SLAB.waxed().unaffected(),false);
        }
        for(int x=-6;x<=2;x++){
            for(int z:new int[]{7,9})block(x,7,z,x%2==0?DARK_PRISMARINE:OCHRE_FROGLIGHT);
            block(x,7,8,TEAL);
            for(int z=7;z<=9;z++)slab(x,8,z,DARK_PRISMARINE_SLAB,false);
        }
        for(int x=-5;x<=1;x++)for(int z=3;z<=4;z++){
            block(x,5,z,x%2==0?CONCRETE.pick(DyeColor.WHITE):CONCRETE.pick(DyeColor.RED));
            if(z==3)slab(x,4,z,x%2==0?QUARTZ_SLAB:CHERRY_SLAB,true);
        }
        for(int x:new int[]{-5,1})hanging(x,4,4);
        piece(-2,4,10,"neon_heart",0);
        piece(-3,2,10,"flower_basket",2);
        piece(-1,2,10,"flower_basket",0);
        // At each end there is a private booth, with a clear two-wide path down the middle.
        piece(-14,2,8,"window_seat",2,EAST);
        piece(-14,2,9,"window_seat",2,EAST);
        piece(-13,2,9,"coffee_table",3);
        piece(-13,3,9,"reading_lamp",4);
        piece(-14,2,10,"bookcase",4,EAST);
        piece(-15,4,8,"photo_string",0,EAST);
        piece(13,2,8,"window_seat",4,WEST);
        piece(13,2,9,"window_seat",4,WEST);
        piece(14,2,8,"kitchen_counter",4,WEST);
        piece(14,3,8,"reading_lamp",4);
        hanging(13,5,8);
        piece(15,2,7,"bookcase",1,WEST);
        piece(15,2,9,"bookcase",1,WEST);
        piece(11,2,10,"aquarium",5);
        piece(11,2,6,"pet_bed",0);
        piece(10,2,6,"yarn_mouse",3);
        piece(12,4,6,"photo_string",1,SOUTH);
        piece(14,4,6,"neon_heart",0,SOUTH);
        piece(10,2,10,"bookcase",4);
        piece(10,3,10,"music_box",0);
        piece(12,2,10,"monstera",2);
        chalk(11,4,10,NORTH,"","The driver","Pip","");
    }

    private void face(int side){
        // Both clock faces show the hour from Clover's letter.
        for(int u=-2;u<=2;u++)for(int v=-2;v<=2;v++){
            int x=side==0?-12-u:-8;
            int z=side==0?-8:-5-u;
            boolean edge=Math.abs(u)+Math.abs(v)==4;
            boolean hand=u==0 && v==0 || u==1 && v==1 || u==2 && v==1 || u==1 && v==-1;
            block(x,8+v,z,edge?DARK_PRISMARINE:hand?DARK_OAK_PLANKS:Math.abs(u)+Math.abs(v)==2?OCHRE_FROGLIGHT:CREAM);
        }
    }
    private void house(){
        for(int x=-16;x<=-8;x++)for(int z=-8;z<=-1;z++){
            fill(x,0,z,x,4,z,AIR);
            boolean wall=x==-16 || x==-8 || z==-8 || z==-1;
            boolean post=(x==-16 || x==-8) && (z==-1 || z==-8);
            block(x,-1,z,wall?BRICKS:STRIPPED_BIRCH_LOG);
            if(wall){
                block(x,0,z,post?STRIPPED_SPRUCE_LOG:CHERRY_PLANKS);
                for(int y=1;y<=3;y++)block(x,y,z,post?STRIPPED_SPRUCE_LOG:
                    y<3 && (x==-16 || z==-8 || z==-1?x%3!=0:z==-6 || z==-2)?GLASS:CREAM);
            }
            block(x,4,z,SPRUCE_PLANKS);
        }
        var door=CHERRY_DOOR.defaultBlockState().setValue(HORIZONTAL_FACING,EAST).setValue(OPEN,true);
        state(-8,0,-4,door.setValue(DOUBLE_BLOCK_HALF,DoubleBlockHalf.LOWER));
        state(-8,1,-4,door.setValue(DOUBLE_BLOCK_HALF,DoubleBlockHalf.UPPER));
        block(-8,2,-4,STRIPPED_SPRUCE_LOG);
        for(int z:new int[]{-5,-3})fill(-8,0,z,-8,3,z,STRIPPED_SPRUCE_LOG);
        chalk(-7,3,-4,EAST,"","Clock house","Beds inside","");
        for(int x=-16;x<=-8;x++){
            if(x%3==0)continue;
            bush(x,0,-9,x%2==0?FLOWERING_AZALEA_LEAVES:AZALEA_LEAVES);
        }
        for(int z:new int[]{-6,-2}){
            block(-7,0,z,CHERRY_PLANKS);
            piece(-7,1,z,"flower_basket",2,EAST);
        }
        for(int z:new int[]{-7,-1})piece(-7,0,z,"flower_basket",0,EAST);
        for(int x=-17;x<=-7;x++){
            for(int z=-9;z<=0;z++){
                slab(x,4,z,DARK_PRISMARINE_SLAB,true);
                if(x>-17 && x< -7 && z>-9 && z<0)block(x,4,z,TEAL);
                if(x>-16 && x< -8 && z>-8 && z<-1)block(x,5,z,CUT_COPPER.waxed().oxidized());
            }
        }
        fill(-15,5,-8,-8,11,-2,DARK_PRISMARINE);
        face(0);
        face(1);
        for(int x:new int[]{-15,-9})fill(x,6,-8,x,10,-8,STRIPPED_SPRUCE_LOG);
        for(int z:new int[]{-8,-2})fill(-8,6,z,-8,10,z,STRIPPED_SPRUCE_LOG);
        for(int x:new int[]{-15,-11,-8}){
            block(x,4,-9,TEAL);
            hanging(x,3,-9);
        }
        for(int z:new int[]{-7,-2}){
            block(-7,4,z,TEAL);
            hanging(-7,3,z);
        }
        for(int r=0;r<4;r++)for(int x=-16+r;x<=-7-r;x++)for(int z=-9+r;z<=-1-r;z++){
            if(x== -16+r || x== -7-r || z==-9+r || z==-1-r)block(x,11+r,z,TEAL);
            else block(x,11+r,z,DARK_PRISMARINE);
        }
        for(int x=-12;x<=-11;x++){
            block(x,15,-5,OCHRE_FROGLIGHT);
            slab(x,16,-5,CUT_COPPER_SLAB.waxed().unaffected(),false);
        }
        // Quilts for two, and a little place to write after the last shift.
        for(int x:new int[]{-14,-12}){
            var base=Workshop.get(x==-14?"cloud_bed":"canopy_bed").block().defaultBlockState().setValue(HORIZONTAL_FACING,NORTH);
            state(x,0,-6,base.setValue(BED_PART,BedPart.FOOT));
            state(x,0,-7,base.setValue(BED_PART,BedPart.HEAD));
        }
        piece(-13,0,-7,"nightstand",2,SOUTH);
        piece(-13,1,-7,"reading_lamp",0,SOUTH);
        fillContainer(-13,0,-7,item(Items.BREAD,12),item(Items.PAPER,16),item(Items.INK_SAC,8),
            item(Items.BOOK,2),item(Items.FEATHER,2),item(Items.STRING,8));
        piece(-15,0,-4,"bookcase",1,EAST);
        piece(-15,1,-4,"scented_candles",4,EAST);
        piece(-15,0,-3,"dresser",0,EAST);
        piece(-15,1,-3,"perfume_tray",1,EAST);
        piece(-14,0,-2,"writing_desk",0,NORTH);
        piece(-14,1,-2,"photo_frame",4);
        piece(-13,0,-2,"pouf",5);
        piece(-11,0,-2,"pet_bed",2);
        piece(-10,0,-2,"yarn_mouse",3);
        piece(-10,0,-7,"armoire",4,SOUTH);
        piece(-15,0,-5,"flower_basket",0);
        piece(-9,0,-7,"monstera",0,SOUTH);
        piece(-12,0,-4,"gingham_rug",0);
        for(int z:new int[]{-6,-3})for(int x:new int[]{-14,-10}){
            block(x,4,z,STRIPPED_CHERRY_LOG);hanging(x,3,z);
        }
    }
    private void lake(){
        for(int x=4;x<=16;x++)for(int z=-14;z<=-5;z++){
            double d=Math.pow((x-10.6)/5.7,2)+Math.pow((z+9.1)/3.7,2);
            if(d<1){
                block(x,0,z,AIR);
                if(d<.43){block(x,-3,z,CLAY);block(x,-2,z,WATER);}
                else block(x,-2,z,(x+z)%4==0?CLAY:SAND);
                block(x,-1,z,WATER);
                if((x+3*z)%6==0 && d>.23)block(x,0,z,LILY_PAD);
            }else if(d<1.22 && rng.nextBoolean())block(x,0,z,rng.nextBoolean()?BLUE_ORCHID:PINK_TULIP);
        }
        for(int x=6;x<=10;x++)for(int z=-7;z<=-5;z++){
            block(x,0,z,AIR);block(x,-1,z,STRIPPED_CHERRY_LOG);
        }
        for(int x:new int[]{6,10}){
            block(x,-2,-7,SPRUCE_LOG);
            block(x,0,-7,SPRUCE_FENCE);
            block(x,1,-7,LANTERN);
        }
        piece(8,0,-7,"wishing_pool",5);
        chalk(6,0,-5,SOUTH,"Ticket 4","The whistle","by the pond","");
        piece(10,0,-5,"flower_basket",4);
        for(int z=-12;z<=-9;z++){
            bush(4,0,z,AZALEA_LEAVES);
            if(z%2==0)bush(4,1,z,FLOWERING_AZALEA_LEAVES);
        }
        piece(3,0,-8,"butterfly_house",4);
        piece(3,0,-7,"flower_basket",0);
        piece(3,0,-6,"window_seat",0,EAST);
        // Shaded finish line. Two identical picnic gifts, no keys or commands.
        fill(11,0,-3,16,4,0,AIR);
        for(int x=11;x<=15;x++)for(int z=-3;z<=-1;z++)
            block(x,0,z,(x+z)%2==0?CARPET.pick(DyeColor.WHITE):CARPET.pick(DyeColor.PINK));
        block(13,0,-2,BARREL);
        fillContainer(13,0,-2,item(ModItems.STAR_COOKIE,4),item(ModItems.STRAWBERRY_CAKE,2),
            item(ModItems.MACARON_BOX,2),item(ModItems.BOBA_TEA,2),item(Items.HONEY_BOTTLE,2),
            item(Items.PINK_TULIP,2));
        fill(13,1,-2,13,3,-2,SPRUCE_FENCE);
        for(int u=-2;u<=2;u++)for(int v=-2;v<=2;v++){
            int r=Math.max(Math.abs(u),Math.abs(v));
            if(Math.abs(u*v)==4)continue;
            block(13+u,r==2?3:4,-2+v,(Math.abs(u)>Math.abs(v)?v:u)%2==0?WOOL.pick(DyeColor.RED):WOOL.pick(DyeColor.WHITE));
        }
        piece(11,0,-2,"bean_bag",4,EAST);
        piece(15,0,-2,"bean_bag",1,WEST);
    }


    private void badge(){
        // A heart big enough to see from the footpath, with a little enamel glint at the left.
        String[] rows={" xx xx ","xwppppx","xpppppx"," xpppx ","  xpx  ","   x   "};
        for(int v=0;v<rows.length;v++)for(int u=0;u<rows[v].length();u++){
            char c=rows[v].charAt(u);
            if(c==' ')continue;
            int x=AISLE+u-3,y=11-v;
            block(x,y,0,c=='x'?CONCRETE.pick(DyeColor.RED):c=='w'?PEARLESCENT_FROGLIGHT:ROSE);
            if(c=='p')block(x,y,1,ROSE);
        }
        for(int x=-6;x<=2;x++){
            var cloth=x%2==0?CONCRETE.pick(DyeColor.WHITE):ROSE;
            block(x,5,-1,cloth);
            if(x!=-2)slab(x,5,-2,x%2==0?QUARTZ_SLAB:CHERRY_SLAB,false);
            if(x!=-2 && x%2==0)hanging(x,4,-2);
        }
        chalk(-2,5,-2,NORTH,"","Starling","Platform 7","");
    }
    private void flowerPost(int x){
        block(x,1,0,BRICKS);
        block(x,2,0,STRIPPED_CHERRY_LOG);
        block(x,3,0,CHERRY_FENCE);
        block(x,4,0,CHERRY_LOG);
        bush(x,1,-1,FLOWERING_AZALEA_LEAVES);
        bush(x,0,-1,AZALEA_LEAVES);
        if(x==-6 || x==2){
            for(int i=-1;i<=1;i++){
                if(i==0)continue;
                block(x+i,0,-1,CHERRY_PLANKS);
                piece(x+i,1,-1,"flower_basket",i<0?0:4);
            }
        }
    }
    private void buffers(){
        for(int side:new int[]{-1,1}){
            for(int i=18;i<=22;i++)for(int z=5;z<=11;z++){
                int x=side*i;
                for(int y=0;y<=3;y++)block(x,y,z,AIR);
                if(level.getBlockState(at(x,-2,z)).isAir())block(x,-2,z,DIRT);
                block(x,-1,z,(i&1)==0?STRIPPED_SPRUCE_LOG:GRAVEL);
                if(z==6 || z==10){
                    if(i<22)state(x,0,z,RAIL.defaultBlockState().setValue(RAIL_SHAPE,RailShape.EAST_WEST));
                    else {
                        block(x,0,z,POLISHED_BLACKSTONE_BRICKS);
                        block(x,1,z,CHERRY_FENCE);
                        block(x,2,z,LANTERN);
                    }
                }else if(i==22 && z>6 && z<10)block(x,0,z,z%2==0?CREAM:BERRY);
            }
            int x=side*17;
            for(int z:new int[]{6,10}){
                block(x,0,z,CONCRETE.pick(DyeColor.BLACK));
                block(side*18,1,z,POLISHED_BLACKSTONE);
            }
            block(x,0,8,DEEPSLATE_TILES);
            block(side*18,1,8,CUT_COPPER.waxed().unaffected());
            for(int z=6;z<=10;z++)slab(16*side,7,z,DARK_PRISMARINE_SLAB,false);
            // A lamp stands just above the driver, supported by the copper cornice.
            block(16*side,7,8,OCHRE_FROGLIGHT);
            slab(16*side,8,8,DARK_PRISMARINE_SLAB,false);
        }
    }
    private void orchard(){
        for(int x=-15;x<=15;x++)for(int z=13;z<=15;z++){
            if(Math.abs(x)%6==0)continue;
            if(z==13)bush(x,0,z,x%4==0?FLOWERING_AZALEA_LEAVES:AZALEA_LEAVES);
            else if(z==15){
                block(x,0,z,AIR);
                block(x,-1,z,x%2==0?MOSS_BLOCK:GRASS_BLOCK);
                if(x%3==0)block(x,0,z,PINK_TULIP);
            }
        }
        for(int x:new int[]{-11,-3,5,13})post(x,0,14);
        for(int x=-12;x<=12;x++){
            block(x,0,16,AIR);
            block(x,-1,16,x%3==0?GRASS_BLOCK:DIRT_PATH);
        }
    }
    private void settle(){
        for(int x=-20;x<=20;x++)for(int z=-15;z<=22;z++)for(int y=0;y<=16;y++){
            var pos=at(x,y,z);
            var old=level.getBlockState(pos);
            if(old.getBlock() instanceof FenceBlock || old.getBlock() instanceof StairBlock){
                var next=Block.updateFromNeighbourShapes(old,level,pos);
                if(!next.equals(old))state(x,y,z,next);
            }
        }
        for(var drop:level.getEntitiesOfClass(ItemEntity.class,new AABB(BASE).inflate(34)))drop.discard();
    }
    @Override void build(){
        need(level.getSeed()==219913 && player.getInventory().isEmpty() &&
             player.getName().getString().startsWith("StationQA"),"Only generate a fresh station inside QA");
        move(player,AISLE,-12,0,0,0);
        landscape();
        carriage();
        house();
        lake();
        orchard();
        buffers();
        for(int side:new int[]{-1,1}){
            for(int x=18;x<=20;x++){
                bush(side*x,0,4,x%2==0?AZALEA_LEAVES:FLOWERING_AZALEA_LEAVES);
                if(x%2==0)block(side*x,0,3,OXEYE_DAISY);
                bush(side*x,0,12,FLOWERING_AZALEA_LEAVES);
            }
            for(int x:new int[]{6,7,8})bush(side*x,0,-13,FLOWERING_AZALEA_LEAVES);
        }
        letters();
        settle();
        level.getServer().setWeatherParameters(11000,0,false,false);
        Showground.setTime(player,0,1900);
        level.getServer().setRespawnData(LevelData.RespawnData.of(level.dimension(),LANDING,0,-6));
        move(player,AISLE,-14,0,0,-6);
        verify();
    }

    static Container container(ServerPlayer p,int x,int y,int z){
        return (Container)Objects.requireNonNull(p.level().getBlockEntity(at(x,y,z)));
    }
    private void counter(int side){
        var ingredients=new HashMap<Item,Integer>();
        for(int step:new int[]{2,4}){
            int x=AISLE+step*side;
            var fridge=container(player,x,2,10);
            need(level.getBlockState(at(x,2,10)).is(Workshop.get("fridge").block()),"Missing fridge");
            for(int i=0;i<fridge.getContainerSize();i++){
                var stack=fridge.getItem(i);
                if(!stack.isEmpty()){
                    need(stack.getComponentsPatch().isEmpty(),"Expected plain supplies");
                    ingredients.merge(stack.getItem(),stack.getCount(),Integer::sum);
                }
            }
        }
        for(Blend.Pair pair:Blend.Pair.values()){
            for(Item ingredient:pair.recipe().needs())
                need(ingredients.merge(ingredient,-1,Integer::sum)>=0,"Not enough supplies for "+pair.title);
        }
        for(Blend.Pair pair:POSTCARDS)for(Item ingredient:pair.recipe().needs())
            need(ingredients.merge(ingredient,-1,Integer::sum)>=0,"Not enough for a second round of "+pair.title);
        var till=(FurnitureEntity)container(player,AISLE+side*6,2,10);
        need(till.counter().owner.isEmpty(),"Tills should be unclaimed");
        need(level.getBlockState(at(AISLE+side*3,3,10)).is(Workshop.get("espresso_machine").block()),"Check the bar");
    }
    @Override void verify(){
        need(level.getServer().getRespawnData().pos().equals(LANDING),"Station arrival");
        for(int side:new int[]{-1,1})counter(side);
        for(int i=0;i<TICKETS.size();i++){
            var block=(LecternBlockEntity)level.getBlockEntity(TICKETS.get(i));
            var letter=Objects.requireNonNull(block.getBook().get(DataComponents.WRITTEN_BOOK_CONTENT));
            var page=letter.pages().get(2+(i==0?1:0)).raw().getString();
            need(letter.author().equals(BYLINE.get(i)) && page.contains(POSTCARDS.get(i).title+"\n   > "+SONG.get(i)),
                "The drink must identify the right note on ticket "+(i+1));
        }
        need(level.getBlockState(at(8,0,-7)).is(Workshop.get("wishing_pool").block()),"Wishing Pool");
        for(int y=1;y<4;y++)need(level.getBlockState(at(8,y,-7)).isAir(),"Blocked lanterns");
        int beds=0,features=0;
        for(int x=-20;x<=20;x++)for(int z=-15;z<=22;z++)for(int y=0;y<=16;y++){
            var pos=at(x,y,z);
            var state=level.getBlockState(pos);
            if(Workshop.piece(state.getBlock())!=null)features++;
            if(state.getBlock() instanceof BedBlock)beds++;
            if(state.getBlock() instanceof WallSignBlock || state.getBlock() instanceof BedBlock ||
                    state.getBlock() instanceof DoorBlock || state.getBlock() instanceof FlowerPotBlock || state.is(LANTERN) || state.is(LILY_PAD))
                need(state.canSurvive(level,pos),"Missing support at "+pos.subtract(BASE)+" for "+state.getBlock());
        }
        need(beds==4 && features>65,"Station furnishings");
        need(container(player,13,0,-2).getItem(0).getCount()==4,"Picnic for two");
        System.out.println("Starling Station verified "+features+" furnishings, two full menus, four tickets and a picnic");
    }
}
