package ca.defnotean.pastelpetal.item;

import ca.defnotean.pastelpetal.PastelPetalMod;
import ca.defnotean.pastelpetal.block.ModBlocks;
import ca.defnotean.pastelpetal.entity.ModEntities;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.Block;

public final class ModItems {
    // Decor BlockItems (12)
    public static final Item PASTEL_SOFA = registerBlockItem("pastel_sofa", ModBlocks.PASTEL_SOFA);
    public static final Item PASTEL_CHAIR = registerBlockItem("pastel_chair", ModBlocks.PASTEL_CHAIR);
    public static final Item CAFE_TABLE = registerBlockItem("cafe_table", ModBlocks.CAFE_TABLE);
    public static final Item BUNNY_PLUSHIE = registerBlockItem("bunny_plushie", ModBlocks.BUNNY_PLUSHIE);
    public static final Item BEAR_PLUSHIE = registerBlockItem("bear_plushie", ModBlocks.BEAR_PLUSHIE);
    public static final Item CAT_PLUSHIE = registerBlockItem("cat_plushie", ModBlocks.CAT_PLUSHIE);
    public static final Item FAIRY_LIGHTS = registerBlockItem("fairy_lights", ModBlocks.FAIRY_LIGHTS);
    public static final Item FLOWER_BOX = registerBlockItem("flower_box", ModBlocks.FLOWER_BOX);
    public static final Item PICNIC_BLANKET = registerBlockItem("picnic_blanket", ModBlocks.PICNIC_BLANKET);
    public static final Item PASTEL_CURTAIN = registerBlockItem("pastel_curtain", ModBlocks.PASTEL_CURTAIN);
    public static final Item PASTEL_WAYSTONE = registerBlockItem("pastel_waystone", ModBlocks.PASTEL_WAYSTONE);
    public static final Item FIREFLY_JAR = registerBlockItem("firefly_jar", ModBlocks.FIREFLY_JAR);
    public static final Item VANITY_MIRROR = registerBlockItem("vanity_mirror", ModBlocks.VANITY_MIRROR);

    // Placeable + Edible Cafe BlockItems (4)
    public static final Item BOBA_TEA = register(
        "boba_tea",
        props -> new CafeTreatBlockItem(
            ModBlocks.BOBA_TEA_BLOCK,
            props,
            "tooltip.pastelpetal.boba_tea",
            "Creamy strawberry milk tea with chewy tapioca pearls!"
        ),
        new Item.Properties().food(new FoodProperties(5, 0.6f, true), Consumables.DEFAULT_DRINK)
    );
    public static final Item STRAWBERRY_CAKE = register(
        "strawberry_cake",
        props -> new CafeTreatBlockItem(
            ModBlocks.STRAWBERRY_CAKE_BLOCK,
            props,
            "tooltip.pastelpetal.strawberry_cake",
            "Fluffy whipped-cream sponge topped with fresh berries!"
        ),
        new Item.Properties().food(new FoodProperties(6, 0.7f, false))
    );
    public static final Item MACARON_BOX = register(
        "macaron_box",
        props -> new CafeTreatBlockItem(
            ModBlocks.MACARON_BOX_BLOCK,
            props,
            "tooltip.pastelpetal.macaron_box",
            "An assortment of delicate pastel macarons!"
        ),
        new Item.Properties().food(new FoodProperties(5, 0.6f, false))
    );
    public static final Item MATCHA_LATTE = register(
        "matcha_latte",
        props -> new CafeTreatBlockItem(
            ModBlocks.MATCHA_LATTE_BLOCK,
            props,
            "tooltip.pastelpetal.matcha_latte",
            "Warm, velvety whisked matcha with oat foam!"
        ),
        new Item.Properties().food(new FoodProperties(5, 0.6f, true), Consumables.DEFAULT_DRINK)
    );

    // Foods & Seeds (2)
    public static final Item STRAWBERRY = register(
        "strawberry",
        props -> new BlockItem(ModBlocks.STRAWBERRY_BUSH, props),
        new Item.Properties().food(new FoodProperties(2, 0.3f, false))
    );
    public static final Item STAR_COOKIE = register(
        "star_cookie",
        Item::new,
        new Item.Properties().food(new FoodProperties(4, 0.5f, false))
    );

