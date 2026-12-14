package ca.defnotean.pastelpetal.cafe;

import ca.defnotean.pastelpetal.cafe.Blend.*;
import ca.defnotean.pastelpetal.cafe.Recipes.Design;
import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.journal.Diary;
import ca.defnotean.pastelpetal.social.FriendBook;
import ca.defnotean.pastelpetal.social.Invitations;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.cafe.HalfAndHalf.Glass;
import ca.defnotean.pastelpetal.studio.FurnitureEntity;
import ca.defnotean.pastelpetal.studio.Workshop;
import ca.defnotean.pastelpetal.studio.Workshop.Site;
import ca.defnotean.pastelpetal.tests.Players;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

public class MixingChecks {
    private static Site place(GameTestHelper h,ServerPlayer p,String id){
        var piece=Workshop.get(id);
        var pos=h.absolutePos(new BlockPos(3,1,3));
        for(int x=1;x<=5;x++)for(int z=1;z<=5;z++)h.setBlock(x,0,z,Blocks.BIRCH_PLANKS);
        p.setPos(Vec3.atBottomCenterOf(pos.south()));
        var level=h.getLevel();
        level.setBlockAndUpdate(pos,piece.block().defaultBlockState());
        piece.block().setPlacedBy(level,pos,level.getBlockState(pos),p,new ItemStack(piece.item()));
        return new Site(level.dimension(),pos,piece);
    }
    private static void stock(ServerPlayer p,Design recipe){
        p.getInventory().clearContent();
        int slot=0;
        for(Item item:recipe.needs())p.getInventory().setItem(slot++,new ItemStack(item));
    }
    private static int count(ServerPlayer p,Item item){return p.getInventory().countItem(item);}

    @GameTest public void halfAndHalf(GameTestHelper h){
        var a=Players.survival(h);
        var b=Players.survival(h);
        var c=Players.survival(h);
        b.setPos(a.position().add(1,0,0));
        var x=Design.parse("d/berry/milk/plain/glass");
        var y=Design.parse("d/matcha/tea/cream/leaf");
        a.getInventory().clearContent();b.getInventory().clearContent();
        a.getInventory().setSelectedItem(x.create("").copyWithCount(2));
        b.getInventory().setSelectedItem(y.create(""));
        var one=Glass.held(a);
        var two=Glass.held(b);
        h.assertTrue(one!=null && two!=null,"Eligible held drinks");
        String issue=Invitations.send(a,b,"Mix together","Share two drinks",
            (host,friend)->HalfAndHalf.exchange(host,friend,one,two,Finish.SWIRL));
        var offer=Invitations.outgoing(a);
        h.assertTrue(issue==null && offer!=null && Invitations.reply(c,offer,true)!=null &&
            count(a,Recipes.DRINK)==2 && count(b,Recipes.DRINK)==1,"Only the intended friend can accept");
        h.assertTrue(Invitations.reply(b,offer,true)==null && Invitations.reply(b,offer,true)!=null,
            "Only one exchange");
        var first=Design.parse("d/berry/milk/plain/glass/matcha/swirl2");
        var second=Design.parse("d/matcha/tea/cream/leaf/berry/swirl2");
        h.assertTrue(RecipeSwap.bag(a).equals(Set.of(x,first)) && RecipeSwap.bag(b).equals(Set.of(second))
            && count(a,Recipes.DRINK)==2 && count(b,Recipes.DRINK)==1,"One drink per player, own base, glass and garnish");
        h.assertTrue(TastingBook.cards(Social.diary(a)).get(Pair.MEADOW).equals(first) &&
            TastingBook.cards(Social.diary(b)).get(Pair.MEADOW).equals(second) &&
            Social.diary(a).count("shared_blends")==1 && Social.diary(b).count("shared_blends")==1,
            "Two personal tasting cards, one exchange");
        h.assertTrue(Glass.held(b)==null,"Cannot keep splitting a finished drink");
        h.succeed();
    }

