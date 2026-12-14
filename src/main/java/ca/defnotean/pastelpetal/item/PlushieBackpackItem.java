package ca.defnotean.pastelpetal.item;

import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import ca.defnotean.pastelpetal.journal.Labels;
import ca.defnotean.pastelpetal.gameplay.ModAttachments;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

/**
 * Wearable 27-slot plushie backpack that equips into the dedicated backpack slot on Shift+Right-Click
 * (leaving the chestplate/Fairy Wings slot untouched) and opens its cozy storage menu on regular Right-Click.
 */
public class PlushieBackpackItem extends Item implements CozyTooltip {
    public static final int BACKPACK_SLOTS = 27;
    private static final int SLOT_MENU_SIZE = 9;
    private static final int BACKPACK_EQUIP_SLOT_INDEX = 4;
    private static final int OPEN_BACKPACK_BUTTON_INDEX = 6;

    private static final int MENU_INK = 0x582840;
    private static final int SAKURA_PINK = 0xFFB7D5;
    private static final int LAVENDER = 0xD4B5FF;
    private static final int MINT = 0xB5F0D8;
    private static final int BUTTERCREAM = 0xFFF2B2;

    public PlushieBackpackItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.isAlive() || player.isSpectator() || player.containerMenu != player.inventoryMenu) {
            return InteractionResult.FAIL;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                ItemStack previousBackpack = ModAttachments.getBackpack(player);
                ItemStack toEquip = stack.copyWithCount(1);
                ItemStack swappedBack = previousBackpack.isEmpty() ? ItemStack.EMPTY : previousBackpack.copy();
                ModAttachments.setBackpack(player, toEquip);
                player.setItemInHand(hand, swappedBack);

                ServerLevel serverLevel = (ServerLevel) level;
                WorldEffects.sound(serverLevel, Comfort.Option.CELEBRATIONS, player.getX(),
                    player.getY(),
                    player.getZ(),
                    SoundEvents.ARMOR_EQUIP_LEATHER,
                    SoundSource.PLAYERS,
                    0.9f,
                    1.15f
                );
                WorldEffects.sound(serverLevel, Comfort.Option.CELEBRATIONS, player.getX(),
                    player.getY(),
                    player.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS,
                    0.8f,
                    1.3f
                );
                if (player instanceof ServerPlayer sp) {
                    sp.sendOverlayMessage(
                        Component.literal("✿ Backpack equipped! Press ").append(Component.keybind("key.pastelpetal.open_backpack"))
                            .append(" or use /cozy bag")
                            .withColor(SAKURA_PINK)
                    );
                }
            }
            return InteractionResult.SUCCESS;
        }

        if (player instanceof ServerPlayer sp) {
            openBackpack(sp, stack, () -> {});
        }
        return InteractionResult.SUCCESS;
    }

    /** An open menu must never write its snapshot over another bag of the same design. */
    private static final class WornSlot {
        private final ServerPlayer owner;
        private ItemStack expected;

        WornSlot(ServerPlayer owner) {
            this.owner = owner;
            this.expected = ModAttachments.getBackpack(owner);
        }

        boolean current() {
            return ModAttachments.getBackpack(owner) == expected;
        }

        void store(ItemStack stack) {
            if (!current() || ItemStack.matches(stack, expected)) return;
            ModAttachments.setBackpack(owner, stack);
            expected = ModAttachments.getBackpack(owner);
        }
    }

    private static boolean ready(ServerPlayer sp) {
        return sp != null && sp.isAlive() && !sp.isSpectator() && !sp.isRemoved()
            && sp.containerMenu == sp.inventoryMenu;
    }

    public static void openBackpack(ServerPlayer sp, ItemStack backpackStack, Runnable onSave) {
        openBackpackInternal(sp, backpackStack, null, onSave);
    }

    private static void openBackpackInternal(
        ServerPlayer sp,
        ItemStack backpackStack,
        WornSlot worn,
        Runnable onSave
    ) {
        if (!ready(sp) || backpackStack.isEmpty()) {
            return;
        }

        SimpleContainer container = new SimpleContainer(BACKPACK_SLOTS) {
            @Override
            public boolean canPlaceItem(int slot, ItemStack stack) {
                return isAllowedInBackpack(stack, backpackStack);
            }

            @Override
            public void setChanged() {
                super.setChanged();
                saveContents(backpackStack, this, onSave);
            }
        };

        ItemContainerContents contents = backpackStack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        contents.copyInto(container.getItems());

        WorldEffects.sound(sp.level(), Comfort.Option.CELEBRATIONS, sp.getX(),
            sp.getY(),
            sp.getZ(),
            SoundEvents.ARMOR_EQUIP_LEATHER,
            SoundSource.PLAYERS,
            0.7f,
            1.25f
        );

        Component title = backpackStack.getHoverName().copy().withColor(MENU_INK);
        sp.openMenu(new SimpleMenuProvider(
            (id, inv, player) -> new BackpackChestMenu(id, inv, container, backpackStack, worn, onSave),
            title
        ));
    }

    public static boolean openWornBackpack(ServerPlayer sp) {
        if (!ready(sp)) {
            return false;
        }
        ItemStack worn = ModAttachments.getBackpack(sp);
        if (worn.getItem() instanceof PlushieBackpackItem) {
            ItemStack workingCopy = worn.copy();
            var slot = new WornSlot(sp);
            openBackpackInternal(sp, workingCopy, slot, () -> slot.store(workingCopy));
            return true;
        }
        return false;
    }

    public static void openBackpackSlotMenu(ServerPlayer sp) {
        if (!ready(sp)) {
            return;
        }
        WorldEffects.sound(sp.level(), Comfort.Option.CELEBRATIONS, sp.getX(),
            sp.getY(),
            sp.getZ(),
            SoundEvents.AMETHYST_BLOCK_CHIME,
            SoundSource.PLAYERS,
            0.7f,
            1.25f
        );
        sp.openMenu(new SimpleMenuProvider(
            (id, inv, player) -> new BackpackSlotMenu(id, inv, sp),
            Component.literal("✿ Equip a backpack ✿").withColor(MENU_INK)
        ));
    }

    public static boolean isAllowedInBackpack(ItemStack stack, ItemStack openBackpack) {
        if (stack.isEmpty()) {
            return true;
        }
        if (stack == openBackpack) {
            return false;
        }
        if (stack.getItem() instanceof PlushieBackpackItem) {
            return false;
        }
        return stack.get(DataComponents.CONTAINER) == null;
    }

    private static void saveContents(ItemStack backpackStack, SimpleContainer container, Runnable onSave) {
        if (backpackStack.isEmpty()) {
            return;
        }
        backpackStack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(container.getItems()));
        if (onSave != null) {
            onSave.run();
        }
    }

    private static ItemStack getSwapTargetStack(Player player, int button) {
        if (button >= 0 && button < 9) {
            return player.getInventory().getItem(button);
        }
        if (button == 40) {
            return player.getOffhandItem();
        }
        return ItemStack.EMPTY;
    }

    private static Component styledText(String text, int color) {
        return Component.literal(text).withStyle(style -> style.withItalic(false).withColor(color));
    }

    @Override
    public void describe(ItemStack stack, Consumer<Component> tooltipAdder) {
        ItemContainerContents contents = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        long occupied = contents.nonEmptyItemCopyStream().count();
        tooltipAdder.accept(
            Component.translatableWithFallback(
                "tooltip.pastelpetal.plushie_backpack.1",
                "Right-click to open (27 slots) • Shift+Right-click to equip!"
            ).withColor(SAKURA_PINK)
        );
        tooltipAdder.accept(
            Component.literal("Stored stacks: " + occupied + " / " + BACKPACK_SLOTS).withColor(LAVENDER)
        );
    }

    private static final class BackpackSlotMenu extends ChestMenu {
        private final BackpackSlotContainer slotContainer;
        private final ServerPlayer owner;

        private BackpackSlotMenu(int containerId, Inventory playerInventory, ServerPlayer owner) {
            this(containerId, playerInventory, new BackpackSlotContainer(owner), owner);
        }

        private BackpackSlotMenu(
            int containerId,
            Inventory playerInventory,
            BackpackSlotContainer container,
            ServerPlayer owner
        ) {
            super(MenuType.GENERIC_9x1, containerId, playerInventory, container, 1);
            this.slotContainer = container;
            this.owner = owner;
            this.slotContainer.populate(owner);
        }

        @Override
        public boolean stillValid(Player player) {
            return player == this.owner && player.isAlive() && !player.isSpectator() && this.slotContainer.worn.current();
        }

        @Override
        public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
            return slot.index >= SLOT_MENU_SIZE;
        }

        @Override
        public boolean canDragTo(Slot slot) {
            return slot.index >= SLOT_MENU_SIZE;
        }

        @Override
        public void clicked(int slotId, int button, ContainerInput input, Player player) {
            if (!stillValid(player)) return;
            if (slotId >= 0 && slotId < SLOT_MENU_SIZE) {
                if (slotId == OPEN_BACKPACK_BUTTON_INDEX) {
                    if (player instanceof ServerPlayer sp) {
                        sp.closeContainer();
                        if (!openWornBackpack(sp)) {
                            sp.sendOverlayMessage(
                                Component.literal("♡ Equip a Plushie Backpack in the center slot first!")
                                    .withColor(SAKURA_PINK)
                            );
                        }
                    } else {
                        this.broadcastFullState();
                    }
                    return;
                }

                if (slotId != BACKPACK_EQUIP_SLOT_INDEX) {
                    this.broadcastFullState();
                    return;
                }

                if (input == ContainerInput.PICKUP) {
                    ItemStack carried = this.getCarried();
                    if (!carried.isEmpty() && !(carried.getItem() instanceof PlushieBackpackItem)) {
                        this.broadcastFullState();
                        return;
                    }
                } else if (input == ContainerInput.SWAP) {
                    ItemStack swapTarget = getSwapTargetStack(player, button);
                    if (!swapTarget.isEmpty() && !(swapTarget.getItem() instanceof PlushieBackpackItem)) {
                        this.broadcastFullState();
                        return;
                    }
                } else if (input != ContainerInput.QUICK_MOVE && input != ContainerInput.THROW && input != ContainerInput.CLONE) {
                    this.broadcastFullState();
                    return;
                }
            } else if (input == ContainerInput.QUICK_CRAFT) {
                this.broadcastFullState();
                return;
            }

            super.clicked(slotId, button, input, player);
            this.slotContainer.syncToPlayer();
            this.slotContainer.refreshOpenButton();
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            if (!stillValid(player)) return ItemStack.EMPTY;
            if (index < 0 || index >= this.slots.size()) {
                return ItemStack.EMPTY;
            }
            if (index >= 0 && index < SLOT_MENU_SIZE && index != BACKPACK_EQUIP_SLOT_INDEX) {
                return ItemStack.EMPTY;
            }

            Slot slot = this.slots.get(index);
            if (slot == null || !slot.hasItem()) {
                return ItemStack.EMPTY;
            }

            ItemStack stack = slot.getItem();
            ItemStack copy = stack.copy();

            if (index == BACKPACK_EQUIP_SLOT_INDEX) {
                if (!this.moveItemStackTo(stack, SLOT_MENU_SIZE, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!(stack.getItem() instanceof PlushieBackpackItem)) {
                    return ItemStack.EMPTY;
                }
                if (!this.moveItemStackTo(stack, BACKPACK_EQUIP_SLOT_INDEX, BACKPACK_EQUIP_SLOT_INDEX + 1, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            this.slotContainer.syncToPlayer();
            this.slotContainer.refreshOpenButton();
            return copy;
        }

        @Override
        public void removed(Player player) {
            super.removed(player);
            if (player instanceof ServerPlayer sp) {
                this.slotContainer.syncToPlayer();
            }
        }
    }

    private static final class BackpackSlotContainer extends SimpleContainer {
        private final WornSlot worn;
        private boolean suppressSync = false;

        private BackpackSlotContainer(ServerPlayer owner) {
            super(SLOT_MENU_SIZE);
            this.worn = new WornSlot(owner);
        }

        private void populate(ServerPlayer sp) {
            this.suppressSync = true;
            try {
                ItemStack filler = new ItemStack(Items.STAINED_GLASS_PANE.pink());
                filler.set(DataComponents.CUSTOM_NAME, styledText(" ", SAKURA_PINK));
                for (int i = 0; i < SLOT_MENU_SIZE; i++) {
                    if (i != BACKPACK_EQUIP_SLOT_INDEX && i != OPEN_BACKPACK_BUTTON_INDEX) {
                        this.setItem(i, filler.copy());
                    }
                }
                ItemStack worn = ModAttachments.getBackpack(sp);
                this.setItem(BACKPACK_EQUIP_SLOT_INDEX, worn.isEmpty() ? ItemStack.EMPTY : worn.copy());
                refreshOpenButton();
            } finally {
                this.suppressSync = false;
            }
        }

        private void refreshOpenButton() {
            boolean previousSuppress = this.suppressSync;
            this.suppressSync = true;
            try {
                ItemStack equipped = this.getItem(BACKPACK_EQUIP_SLOT_INDEX);
                ItemStack button = new ItemStack(Items.CHEST);
                if (equipped.getItem() instanceof PlushieBackpackItem) {
                    button.set(DataComponents.CUSTOM_NAME, styledText("✿ Open Equipped Backpack", MINT));
                    button.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                    button.set(DataComponents.LORE, new ItemLore(List.of(
                        styledText("Equipped: " + Labels.item(equipped), SAKURA_PINK),
                        styledText("Click to open your 27-slot bag!", BUTTERCREAM)
                    )));
                } else {
                    button.set(DataComponents.CUSTOM_NAME, styledText("♡ Open Equipped Backpack", SAKURA_PINK));
                    button.set(DataComponents.LORE, new ItemLore(List.of(
                        styledText("Place a Plushie Backpack in the center slot", LAVENDER),
                        styledText("Then click here to open it!", BUTTERCREAM)
                    )));
                }
                this.setItem(OPEN_BACKPACK_BUTTON_INDEX, button);
            } finally {
                this.suppressSync = previousSuppress;
            }
        }

        private void syncToPlayer() {
            ItemStack equipped = this.getItem(BACKPACK_EQUIP_SLOT_INDEX);
            worn.store(equipped.getItem() instanceof PlushieBackpackItem ? equipped : ItemStack.EMPTY);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot == BACKPACK_EQUIP_SLOT_INDEX
                && (stack.isEmpty() || stack.getItem() instanceof PlushieBackpackItem);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (!this.suppressSync) {
                syncToPlayer();
                refreshOpenButton();
            }
        }
    }

    private static final class BackpackChestMenu extends ChestMenu {
        private final SimpleContainer backpackContainer;
        private final ItemStack backpackStack;
        private final WornSlot worn;
        private final Runnable onSave;

        private BackpackChestMenu(
            int containerId,
            Inventory playerInventory,
            SimpleContainer container,
            ItemStack backpackStack,
            WornSlot worn,
            Runnable onSave
        ) {
            super(MenuType.GENERIC_9x3, containerId, playerInventory, container, 3);
            this.backpackContainer = container;
            this.backpackStack = backpackStack;
            this.worn = worn;
            this.onSave = onSave;
        }

        @Override
        public boolean stillValid(Player player) {
            return player.isAlive() && !player.isSpectator() && isBackpackStillPresent(player);
        }

        @Override
        public void clicked(int slotId, int button, ContainerInput input, Player player) {
            if (!stillValid(player)) return;
            if (slotId >= 0 && slotId < this.slots.size()) {
                ItemStack clickedStack = this.slots.get(slotId).getItem();
                if (this.worn == null && clickedStack == this.backpackStack) {
                    this.broadcastFullState();
                    return;
                }
                if (input == ContainerInput.QUICK_MOVE && slotId >= BACKPACK_SLOTS
                    && !isAllowedInBackpack(clickedStack, this.backpackStack)) {
                    this.broadcastFullState();
                    return;
                }
                if (slotId < BACKPACK_SLOTS) {
                    if ((input == ContainerInput.PICKUP || input == ContainerInput.QUICK_CRAFT)
                        && !isAllowedInBackpack(this.getCarried(), this.backpackStack)) {
                        this.broadcastFullState();
                        return;
                    }
                }
            }

            if (input == ContainerInput.SWAP) {
                ItemStack swapTarget = getSwapTargetStack(player, button);
                if (this.worn == null && swapTarget == this.backpackStack) {
                    this.broadcastFullState();
                    return;
                }
                if (slotId >= 0 && slotId < BACKPACK_SLOTS && !isAllowedInBackpack(swapTarget, this.backpackStack)) {
                    this.broadcastFullState();
                    return;
                }
            }

            if (input == ContainerInput.QUICK_CRAFT && !isAllowedInBackpack(this.getCarried(), this.backpackStack)) {
                if (slotId >= 0 && slotId < BACKPACK_SLOTS) {
                    this.broadcastFullState();
                    return;
                }
            }

            super.clicked(slotId, button, input, player);
        }

        @Override
        public boolean canDragTo(Slot slot) {
            if (slot.index < BACKPACK_SLOTS && !isAllowedInBackpack(this.getCarried(), this.backpackStack)) {
                return false;
            }
            return super.canDragTo(slot);
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            if (!stillValid(player)) return ItemStack.EMPTY;
            if (index < 0 || index >= this.slots.size()) {
                return ItemStack.EMPTY;
            }
            Slot slot = this.slots.get(index);
            if (slot == null || !slot.hasItem()) {
                return ItemStack.EMPTY;
            }
            ItemStack stack = slot.getItem();
            if (this.worn == null && stack == this.backpackStack) {
                return ItemStack.EMPTY;
            }
            if (index >= BACKPACK_SLOTS && !isAllowedInBackpack(stack, this.backpackStack)) {
                return ItemStack.EMPTY;
            }
            return super.quickMoveStack(player, index);
        }

        @Override
        public void removed(Player player) {
            super.removed(player);
            if (isBackpackStillPresent(player)) {
                saveContents(this.backpackStack, this.backpackContainer, this.onSave);
            }
        }

        private boolean isBackpackStillPresent(Player player) {
            if (this.backpackStack.isEmpty()) {
                return false;
            }
            if (this.worn != null) {
                return player == worn.owner && worn.current();
            }
            if (player.getOffhandItem() == this.backpackStack) {
                return true;
            }
            Inventory inv = player.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                if (inv.getItem(i) == this.backpackStack) {
                    return true;
                }
            }
            return false;
        }
    }
}