    // Wearables (8) + Plushie Backpacks (4)
    public static final Item CAT_EARS = registerWearable("cat_ears", EquipmentSlot.HEAD);
    public static final Item BUNNY_EARS = registerWearable("bunny_ears", EquipmentSlot.HEAD);
    public static final Item FLOWER_CROWN = registerWearable("flower_crown", EquipmentSlot.HEAD);
    public static final Item RIBBON_BOW = registerWearable("ribbon_bow", EquipmentSlot.HEAD);
    public static final Item PASTEL_BERET = registerWearable("pastel_beret", EquipmentSlot.HEAD);
    public static final Item HEART_SUNGLASSES = registerWearable("heart_sunglasses", EquipmentSlot.HEAD);
    public static final Item STAR_HALO = registerWearable("star_halo", EquipmentSlot.HEAD);
    public static final Item FAIRY_WINGS = registerWearable("fairy_wings", EquipmentSlot.CHEST);
    public static final Item BUNNY_BACKPACK = registerBackpack("bunny_backpack");
    public static final Item FOX_BACKPACK = registerBackpack("fox_backpack");
    public static final Item BEAR_BACKPACK = registerBackpack("bear_backpack");
    public static final Item MOOSE_BACKPACK = registerBackpack("moose_backpack");

    // Magic & Cozy Tools (5)
    public static final Item SPARKLE_WAND = register(
        "sparkle_wand",
        SparkleWandItem::new,
        new Item.Properties().stacksTo(1)
    );
    public static final Item FRIENDSHIP_BRACELET = register(
        "friendship_bracelet",
        FriendshipBraceletItem::new,
        new Item.Properties().stacksTo(1)
    );
    public static final Item WAYSTONE_CHARM = register(
        "waystone_charm",
        WaystoneCharmItem::new,
        new Item.Properties().stacksTo(1)
    );
    public static final Item SPARKLE_CHARM = register(
        "sparkle_charm",
        SparkleCharmItem::new,
        new Item.Properties().stacksTo(1)
    );
    public static final Item SAKURA_PARASOL = register(
        "sakura_parasol",
        SakuraParasolItem::new,
        new Item.Properties().stacksTo(1)
    );

    // Spawn Eggs (6)
    public static final Item PASTEL_BUNNY_SPAWN_EGG = registerSpawnEgg(
        "pastel_bunny_spawn_egg",
        ModEntities.PASTEL_BUNNY
    );
    public static final Item CORGI_PUP_SPAWN_EGG = registerSpawnEgg(
        "corgi_pup_spawn_egg",
        ModEntities.CORGI_PUP
    );
    public static final Item SAKURA_KITTY_SPAWN_EGG = registerSpawnEgg(
        "sakura_kitty_spawn_egg",
        ModEntities.SAKURA_KITTY
    );
    public static final Item STAR_FAIRY_SPAWN_EGG = registerSpawnEgg(
        "star_fairy_spawn_egg",
        ModEntities.STAR_FAIRY
    );
    public static final Item PEACH_FOX_SPAWN_EGG = registerSpawnEgg(
        "peach_fox_spawn_egg",
        ModEntities.PEACH_FOX
    );
    public static final Item MOCHI_MOOSE_SPAWN_EGG = registerSpawnEgg(
        "mochi_moose_spawn_egg",
        ModEntities.MOCHI_MOOSE
    );

    private ModItems() {
    }

    public static void register() {
        PastelPetalMod.LOGGER.info("Registering PastelPetal items...");
    }

    private static Item registerBlockItem(String name, Block block) {
        return register(
            name,
            props -> new BlockItem(block, props),
            new Item.Properties().useBlockDescriptionPrefix()
        );
    }

    private static Item registerWearable(String name, EquipmentSlot slot) {
        return register(name, Item::new, new Item.Properties().stacksTo(1).equippable(slot));
    }

    private static Item registerBackpack(String name) {
        return register(name, PlushieBackpackItem::new, new Item.Properties().stacksTo(1));
    }

    private static Item registerSpawnEgg(String name, EntityType<?> entityType) {
        return register(
            name,
            SpawnEggItem::new,
            new Item.Properties().component(
                DataComponents.ENTITY_DATA,
                TypedEntityData.<EntityType<?>>of(entityType, new CompoundTag())
            )
        );
    }

    private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
        Identifier id = Identifier.fromNamespaceAndPath(PastelPetalMod.MOD_ID, name);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        Item item = factory.apply(properties.setId(key));
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }
}