    @GameTest public void halfAndHalfCancellation(GameTestHelper h){
        var a=Players.survival(h);
        var b=Players.survival(h);
        b.setPos(a.position().add(1,0,0));
        var first=Design.parse("d/mocha/milk/plain/moon").create("");
        var second=Design.parse("d/honey/tea/starlight/leaf").create("");
        var bag=b.getInventory();
        a.getInventory().clearContent();
        a.getInventory().setSelectedItem(first.copy());
        for(int i=0;i<36;i++)bag.setItem(i,new ItemStack(Items.DIRT,64));
        bag.setSelectedItem(second.copyWithCount(2));
        var x=Glass.held(a);
        var y=Glass.held(b);
        h.assertTrue(HalfAndHalf.exchange(a,b,x,y,Finish.SHAKE)!=null &&
            ItemStack.isSameItemSameComponents(a.getMainHandItem(),first) && b.getMainHandItem().getCount()==2,
            "Both inventories intact when one is full");
        bag.setItem(35,ItemStack.EMPTY);
        Social.book(b).gifts=FriendBook.NOBODY;
        h.assertTrue(HalfAndHalf.exchange(a,b,x,y,Finish.SHAKE)!=null,"Gift privacy");
        Social.book(b).gifts=FriendBook.EVERYONE;
        b.getMainHandItem().set(DataComponents.CUSTOM_NAME,Component.literal("Keep me"));
        h.assertTrue(Glass.held(b)==null && HalfAndHalf.exchange(a,b,x,y,Finish.SHAKE)!=null,"Protect renamed drinks");
        bag.setSelectedItem(second.copyWithCount(2));
        b.setPos(a.position().add(0,8,0));
        h.assertTrue(HalfAndHalf.exchange(a,b,x,y,Finish.SHAKE)!=null,"Both still nearby");
        b.setPos(a.position().add(1,0,0));
        Social.book(a).muted.add(b.getStringUUID());
        h.assertTrue(HalfAndHalf.exchange(a,b,x,y,Finish.SHAKE)!=null,"Muting cancels the exchange");
        Social.book(a).muted.clear();
        Invitations.send(a,b,"Mix together","Share two drinks",(one,two)->HalfAndHalf.exchange(one,two,x,y,Finish.SHAKE));
        var offer=Invitations.outgoing(a);
        h.assertTrue(offer!=null && "Declined".equals(Invitations.reply(b,offer,false)) && Invitations.reply(b,offer,true)!=null,
            "Cannot replay a declined request");
        h.assertTrue(Glass.held(a).equals(x) && Glass.held(b).equals(y) &&
            TastingBook.cards(Social.diary(a)).isEmpty() && TastingBook.cards(Social.diary(b)).isEmpty(),
            "No partial payment or stamps");
        h.succeed();
    }

