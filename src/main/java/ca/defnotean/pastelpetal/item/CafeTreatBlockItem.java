package ca.defnotean.pastelpetal.item;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

public class CafeTreatBlockItem extends BlockItem implements CozyTooltip {
    private static final int SAKURA_PINK = 0xFFB7D5;
    private static final int LAVENDER = 0xD4B5FF;

    private final String flavorKey;
    private final String flavorFallback;

    public CafeTreatBlockItem(Block block, Item.Properties properties, String flavorKey, String flavorFallback) {
        super(block, properties);
        this.flavorKey = flavorKey;
        this.flavorFallback = flavorFallback;
    }

    public CafeTreatBlockItem(Block block, Item.Properties properties) {
        this(block, properties, "tooltip.pastelpetal.cafe_treat.flavor", "Freshly made at the Pastel Café!");
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, net.minecraft.world.entity.LivingEntity eater) {
        ItemStack result = super.finishUsingItem(stack, level, eater);
        if (eater instanceof net.minecraft.server.level.ServerPlayer player) {
            ca.defnotean.pastelpetal.gameplay.CozyQuestManager.recordProgress(player, "treat", 1);
        }
        return result;
    }

    @Override
    public void describe(ItemStack stack, Consumer<Component> tooltipAdder) {
        tooltipAdder.accept(Component.translatableWithFallback(flavorKey, flavorFallback).withColor(SAKURA_PINK));
        tooltipAdder.accept(
            Component.translatableWithFallback(
                "tooltip.pastelpetal.cafe_treat.usage",
                "Use on a block to place, or in air to enjoy!"
            ).withColor(LAVENDER)
        );
    }
}
