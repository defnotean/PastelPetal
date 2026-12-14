package ca.defnotean.pastelpetal.tests;

import ca.defnotean.pastelpetal.block.ModBlocks;
import ca.defnotean.pastelpetal.block.PastelColor;
import ca.defnotean.pastelpetal.entity.ModEntities;
import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.item.ModItems;
import com.mojang.authlib.GameProfile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/** Only registered by upgrade_check.py. The seed phase also runs with the previous binary. */
public class UpgradeChecks {
    private static final Path PET=Path.of("friend.nbt");
    private static final Path QUESTS=Path.of("goals.txt");
    private static List<String> quests(CozyProfile book){
        return book.quests.stream().map(q->q.id+" "+q.type+" "+q.target+" "+q.progress+" "+q.rewardPetals).toList();
    }
    @GameTest public void upgrade(GameTestHelper h) throws Exception {
        String phase=System.getProperty("petal.upgrade");
        boolean old="seed".equals(phase),reloaded="reload".equals(phase);
        var root=Path.of("").toRealPath();
        if(!root.getFileName().toString().startsWith("test-") || !root.getParent().getFileName().toString().equals("upgrade-tests")
            || !Files.exists(Path.of("isolated")) || old==Files.exists(PET))throw new IllegalStateException("Disposable upgrade world required");
        var mod=FabricLoader.getInstance().getModContainer("pastelpetal").orElseThrow();
        var paths=mod.getOrigin().getPaths();
        h.assertTrue(paths.size()==1 && Files.isSameFile(paths.getFirst(),Path.of(System.getProperty("petal.archive"))),"Wrong archive");
        String version=mod.getMetadata().getVersion().getFriendlyString();
        h.assertTrue(version.equals(System.getProperty("petal.expected")),"Wrong version "+version);
        var p=Players.survival(h,new GameProfile(UUID.fromString(System.getProperty("petal.identity")),"Acorn"));
        var world=h.getLevel();
        var book=CozyProfileManager.get(p);
        boolean checkCafe="2.0.0+26.4".equals(System.getProperty("petal.previous"));
        var dog=ModEntities.CORGI_PUP.create(world,EntitySpawnReason.TRIGGERED);
        var couch=ModBlocks.PASTEL_SOFA.defaultBlockState().setValue(PastelColor.COLOR,PastelColor.LAVENDER);
        var commands=world.getServer().getCommands();
        if(old) {
            h.assertFalse(book.kitClaimed,"Fresh world required");
            dog.setPos(p.position());
            dog.setCustomName(Component.literal("Chestnut"));
            dog.tame(p);
            dog.setPastelColor(PastelColor.MINT);
            p.setShiftKeyDown(true);
            dog.mobInteract(p,InteractionHand.MAIN_HAND);
            p.setShiftKeyDown(false);
            h.assertTrue(dog.getBondExp()==15,"Build a companion bond in the old version");
            var bag=new ItemStack(ModItems.FOX_BACKPACK);
            var gems=new ItemStack(Items.EMERALD,19);
            gems.set(DataComponents.CUSTOM_NAME,Component.literal("From home"));
            bag.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(gems,new ItemStack(ModItems.BOBA_TEA,1))));
            bag.set(DataComponents.CUSTOM_NAME,Component.literal("Wanderer"));
            ModAttachments.setBackpack(p,bag);
            commands.performPrefixedCommand(p.createCommandSourceStack(),"cozy kit");
            book.petals=217;book.pityCounter=7;book.gachaPulls=18;
            book.bestiePoints=33;book.totalGiftsGiven=4;book.favoriteBestie="River";
            CozyProfileManager.unlockTitle(p,"sakura_sweetheart");
            CozyProfileManager.setTitle(p,"sakura_sweetheart");
            var first=book.quests.getFirst();first.progress=Math.max(1,first.target-1);
            Files.write(QUESTS,quests(book));
            if(checkCafe)Next.cafe(h,p,phase);
            CozyProfileManager.markDirty();
        }else{
            h.assertTrue(book.kitClaimed && book.firstJoined,"Recognized existing player");
            var data=TagValueInput.create(ProblemReporter.DISCARDING,world.registryAccess(),NbtIo.read(PET));
            dog.load(data);
            h.assertTrue(couch.equals(data.read("Seat",BlockState.CODEC).orElseThrow()),"Original block state");
            h.assertTrue(dog.isOwnedBy(p) && dog.getPastelColor()==PastelColor.MINT && dog.getBondExp()==15 &&
                dog.getName().getString().equals("Chestnut"),"Old pet identity, owner, color and bond");
            h.assertTrue(Files.readAllLines(QUESTS).equals(quests(book)),"Lost progress on original quest set");
            Next.check(h,p,dog,reloaded);
            if(checkCafe)Next.cafe(h,p,phase);
        }
        h.assertTrue(book.petals==217 && book.pityCounter==7 && book.gachaPulls==18 && book.bestiePoints==33 &&
            "River".equals(book.favoriteBestie) && book.totalGiftsGiven==4 && "sakura_sweetheart".equals(book.title)
            && book.unlockedTitles.contains(book.title),"Currency, capsule history, gifts and title after "+phase);
        var bag=ModAttachments.getBackpack(p);
        var items=bag.getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY).nonEmptyItemCopyStream().toList();
        h.assertTrue(bag.is(ModItems.FOX_BACKPACK) && "Wanderer".equals(bag.getHoverName().getString())
            && items.size()==2 && items.getFirst().is(Items.EMERALD) && items.getFirst().getCount()==19
            && items.getFirst().getHoverName().getString().equals("From home") && items.getLast().is(ModItems.BOBA_TEA)
            && !ModAttachments.appearance(p).has(DataComponents.CONTAINER),"Worn bag in "+phase);
        commands.performPrefixedCommand(p.createCommandSourceStack(),"cozy kit");
        h.assertTrue(p.getInventory().countItem(ModItems.SPARKLE_WAND)==1 &&
            p.getInventory().countItem(ModItems.PASTEL_BUNNY_SPAWN_EGG)==2 && p.getInventory().countItem(Items.EMERALD)==0,
            "One basket and no duplicate valuables");
        if(!reloaded){
            var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,world.registryAccess());
            dog.saveWithoutId(out);
            out.store("Seat",BlockState.CODEC,couch);
            NbtIo.write(out.buildResult(),PET);
        }
        Players.disconnect(p);
        System.out.println("Upgrade passed "+phase+" with "+version);
        h.succeed();
    }
    private static final class Next {
        /** This seed also runs under 2.0.0, where blended drinks did not exist. */
        static void cafe(GameTestHelper h,net.minecraft.server.level.ServerPlayer p,String phase){
            var inventory=p.getInventory();
            var diary=CozyProfileManager.get(p).diary;
            var tea="d/twilight/tea/pearls/moon";
            var cake="c/velvet/violet/cherries/flags";
            var blend="d/berry/soda/pearls/moon/twilight/shake2";
            var oldTea=ca.defnotean.pastelpetal.cafe.Recipes.Design.parse(tea).create("");
            var oldCake=ca.defnotean.pastelpetal.cafe.Recipes.Design.parse(cake).create("To Violet");
            if("seed".equals(phase)){
                diary.recipes.add(tea);
                diary.recipes.add(cake);
                diary.recipeNames.put(tea,"Evening fog");
                inventory.setItem(33,oldTea.copyWithCount(3));
                inventory.setItem(34,oldCake.copy());
                diary.collect("brew:twilight");
                diary.counts.put("brew_made",9);
                diary.counts.put("visitor:2",3);
                diary.counts.put("reply:2",1);
                diary.origins.butterflies=true;
            }
            h.assertTrue(ItemStack.isSameItemSameComponents(oldTea,inventory.getItem(33)) &&
                inventory.getItem(33).getCount()==3 && ItemStack.isSameItemSameComponents(oldCake,inventory.getItem(34)),
                "Existing drinks, cake dedication and inventory stacks after "+phase);
            h.assertTrue("Evening fog".equals(diary.recipeNames.get(tea)) && diary.discoveries.contains("brew:twilight")
                && diary.count("brew_made")==9 && diary.count("visitor:2")==3 && diary.count("reply:2")==1 &&
                diary.origins.butterflies && diary.valid(),"Existing recipe, regular and Petalborn progress");
            if("seed".equals(phase))return;
            var mixed=ca.defnotean.pastelpetal.cafe.Recipes.Design.parse(blend).create("");
            if("update".equals(phase)){
                h.assertTrue(diary.recipes.equals(List.of(tea,cake)),"Unchanged old favorites");
                diary.recipes.add(blend);
                diary.recipeNames.put(blend,"Meteor fizz");
                diary.collect("first-blend:"+blend);
                diary.collect("usual:4");
                inventory.setItem(35,mixed.copy());
                CozyProfileManager.markDirty();
            }
            h.assertTrue(diary.recipes.equals(List.of(tea,cake,blend)) && "Meteor fizz".equals(diary.recipeNames.get(blend))
                && diary.discoveries.contains("first-blend:"+blend) && diary.discoveries.contains("usual:4")
                && ItemStack.isSameItemSameComponents(mixed,inventory.getItem(35)) && diary.valid(),
                "New title, colors and blend alongside old items in "+phase);
        }
        static void check(GameTestHelper h,net.minecraft.server.level.ServerPlayer p,
                          ca.defnotean.pastelpetal.entity.CorgiPupEntity pet,boolean reloaded){
            var diary=CozyProfileManager.get(p).diary;
            h.assertTrue(diary!=null && diary.valid(),"Journal added to an existing profile");
            var look=ca.defnotean.pastelpetal.fashion.Look.SETS.get(4);
            if(reloaded){
                h.assertTrue(pet.accessory()==9 && diary.theme==5 && diary.discoveries.contains("plan:coffee_table") &&
                    diary.outfit.equals(look.encode()) && diary.outfit.equals(diary.savedLooks.get("Afternoon")),
                    "Second save preserves new progress alongside original items");
            }else{
                h.assertTrue(pet.accessory()==0,"Old pet starts with its original coat");
                pet.accessory(9);
                diary.theme=5;
                diary.collect("plan:coffee_table");
                ca.defnotean.pastelpetal.fashion.Salon.wear(p,look);
                diary.savedLooks.put("Afternoon",diary.outfit);
                CozyProfileManager.markDirty();
            }
        }
    }
}
