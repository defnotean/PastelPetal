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

/** Authored example world. This generator is confined to the client QA mod. */
final class Honeybell extends SampleLot {
    static final String NAME="Honeybell Cottage";
    Honeybell(ServerPlayer player){super(player);}
    private void kitchen(){
        // A stairway runs along the east wall. Leave an air block above every full step.
        fill(-2,4,12,-2,4,15,AIR);
        for(int i=0;i<5;i++){
            if(i>0)fill(-2,0,11+i,-2,i-1,11+i,SPRUCE_PLANKS);
            stairs(-2,i,11+i,SPRUCE_STAIRS,SOUTH);
        }
        fill(-10,1,11,-10,2,13,GLASS);
        fill(-10,0,11,-10,0,13,CHERRY_PLANKS);
        fill(-9,3,14,-3,3,14,STRIPPED_SPRUCE_LOG);
        for(int x=-9;x<=-3;x++)if(x%2==0)piece(x,2,13,"string_lights",4);
        piece(-9,2,12,"floating_shelf",3,EAST);
        for(int z=11;z<=14;z++){
            var rail=SPRUCE_FENCE.defaultBlockState().setValue(BlockStateProperties.SOUTH,z!=14).setValue(BlockStateProperties.NORTH,z!=11);
            state(-3,5,z,rail);
        }
        piece(-9,0,14,"fridge",2);
        piece(-8,0,14,"baking_station",4);
        piece(-7,0,14,"kitchen_sink",2);
        piece(-6,0,14,"kitchen_counter",0);
        piece(-5,0,14,"cafe_register",0);
        piece(-4,0,14,"kitchen_counter",0);
        layout.feature("serving_tray",-4,1,14,4,ModItems.STRAWBERRY_CAKE,ModItems.MATCHA_LATTE);
        piece(-3,0,14,"fireplace",3);
        fill(-9,2,15,-3,2,15,STRIPPED_BIRCH_LOG);
        piece(-8,2,14,"utensil_rack",3);
        piece(-5,2,14,"menu_board",4);
        sign(-9,2,14,BIRCH_WALL_SIGN,NORTH,"Fresh today","Wheat + wheat","+ egg","= croissant");
        sign(-3,2,14,CHERRY_WALL_SIGN,NORTH,"","Café","< Beds upstairs","");
        block(-9,0,13,CRAFTING_TABLE);
        block(-9,0,12,FURNACE);
        piece(-9,0,10,"window_seat",4,SOUTH);
        piece(-8,0,10,"window_seat",4,SOUTH);
        layout.feature("coffee_table",-8,0,11,0,ModItems.MACARON_BOX,ModItems.BOBA_TEA);
        piece(-7,0,10,"monstera",2,SOUTH);
        piece(-4,0,10,"writing_desk",0,SOUTH);
        piece(-3,0,10,"wall_calendar",2,SOUTH);
        for(int z=10;z<14;z++)for(int x=-6;x<=-5;x++)piece(x,0,z,"gingham_rug",4);
        hanging(-7,3,12);hanging(-4,3,12);
        fillContainer(-9,0,14,
            item(Items.WHEAT,8),item(Items.EGG,8),item(Items.SUGAR,8),item(Items.COCOA_BEANS,6),
            item(ModItems.STRAWBERRY,8),item(Items.SUGAR_CANE,6),item(Items.SWEET_BERRIES,4),
            item(Items.GLOW_BERRIES,4),item(Items.APPLE,4),item(Items.GLASS_BOTTLE,8),
            item(Items.MILK_BUCKET,1),item(Items.MILK_BUCKET,1),item(Items.CAKE,1),item(Items.CAKE,1),
            item(Items.FERN,3),item(Items.BEETROOT,4),item(Items.HONEY_BOTTLE,2),item(Items.BREAD,8));
    }
    private void bed(int x,int z,String kind){
        var base=Workshop.get(kind).block().defaultBlockState().setValue(HORIZONTAL_FACING,SOUTH);
        state(x,5,z,base.setValue(BED_PART,BedPart.FOOT));
        state(x,5,z+1,base.setValue(BED_PART,BedPart.HEAD));
    }
    private void loft(){
        // The two quilts face a small dressing room and leave the stair landing free.
        bed(-6,14,"canopy_bed");bed(-5,14,"cloud_bed");
        piece(-7,5,15,"nightstand",0);piece(-7,6,15,"reading_lamp",4);
        piece(-4,5,15,"nightstand",5);piece(-4,6,15,"scented_candles",1);
        piece(-8,5,15,"armoire",4,EAST);
        piece(-8,5,14,"pet_bed",0,EAST);
        piece(-7,5,10,"vanity_table",0,SOUTH);
        piece(-6,5,10,"floor_mirror",4,SOUTH);
        piece(-8,5,10,"dresser",4,SOUTH);
        piece(-8,6,10,"nail_bar",1,SOUTH);
        piece(-5,5,10,"dresser",1,SOUTH);
        piece(-5,6,10,"makeup_kit",3,SOUTH);
        piece(-4,5,10,"monstera",2,SOUTH);
        piece(-7,5,11,"pouf",1,SOUTH);
        piece(-8,5,12,"scratch_post",0,EAST);
        piece(-5,8,12,"paper_lantern",0);
        piece(-6,7,15,"string_lights",0);piece(-5,7,15,"string_lights",1);
        for(int x=-7;x<=-4;x++)for(int z=12;z<=13;z++)piece(x,5,z,"gingham_rug",1);
        fillContainer(-7,5,15,item(ModItems.SAKURA_KITTY_SPAWN_EGG,1),item(ModItems.STAR_COOKIE,2),item(Items.DYE.pick(DyeColor.PINK),4),item(Items.DYE.pick(DyeColor.WHITE),4));
        fillContainer(-4,5,15,item(ModItems.PASTEL_BUNNY_SPAWN_EGG,1),item(ModItems.STAR_COOKIE,2),item(Items.DYE.pick(DyeColor.LIGHT_BLUE),4),item(Items.DYE.pick(DyeColor.YELLOW),4));
    }

