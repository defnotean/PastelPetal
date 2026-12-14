package ca.defnotean.pastelpetal.block;

import ca.defnotean.pastelpetal.PastelPetalMod;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Registry of all PastelPetal cozy blocks.
 */
public final class ModBlocks {
    public static final Block PASTEL_SOFA = register(
        "pastel_sofa",
        props -> new SeatBlock(SeatBlock.SeatStyle.SOFA, props),
        BlockBehaviour.Properties.of().strength(0.8f).sound(BlockSoundSets.WOOL).noOcclusion()
    );

    public static final Block PASTEL_CHAIR = register(
        "pastel_chair",
        props -> new SeatBlock(SeatBlock.SeatStyle.CHAIR, props),
        BlockBehaviour.Properties.of().strength(0.8f).sound(BlockSoundSets.WOOL).noOcclusion()
    );

    public static final Block CAFE_TABLE = register(
        "cafe_table",
        props -> new PastelDecorBlock(PastelDecorBlock.ShapeKind.CAFE_TABLE, props),
        BlockBehaviour.Properties.of().strength(1.0f).sound(BlockSoundSets.WOOD).noOcclusion()
    );

    public static final Block BUNNY_PLUSHIE = register(
        "bunny_plushie",
        props -> new PlushieBlock(1.55f, props),
        BlockBehaviour.Properties.of().strength(0.4f).sound(BlockSoundSets.WOOL).noOcclusion()
    );

    public static final Block BEAR_PLUSHIE = register(
        "bear_plushie",
        props -> new PlushieBlock(1.2f, props),
        BlockBehaviour.Properties.of().strength(0.4f).sound(BlockSoundSets.WOOL).noOcclusion()
    );

    public static final Block CAT_PLUSHIE = register(
        "cat_plushie",
        props -> new PlushieBlock(1.45f, props),
        BlockBehaviour.Properties.of().strength(0.4f).sound(BlockSoundSets.WOOL).noOcclusion()
    );

    public static final Block FAIRY_LIGHTS = register(
        "fairy_lights",
        FairyLightsBlock::new,
        BlockBehaviour.Properties.of().instabreak().noCollision().noOcclusion()
            .sound(BlockSoundSets.GLASS).lightLevel(state -> 13)
    );

    public static final Block FLOWER_BOX = register(
        "flower_box",
        props -> new PastelDecorBlock.Facing(PastelDecorBlock.ShapeKind.FLOWER_BOX, props),
        BlockBehaviour.Properties.of().strength(0.6f).sound(BlockSoundSets.WOOD)
            .noOcclusion().lightLevel(state -> 6)
    );

    public static final Block PICNIC_BLANKET = register(
        "picnic_blanket",
        props -> new PastelDecorBlock(PastelDecorBlock.ShapeKind.PICNIC_BLANKET, props),
        BlockBehaviour.Properties.of().strength(0.3f).sound(BlockSoundSets.WOOL).noOcclusion()
    );

    public static final Block PASTEL_CURTAIN = register(
        "pastel_curtain",
        CurtainBlock::new,
        BlockBehaviour.Properties.of().strength(0.4f).sound(BlockSoundSets.WOOL).noOcclusion()
    );

    public static final Block STRAWBERRY_BUSH = register(
        "strawberry_bush",
        StrawberryBushBlock::new,
        BlockBehaviour.Properties.of().randomTicks().noCollision().instabreak()
            .sound(BlockSoundSets.SWEET_BERRY_BUSH).noOcclusion()
    );

    public static final Block BOBA_TEA_BLOCK = register(
        "boba_tea_block",
        props -> new CafeTreatBlock.Drink(CafeTreatBlock.TreatType.BOBA_TEA, props),
        BlockBehaviour.Properties.of().strength(0.3f).sound(BlockSoundSets.GLASS).noOcclusion()
    );

    public static final Block STRAWBERRY_CAKE_BLOCK = register(
        "strawberry_cake_block",
        props -> new CafeTreatBlock(CafeTreatBlock.TreatType.STRAWBERRY_CAKE, props),
        BlockBehaviour.Properties.of().strength(0.5f).sound(BlockSoundSets.WOOL).noOcclusion()
    );

    public static final Block MACARON_BOX_BLOCK = register(
        "macaron_box_block",
        props -> new CafeTreatBlock(CafeTreatBlock.TreatType.MACARON_BOX, props),
        BlockBehaviour.Properties.of().strength(0.4f).sound(BlockSoundSets.WOOD).noOcclusion()
    );

    public static final Block MATCHA_LATTE_BLOCK = register(
        "matcha_latte_block",
        props -> new CafeTreatBlock.Drink(CafeTreatBlock.TreatType.MATCHA_LATTE, props),
        BlockBehaviour.Properties.of().strength(0.3f).sound(BlockSoundSets.GLASS).noOcclusion()
    );

    public static final Block PASTEL_WAYSTONE = register(
        "pastel_waystone",
        PastelWaystoneBlock::new,
        BlockBehaviour.Properties.of().strength(1.5f).sound(BlockSoundSets.STONE)
            .noOcclusion().lightLevel(state -> 11)
    );

    public static final Block FIREFLY_JAR = register(
        "firefly_jar",
        FireflyJarBlock::new,
        BlockBehaviour.Properties.of().strength(0.4f).sound(BlockSoundSets.LANTERN)
            .noOcclusion().lightLevel(state -> 14)
    );

    public static final Block VANITY_MIRROR = register(
        "vanity_mirror",
        VanityMirrorBlock::new,
        BlockBehaviour.Properties.of().strength(1.0f).sound(BlockSoundSets.WOOD).noOcclusion()
    );

    private ModBlocks() {
    }

    private static Block register(
        String name,
        Function<BlockBehaviour.Properties, Block> factory,
        BlockBehaviour.Properties properties
    ) {
        Identifier id = Identifier.fromNamespaceAndPath(PastelPetalMod.MOD_ID, name);
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id);
        Block block = factory.apply(properties.setId(key));
        return Registry.register(BuiltInRegistries.BLOCK, key, block);
    }

    public static void register() {
        PastelPetalMod.LOGGER.debug("Registered PastelPetal blocks.");
    }
}
