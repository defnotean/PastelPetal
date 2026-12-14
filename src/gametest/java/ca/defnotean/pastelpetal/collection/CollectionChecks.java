package ca.defnotean.pastelpetal.collection;

import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.studio.*;
import ca.defnotean.pastelpetal.tests.Players;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class CollectionChecks {
    @GameTest public void keepsakes(GameTestHelper h) {
        var p=Players.survival(h);
        var inv=p.getInventory();
        var diary=Social.diary(p);
        var hand=InteractionHand.MAIN_HAND;
        h.assertTrue(CardBook.cards().size()==58 && CardBook.mask(diary)==0,"Fresh album");
        var first=CardBook.cards().getFirst();
        var bad=new ItemStack(CardBook.CARD);
        for(String key:List.of("-1","+7","00","58","4294967500","-0","stamp")){
            bad.set(DataComponents.CUSTOM_MODEL_DATA,new net.minecraft.world.item.component.CustomModelData(
                List.of(),List.of(),List.of(key),List.of()));
            h.assertTrue(CardBook.read(bad)==null && !CardBook.validStamp("stickers/"+key),"Unknown design rejected");
        }
        inv.setSelectedItem(bad);
        h.assertFalse(CardBook.study(p,first,hand),"Hold the matching design");
        inv.add(new ItemStack(Items.PAPER));inv.add(new ItemStack(Items.INK_SAC));
        h.assertFalse(CardBook.print(p,first),"No prints before discovery");
        for(var card:CardBook.cards()){
            var copy=card.print();
            h.assertTrue(CardBook.read(copy)==card && FurnitureEntity.frameArt(copy).equals(card.art()),"Recognize "+card.title());
            h.assertFalse(CardBook.mayStamp(diary,card.sticker()),"Locked");
            inv.setSelectedItem(copy);
            h.assertTrue(CardBook.study(p,card,hand) && !CardBook.study(p,card,hand),"Study once");
            h.assertTrue(card.visible(diary.lastStickers) && CardBook.mayStamp(diary,card.sticker()) && inv.getSelectedItem().getCount()==1,"Reusable card");
            h.assertFalse(card.earned().test(diary),"Trades leave achievements intact");
            if(card.id()==41)h.assertTrue(diary.discoveries.contains("frame:4"),"No origins required for the first album");
        }
        h.assertTrue(diary.discoveries.contains("frame:4") && diary.discoveries.contains("secret:cards")
            && CozyProfileManager.get(p).unlockedTitles.contains("collector"),"Album completion");
        h.assertTrue(CardBook.print(p,first) && !CardBook.print(p,first) && inv.countItem(CardBook.CARD)==2,"Print once");
        var friend=Players.survival(h);
        Social.diary(friend).collect("wild:rose");
        CardBook.refresh(friend);
        h.assertTrue(Social.diary(friend).lastStickers==(1L<<8),"One field observation unlocks its design");
        h.succeed();
    }
    @GameTest public void drafting(GameTestHelper h) {
        var p=Players.survival(h);
        var w=p.level();
        var pos=h.absolutePos(new BlockPos(3,1,3));
        p.setPos(Vec3.atBottomCenterOf(pos.north()));
        var work=Workshop.get("design_table");
        var site=new Workshop.Site(w.dimension(),pos,work);
        w.setBlockAndUpdate(pos,work.block().defaultBlockState());
        var plan=Workshop.get("nightstand");
        p.getInventory().add(new ItemStack(Items.PAPER));
        p.getInventory().add(new ItemStack(Items.INK_SAC));
        h.assertFalse(Blueprints.draw(p,plan,site),"Place the piece first");
        Social.diary(p).collect("built:nightstand");
        h.assertTrue(Blueprints.draw(p,plan,site) && Blueprints.known(Social.diary(p),plan),"Draft with paper and ink");
        h.assertTrue(Supplies.count(p,Items.INK_SAC)==0 && Supplies.count(p,Items.PAPER)==0 && !Blueprints.draw(p,plan,site),"A copy requires paper and ink");
        p.getInventory().add(new ItemStack(Items.STICK));
        p.getInventory().add(new ItemStack(Items.BIRCH_PLANKS,2));
        var keepsake=new ItemStack(Items.CHERRY_PLANKS);
        keepsake.set(DataComponents.CUSTOM_NAME,Component.literal("Save me"));
        p.getInventory().add(keepsake);
        var memory=new ItemStack(Items.PAPER);
        memory.set(DataComponents.LORE,new net.minecraft.world.item.component.ItemLore(List.of(Component.literal("A private letter"))));
        p.getInventory().add(memory);
        var design=new ItemStack(Items.PAPER);
        design.set(DataComponents.CUSTOM_MODEL_DATA,new net.minecraft.world.item.component.CustomModelData(List.of(4f),List.of(),List.of(),List.of()));
        p.getInventory().add(design);
        h.assertTrue(!Supplies.take(p,List.of(Items.PAPER)) && p.getInventory().countItem(Items.PAPER)==2,"Respect model and lore keepsakes");
        h.assertTrue(Blueprints.inputs(p,plan)==null,"Skip named materials");
        p.getInventory().add(new ItemStack(Items.OAK_PLANKS));
        var paid=Blueprints.inputs(p,plan);
        h.assertTrue(paid!=null && paid.contains(Items.BIRCH_PLANKS) && paid.contains(Items.OAK_PLANKS),"Mix woods");
        w.removeBlock(pos,false);
        h.assertFalse(Blueprints.build(p,site,plan,paid),"Recheck the table");
        w.setBlockAndUpdate(pos,work.block().defaultBlockState());
        h.assertTrue(Blueprints.build(p,site,plan,paid) && !Blueprints.build(p,site,plan,paid)
            && Supplies.count(p,plan.item())==plan.count(),"One click per set of supplies");
        var other=Players.survival(h);
        other.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        other.setPos(Vec3.atBottomCenterOf(pos.south()));
        for(var item:Workshop.all()) {
            var card=Blueprints.sheet(item);
            h.assertTrue(card.get(DataComponents.CUSTOM_MODEL_DATA).strings().equals(List.of(item.id())),"Plan drawing "+item.id());
            h.assertTrue(Blueprints.read(card)==item && Blueprints.learn(other,item) && !Blueprints.learn(other,item),"Save and share "+item.id());
            h.assertTrue(Blueprints.build(other,site,item,Blueprints.inputs(other,item)),"Matches server recipe for "+item.id());
            other.getInventory().clearContent();
        }
        h.assertTrue(Social.diary(other).count("plans")==Workshop.all().size(),"All blueprints");
        h.succeed();
    }

    @GameTest public void underwater(GameTestHelper h) {
        var p=Players.survival(h);
        var w=p.level();
        var pos=h.absolutePos(new BlockPos(2,1,2));
        p.setPos(Vec3.atBottomCenterOf(pos.north()));
        var state=Workshop.get("aquarium").block().defaultBlockState();
        var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false);
        w.setBlockAndUpdate(pos,state);
        var be=(FurnitureEntity)w.getBlockEntity(pos);
        var dry=new ItemStack(Items.BUCKET);
        state.useItemOn(dry,w,p,InteractionHand.MAIN_HAND,hit);
        h.assertTrue(be.isEmpty() && !dry.isEmpty(),"Reject empty bucket");
        for(var fish:Lagoon.ALL) {
            var held=new ItemStack(fish.bucket());
            held.set(DataComponents.CUSTOM_NAME,Component.literal("Secret fish"));
            if(held.is(Items.TROPICAL_FISH_BUCKET))held.set(DataComponents.TROPICAL_FISH_BASE_COLOR,DyeColor.PURPLE);
            if(held.is(Items.AXOLOTL_BUCKET))held.set(DataComponents.AXOLOTL_VARIANT,net.minecraft.world.entity.animal.axolotl.Axolotl.Variant.CYAN);
            var before=held.copy();
            state.useItemOn(held,w,p,InteractionHand.MAIN_HAND,hit);
            h.assertTrue(held.isEmpty() && !be.isEmpty(),"Display "+fish.id());
            var view=be.getUpdateTag(w.registryAccess()).toString();
            h.assertTrue(!view.contains("Secret fish") && (!before.is(Items.TROPICAL_FISH_BUCKET) || view.contains("purple"))
                && (!before.is(Items.AXOLOTL_BUCKET) || view.contains("cyan")),"Only visual data crosses the wire");
            var copy=(FurnitureEntity)BlockEntity.loadStatic(pos,state,be.saveWithFullMetadata(w.registryAccess()),w.registryAccess());
            h.assertTrue(copy!=null && ItemStack.matches(copy.getItem(0),before),"Bucket persistence");
            state.useWithoutItem(w,p,hit);
            h.assertTrue(be.isEmpty() && p.getInventory().getNonEquipmentItems().stream().filter(v->ItemStack.matches(v,before)).count()==1,"Returns the original bucket");
        }
        h.assertTrue(Social.diary(p).count("fish")==6 && CozyProfileManager.get(p).unlockedTitles.contains("lagoon"),"Six lagoon friends");
        h.succeed();
    }

    @GameTest public void collecting(GameTestHelper h) {
        var p=Players.survival(h);
        var w=p.level();
        var pos=h.absolutePos(new BlockPos(2,1,2));
        p.setPos(Vec3.atBottomCenterOf(pos.north()));
        var stock=CozyGachaSystem.stock();
        var diary=Social.diary(p);
        var profile=CozyProfileManager.get(p);
        var balance=profile.petals;
        for(int i=0;i<3;i++)for(var prize:CozyGachaSystem.prizes(i))
            h.assertTrue(stock.stream().anyMatch(v->v.item()==prize.item()),"Direct purchase path "+prize.item());
        h.assertTrue(stock.stream().map(CozyGachaSystem.ShopEntry::item).distinct().count()==stock.size(),"Shop duplicates");
        for(var toy:Plushies.all()) {
            var block=Block.byItem(toy.item());
            var state=block.defaultBlockState();
            w.setBlockAndUpdate(pos,state);
            var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false);
            diary.nextSqueak=0;
            state.useWithoutItem(w,p,hit);state.useWithoutItem(w,p,hit);
            h.assertTrue(diary.discoveries.contains(toy.key()),"Hug "+toy);
            h.assertTrue(stock.stream().anyMatch(v->v.key().equals(toy.shopKey()) && v.item()==toy.item() && v.price()==30),"Direct order");
        }
        h.assertTrue(diary.count("toys")==12 && profile.unlockedTitles.contains("quilt_club"),"Complete the shelf only once");
        h.assertTrue(profile.petals==balance+2+10 && profile.questsCompleted==1,"One rewarded cuddle in 15 seconds and one starter quest");
        h.succeed();
    }
}
