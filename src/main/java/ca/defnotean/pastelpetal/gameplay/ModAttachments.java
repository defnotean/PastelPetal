package ca.defnotean.pastelpetal.gameplay;

import ca.defnotean.pastelpetal.PastelPetalMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Player data attachments for PastelPetal, including the dedicated Plushie Backpack slot.
 */
public final class ModAttachments {
    public static final AttachmentType<ItemStack> BACKPACK_SLOT = AttachmentRegistry.create(
        Identifier.fromNamespaceAndPath(PastelPetalMod.MOD_ID, "backpack_slot"),
        settings -> settings.initializer(() -> ItemStack.EMPTY)
            .persistent(ItemStack.OPTIONAL_CODEC).copyOnDeath());

    // Never put the storage stack on the wire. A fresh item carries only the model identity.
    private static final AttachmentType<ItemStack> APPEARANCE = AttachmentRegistry.create(
        Identifier.fromNamespaceAndPath(PastelPetalMod.MOD_ID, "backpack_appearance"),
        settings -> settings.initializer(() -> ItemStack.EMPTY).copyOnDeath()
            .syncWith(ItemStack.OPTIONAL_STREAM_CODEC, AttachmentSyncPredicate.all()));

    private ModAttachments() {
    }

    public static void register() {
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
            refreshAppearance(handler.getPlayer()));
    }

    public static ItemStack appearance(Player player) {
        return player.getAttachedOrElse(APPEARANCE, ItemStack.EMPTY);
    }

    private static void refreshAppearance(Player player) {
        ItemStack worn = getBackpack(player);
        if (appearance(player).getItem() != worn.getItem()) {
            player.setAttached(APPEARANCE, worn.isEmpty() ? ItemStack.EMPTY : new ItemStack(worn.getItem()));
        }
    }

    public static ItemStack getBackpack(Player player) {
        if (player == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = player.getAttachedOrElse(BACKPACK_SLOT, ItemStack.EMPTY);
        return stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack;
    }

    public static void setBackpack(Player player, ItemStack stack) {
        if (player == null) {
            return;
        }
        ItemStack toStore = (stack == null || stack.isEmpty()) ? ItemStack.EMPTY : stack.copy();
        player.setAttached(BACKPACK_SLOT, toStore);
        refreshAppearance(player);
    }
}
