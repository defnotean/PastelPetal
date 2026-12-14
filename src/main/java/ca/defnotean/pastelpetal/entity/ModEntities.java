package ca.defnotean.pastelpetal.entity;

import ca.defnotean.pastelpetal.PastelPetalMod;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.biome.Biomes;

/**
 * Registers all PastelPetal entities, default attributes, and cozy overworld biome spawns.
 */
public final class ModEntities {
    public static final EntityType<SeatEntity> SEAT = register(
        "seat",
        EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC)
            .sized(0.1f, 0.1f)
            .noSummon()
            .noLootTable()
    );

    public static final EntityType<PastelBunnyEntity> PASTEL_BUNNY = register(
        "pastel_bunny",
        ModEntities.<PastelBunnyEntity>companion(PastelBunnyEntity::new)
            .sized(0.55f, 0.65f)
            .eyeHeight(0.45f)
    );

    public static final EntityType<CorgiPupEntity> CORGI_PUP = register(
        "corgi_pup",
        ModEntities.<CorgiPupEntity>companion(CorgiPupEntity::new)
            .sized(0.65f, 0.7f)
            .eyeHeight(0.5f)
    );

    public static final EntityType<SakuraKittyEntity> SAKURA_KITTY = register(
        "sakura_kitty",
        ModEntities.<SakuraKittyEntity>companion(SakuraKittyEntity::new)
            .sized(0.55f, 0.6f)
            .eyeHeight(0.45f)
    );

    public static final EntityType<StarFairyEntity> STAR_FAIRY = register(
        "star_fairy",
        ModEntities.<StarFairyEntity>companion(StarFairyEntity::new)
            .sized(0.45f, 0.7f)
            .eyeHeight(0.5f)
    );

    public static final EntityType<PeachFoxEntity> PEACH_FOX = register(
        "peach_fox",
        ModEntities.<PeachFoxEntity>companion(PeachFoxEntity::new)
            .sized(0.6f, 0.65f)
            .eyeHeight(0.45f)
    );

    public static final EntityType<MochiMooseEntity> MOCHI_MOOSE = register(
        "mochi_moose",
        ModEntities.<MochiMooseEntity>companion(MochiMooseEntity::new)
            .sized(0.85f, 1.05f)
            .eyeHeight(0.82f)
    );

    private ModEntities() {
    }

    private static <T extends AbstractPastelPetEntity> EntityType.Builder<T> companion(EntityType.EntityFactory<T> factory) {
        return FabricEntityType.Builder.createMob(factory, MobCategory.CREATURE, mob -> mob.spawnPlacement(
            SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, AbstractPastelPetEntity::wildSpawn));
    }

    public static void register() {
        PastelPetalMod.LOGGER.info("Registering PastelPetal entities...");

        FabricDefaultAttributeRegistry.register(PASTEL_BUNNY, PastelBunnyEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(CORGI_PUP, CorgiPupEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(SAKURA_KITTY, SakuraKittyEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(STAR_FAIRY, StarFairyEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(PEACH_FOX, PeachFoxEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(MOCHI_MOOSE, MochiMooseEntity.createAttributes());

        Predicate<BiomeSelectionContext> cozyBiomes = BiomeSelectors.includeByKey(
            Biomes.CHERRY_GROVE,
            Biomes.FLOWER_FOREST,
            Biomes.MEADOW,
            Biomes.PLAINS,
            Biomes.SUNFLOWER_PLAINS
        );

        Predicate<BiomeSelectionContext> woodlandBiomes = BiomeSelectors.includeByKey(
            Biomes.TAIGA,
            Biomes.GROVE,
            Biomes.BIRCH_FOREST,
            Biomes.OLD_GROWTH_PINE_TAIGA
        );

        BiomeModifications.addSpawn(cozyBiomes, MobCategory.CREATURE, PASTEL_BUNNY, 10, 2, 4);
        BiomeModifications.addSpawn(cozyBiomes, MobCategory.CREATURE, CORGI_PUP, 8, 1, 3);
        BiomeModifications.addSpawn(cozyBiomes, MobCategory.CREATURE, SAKURA_KITTY, 8, 1, 3);
        BiomeModifications.addSpawn(cozyBiomes, MobCategory.CREATURE, STAR_FAIRY, 6, 1, 2);
        BiomeModifications.addSpawn(cozyBiomes, MobCategory.CREATURE, PEACH_FOX, 7, 1, 3);
        BiomeModifications.addSpawn(cozyBiomes, MobCategory.CREATURE, MOCHI_MOOSE, 5, 1, 2);

        BiomeModifications.addSpawn(woodlandBiomes, MobCategory.CREATURE, PEACH_FOX, 7, 1, 3);
        BiomeModifications.addSpawn(woodlandBiomes, MobCategory.CREATURE, MOCHI_MOOSE, 8, 1, 2);
    }

    private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        Identifier id = Identifier.fromNamespaceAndPath(PastelPetalMod.MOD_ID, name);
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id);
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
    }
}