    @GameTest public void entireMenu(GameTestHelper h){
        Set<Pair> cards=new HashSet<>();
        Set<String> names=new HashSet<>(),keys=new HashSet<>();
        for(Pair card:Pair.values()){
            h.assertTrue(names.add(card.title) && !card.story.isBlank(),"Distinct pair story");
            h.assertTrue(card.recipe().blend().pair()==card && card.recipe().keys().subList(1,4)
                .equals(List.of(card.base,card.topping,card.cup)),"Real house recipe for "+card);
        }
        for(Flavor a:Flavor.values())for(Flavor b:Flavor.values())if(a!=b){
            h.assertTrue(a.choice().key().equals(a.key()) && a.ordinal()==Recipes.DRINKS.getFirst().options().indexOf(a.choice()),
                "Syrup rack order");
            for(int split=1;split<=3;split++)for(Finish method:Finish.values()){
                var mix=new Blend(a,b,split,method);
                cards.add(mix.pair());
                h.assertTrue(mix.pair()==Pair.of(b,a),"Order independent cards");
                for(var base:Recipes.DRINKS.get(1).options())
                    for(var topping:Recipes.DRINKS.get(2).options())
                        for(var cup:Recipes.DRINKS.get(3).options()){
                            var recipe=mix.design(base.key(),topping.key(),cup.key());
                            String code=recipe.code();
                            h.assertTrue(keys.add(code) && recipe.equals(MixingCounter.submitted(code)),"Round trip "+code);
                            var house=mix.pair().recipe();
                            if(!house.equals(recipe))h.assertFalse(TastingBook.versionHint(recipe,house)
                                .equals(TastingBook.versionHint(house,recipe)),"Distinguish alternate glasses "+code);
                            var stack=recipe.create("");
                            var data=stack.get(DataComponents.CUSTOM_MODEL_DATA);
                            h.assertTrue(recipe.equals(Design.read(stack)) && data.colors().equals(mix.colors(base.key()))
                                && data.colors().size()==5 && data.strings().size()==6,"Stack and tint "+code);
                            var costs=recipe.needs();
                            h.assertTrue(costs.getFirst()==Items.GLASS_BOTTLE && costs.get(1)==a.choice().item()
                                && costs.getLast()==b.choice().item() && costs.size()==(topping.item()==Items.AIR?4:5),"Cost "+code);
                        }
            }
        }
        h.assertTrue(cards.size()==15 && keys.size()==21600,"Complete menu");
        String original="d/berry/coffee/pearls/picnic";
        var old=Design.parse(original);
        h.assertTrue(Design.read(old.create("")).equals(old) && old.blend()==null
            && old.create("").get(DataComponents.CUSTOM_MODEL_DATA).colors().isEmpty(),"No changes to old drink");
        for(String key:List.of("",original,original+"/berry/layer1",original+"/mocha",original+"/mocha/layer0",
                original+"/mocha/layer4",original+"/mocha/layer01",original+"/mocha/secret2",
                original+"/mocha/swirl2/",original+"/mocha/shake1/extra",original+"/glitter/swirl2",
                "c/vanilla/cream/swirl/heart/berry/swirl2","d/mocha/unknown/cream/moon/honey/layer1",
                "d/berry/tea/none/moon/honey/layer1","d/berry/tea/cream/hidden/honey/layer1","x".repeat(91))){
            h.assertTrue(MixingCounter.submitted(key)==null,"Invalid draft "+key);
        }
        h.succeed();
    }

    @GameTest public void pantryAndEmpties(GameTestHelper h){
        var p=Players.survival(h);
        var station=place(h,p,"espresso_machine");
        var mix=new Blend(Flavor.HONEY,Flavor.MOCHA,3,Finish.SHAKE);
        var coffee=mix.design("coffee","pearls","leaf");
        var cream=mix.design("milk","cream","glass");
        stock(p,coffee);
        var inventory=p.getInventory();
        inventory.getItem(4).set(DataComponents.CUSTOM_NAME,Component.literal("Keep this bean"));
        var stock=MixingCounter.pantry(p);
        h.assertTrue(MixingCounter.checkout(p,coffee).startsWith("Need 1 more"),"Show the combined cocoa cost");
        h.assertTrue(stock.get(MixingCounter.key(Items.COCOA_BEANS))==2 && !Cookbook.prepare(p,coffee,station,"")
            && count(p,Items.COCOA_BEANS)==3 && count(p,Items.HONEY_BOTTLE)==1 && count(p,Items.GLASS_BOTTLE)==1,
            "Coffee, pearls and mocha cost three plain cocoa, no partial payment");
        inventory.setItem(9,new ItemStack(Items.COCOA_BEANS));
        h.assertTrue(Cookbook.prepare(p,coffee,station,"") && count(p,Recipes.DRINK)==1 && count(p,Items.GLASS_BOTTLE)==1
            && count(p,Items.COCOA_BEANS)==1 && inventory.getItem(4).has(DataComponents.CUSTOM_NAME),
            "Custom ingredient untouched, honey bottle back");
        h.assertFalse(Cookbook.prepare(p,coffee,station,""),"Single payment cannot be replayed");
        stock(p,cream);
        h.assertTrue(Cookbook.prepare(p,cream,station,"") && count(p,Items.BUCKET)==2 && count(p,Items.GLASS_BOTTLE)==1,
            "Both empties plus a honey bottle");
        h.assertTrue(RecipeSwap.bag(p).equals(Set.of(cream)),"Produced the expected glass");
        var cards=TastingBook.cards(CozyProfileManager.get(p).diary);
        h.assertTrue(cards.size()==1 && cards.get(Pair.BOOK).equals(coffee),"Remember only the first glass of this pair");
        h.succeed();
    }

