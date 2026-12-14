package studio;

import ca.defnotean.pastelpetal.gameplay.ModAttachments;
import ca.defnotean.pastelpetal.item.CozyTooltip;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.social.MockCircle;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;

/** Enter via the bound key and the journal, using the real client menu and server listener. */
final class BackpackChecks {
    private static void check(boolean pass,String what) {
        if (!pass) throw new AssertionError(what);
    }
    private static List<String> hover(Minecraft mc,ItemStack stack) {
        return stack.getTooltipLines(Item.TooltipContext.of(mc.level),mc.player,TooltipFlag.NORMAL)
                .stream().map(Component::getString).toList();
    }
    private static void tooltips(Minecraft mc) {
        for (var item:List.of(ModItems.BOBA_TEA,ModItems.SPARKLE_WAND,ModItems.SAKURA_PARASOL,
                ModItems.SPARKLE_CHARM,ModItems.WAYSTONE_CHARM,ModItems.FRIENDSHIP_BRACELET,ModItems.BUNNY_BACKPACK)) {
            var stack=new ItemStack(item);
            var expected=new ArrayList<String>();
            ((CozyTooltip)item).describe(stack,line->expected.add(line.getString()));
            var actual=hover(mc,stack);
            check(!expected.isEmpty() && expected.stream().allMatch(t->!t.isBlank() &&
                    !t.startsWith("tooltip.pastelpetal.") && Collections.frequency(actual,t)==1),
                    "Missing or duplicate tips on "+item+" got "+actual);
            stack.set(DataComponents.TOOLTIP_DISPLAY,new TooltipDisplay(false,true,new LinkedHashSet<>()));
            var hidden=hover(mc,stack);
            check(Collections.disjoint(expected,hidden),"Hidden tooltip "+item);
        }
    }
    static void start(ServerPlayer p) {
        MockCircle.join(p);
        var friendBag=new ItemStack(ModItems.FOX_BACKPACK);
        friendBag.set(DataComponents.CUSTOM_NAME,Component.literal("A private surprise"));
        friendBag.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(new ItemStack(Items.IRON_INGOT,18))));
        ModAttachments.setBackpack(MockCircle.friend(),friendBag);
        p.getInventory().setItem(0,new ItemStack(ModItems.BUNNY_BACKPACK));
        p.getInventory().setItem(1,new ItemStack(Items.APPLE,7));
        p.getInventory().setItem(2,new ItemStack(ModItems.MOOSE_BACKPACK));
        p.getInventory().setItem(3,new ItemStack(Items.SHULKER_BOX));
    }
    private static void worn(Player p,Item item) {
        var stack=ModAttachments.appearance(p);
        check(stack.is(item) && !stack.has(DataComponents.CONTAINER) && !stack.has(DataComponents.CUSTOM_NAME)
                && ModAttachments.getBackpack(p).isEmpty(),"Client should see only the backpack model on "+p.getName().getString());
    }
    private static void rows(ClientGameTestContext ctx,int n) {
        ctx.waitForScreen(ContainerScreen.class);
        ctx.waitTicks(6);
        ctx.runOnClient(mc->check(mc.player.containerMenu instanceof ChestMenu bag && bag.getRowCount()==n,
                "Expected a "+n+" row bag menu"));
    }
    private static void input(ClientGameTestContext ctx,int slot,ContainerInput action) {
        ctx.runOnClient(mc->mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,slot,0,action,mc.player));
        ctx.waitTicks(6);
    }
    static void menus(ClientGameTestContext ctx) {
        ctx.waitTicks(14);
        ctx.runOnClient(mc -> {
            tooltips(mc);
            var luna=mc.level.players().stream().filter(p->"Luna".equals(p.getName().getString())).findFirst().orElseThrow();
            worn(luna,ModItems.FOX_BACKPACK);
        });
        ctx.getInput().pressKey(ca.defnotean.pastelpetal.client.journal.ControlChecks.backpackKey());
        rows(ctx,1);
        ctx.takeScreenshot("emptybag");
        input(ctx,37,ContainerInput.QUICK_MOVE);
        ctx.runOnClient(mc->check(mc.player.containerMenu.getSlot(4).getItem().isEmpty() &&
                mc.player.getInventory().countItem(Items.APPLE)==7,"Only bags go into the center slot"));
        input(ctx,36,ContainerInput.QUICK_MOVE);
        ctx.runOnClient(mc->worn(mc.player,ModItems.BUNNY_BACKPACK));
        ctx.takeScreenshot("equippedbag");
        input(ctx,6,ContainerInput.PICKUP);
        rows(ctx,3);
        input(ctx,55,ContainerInput.QUICK_MOVE);
        input(ctx,56,ContainerInput.QUICK_MOVE);
        input(ctx,57,ContainerInput.QUICK_MOVE);
        ctx.runOnClient(mc -> {
            var bag=mc.player.containerMenu;
            check(bag.getSlot(0).getItem().is(Items.APPLE) && bag.getSlot(0).getItem().getCount()==7 &&
                  bag.getSlot(1).getItem().isEmpty() && bag.getSlot(56).getItem().is(ModItems.MOOSE_BACKPACK) &&
                  bag.getSlot(57).getItem().is(Items.SHULKER_BOX),"Storage and rejected containers must stay in sync");
            mc.gui.screen().onClose();
        });
        ctx.waitTicks(6);
        ctx.getInput().pressKey(ca.defnotean.pastelpetal.client.journal.ControlChecks.backpackKey());
        rows(ctx,3);
        ctx.takeScreenshot("insidebag");
        ctx.runOnClient(mc -> {
            worn(mc.player,ModItems.BUNNY_BACKPACK);
            check(mc.player.containerMenu.getSlot(0).getItem().getCount()==7,"Saved bag");
            mc.gui.screen().onClose();
        });
        ctx.waitTicks(6);
        ctx.getInput().pressKey(InputConstants.KEY_J);
        ctx.waitForScreen(ca.defnotean.pastelpetal.client.journal.JournalScreen.class);
        VisualChecks.click(ctx,"Profile");
        VisualChecks.choose(ctx,"Change backpack");
        rows(ctx,1);
        ctx.runOnClient(mc->check(hover(mc,mc.player.containerMenu.getSlot(4).getItem()).contains("Stored stacks: 1 / 27"),
                "Accurate tooltip for a full slot"));
        input(ctx,4,ContainerInput.QUICK_MOVE);
        ctx.runOnClient(mc -> {
            check(ModAttachments.appearance(mc.player).isEmpty(),"Appearance clears after unequip");
            mc.gui.screen().onClose();
        });
        ctx.waitTicks(6);
    }
    static void verify(ServerPlayer p) {
        var inv=p.getInventory();
        check(inv.countItem(ModItems.BUNNY_BACKPACK)==1 && inv.countItem(ModItems.MOOSE_BACKPACK)==1 &&
                inv.countItem(Items.SHULKER_BOX)==1 && inv.countItem(Items.APPLE)==0 &&
                ModAttachments.getBackpack(p).isEmpty(),"Unexpected inventory totals");
        var unpacked=inv.getNonEquipmentItems().stream().filter(s->s.is(ModItems.BUNNY_BACKPACK))
            .findFirst().orElseThrow().getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY)
            .nonEmptyItemCopyStream().toList();
        check(unpacked.size()==1 && unpacked.getFirst().is(Items.APPLE) && unpacked.getFirst().getCount()==7,
                "Contents persisted once");
    }
}