    private void studio(){
        // A glass-roofed potting shed next to the duck pond.
        fill(-16,0,-15,-8,6,-8,AIR);
        fill(-16,-1,-15,-8,-1,-8,BIRCH_PLANKS);
        for(int x=-16;x<=-8;x++)for(int z=-15;z<=-8;z++){
            int dx=Math.abs(x+12);
            boolean side=dx==4,front=z==-8,back=z==-15;
            boolean post=side && (front || back || z==-11) || front && dx==1;
            if(side || front || back){
                for(int y=0;y<=3;y++){
                    Block mat=post?STRIPPED_DARK_OAK_LOG:y==0?WARPED_PLANKS:y==3?STRIPPED_SPRUCE_LOG:GLASS;
                    block(x,y,z,mat);
                }
            }
            if(front || back)for(int y=4;y<8-dx;y++)block(x,y,z,dx<=1 && y<=5?GLASS:BIRCH_PLANKS);
        }
        fill(-12,0,-8,-12,2,-8,AIR);
        for(int i=-5;i<=5;i++)for(int z=-16;z<=-7;z++){
            int x=-12+i,y=8-Math.abs(i);
            if(i==0)block(x,y,z,DARK_OAK_PLANKS);
            else if(Math.abs(i)<=3 && z>=-14 && z<=-10 && z!=-12)block(x,y,z,GLASS);
            else stairs(x,y,z,z==-16 || z==-7?DARK_OAK_STAIRS:DARK_PRISMARINE_STAIRS,i<0?EAST:WEST);
        }
        for(int x=-15;x<=-9;x++)if(x!=-12){
            piece(x,0,-7,"flower_basket",x%2==0?2:5,SOUTH);
            if(x%3==0)hanging(x,4,-7);
        }
        block(-12,3,-8,STRIPPED_BIRCH_LOG);
        sign(-12,3,-7,BIRCH_WALL_SIGN,SOUTH,"","Paper & Petals","Garden studio","");
        fill(-12,6,-12,-12,7,-12,IRON_CHAIN);
        hanging(-12,5,-12);
        piece(-15,0,-14,"flower_basket",2);
        piece(-14,0,-14,"design_table",4);
        piece(-13,0,-14,"writing_desk",5);
        piece(-12,0,-14,"kitchen_counter",2);piece(-12,1,-14,"drawing_tablet",2);
        piece(-11,0,-14,"kitchen_counter",2);piece(-11,1,-14,"flower_press",2);
        piece(-10,0,-14,"kitchen_counter",2);piece(-10,1,-14,"perfume_tray",3);
        piece(-9,0,-14,"bookcase",4);
        for(int x=-14;x<=-10;x++)piece(x,3,-14,"string_lights",2);
        piece(-15,0,-12,"aquarium",5,EAST);
        piece(-15,0,-11,"butterfly_house",3,EAST);
        piece(-15,0,-10,"window_seat",2,EAST);
        piece(-15,0,-9,"monstera",2,EAST);
        piece(-15,2,-11,"photo_frame",4,EAST);
        piece(-9,0,-12,"bookcase",2,WEST);
        piece(-9,0,-11,"window_seat",4,WEST);
        piece(-9,0,-10,"window_seat",2,WEST);
        piece(-9,0,-9,"pet_bed",1,WEST);
        piece(-9,2,-10,"photo_string",0,WEST);
        piece(-10,0,-9,"greenhouse",2,SOUTH);
        piece(-14,0,-9,"flower_basket",4,SOUTH);
        piece(-13,0,-13,"pouf",5,SOUTH);
        for(int z=-12;z<=-10;z++)for(int x=-13;x<=-11;x++)piece(x,0,z,"gingham_rug",2);
        fillContainer(-9,0,-14,item(Items.PAPER,24),item(Items.INK_SAC,16),item(Items.STRING,8),
            item(Items.STICK,12),item(Items.OAK_PLANKS,12),item(Items.GLASS_BOTTLE,6),
            item(Items.POPPY,3),item(Items.DANDELION,3),item(Items.CORNFLOWER,3),item(Items.OXEYE_DAISY,3),
            item(Items.PINK_TULIP,3),item(Items.LILY_OF_THE_VALLEY,3));
        fillContainer(-9,0,-12,item(Items.WHEAT_SEEDS,8),item(Items.BONE_MEAL,8),item(Items.COOKIE,8),
            item(Items.WATER_BUCKET,1),item(Items.BUCKET,1),item(Items.BUCKET,1),item(Items.FISHING_ROD,1),
            item(Items.CARROT,4),item(Items.BROWN_MUSHROOM,4),item(Items.APPLE,4),
            item(Items.GLASS,8),item(Items.TORCH,4),item(Items.FEATHER,2),item(Items.WOOL.white(),8),
            item(Items.SWEET_BERRIES,4),item(Items.OAK_SAPLING,2),item(Items.FERN,2),item(Items.HONEY_BOTTLE,2));
    }
    private void stage(){
        // The open-air cinema faces the path behind the swing.
        fill(2,0,13,10,5,20,AIR);
        fill(2,-1,13,10,-1,20,SPRUCE_PLANKS);
        fill(3,-1,14,9,-1,19,BIRCH_PLANKS);
        for(int z:new int[]{13,20})for(int x:new int[]{2,10})
            fill(x,0,z,x,4,z,STRIPPED_SPRUCE_LOG);
        for(int x=1;x<=11;x++){
            for(int z=12;z<=21;z++){
                if(x<=2 || x>=10 || z<=13 || z>=20){
                    var leaves=(x+z)%3==0?FLOWERING_AZALEA_LEAVES:CHERRY_LEAVES;
                    state(x,5,z,leaves.defaultBlockState().setValue(PERSISTENT,true));
                }
                if((x==2 || x==10 || z==13 || z==20) && x>=2 && x<=10 && z>=13 && z<=20)
                    block(x,4,z,CHERRY_PLANKS);
            }
        }
        for(int x=3;x<=9;x++){
            for(int y=0;y<4;y++)block(x,y,20,x==3 || x==9?STRIPPED_SPRUCE_LOG:DYED_TERRACOTTA.pick(DyeColor.BLUE));
            piece(x,3,13,"string_lights",1);
            piece(x,0,19,"wainscot",1);
            for(int y=1;y<=2;y++)piece(x,y,19,"star_paper",5);
        }
        for(int x:new int[]{3,9}){
            block(x,4,14,CHERRY_PLANKS);hanging(x,3,14);
            piece(x,0,18,"bookcase",1);piece(x,1,18,"reading_lamp",1);
            piece(x,0,15,"bean_bag",x==3?1:2,SOUTH);
            piece(x,0,13,"flower_basket",5);
        }
        piece(5,0,14,"sofa_left",1,SOUTH);
        piece(6,0,14,"sofa_middle",1,SOUTH);
        piece(7,0,14,"sofa_right",1,SOUTH);
        piece(4,0,18,"monstera",2);piece(8,0,18,"monstera",2);
        piece(5,0,18,"record_player",4);
        piece(6,0,18,"movie_projector",5);
        piece(7,0,18,"nightstand",1);
        piece(7,1,18,"music_box",0);
        piece(6,3,19,"neon_heart",0);
        fillContainer(3,0,18,item(Items.PAPER,8),item(Items.INK_SAC,4),item(Items.SUGAR,4),item(Items.COOKIE,8));
        fillContainer(9,0,18,item(Items.GLASS_BOTTLE,4),item(Items.COOKIE,8),item(Items.APPLE,4));
        for(int x=4;x<=8;x++)for(int z=15;z<=17;z++)
            piece(x,0,z,"gingham_rug",x==4 || x==8?1:5);
        sign(10,1,12,BIRCH_WALL_SIGN,NORTH,"","","Film garden","   <");
        light(4,0,12);light(8,0,12);
    }