    @GameTest public void admission(GameTestHelper h){
        var p=Players.survival(h);
        var prior=place(h,p,"espresso_machine");
        var recipe=Pair.BOOK.recipe();
        stock(p,recipe);
        var pos=p.position();
        p.setPos(pos.add(0,8,0));
        h.assertFalse(Cookbook.prepare(p,recipe,prior,""),"Out of reach");
        p.setPos(pos);
        var oven=place(h,p,"baking_station");
        h.assertFalse(Cookbook.prepare(p,recipe,oven,"") || Cookbook.prepare(p,recipe,prior,"") ||
            Cookbook.prepare(p,recipe,null,""),"Wrong or removed appliance");
        var bar=place(h,p,"espresso_machine");
        p.setGameMode(GameType.SPECTATOR);
        h.assertFalse(Cookbook.prepare(p,recipe,bar,""),"Spectator");
        p.setGameMode(GameType.SURVIVAL);
        h.assertTrue(Supplies.enough(p,recipe.needs()) && count(p,Recipes.DRINK)==0,"All payments intact");
        var inv=p.getInventory();
        var compact=new Blend(Flavor.MOCHA,Flavor.ORCHARD,2,Finish.LAYER).design("coffee","pearls","leaf");
        for(int i=0;i<36;i++)inv.setItem(i,new ItemStack(Items.DIRT,64));
        inv.setItem(1,new ItemStack(Items.GLASS_BOTTLE,2));
        inv.setItem(2,new ItemStack(Items.COCOA_BEANS,5));
        inv.setItem(3,new ItemStack(Items.APPLE,3));
        h.assertTrue(MixingCounter.checkout(p,compact).equals("Make space in your bag"),"Explain missing space before payment");
        h.assertTrue(!Cookbook.prepare(p,compact,bar,"") && count(p,Items.COCOA_BEANS)==5,"No charge on a full bag");
        inv.setItem(2,new ItemStack(Items.COCOA_BEANS,3));
        h.assertTrue(MixingCounter.checkout(p,compact).startsWith("Use the ingredients"),"Slot released by payment");
        h.assertTrue(Cookbook.prepare(p,compact,bar,"") && count(p,Recipes.DRINK)==1,"Use slot freed by materials");
        inv.clearContent();
        p.setGameMode(GameType.CREATIVE);
        h.assertTrue(Cookbook.prepare(p,recipe,bar,"") && count(p,Recipes.DRINK)==1 && count(p,Items.BUCKET)==0
            && count(p,Items.GLASS_BOTTLE)==0,"Creative makes one, no free empties");
        h.succeed();
    }

