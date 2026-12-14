package ca.defnotean.pastelpetal.tests;

import ca.defnotean.pastelpetal.block.CafeTreatBlock;
import ca.defnotean.pastelpetal.petalborn.OriginStorage;
import ca.defnotean.pastelpetal.command.CozyCommand;
import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.item.*;
import ca.defnotean.pastelpetal.collection.Blueprints;
import ca.defnotean.pastelpetal.studio.*;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Exercise actual player inventories, connection events, respawn and vanilla player saves. */
public class LifecycleChecks {
    private static final InteractionHand MAIN=InteractionHand.MAIN_HAND;
    private static final String NAME="PaperMoon";

    private static void disconnect(GameTestHelper h, ServerPlayer player) {
        Players.disconnect(player);
        h.assertTrue(player.level().getServer().getPlayerList().getPlayer(player.getUUID())==null,
            "Disconnected player left the list");
    }

    private static void stored(GameTestHelper h, ServerPlayer p, String when) {
        var worn=ModAttachments.getBackpack(p);
        var display=ModAttachments.appearance(p);
        var content=worn.getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY)
            .nonEmptyItemCopyStream().toList();
        h.assertTrue(worn.is(ModItems.FOX_BACKPACK) && content.size()==1 &&
            content.getFirst().is(Items.EMERALD) && content.getFirst().getCount()==17 &&
            "Forest fund".equals(content.getFirst().getHoverName().getString()),"Storage "+when);
        h.assertTrue(display.is(ModItems.FOX_BACKPACK) && !display.has(DataComponents.CONTAINER) &&
            !display.has(DataComponents.CUSTOM_NAME),"Appearance "+when);
        h.assertTrue(p.getInventory().countItem(ModItems.FOX_BACKPACK)==0 &&
            p.getInventory().countItem(Items.EMERALD)==0,"No duplicate "+when);
    }

    private static void pack(GameTestHelper h, ServerPlayer p) {
        var bag=new ItemStack(ModItems.FOX_BACKPACK);
        bag.set(DataComponents.CUSTOM_NAME,Component.literal("Fox in the Snow"));
        p.setItemInHand(MAIN,bag);
        p.setShiftKeyDown(true);
        bag.getItem().use(p.level(),p,MAIN);
        p.setShiftKeyDown(false);
        h.assertTrue(p.getItemInHand(MAIN).isEmpty() && PlushieBackpackItem.openWornBackpack(p),"Equip and open");
        var gems=new ItemStack(Items.EMERALD,17);
        gems.set(DataComponents.CUSTOM_NAME,Component.literal("Forest fund"));
        p.getInventory().setItem(9,gems);
        p.containerMenu.clicked(27,0,ContainerInput.QUICK_MOVE,p);
        stored(h,p,"during edit");
        p.getInventory().setItem(10,new ItemStack(ModItems.BEAR_BACKPACK));
        p.containerMenu.clicked(28,0,ContainerInput.QUICK_MOVE,p);
        h.assertTrue(p.getInventory().getItem(10).is(ModItems.BEAR_BACKPACK),"No nested backpack through shift-click");
        p.getInventory().setItem(10,ItemStack.EMPTY);
        p.closeContainer();
        stored(h,p,"after menu");
    }

    @GameTest public void staleBackpackMenus(GameTestHelper h) {
        var p=Players.survival(h);
        pack(h,p);
        var initial=ModAttachments.getBackpack(p).copy();
        var replacement=new ItemStack(ModItems.FOX_BACKPACK);
        replacement.set(DataComponents.CUSTOM_NAME,Component.literal("A second fox"));
        replacement.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(new ItemStack(Items.APPLE,3))));
        for(boolean equip:List.of(false,true)) {
            ModAttachments.setBackpack(p,initial);
            if(equip)PlushieBackpackItem.openBackpackSlotMenu(p);
            else h.assertTrue(PlushieBackpackItem.openWornBackpack(p),"Open fox storage");
            var previous=p.containerMenu;
            h.assertTrue(previous!=p.inventoryMenu && previous.stillValid(p),"Initial view");
            ModAttachments.setBackpack(p,replacement);
            h.assertFalse(previous.stillValid(p),"A second fox must invalidate the old view");
            previous.clicked(equip?4:0,0,ContainerInput.QUICK_MOVE,p);
            p.closeContainer();
            h.assertTrue(ItemStack.matches(replacement,ModAttachments.getBackpack(p)) &&
                p.getInventory().countItem(ModItems.FOX_BACKPACK)==0 && p.getInventory().countItem(Items.EMERALD)==0,
                "Stale view never rewrites or releases the old snapshot");
        }
        p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        h.assertFalse(PlushieBackpackItem.openWornBackpack(p),"Spectators have no storage access");
        PlushieBackpackItem.openBackpackSlotMenu(p);
        h.assertTrue(p.containerMenu==p.inventoryMenu,"No spectator equipment menu");
        disconnect(h,p);
        h.succeed();
    }

    @GameTest public void storageAndRespawn(GameTestHelper h) {
        var first=Players.survival(h);
        var user=first.getGameProfile();
        pack(h,first);
        OriginStorage.seed(h,first);
        h.assertTrue(PlushieBackpackItem.openWornBackpack(first),"Can reopen");
        first.kill(first.level());
        h.assertFalse(first.isAlive(),"Actual player death");
        first.connection.handleClientCommand(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
        var next=first.level().getServer().getPlayerList().getPlayer(user.id());
        h.assertTrue(first!=next && next!=null && next.isAlive(),"Respawn finished");
        next.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        stored(h,next,"after death");
        OriginStorage.check(h,next,"death");
        disconnect(h,next);
        var joined=Players.survival(h,user);
        stored(h,joined,"on rejoin");
        OriginStorage.check(h,joined,"rejoin");
        h.assertTrue(PlushieBackpackItem.openWornBackpack(joined),"Reopen on rejoin");
        joined.containerMenu.clicked(0,0,ContainerInput.QUICK_MOVE,joined);
        joined.closeContainer();
        h.assertTrue(joined.getInventory().countItem(Items.EMERALD)==17 &&
            ModAttachments.getBackpack(joined).getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY)
                .nonEmptyItemCopyStream().findAny().isEmpty(),"Retrieve exactly once");
        h.succeed();
    }

    @GameTest public void basketAndStorage(GameTestHelper h) {
        String phase=System.getProperty("petal.restart","single");
        var id=UUID.fromString(System.getProperty("petal.identity",UUID.randomUUID().toString()));
        var p=Players.survival(h,new GameProfile(id,NAME));
        if(!phase.equals("verify")) {
            pack(h,p);
            var profile=CozyProfileManager.get(p);
            h.assertTrue(!profile.kitClaimed && profile.petals==50,"New profile");
            h.assertTrue(CozyCommand.claimBasket(p)==1,"First basket");
            profile.diary.collect("plan:coffee_table");
            profile.diary.remember("A place to meet.");
            profile.diary.recipes.add("c/velvet/cream/petals/flags");
            profile.diary.recipeNames.put("c/velvet/cream/petals/flags","Under the oak");
            OriginStorage.seed(h,p);
            CozyProfileManager.addPetals(p,21,"Test balance");
            disconnect(h,p);
            p=Players.survival(h,new GameProfile(id,NAME));
        }
        stored(h,p,"on "+phase);
        OriginStorage.check(h,p,phase);
        var profile=CozyProfileManager.get(p);
        h.assertTrue(profile.petals==71 && profile.diary.discoveries.contains("plan:coffee_table"),
            "Progress saved during "+phase);
        h.assertTrue(profile.diary.recipes.contains("c/velvet/cream/petals/flags") &&
            "Under the oak".equals(profile.diary.recipeNames.get("c/velvet/cream/petals/flags")),
            "Named recipe on "+phase);
        h.assertTrue(CozyCommand.claimBasket(p)==0 && profile.kitClaimed &&
            p.getInventory().countItem(ModItems.SPARKLE_WAND)==1 &&
            p.getInventory().countItem(ModItems.PASTEL_BUNNY_SPAWN_EGG)==2,"Only one basket on "+phase);
        disconnect(h,p);
        System.out.println("Cozy restart checks completed: "+phase);
        h.succeed();
    }

    @GameTest(maxTicks=120) public void capsules(GameTestHelper h) {
        var buyer=Players.survival(h);
        var progress=CozyProfileManager.get(buyer);
        progress.pityCounter=9;
        h.assertTrue(CozyGachaSystem.startPull(buyer) && !CozyGachaSystem.startPull(buyer),"One pending capsule");
        var shortOfPetals=Players.survival(h);
        var balance=CozyProfileManager.get(shortOfPetals);
        h.assertTrue(CozyGachaSystem.startPull(shortOfPetals) &&
            CozyProfileManager.spendPetals(shortOfPetals,30),"Spend before delivery");
        var leaving=Players.survival(h);
        var nowFull=Players.survival(h);
        var unspent=CozyProfileManager.get(nowFull);
        h.assertTrue(CozyGachaSystem.startPull(nowFull),"Space at start");
        fill(nowFull);
        var interrupted=Players.survival(h);
        var interruptedProgress=CozyProfileManager.get(interrupted);
        h.assertTrue(CozyGachaSystem.startPull(interrupted),"Draw before respawn");
        interrupted.kill(interrupted.level());
        interrupted.connection.handleClientCommand(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
        var user=leaving.getGameProfile();
        var canceled=CozyProfileManager.get(leaving);
        h.assertTrue(CozyGachaSystem.startPull(leaving) && canceled.petals==50,"No advance charge");
        h.runAfterDelay(23,()->{
            disconnect(h,leaving);
            var back=Players.survival(h,user);
            h.assertTrue(CozyProfileManager.get(back).petals==50,"No charge at disconnect");
        });
        h.runAfterDelay(55,()->{
            h.assertTrue(progress.petals==15 && progress.gachaPulls==1 && progress.pityCounter==0,"One guaranteed collector's draw");
            int special=0;
            for(int i=0;i<36;i++)
                if(buyer.getInventory().getItem(i).getOrDefault(DataComponents.ENCHANTMENT_GLINT_OVERRIDE,false))special++;
            h.assertTrue(special==1,"Collector reward actually delivered");
            h.assertTrue(balance.petals==20 && balance.gachaPulls==0,"No overdraft");
            h.assertTrue(canceled.petals==50 && canceled.gachaPulls==0,"Canceled draw does not follow reconnect");
            h.assertTrue(unspent.petals==50 && unspent.gachaPulls==0,"Last slot filled during animation");
            h.assertTrue(interruptedProgress.petals==50 && interruptedProgress.gachaPulls==0,"Canceled on respawn");
            h.succeed();
        });
    }

    private static void fill(ServerPlayer player) {
        for(int i=0;i<36;i++)player.getInventory().setItem(i,new ItemStack(Items.DIRT,64));
    }

    @GameTest public void delivery(GameTestHelper h) {
        var buyer=Players.survival(h);
        var friend=Players.survival(h);
        var profile=CozyProfileManager.get(buyer);
        fill(buyer);
        h.assertFalse(CozyGachaSystem.startPull(buyer),"Full at start");
        h.assertFalse(CozyGachaSystem.buyShopItem(buyer,"star_cookie"),"No space in shop");
        h.assertTrue(profile.petals==50 && CozyCommand.claimBasket(buyer)==0 && !profile.kitClaimed,
            "No payment or kit claim until it fits");
        var present=new ItemStack(ModItems.STAR_COOKIE);
        present.set(DataComponents.CUSTOM_NAME,Component.literal("A birthday wish"));
        friend.setItemInHand(MAIN,present);
        buyer.getInventory().setItem(35,new ItemStack(ModItems.STAR_COOKIE,63));
        h.assertFalse(CozyGachaSystem.buyShopItem(buyer,"star_cookie"),"Partial space for two");
        h.assertTrue(profile.petals==50 && buyer.getInventory().getItem(35).getCount()==63,"No partial sale");
        h.assertTrue(!BestieSocialSystem.sendGift(friend,buyer) && friend.getMainHandItem()==present &&
            profile.totalGiftsReceived==0,"No gift transfer into a full bag, even with a matching base item");
        buyer.getInventory().getItem(35).setCount(62);
        h.assertTrue(CozyGachaSystem.buyShopItem(buyer,"star_cookie") && profile.petals==35 &&
            buyer.getInventory().getItem(35).getCount()==64,"Merge exact number");
        buyer.getInventory().setItem(35,ItemStack.EMPTY);
        h.assertTrue(BestieSocialSystem.sendGift(friend,buyer) && friend.getMainHandItem().isEmpty() &&
            profile.totalGiftsReceived==1 && buyer.getInventory().getItem(35).has(DataComponents.CUSTOM_NAME),
            "Transferred gift after making room");
        buyer.getInventory().clearContent();
        h.assertTrue(CozyCommand.claimBasket(buyer)==1,"Claim your basket later");
        h.succeed();
    }

    @GameTest public void commandCatalog(GameTestHelper h) {
        var commands=h.getLevel().getServer().getCommands();
        var player=Players.survival(h);
        var source=player.createCommandSourceStack();
        var profile=CozyProfileManager.get(player);
        profile.petals=10000;
        for(var entry:CozyGachaSystem.stock()) {
            player.getInventory().clearContent();
            int before=profile.petals;
            commands.performPrefixedCommand(source,"cozy shop buy "+entry.key());
            h.assertTrue(profile.petals==before-entry.price() &&
                player.getInventory().countItem(entry.item())==entry.count(),"Shop command for "+entry.key());
        }
        for(var key:CozyProfileManager.getAllTitleKeys()) {
            CozyProfileManager.unlockTitle(player,key);
            commands.performPrefixedCommand(source,"cozy title "+key);
            h.assertTrue(key.equals(profile.title),"Title command for "+key);
        }
        for(int page=1;page<=CozyGachaSystem.shopPages();page++)commands.performPrefixedCommand(source,"cozy shop "+page);
        h.succeed();
    }

    @GameTest public void servings(GameTestHelper h) {
        var p=Players.survival(h);
        var level=p.level();
        var pos=h.absolutePos(new BlockPos(2,1,2));
        var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false);
        var profile=CozyProfileManager.get(p);
        var quest=profile.quests.getFirst();
        quest.type="treat";
        quest.target=100;
        int count=0;
        for(var item:List.of(ModItems.BOBA_TEA,ModItems.MATCHA_LATTE,ModItems.MACARON_BOX,ModItems.STRAWBERRY_CAKE)) {
            p.setItemInHand(MAIN,new ItemStack(item,2));
            p.getFoodData().setFoodLevel(5);
            item.use(level,p,MAIN);
            h.assertTrue(p.isUsingItem(),"Begin using "+item);
            p.releaseUsingItem();
            h.assertTrue(quest.progress==count && p.getItemInHand(MAIN).getCount()==2,"Cancel with no credit");
            p.setItemInHand(MAIN,p.getItemInHand(MAIN).finishUsingItem(level,p));
            h.assertTrue(quest.progress==++count && p.getFoodData().getFoodLevel()>5 && p.getItemInHand(MAIN).getCount()==1,
                "Completed hand serving exactly once "+item);
            p.setItemInHand(MAIN,ItemStack.EMPTY);
            var block=(CafeTreatBlock)((BlockItem)item).getBlock();
            level.setBlockAndUpdate(pos,block.defaultBlockState());
            int balance=profile.petals;
            for(int i=0;i<=block.getMaxBites();i++){
                var state=level.getBlockState(pos);
                var drops=Block.getDrops(state,level,pos,null,null,ItemStack.EMPTY);
                h.assertTrue(i==0 ? drops.size()==1 && drops.getFirst().is(item) : drops.isEmpty(),
                    "Only fresh servings can be recycled "+item+" "+i);
                state.useWithoutItem(level,p,hit);
                h.assertTrue(quest.progress==++count && profile.petals==balance+4*(i+1),"One serving "+item+" "+i);
            }
            h.assertTrue(level.getBlockState(pos).isAir(),"All portions served");
        }
        h.succeed();
    }

    @GameTest public void displayedPlans(GameTestHelper h) {
        var w=h.getLevel();
        var pos=h.absolutePos(new BlockPos(2,1,2));
        var state=Workshop.get("coffee_table").block().defaultBlockState();
        w.setBlockAndUpdate(pos,state);
        var source=(FurnitureEntity)w.getBlockEntity(pos);
        for(var design:Workshop.all()){
            var plan=Blueprints.sheet(design);
            plan.set(DataComponents.CUSTOM_NAME,Component.literal("Private notes"));
            source.setItem(0,plan);
            var update=source.getUpdateTag(w.registryAccess());
            update.putString("id","pastelpetal:furniture");
            var visible=(FurnitureEntity)net.minecraft.world.level.block.entity.BlockEntity.loadStatic(
                pos,state,update,w.registryAccess());
            h.assertTrue(visible!=null && Blueprints.read(visible.getItem(0))==design &&
                !visible.getItem(0).has(DataComponents.CUSTOM_NAME) &&
                plan.get(DataComponents.CUSTOM_MODEL_DATA).equals(visible.getItem(0).get(DataComponents.CUSTOM_MODEL_DATA)),
                "Table preview with no private name "+design.id());
        }
        h.succeed();
    }
}