    private void paths(){
        // Branches from the arrival path to the studio, pond, kitchen garden and cinema.
        for(int x=-12;x<=-3;x++)for(int z=-6;z<=-5;z++)road(x,z);
        road(-12,-7);
        for(int x=-2;x<=18;x++)for(int z=-7;z<=-6;z++)road(x,z);
        for(int z=-7;z<=11;z++)for(int x=10;x<=11;x++)road(x,z);
        for(int x=5;x<=11;x++)for(int z=11;z<=12;z++)road(x,z);
        fill(5,0,13,7,0,13,AIR);
        for(int z=-6;z<=-2;z++)road(2,z);
        for(int z=-8;z<=-3;z++){block(10,1,z,AIR);block(11,1,z,AIR);}
        for(int[] pt:List.of(new int[]{-6,-7},new int[]{-9,-4},new int[]{1,-8},new int[]{7,-5},
                new int[]{9,1},new int[]{12,5},new int[]{9,10},new int[]{3,10},new int[]{-7,2},
                new int[]{-5,-12},new int[]{1,-12},new int[]{-2,-3},new int[]{17,-5})){
            light(pt[0],0,pt[1]);
        }
        // The fence and hedge are open at the path, so every area has a step-free way in.
        for(int x=12;x<=19;x++)for(int z=-7;z<=-6;z++){
            road(x,z);fill(x,1,z,x,2,z,AIR);
        }
        block(-4,0,-10,STRIPPED_CHERRY_LOG);
        sign(-4,0,-11,CHERRY_WALL_SIGN,NORTH,"Honeybell","Cottage","","Read the book");
        state(-4,1,-10,LECTERN.defaultBlockState().setValue(HORIZONTAL_FACING,NORTH).setValue(LecternBlock.HAS_BOOK,true));
        var lectern=(LecternBlockEntity)level.getBlockEntity(at(-4,1,-10));
        var welcome=new ItemStack(Items.WRITTEN_BOOK);
        var pages=List.of(
            "Honeybell Cottage\n\nThe last baker left the porch light on for you.\n\nPress J for your journal. Claim a basket in Profile.\n\nTwo quilts are waiting above the café.",
            "Breakfast\n\nOpen the mint fridge in the café. Take two wheat and one egg to the Sugar Oven for a croissant.\n\nWhoever claims the till can run the counter.",
            "Porch special\n\nTake a glass bottle, milk, a strawberry and a fern from the fridge.\n\nAt the porch bar open Mixing counter. Pour Strawberry and Matcha twice each. Pick Review.",
            "By the pond\n\nThe glass roof marks the studio. Look inside the bookcases for paper, ink and flowers.\n\nPress a bloom, draw a picture or make your first print.",
            "Four wishes\n\nAt the pond, touch the floating crystal’s pool with an empty hand. Pick four lights.\n\nTry an origin here, or skip it. V uses a gift. Sneak for a second gift.",
            "Movie night\n\nFollow the lanterns past the garden swing. Sit under the pink leaves and use the middle console.\n\nPick the film. Let a friend choose dessert.",
            "A small secret\n\nThe bedside tables have a surprise for each of you. Give your new pet a star cookie.\n\nKeep this place as it is or make it entirely your own."
        );
        welcome.set(DataComponents.WRITTEN_BOOK_CONTENT,new WrittenBookContent(Filterable.passThrough(NAME),"Marigold",0,
            pages.stream().map(line->Filterable.<Component>passThrough(Component.literal(line))).toList(),true));
        lectern.setBook(welcome);lectern.setChanged();
        piece(0,0,-10,"festival_board",4);
        light(-1,0,-7);
        sign(-1,0,-8,BIRCH_WALL_SIGN,NORTH,"< Film garden","  Studio >","Café ahead","Beds upstairs");
        light(-13,0,-6);
        // A small landing projects over the pond. Leave open water on three sides.
        fill(-12,0,-4,-10,3,-4,AIR);
        for(int x=-12;x<=-10;x++){
            block(x,-1,-4,x==-11?CALCITE:GRASS_BLOCK);
            if(x!=-11)block(x,0,-4,PINK_TULIP);
        }
        piece(-11,0,-4,"wishing_pool",1);
        for(int z=-3;z<=-2;z++)for(int x=-11;x<=-9;x++){
            block(x,0,z,AIR);block(x,-1,z,WATER);
        }
        piece(-7,0,-2,"window_seat",5,WEST);
        piece(-7,0,-1,"window_seat",2,WEST);
    }
    private void patch(){
        // A little working allotment. Water is within four blocks of every crop.
        fill(3,0,-14,10,2,-9,AIR);
        for(int x=3;x<=10;x++)for(int z=-14;z<=-9;z++){
            if(x==3 || x==10 || z==-9 || z==-14){
                block(x,-1,z,STRIPPED_OAK_LOG);
                if((x==3 || x==10) && (z==-14 || z==-9))light(x,0,z);
            }else if(x==6)block(x,-1,z,WATER);
            else {
                state(x,-1,z,FARMLAND.defaultBlockState().setValue(MOISTURE,7));
                Block crop=switch(x){case 4->CARROTS;case 5->BEETROOTS;case 7->POTATOES;default->WHEAT;};
                state(x,0,z,((CropBlock)crop).getStateForAge(((CropBlock)crop).getMaxAge()));
            }
        }
        for(int x=4;x<=9;x++){
            block(x,-1,-14,GRASS_BLOCK);
            block(x,-1,-15,WATER);
            block(x,0,-14,SUGAR_CANE);
            if(x%2==0)block(x,1,-14,SUGAR_CANE);
        }
        block(6,0,-9,COMPOSTER);
        sign(6,0,-8,BIRCH_WALL_SIGN,SOUTH,"","Kitchen garden","Replant a row","");
    }
    @Override void build(){
        need(level.getSeed()==219913 && player.getInventory().isEmpty() && player.getName().getString().startsWith("CottageQA"),"Template builder requires a new QA world");
        move(player,-2,-12,0,0,0);
        terrace();
        layout.grounds();
        kitchen();loft();studio();stage();patch();paths();
        layout.verify();
        // Restore real fence connections and check that attached signs and lights have support.
        for(int x=-20;x<=20;x++)for(int z=-15;z<=23;z++)for(int y=0;y<=10;y++){
            var pos=at(x,y,z);
            var old=level.getBlockState(pos);
            if(old.getBlock() instanceof FenceBlock || old.getBlock() instanceof StairBlock){
                var next=Block.updateFromNeighbourShapes(old,level,pos);
                if(!next.equals(old))state(x,y,z,next);
            }
            if(old.getBlock() instanceof WallSignBlock || old.getBlock()==LANTERN)
                need(old.canSurvive(level,pos),"Unsupported sign or light at "+pos.subtract(BASE));
        }
        for(var drop:level.getEntitiesOfClass(ItemEntity.class,new AABB(BASE).inflate(34)))drop.discard();
        level.getServer().setWeatherParameters(11000,0,false,false);
        Showground.setTime(player,0,1150);
        level.getServer().setRespawnData(LevelData.RespawnData.of(level.dimension(),LANDING,5,-3));
        move(player,-2,-14,0,5,-3);
        verify();
    }
    @Override void verify(){
        need(level.getServer().getRespawnData().pos().equals(LANDING),"Entry path is not the spawn");
        int count=0,casters=0,loose=0;
        for(int x=-20;x<=20;x++)for(int z=-15;z<=23;z++)for(int y=0;y<=9;y++){
            var pos=at(x,y,z);
            var s=level.getBlockState(pos);
            if(Workshop.piece(s.getBlock())!=null)count++;
            if(s.getBlock() instanceof WallSignBlock || s.getBlock()==LANTERN || s.getBlock() instanceof BedBlock)
                need(s.canSurvive(level,pos),"Support at "+pos.subtract(BASE));
            if(s.getBlock() instanceof BedBlock)casters++;
            if(s.getBlock() instanceof WallSignBlock)loose++;
        }
        need(count>150 && casters==4 && loose>=7,"Incomplete garden or furniture "+count+" / "+casters+" / "+loose);
        need(level.getBlockState(at(-11,0,-4)).is(Workshop.get("wishing_pool").block()),"No Wishing Pool");
        for(int y=1;y<=3;y++)need(level.getBlockState(at(-11,y,-4)).isAir(),"No space for lanterns");
        var counter=(FurnitureEntity)level.getBlockEntity(at(-5,0,14));
        need(counter!=null && counter.counter().owner.isEmpty(),"Only a new player can claim the café");
        var fridge=(FurnitureEntity)level.getBlockEntity(at(-9,0,14));
        need(fridge.getItem(0).is(Items.WHEAT) && fridge.getItem(1).is(Items.EGG),"Missing breakfast supplies");
        var book=(LecternBlockEntity)level.getBlockEntity(at(-4,1,-10));
        need(book.hasBook() && book.getBook().is(Items.WRITTEN_BOOK),"No welcome book");
        System.out.println("Honeybell Cottage: "+count+" workshop blocks, "+casters/2+" beds and "+loose+" signs.");
    }
    static void generate(ClientGameTestContext ctx){
        generate(ctx,NAME,"honeybell",Honeybell::new,36,8,-7);
    }
}
