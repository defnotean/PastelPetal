package ca.defnotean.pastelpetal.gameplay;

import ca.defnotean.pastelpetal.journal.Labels;
import ca.defnotean.pastelpetal.journal.Desk;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;

/** Preflight and consume from the 36 main inventory slots in one server-thread action. */
public final class Supplies {
    private Supplies() {}
    /** A sale or gift must fit before removing stock, charging currency or splitting a stack. */
    public static boolean fits(ServerPlayer p,ItemStack incoming) {
        if(incoming.isEmpty())return true;
        var inv=p.getInventory();
        int room=0, limit=inv.getMaxStackSize(incoming);
        for(var stack:inv.getNonEquipmentItems()) {
            if(stack.isEmpty())room+=limit;
            else if(stack.isStackable() && ItemStack.isSameItemSameComponents(stack,incoming))
                room+=Math.max(0,limit-stack.getCount());
            if(room>=incoming.getCount())return true;
        }
        return false;
    }
    /** Simulate the complete delivery without altering any player's inventory. */
    public static boolean fitsAll(ServerPlayer p,List<ItemStack> items) {
        var stacks=p.getInventory().getNonEquipmentItems();
        var simulated=new net.minecraft.world.SimpleContainer(stacks.size());
        for(int i=0;i<stacks.size();i++)simulated.setItem(i,stacks.get(i).copy());
        for(var item:items)if(!simulated.addItem(item.copy()).isEmpty())return false;
        return true;
    }

    /** For free rewards and crafting returns, reserve overflow for the recipient. */
    public static void deliver(ServerPlayer p,ItemStack stack) {
        if(stack.isEmpty())return;
        if(!p.hasInfiniteMaterials() || fits(p,stack))p.getInventory().add(stack);
        if(stack.isEmpty())return;
        var drop=new net.minecraft.world.entity.item.ItemEntity(p.level(),p.getX(),p.getY()+.5,p.getZ(),stack);
        drop.setTarget(p.getUUID());
        drop.setNoPickUpDelay();
        p.level().addFreshEntity(drop);
        p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Inventory full. Your item is at your feet."));
    }
    public static boolean plain(ItemStack s,Item wanted) {
        // Keep every customized stack, including a resource-pack keepsake with only a model or lore.
        return !s.isEmpty() && s.is(wanted) && s.getComponentsPatch().isEmpty();
    }
    public static int count(ServerPlayer player,Item item) {
        int n=0;
        for (var s:player.getInventory().getNonEquipmentItems()) if(plain(s,item))n+=s.getCount();
        return n;
    }
    public static Map<Item,Integer> total(Collection<Item> inputs) {
        Map<Item,Integer> result=new LinkedHashMap<>();
        for(var item:inputs)if(item!=Items.AIR)result.merge(item,1,Integer::sum);
        return result;
    }
    public static boolean enough(ServerPlayer p,Collection<Item> inputs) {
        return p.isCreative() || total(inputs).entrySet().stream().allMatch(e -> count(p,e.getKey())>=e.getValue());
    }
    public static boolean take(ServerPlayer p,Collection<Item> inputs) {
        if(p.isCreative())return true;
        if(!enough(p,inputs))return false;
        List<ItemStack> containers=deduct(p.getInventory().getNonEquipmentItems(),inputs);
        p.getInventory().setChanged();
        containers.forEach(s -> Desk.give(p,s));
        return true;
    }
    /** Simulate the very same deduction order, the returned empties and the finished serving. */
    public static boolean fitsRecipe(ServerPlayer p,Collection<Item> inputs,ItemStack output){
        if(p.isCreative())return fits(p,output);
        if(!enough(p,inputs))return false;
        var stacks=p.getInventory().getNonEquipmentItems();
        var simulated=new net.minecraft.world.SimpleContainer(stacks.size());
        for(int i=0;i<stacks.size();i++)simulated.setItem(i,stacks.get(i).copy());
        for(var empty:deduct(simulated.getItems(),inputs))if(!simulated.addItem(empty).isEmpty())return false;
        return simulated.addItem(output.copy()).isEmpty();
    }
    private static List<ItemStack> deduct(Iterable<ItemStack> stacks,Collection<Item> inputs){
        List<ItemStack> containers=new ArrayList<>();
        for(var ingredient:total(inputs).entrySet()) {
            int needed=ingredient.getValue();
            for(ItemStack stack:stacks) {
                if(!plain(stack,ingredient.getKey()))continue;
                int used=Math.min(stack.getCount(),needed);
                if(stack.is(Items.MILK_BUCKET) || stack.is(Items.WATER_BUCKET))
                    containers.add(new ItemStack(Items.BUCKET,used));
                if(stack.is(Items.HONEY_BOTTLE))containers.add(new ItemStack(Items.GLASS_BOTTLE,used));
                stack.shrink(used);
                needed-=used;
                if(needed==0)break;
            }
        }
        return containers;
    }
    public static void list(Desk d,Collection<Item> ingredients) {
        for(var pair:total(ingredients).entrySet()){
            int have=count(d.player(),pair.getKey());
            int n=pair.getValue();
            d.note(Desk.icon(pair.getKey()),Labels.item(new ItemStack(pair.getKey())),
                d.player().isCreative() ? n+" needed  ·  Creative" : have+" in bag  ·  "+n+" needed");
        }
    }
}
