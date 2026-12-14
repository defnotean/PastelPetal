package studio;

import ca.defnotean.pastelpetal.block.PastelColor;
import ca.defnotean.pastelpetal.cafe.Recipes;
import ca.defnotean.pastelpetal.cafe.Blend;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.nature.Perfumery;
import ca.defnotean.pastelpetal.season.Showground;
import ca.defnotean.pastelpetal.studio.FurnitureEntity;
import ca.defnotean.pastelpetal.studio.Workshop;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import static net.minecraft.world.item.ItemDisplayContext.*;

final class TablewareChecks {
    private static final List<ItemDisplayContext> VIEWS=List.of(FIXED,GROUND,ON_SHELF,
        THIRD_PERSON_LEFT_HAND,THIRD_PERSON_RIGHT_HAND,FIRST_PERSON_LEFT_HAND,FIRST_PERSON_RIGHT_HAND,GUI);

    private static List<ItemStack> recipes(boolean drinks){
        List<ItemStack> values=new ArrayList<>();
        var layers=drinks?Recipes.DRINKS:Recipes.CAKES;
        for(var a:layers.get(0).options())for(var b:layers.get(1).options())
            for(var c:layers.get(2).options())for(var d:layers.get(3).options())
                values.add(new Recipes.Design(drinks,List.of(a.key(),b.key(),c.key(),d.key())).create(""));
        if(values.size()!=(drinks?480:320))throw new AssertionError("Missing café choices");
        return values;
    }
    private static List<ItemStack> display(){
        var table=new ArrayList<ItemStack>();
        for(Item i:List.of(ModItems.BOBA_TEA,ModItems.MATCHA_LATTE,ModItems.STRAWBERRY_CAKE,ModItems.STAR_COOKIE,
            ModItems.STRAWBERRY,ModItems.MACARON_BOX,Recipes.BOX))table.add(new ItemStack(i));
        table.add(Perfumery.bottle(29));
        for(var recipe:Recipes.BOOK.values())table.add(new ItemStack(recipe.item()));
        for(String k:List.of("d/berry/milk/cream/glass","d/mocha/coffee/starlight/moon","d/matcha/tea/pearls/leaf","d/twilight/soda/fruit/picnic",
                            "c/velvet/cream/cherries/candles","c/cocoa/chocolate/fruit/heart","c/vanilla/berry/petals/flags","c/matcha/violet/swirl/stars"))
            table.add(Objects.requireNonNull(Recipes.Design.parse(k),k).create(""));
        for(int n=0;n<32;n++)if(n%8<4)table.add(Perfumery.bottle(n));
        return table;
    }

    private static void check(Minecraft mc){
        var full=new ArrayList<ItemStack>(display().subList(0,28));
        full.addAll(recipes(true));
        full.addAll(recipes(false));
        for(int n=0;n<32;n++)if(n!=29)full.add(Perfumery.bottle(n));
        if(full.size()!=859)throw new AssertionError("Missing samples "+full.size());
        for(var view:VIEWS) {
            Set<Object> models=new HashSet<>();
            for(var item:full) {
                var state=new TrackingItemStackRenderState();
                mc.getItemModelResolver().updateForTopItem(state,item,view,mc.level,null,1);
                var box=state.getModelBoundingBox();
                String name=item.getHoverName().getString();
                if(state.isEmpty() || box.hasNaN() || box.getXsize()<=.01 || box.getYsize()<=.01 ||
                        (view==GUI?box.getZsize()>.11:box.getZsize()<.09))
                    throw new AssertionError("Wrong geometry for "+name+" in "+view+" "+box);
                if(view==FIXED && (box.minX<-.501 || box.maxX>.501 || box.minY<-.501 || box.maxY>.501 ||
                        box.minZ<-.501 || box.maxZ>.501))
                    throw new AssertionError(name+" outside the table bounds "+box);
                if(!models.add(state.getModelIdentity()))throw new AssertionError("Duplicate model "+name+" in "+view);
            }
        }
        System.out.println("Verified "+full.size()+" distinct samples in "+VIEWS.size()+" display contexts.");
    }

