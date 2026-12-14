package ca.defnotean.pastelpetal.petalborn;

import ca.defnotean.pastelpetal.cafe.Recipes;
import ca.defnotean.pastelpetal.gameplay.Supplies;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.studio.Workshop;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.*;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;
import static ca.defnotean.pastelpetal.petalborn.Origin.*;
import static ca.defnotean.pastelpetal.petalborn.Petalborn.*;
import static ca.defnotean.pastelpetal.petalborn.OriginItems.*;
import static ca.defnotean.pastelpetal.petalborn.OriginChecks.*;

public final class BasketChecks {
    private static void give(ServerPlayer p,Item... supplies){
        for(var item:supplies)p.getInventory().add(new ItemStack(item));
    }
    private static void prepare(ServerPlayer p,CraftMagic.Design recipe){
        recipe.needs().forEach(it->give(p,it));
    }
    private static void station(ServerPlayer p,String key,BlockPos pos){
        p.level().setBlockAndUpdate(pos,Workshop.get(key).block().defaultBlockState());
    }

    @GameTest public void sugarKitchen(GameTestHelper h){
        var p=start(h,SUGAR);
        var w=p.level();var root=floor(h).above();
        var menu=CraftMagic.recipes(SUGAR);
        h.assertTrue(menu.size()==3,"Sweets, drinks and parfait");
        var dessert=menu.getFirst();
        prepare(p,dessert);
        CraftMagic.make(p,dessert);
        h.assertTrue(count(p,MERINGUE)==0 && count(p,Items.SUGAR)==1,"Requires real equipment");
        station(p,"baking_station",root.north());
        book(p).path().weakness=true;
        CraftMagic.make(p,dessert);
        h.assertTrue(count(p,MERINGUE)==0 && count(p,Items.SUGAR)==1,"Hot oven optional rule");
        w.setBlockAndUpdate(root.north(2),Blocks.ICE.defaultBlockState());
        String result=CraftMagic.make(p,dessert);
        h.assertTrue(count(p,MERINGUE)==1 && count(p,Items.EGG)==0 && count(p,Items.SUGAR)==0,"Make a meringue "+result);
        CraftMagic.make(p,dessert);
        h.assertTrue(count(p,MERINGUE)==1,"Always re-check ingredients");
        stage(h,p,2,"First recipe");
        station(p,"espresso_machine",root.south());
        prepare(p,menu.get(1));result=CraftMagic.make(p,menu.get(1));
        h.assertTrue(count(p,SODA)==1 && count(p,Items.GLASS_BOTTLE)==0,"Moon soda "+result);
        station(p,"cake_station",root.east());
        give(p,Items.SWEET_BERRIES,Items.MILK_BUCKET);
        result=CraftMagic.make(p,menu.get(2));
        h.assertTrue(count(p,PARFAIT)==1 && count(p,MERINGUE)==0 && count(p,Items.BUCKET)==1,"Parfait and bucket "+result);
        var treat=Recipes.BOOK.values().iterator().next().item();
        var named=new ItemStack(treat,2);
        named.set(DataComponents.CUSTOM_NAME,Component.literal("For June"));
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND,named);
        CraftMagic.enchant(p,active(p));
        h.assertTrue(count(p,FROSTED)==0 && count(p,treat)==2,"Respect a personalized bake");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(treat,2));
        invoke(p,active(p),true);
        h.assertTrue(count(p,FROSTED)==1 && count(p,treat)==1,"Only one pastry transformed");
        stage(h,p,5,"Complete Sugarwitch story");
        for(Item item:List.of(MERINGUE,SODA,PARFAIT,FROSTED)){
            var serving=new ItemStack(item);
            h.assertTrue(Recipes.treat(serving) && !Recipes.wrap(serving,"Fresh").isEmpty(),"Can box "+item);
        }
        awaken(p,HUMAN,false);prepare(p,dessert);
        CraftMagic.make(p,dessert);
        h.assertTrue(count(p,Items.EGG)==1 && count(p,MERINGUE)==0,"Expired page cannot cook as another origin");
        h.succeed();
    }
    @GameTest public void magicalMeals(GameTestHelper h){
        var p=start(h,HUMAN);
        List<Item> food=List.of(MOREL,MERINGUE,SODA,PARFAIT,FROSTED,TONIC,TEA);
        var effects=List.of(MobEffects.NIGHT_VISION,MobEffects.SLOW_FALLING,MobEffects.DOLPHINS_GRACE,
            MobEffects.ABSORPTION,MobEffects.JUMP_BOOST,MobEffects.REGENERATION,MobEffects.RESISTANCE);
        for(int i=0;i<food.size();i++){
            var it=food.get(i);
            p.removeAllEffects();
            if(it==TEA)p.setTicksFrozen(72);
            if(it==TONIC)p.addEffect(new MobEffectInstance(MobEffects.POISON,120));
            var eaten=new ItemStack(it,1).finishUsingItem(p.level(),p);
            h.assertTrue(p.hasEffect(effects.get(i)),"Meal effect "+it);
            h.assertTrue(List.of(SODA,TONIC,TEA).contains(it)?eaten.is(Items.GLASS_BOTTLE):eaten.isEmpty(),"Serving container "+it);
            if(it==TEA)h.assertTrue(p.getTicksFrozen()==0,"Tea thaws");
            if(it==TONIC)h.assertFalse(p.hasEffect(MobEffects.POISON),"Cleared poison");
        }
        h.assertTrue(Social.diary(p).count("tasted")==4,"Four shared specialties");
        h.succeed();
    }

    @GameTest public void cottageGarden(GameTestHelper h){
        var p=start(h,WITCH);var w=p.level();var root=floor(h);
        var j=active(p);
        var drinks=CraftMagic.recipes(WITCH);
        for(var design:drinks){
            prepare(p,design);
            String result=CraftMagic.make(p,design);
            h.assertTrue(count(p,design.result())==1,"Cottage creation "+result);
        }
        h.assertTrue(count(p,Items.GLASS_BOTTLE)==1,"Honey went into the tea, bottle returned");
        var plant=root.south().above();
        w.setBlockAndUpdate(plant.below(),Blocks.FARMLAND.defaultBlockState());
        w.setBlockAndUpdate(plant,Blocks.WHEAT.defaultBlockState());
        aim(p,plant);
        invoke(p,j,true);
        for(int i=0;i<3;i++){j.plantUntil=0;GreenMagic.tick(p,j);}
        h.assertTrue(j.plant==null && w.getBlockState(plant).getValue(CropBlock.AGE)==4,"One blessing plus three pulses");
        invoke(p,j,true);
        w.setBlockAndUpdate(plant,Blocks.CARROTS.defaultBlockState());
        j.plantUntil=0;GreenMagic.tick(p,j);
        h.assertTrue(j.plant==null && w.getBlockState(plant).getValue(CropBlock.AGE)==0,"Do not bless a replacement plant");
        var block=((BlockItem)KNOT).getBlock();var place=root.east().above();
        var state=block.defaultBlockState();
        w.setBlockAndUpdate(place,state);
        block.setPlacedBy(w,place,state,p,new ItemStack(KNOT));
        h.assertTrue(state.getLightEmission()==15 && state.rotate(Rotation.CLOCKWISE_90).getValue(BlockStateProperties.HORIZONTAL_FACING)
            ==Direction.EAST,"Directional lantern");
        var hit=new BlockHitResult(Vec3.atCenterOf(place),Direction.WEST,place,false);
        state.useWithoutItem(w,p,hit);
        h.assertTrue(p.hasEffect(MobEffects.RESISTANCE) && p.hasEffect(MobEffects.REGENERATION),"Protective hearth charm");
        stage(h,p,5,"Cottage Witch complete");
        p.removeAllEffects();state.useWithoutItem(w,p,hit);
        h.assertFalse(p.hasEffect(MobEffects.RESISTANCE),"No infinite refresh by clicking every tick");
        h.succeed();
    }
    @GameTest public void humanWorkbench(GameTestHelper h){
        var p=start(h,HUMAN);
        var c=book(p);var j=active(p);
        c.path().weakness=true;
        p.setOnGround(false);
        invoke(p,j,false);
        h.assertTrue(p.containerMenu==p.inventoryMenu,"Route requires steady ground");
        p.setOnGround(true);
        String result=invoke(p,j,false);
        h.assertTrue(p.containerMenu instanceof CraftingMenu && p.containerMenu.stillValid(p),"Open a real workbench "+result);
        var bench=p.containerMenu;
        bench.getSlot(1).set(new ItemStack(Items.DANDELION));
        awaken(p,FAIRY,false);
        h.assertFalse(bench.stillValid(p),"Only an active Human can use the traveling bench");
        p.closeContainer();
        h.assertTrue(count(p,Items.DANDELION)==1,"Workbench returns input on close");
        awaken(p,HUMAN,false);
        for(var design:CraftMagic.recipes(HUMAN)){
            p.getInventory().clearContent();
            var wool=new ItemStack(Items.WOOL.pink(),9);
            wool.set(DataComponents.CUSTOM_NAME,Component.literal("Embroidery"));
            p.getInventory().add(wool);
            prepare(p,design);
            CraftMagic.make(p,design);
            h.assertTrue(count(p,design.result())==0,"Cannot spend customized wool");
            give(p,Items.WOOL.lime(),Items.WOOL.pink());
            if(design.wool()==3)give(p,Items.WOOL.white());
            result=CraftMagic.make(p,design);
            h.assertTrue(count(p,design.result())==1 && count(p,Items.WOOL.pink())==9 && count(p,Items.WOOL.lime())==0,"Sew from mixed wool "+result);
        }
        var block=Workshop.get("bean_bag").block();var spot=floor(h).above().east();
        p.level().setBlockAndUpdate(spot,block.defaultBlockState());
        block.setPlacedBy(p.level(),spot,p.level().getBlockState(spot),p,new ItemStack(block.asItem()));
        h.assertTrue(c.path().earned(2),"Furnish a home");
        hospitality(p);stage(h,p,5,"Human complete");
        h.succeed();
    }

    @GameTest public void honeyRoute(GameTestHelper h){
        var p=start(h,HONEY);var j=active(p);var c=book(p);
        var w=p.level();var root=floor(h);
        var flower=root.above().south();
        invoke(p,j,false);
        tick(p);
        h.assertTrue(Spirit.has(Spirit.of(p),Spirit.BUDDY) && c.nectar==0,"Bee comes to say hello");
        w.setBlockAndUpdate(flower.below(),Blocks.GRASS_BLOCK.defaultBlockState());
        var crop=root.above().east();
        w.setBlockAndUpdate(crop.below(),Blocks.FARMLAND.defaultBlockState());
        w.setBlockAndUpdate(crop,Blocks.WHEAT.defaultBlockState());
        for(int i=0;i<3;i++){
            var bloom=GreenMagic.FLOWERS.get(i);
            w.setBlockAndUpdate(flower,bloom.defaultBlockState());
            aim(p,flower);String note=invoke(p,j,false);
            invoke(p,j,false);
            h.assertTrue(c.nectar==i+1 && c.pollen.size()==i+1,"Three different flowers, no duplicates "+note);
            if(i==0){
                aim(p,crop);invoke(p,j,true);invoke(p,j,true);
                h.assertTrue(!j.pollen && w.getBlockState(crop).getValue(CropBlock.AGE)==1,"One pollen use");
            }
        }
        p.setXRot(-90);
        invoke(p,j,true);
        h.assertTrue(c.nectar==3 && count(p,Items.HONEY_BOTTLE)==0,"No bottle keeps the nectar");
        give(p,Items.GLASS_BOTTLE);
        invoke(p,j,true);
        h.assertTrue(c.nectar==0 && c.pollen.isEmpty() && count(p,Items.HONEY_BOTTLE)==1 && count(p,Items.GLASS_BOTTLE)==0,"Harvest from the route");
        stage(h,p,5,"Honeykeeper complete");
        var hive=root.above().west();
        var full=Blocks.BEEHIVE.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL,5);
        w.setBlockAndUpdate(hive,full);aim(p,hive);
        invoke(p,j,true);
        h.assertTrue(w.getBlockState(hive)==full,"No bottle leaves a full hive alone");
        give(p,Items.GLASS_BOTTLE);invoke(p,j,true);
        h.assertTrue(w.getBlockState(hive).getValue(BeehiveBlock.HONEY_LEVEL)==0 && count(p,Items.HONEY_BOTTLE)==2,"Hive drops one jar");
        h.succeed();
    }
}
