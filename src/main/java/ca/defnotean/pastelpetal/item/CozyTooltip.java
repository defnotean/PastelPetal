package ca.defnotean.pastelpetal.item;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Descriptions for the client tooltip event. Never modify the underlying item. */
public interface CozyTooltip {
    void describe(ItemStack stack, Consumer<Component> add);
}
