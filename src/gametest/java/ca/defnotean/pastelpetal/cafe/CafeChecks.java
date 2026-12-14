package ca.defnotean.pastelpetal.cafe;

import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.studio.*;
import ca.defnotean.pastelpetal.studio.Workshop.Site;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

public class CafeChecks {
    @GameTest public void exchangedRecipes(GameTestHelper h){
        var p=ca.defnotean.pastelpetal.tests.Players.survival(h);
        var diary=CozyProfileManager.get(p).diary;
        var recipe=Recipes.Design.parse("c/velvet/violet/cherries/flags");
        var dessert=recipe.create("Dear Poppy");
        var items=p.getInventory();
        items.clearContent();
        items.setItem(2,dessert.copyWithCount(2));
        items.setItem(9,recipe.create("Another dedication"));
        items.setItem(11,Recipes.wrap(recipe.create("Still boxed"),"Unwrap me"));
        h.assertTrue(RecipeSwap.bag(p).equals(java.util.Set.of(recipe)),"One entry per distinct design");
        h.assertTrue(RecipeSwap.save(diary,recipe,"  Peach\nParade\u00a7  "),"Save favorite");
        h.assertTrue(RecipeSwap.name(diary,recipe).equals("PeachParade"),"Clean name");
        h.assertTrue(RecipeSwap.description(diary,recipe).contains("Violet icing"),"All four choices visible");
        h.assertTrue(items.countItem(Recipes.CAKE)==3 && ItemStack.isSameItemSameComponents(dessert,items.getItem(2)),
            "No treats used or renamed");
        var copy=Recipes.Design.parse(diary.recipes.getFirst()).create("");
        h.assertFalse(copy.getHoverName().getString().contains("Peach") ||
            copy.get(DataComponents.LORE).toString().contains("Poppy"),"Names and dedications stay private");
        items.setItem(2,ItemStack.EMPTY);items.setItem(9,ItemStack.EMPTY);
        h.assertTrue(RecipeSwap.bag(p).isEmpty(),"Boxes stay sealed");
        for(var a:Recipes.DRINKS.getFirst().options())for(var b:Recipes.DRINKS.get(1).options())
            for(var c:Recipes.DRINKS.get(2).options()){
                var drink=new Recipes.Design(true,List.of(a.key(),b.key(),c.key(),"moon"));
                RecipeSwap.save(diary,drink,"A very long name ".repeat(4));
            }
        h.assertTrue(diary.valid() && diary.recipeNames.size()==32 && diary.recipes.size()==32,"Bounded cookbook");
        h.assertTrue(RecipeSwap.save(diary,recipe,"Night garden") && diary.recipeNames.get(recipe.code()).equals("Night garden"),
            "Can rename in a full cookbook");
        RecipeSwap.forget(diary,recipe);
        h.assertTrue(diary.valid() && diary.recipes.size()==31 && diary.recipeNames.size()==31,"No dangling labels");
        h.succeed();
    }
    private Site station(GameTestHelper h,ServerPlayer p,String id) {
        var piece=Workshop.get(id);
        var pos=h.absolutePos(new BlockPos(3,1,3));
        for(int i=1;i<=5;i++)for(int j=1;j<=5;j++)h.setBlock(i,0,j,Blocks.BIRCH_PLANKS);
        p.setPos(Vec3.atBottomCenterOf(pos.south()));
        h.getLevel().setBlockAndUpdate(pos,piece.block().defaultBlockState());
        piece.block().setPlacedBy(h.getLevel(),pos,h.getLevel().getBlockState(pos),p,new ItemStack(piece.item()));
        return new Site(h.getLevel().dimension(),pos,piece);
    }
    private static void supply(ServerPlayer p,List<Item> items) {
        var inventory=p.getInventory();
        inventory.clearContent();
        int slot=0;
        for(var material:Supplies.total(items).entrySet())
            for(int i=0;i<material.getValue();i++)inventory.setItem(slot++,new ItemStack(material.getKey()));
    }
    @GameTest public void menu(GameTestHelper h) {
        var p=ca.defnotean.pastelpetal.tests.Players.survival(h);
        h.assertFalse(p.isCreative(),"Survival mock required");
        var diary=CozyProfileManager.get(p).diary;
        Site oven=station(h,p,"baking_station");
        var basic=Recipes.BOOK.get("butter_croissant");
        p.getInventory().clearContent();
        p.getInventory().setItem(0,new ItemStack(Items.WHEAT));
        h.assertFalse(Cookbook.bake(p,basic,oven),"No partial recipes");
        h.assertTrue(Supplies.count(p,Items.WHEAT)==1,"No wasted ingredients");
        h.assertFalse(Cookbook.known(diary,Recipes.BOOK.get("snowflake_cocoa")),"Learn specials");
        for(var r:Recipes.BOOK.values()) {
            supply(p,r.needs());
            h.assertTrue(Cookbook.bake(p,r,oven),"Bake "+r.id());
            h.assertTrue(p.getInventory().countItem(r.item())==1,"Receives "+r.id());
            if(r.needs().contains(Items.MILK_BUCKET))h.assertTrue(p.getInventory().countItem(Items.BUCKET)==1,"Milk bucket returned");
        }
        h.assertTrue(diary.count("different_bakes")==20,"All bakery stamps");
        ItemStack parcel=Recipes.wrap(new ItemStack(basic.item(),3),"For a friend");
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND,parcel);
        Recipes.BOX.use(p.level(),p,InteractionHand.MAIN_HAND);
        h.assertTrue(p.getInventory().countItem(basic.item())==1 && p.getInventory().countItem(Recipes.BOX)==0,"Unwrap one baked item");
        var bar=station(h,p,"espresso_machine");
        supply(p,basic.needs());
        h.assertFalse(Cookbook.bake(p,basic,oven),"Replaced oven rejected");
        int combinations=0;
        for(boolean drink:new boolean[]{true,false}) {
            Site site=drink?bar:station(h,p,"cake_station");
            var layers=drink?Recipes.DRINKS:Recipes.CAKES;
            for(var a:layers.get(0).options())for(var b:layers.get(1).options())
            for(var c:layers.get(2).options())for(var d:layers.get(3).options()){
                var r=new Recipes.Design(drink,List.of(a.key(),b.key(),c.key(),d.key()));
                var stack=r.create("Congrats");
                h.assertTrue(Recipes.Design.parse(r.code()).equals(r)&& Recipes.Design.read(stack).equals(r),"All custom drinks and cakes round trip");
                combinations++;
            }
            var design=new Recipes.Design(drink);
            supply(p,design.needs());
            h.assertTrue(Cookbook.prepare(p,design,site,"For you"),"Make design");
            h.assertTrue(p.getInventory().countItem(design.item())==1,"Finished design");
        }
        h.assertTrue(combinations==800,"All ingredient options");
        h.succeed();
    }
    @GameTest public void regulars(GameTestHelper h) {
        var owner=ca.defnotean.pastelpetal.tests.Players.survival(h);
        var diary=CozyProfileManager.get(owner).diary;
        var site=station(h,owner,"cafe_register");
        var counter=((FurnitureEntity)h.getLevel().getBlockEntity(site.pos())).counter();
        counter.menu.clear();counter.menu.add("butter_croissant");
        var dish=new ItemStack(Recipes.BOOK.get("butter_croissant").item());
        for(int slot=0;slot<18;slot++)owner.getInventory().setItem(slot,dish.copy());
        var songs=new java.util.HashSet<String>();
        h.assertFalse(Guestbook.answer(diary,1,1),"Wait until the first visit");
        for(int n=1;n<=3;n++) {
            var seen=new java.util.HashSet<Integer>();
            for(int i=0;i<6;i++){
                var order=Cafe.invite(owner,site);
                h.assertTrue(order!=null,"A return visit "+n+"/"+i);
                int who=order.guest().style();
                h.assertTrue(seen.add(who) && order.meal().equals("butter_croissant"),"A different guest each time");
                int slot=(n-1)*6+i;
                h.assertTrue(Cafe.serve(owner,order,slot,dish) && !Cafe.serve(owner,order,slot,dish),"Exactly one serving");
                h.assertTrue(Guestbook.visits(diary,who)==n,"Visit noted");
                h.assertFalse(Guestbook.answer(diary,who,3),"Only the offered replies");
                if(n==1)h.assertTrue(Guestbook.answer(diary,who,2),"Can reply after meeting");
                if(n<3)h.assertTrue(Guestbook.tune(diary,who)==null,"Song comes with final note");
            }
        }
        h.assertTrue(Guestbook.finished(diary)==6 && diary.count("served")==18 && owner.getInventory().countItem(dish.getItem())==0,"All six stories");
        var box=station(h,owner,"music_box");
        for(int who=0;who<6;who++)for(int choice:new int[]{2,1}){
            if(choice==1)h.assertTrue(Guestbook.answer(diary,who,choice),"Try another reply");
            var song=Guestbook.tune(diary,who);
            h.assertTrue(song.valid() && songs.add(song.notes()) && song.composer().equals(Visitor.NAMES.get(who)),"Distinct playable tune "+song);
            h.assertTrue(MusicBox.Song.read(song.sheet()).equals(song),"Sheet music retains the guest's credit");
            var f=(FurnitureEntity)h.getLevel().getBlockEntity(box.pos());
            MusicBox.play(owner,box,MusicBox.CUSTOM,song.notes());
            h.assertTrue(f.selection()==MusicBox.CUSTOM && f.melody().equals(song.notes()),"Music box plays the song");
            MusicBox.play(owner,box,-1,"");
        }
        h.assertTrue(diary.songs.isEmpty() && diary.count("songs")==0 && songs.size()==12,"Player's own song slots remain free");
        h.succeed();
    }
    @GameTest public void till(GameTestHelper h) {
        var owner=ca.defnotean.pastelpetal.tests.Players.survival(h);
        var buyer=ca.defnotean.pastelpetal.tests.Players.survival(h);
        var account=CozyProfileManager.get(owner);
        var customer=CozyProfileManager.get(buyer);
        var site=station(h,owner,"cafe_register");
        buyer.setPos(owner.position().add(1,0,0));
        var till=(FurnitureEntity)h.getLevel().getBlockEntity(site.pos());
        h.assertTrue(till.counter().owner.equals(owner.getStringUUID()),"Assigned at placement");
        var recipe=Recipes.BOOK.get("butter_croissant");
        var dish=new ItemStack(recipe.item());
        owner.getInventory().setItem(0,dish.copyWithCount(3));
        h.assertFalse(Cafe.deposit(buyer,site,0,dish),"Only owner may stock");
        h.assertTrue(Cafe.deposit(owner,site,0,dish),"One serving stocked");
        h.assertTrue(owner.getInventory().getItem(0).getCount()==2,"Stock came from inventory");
        int before=account.petals;
        customer.petals=12;
        h.assertFalse(Cafe.purchase(buyer,site,0,dish,6),"Closed");
        till.counter().open=true;
        var saved=(FurnitureEntity)BlockEntity.loadStatic(site.pos(),till.getBlockState(),
            till.saveWithFullMetadata(h.getLevel().registryAccess()),h.getLevel().registryAccess());
        h.assertTrue(saved.counter().owner.equals(owner.getStringUUID()) && saved.counter().open && saved.getItem(0).is(recipe.item()),"Counter and stock save together");
        h.assertFalse(Cafe.purchase(buyer,site,0,dish,4),"Stale price");
        h.assertFalse(Cafe.purchase(owner,site,0,dish,6),"Cannot purchase own stock");
        for(int i=0;i<36;i++)buyer.getInventory().setItem(i,new ItemStack(net.minecraft.world.item.Items.DIRT,64));
        h.assertTrue(!Cafe.purchase(buyer,site,0,dish,6) && customer.petals==12 && account.petals==before &&
            till.getItem(0).is(recipe.item()),"No room, no debit, shelf still stocked");
        buyer.getInventory().clearContent();
        h.assertTrue(Cafe.purchase(buyer,site,0,dish,6),"Buy a treat");
        h.assertFalse(Cafe.purchase(buyer,site,0,dish,6),"Cannot buy twice");
        h.assertTrue(account.petals==before+6 && customer.petals==6 && buyer.getInventory().countItem(recipe.item())==1,"Player trade conserves value");
        var order=Cafe.invite(owner,site);
        h.assertTrue(order!=null && order.guest().isAlive(),"Visitor came to café");
        h.assertTrue(Cafe.invite(owner,site)==null,"Only one guest at a time");
        h.assertTrue(Cafe.serve(owner,order,0,dish),"Serve guest");
        h.assertFalse(Cafe.serve(owner,order,0,dish),"Order only pays once");
        h.assertTrue(account.diary.count("served")==1 && order.guest().isRemoved(),"Finished visitor");
        Site basket=station(h,owner,"picnic_basket");
        h.assertTrue(Picnic.join(owner,basket,0,dish),"Solo picnic");
        h.assertTrue(Picnic.join(buyer,basket,0,dish),"Two player picnic");
        h.assertTrue(customer.diary.count("shared_picnics")==1 && account.diary.count("shared_picnics")==1,"Shared memory");
        var visitor=ca.defnotean.pastelpetal.tests.Players.survival(h);
        var diary=CozyProfileManager.get(visitor).diary;
        diary.social.muted.add(owner.getStringUUID());
        customer.diary.social.muted.add(visitor.getStringUUID());
        visitor.setPos(owner.position().add(.4,0,0));
        visitor.getInventory().setItem(0,dish.copyWithCount(1));
        h.assertTrue(Picnic.join(visitor,basket,0,dish),"A public basket stays usable");
        h.assertTrue(diary.count("picnics")==1 && diary.count("shared_picnics")==0 &&
            customer.diary.count("shared_picnics")==1 && account.diary.count("shared_picnics")==1,
            "No shared record across a block in either direction");
        h.succeed();
    }
}