    private static List<ItemStack> blends(){
        var drinks=new ArrayList<ItemStack>();
        for(var p:Blend.Pair.values())drinks.add(p.recipe().create(""));
        for(var method:Blend.Finish.values())for(int n=1;n<4;n++){
            drinks.add(new Blend(Blend.Flavor.BERRY,Blend.Flavor.MATCHA,n,method).design("milk","plain","glass").create(""));
        }
        return drinks;
    }
    private static void checkDrinks(Minecraft mc){
        int n=0;
        for(var method:Blend.Finish.values())for(int count=1;count<4;count++)
            for(var pair:Blend.Pair.values())for(boolean reversed:new boolean[]{false,true}){
                var a=pair.house.first();
                var b=pair.house.second();
                var item=new Blend(reversed?b:a,reversed?a:b,count,method).design(pair.base,pair.topping,pair.cup).create("");
                for(var view:VIEWS){
                    var state=new TrackingItemStackRenderState();
                    mc.getItemModelResolver().updateForTopItem(state,item,view,mc.level,null,1);
                    var box=state.getModelBoundingBox();
                    if(state.isEmpty() || box.hasNaN() || box.getXsize()<=.01 || box.getYsize()<=.01 ||
                        (view==GUI?box.getZsize()>.11:box.getZsize()<.09) || view==FIXED &&
                        (box.minX<-.501 || box.maxX>.501 || box.minY<-.501 || box.maxY>.501 ||
                        box.minZ<-.501 || box.maxZ>.501))
                        throw new AssertionError("Bad geometry "+Recipes.Design.read(item)+" in "+view+" "+box);
                    n++;
                }
            }
        if(n!=2160)throw new AssertionError("Expected 270 samples in eight contexts");
        System.out.println("Verified "+n+" mixed drink render states");
    }
    private static void build(ServerPlayer p,BlockPos base,List<ItemStack> samples) {
        var level=p.level();
        Showground.setTime(p,0,5450);
        for(int x=-4;x<32;x++)for(int z=-4;z<=4;z++){
            level.setBlock(base.offset(x,-1,z),Blocks.CHERRY_PLANKS.defaultBlockState(),2);
            if(z==3)for(int y=0;y<4;y++)level.setBlock(base.offset(x,y,z),
                (y==0?Blocks.STRIPPED_BIRCH_LOG:Blocks.CALCITE).defaultBlockState(),2);
        }
        for(int i=0;i<samples.size();i+=4){
            var pos=base.offset(i/2,0,0);
            p.setPos(Vec3.atBottomCenterOf(pos.north()));
            var state=Workshop.get("kitchen_counter").block().defaultBlockState().setValue(PastelColor.COLOR,PastelColor.byIndex(i/4%6));
            level.setBlockAndUpdate(pos,state);
            var shelf=(FurnitureEntity)level.getBlockEntity(pos);
            for(int j=0;j<4;j++){
                var hit=Vec3.atBottomCenterOf(pos).add(j%2==0?.216:-.216,.91,j<2?-.203:.21);
                var chosen=samples.get(i+j);
                state.useItemOn(chosen.copy(),level,p,InteractionHand.MAIN_HAND,new BlockHitResult(hit,Direction.UP,pos,false));
                if(!ItemStack.isSameItemSameComponents(chosen,shelf.getItem(j)))throw new AssertionError("Table lost the design");
            }
        }
    }
    static void exercise(ClientGameTestContext ctx,TestSingleplayerContext game) {
        boolean drinks="mixitems".equals(System.getProperty("petal.test"));
        var variants=drinks?blends():display();
        ctx.runOnClient(mc->mc.gui.screen().onClose());
        ctx.waitTicks(7);
        if(drinks)ctx.runOnClient(TablewareChecks::checkDrinks);
        else ctx.runOnClient(TablewareChecks::check);
        int fov=ctx.computeOnClient(mc->mc.options.fov().get());
        double gamma=ctx.computeOnClient(mc->mc.options.gamma().get());
        boolean hidden=ctx.computeOnClient(mc->mc.gui.hud.isHidden());
        var base=game.getServer().computeOnServer(s->game.getConnection().getServerPlayer().blockPosition().offset(-12,8,1));
        game.getServer().runOnServer(s->build(game.getConnection().getServerPlayer(),base,variants));
        try{
            ctx.runOnClient(mc->{
                if(!mc.gui.hud.isHidden())mc.gui.hud.toggle();
                mc.options.fov().set(36);mc.options.gamma().set(.85);
            });
            int size=variants.size()/4;
            for(int i=0;i<size;i++){
                int n=i;
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    p.teleportTo(p.level(),base.getX()+.5+2*n+.51,base.getY(),base.getZ()+.5-1.05,Set.of(),26f,24,false);
                });
                ctx.waitTicks(10);
                if(i==0)game.getConnection().waitForChunksRender();
                ctx.waitTicks(3);ctx.takeScreenshot((drinks?"mixertray":"plated")+i);
            }
            ctx.runOnClient(mc->{
                if(mc.gui.hud.isHidden())mc.gui.hud.toggle();
                mc.options.fov().set(70);
            });
            for(int i:drinks?new int[]{0,2,4,8,15,19,22}:new int[]{0,2,29,32,33}){
                game.getServer().runOnServer(s->{
                    var p=game.getConnection().getServerPlayer();
                    p.setItemInHand(InteractionHand.MAIN_HAND,variants.get(i).copy());
                    if(i==33)p.setItemInHand(InteractionHand.OFF_HAND,variants.get(0).copy());
                    p.teleportTo(p.level(),base.getX()+1.5,base.getY(),base.getZ()+.5-2.22,Set.of(),0,10,false);
                });
                ctx.waitTicks(13);ctx.takeScreenshot((drinks?"mixerhand":"holding")+i);
            }
        } finally {
            ctx.runOnClient(mc->{
                if(mc.gui.hud.isHidden()!=hidden)mc.gui.hud.toggle();
                mc.options.fov().set(fov);mc.options.gamma().set(gamma);
            });
        }
    }
}