    @GameTest public void firstSips(GameTestHelper h){
        var p=Players.survival(h);
        var profile=CozyProfileManager.get(p);
        var station=place(h,p,"espresso_machine");
        int n=0;
        for(var pair:Pair.values()){
            var recipe=pair.recipe();
            stock(p,recipe);
            h.assertTrue(Cookbook.prepare(p,recipe,station,""),"Prepare house recipe "+pair.title);
            h.assertTrue(TastingBook.cards(profile.diary).size()==++n,"New card");
            h.assertTrue(profile.unlockedTitles.contains("blend_artist")==(n==15),"Wait for the last stamp");
            var stack=p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(Recipes.DRINK)).findFirst().orElseThrow();
            var mix=recipe.blend();
            p.removeAllEffects();
            int glass=count(p,Items.GLASS_BOTTLE);
            var remaining=stack.finishUsingItem(p.level(),p);
            h.assertTrue((remaining.is(Items.GLASS_BOTTLE)?remaining.getCount():0)+count(p,Items.GLASS_BOTTLE)==glass+1,
                "Finished glass bottle "+pair);
            var a=p.getEffect(mix.first().effect);
            var b=p.getEffect(mix.second().effect);
            h.assertTrue(a!=null && b!=null && a.getDuration()==20*mix.parts()*mix.first().seconds &&
                b.getDuration()==20*mix.remaining()*mix.second().seconds && a.getAmplifier()==0 && b.getAmplifier()==0,
                "Two accurate flavor doses "+pair.title);
        }
        var saved=ca.defnotean.pastelpetal.journal.Spread.JSON;
        String data=saved.toJson(profile.diary);
        Diary restored=saved.fromJson(data,Diary.class);
        h.assertTrue(restored.valid() && TastingBook.cards(restored).equals(TastingBook.cards(profile.diary))
            && restored.recipes.isEmpty() && restored.count("brew_made")==15 && restored.count("tasted")==15,
            "Persistent collection, independent of favorites");
        h.succeed();
    }

    @GameTest public void aRoundForEveryone(GameTestHelper h){
        int guests=TastingBook.USUALS.size();
        for(int size=1;size<=6;size++)for(int start:new int[]{0,3,7,24,103}){
            Set<Integer> pairs=new HashSet<>();
            for(int i=start;i<start+size*guests;i++){
                int slot=Cafe.menuSlot(i,size);
                h.assertTrue(slot>=0 && slot<size && pairs.add(i%guests*size+slot),
                    "Every dish for every guest, even after editing a menu of "+size);
            }
        }
        var owner=Players.survival(h);
        var site=place(h,owner,"cafe_register");
        var orders=new HashSet<String>();
        for(int i=0;i<18;i++){
            var order=Cafe.invite(owner,site);
            h.assertTrue(order!=null && orders.add(order.guest().style()+"/"+order.meal()),"Rotate the default menu");
            var dish=order.meal().equals("drink")?
                TastingBook.USUALS.get(order.guest().style()).recipe().create(""):
                new ItemStack(Recipes.BOOK.get(order.meal()).item());
            owner.getInventory().setItem(0,dish.copy());
            h.assertTrue(Cafe.serve(owner,order,0,dish),"Serve default order "+i);
        }
        var profile=CozyProfileManager.get(owner);
        h.assertTrue(TastingBook.regulars(profile.diary)==6 && profile.unlockedTitles.contains("house_barista"),
            "Earn House Barista without removing the pastries");
        h.succeed();
    }

    @GameTest public void usualOrders(GameTestHelper h){
        var owner=Players.survival(h);
        var other=Players.survival(h);
        var profile=CozyProfileManager.get(owner);
        var diary=profile.diary;
        var site=place(h,owner,"cafe_register");
        var till=(FurnitureEntity)h.getLevel().getBlockEntity(site.pos());
        till.counter().menu.clear();
        till.counter().menu.add("drink");
        var inv=owner.getInventory();
        inv.clearContent();
        for(int round=0;round<3;round++)for(int i=0;i<6;i++){
            var order=Cafe.invite(owner,site);
            h.assertTrue(order!=null && Cafe.drinkOrder(owner)==order && Cafe.drinkOrder(other)==null,"Private drink order");
            int guest=order.guest().style();
            var pair=TastingBook.USUALS.get(guest);
            var match=new Blend(pair.house.second(),pair.house.first(),1,Finish.SHAKE).design(pair.base,"pearls","picnic");
            var otherBase=match.change(1,pair.base.equals("tea")?"milk":"tea");
            h.assertTrue(TastingBook.matches(guest,match) && !TastingBook.matches(guest,otherBase),
                "Order ignores proportions, cup and garnish but checks the base");
            var serving=(round==0?new Design(true):match).create("");
            inv.setItem(1,serving.copy());
            h.assertTrue(!Cafe.serve(other,order,1,serving) && !Cafe.serve(owner,order,1,otherBase.create("")),
                "Cannot serve another player’s ticket or a moved recipe");
            int before=profile.petals;
            int expected=(diary.dailyTips<3?10:3)+(round==1?5:0);
            if(CozyWorldEventManager.isEventActive(CozyWorldEventManager.EventType.CAFE_RUSH))expected+=3;
            h.assertTrue(Cafe.serve(owner,order,1,serving) && !Cafe.serve(owner,order,1,serving) && Cafe.drinkOrder(owner)==null,
                "Exactly one serving");
            h.assertTrue(profile.petals-before==expected,"Usual bonus once for "+guest);
            h.assertTrue(TastingBook.regulars(diary)==(round==0?0:round==1?i+1:6),"Collect usual notes only once");
        }
        h.assertTrue(profile.unlockedTitles.contains("house_barista") && TastingBook.cards(diary).isEmpty()
            && diary.count("served")==18 && diary.valid(),"All regulars and classic orders");
        h.succeed();
    }

    @GameTest public void tradedAndDisplayed(GameTestHelper h){
        var owner=Players.survival(h);
        var customer=Players.survival(h);
        var diary=CozyProfileManager.get(owner).diary;
        var friend=CozyProfileManager.get(customer);
        var drink=Pair.WISH.recipe();
        var stack=drink.create("");
        RecipeSwap.save(diary,drink,"Private name");
        var box=Recipes.wrap(stack,"See you at sunrise");
        customer.getInventory().clearContent();
        customer.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,box);
        Recipes.BOX.use(customer.level(),customer,net.minecraft.world.InteractionHand.MAIN_HAND);
        h.assertTrue(RecipeSwap.bag(customer).equals(Set.of(drink)) && RecipeSwap.save(friend.diary,drink,"")
            && RecipeSwap.name(friend.diary,drink).equals(drink.name()),"Copy from a gift without sharing the original's name");
        var site=place(h,owner,"cafe_register");
        customer.setPos(owner.position().add(1,0,0));
        var till=(FurnitureEntity)h.getLevel().getBlockEntity(site.pos());
        till.counter().open=true;
        owner.getInventory().setItem(0,stack.copyWithCount(2));
        h.assertTrue(Cafe.deposit(owner,site,0,stack),"Stock a drink");
        var stock=(FurnitureEntity)BlockEntity.loadStatic(site.pos(),till.getBlockState(),
            till.saveWithFullMetadata(h.getLevel().registryAccess()),h.getLevel().registryAccess());
        h.assertTrue(ItemStack.isSameItemSameComponents(stock.getItem(0),stack),"Contents and palette after reload");
        friend.petals=25;
        h.assertTrue(Cafe.purchase(customer,site,0,stack,6) && count(customer,Recipes.DRINK)==2,"Sell a drink");
        h.assertTrue(RecipeSwap.bag(customer).size()==1 && TastingBook.cards(friend.diary).isEmpty(),"No recipe duplication or free stamps");
        var tray=place(h,owner,"serving_tray");
        var table=(FurnitureEntity)h.getLevel().getBlockEntity(tray.pos());
        var named=stack.copy();
        named.set(DataComponents.CUSTOM_NAME,Component.literal("Private name"));
        table.setItem(0,named);
        var display=table.getUpdateTag(h.getLevel().registryAccess()).toString();
        h.assertTrue(display.contains("swirl2") && display.contains("twilight") && display.contains("colors") &&
            !display.contains("Private name"),"Shelf shares the mixed appearance only");
        h.succeed();
    }
}
