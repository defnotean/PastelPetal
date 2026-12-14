package ca.defnotean.pastelpetal.item;

import ca.defnotean.pastelpetal.PastelPetalMod;
import ca.defnotean.pastelpetal.cafe.Recipes;
import ca.defnotean.pastelpetal.nature.Garden;
import ca.defnotean.pastelpetal.nature.Perfumery;
import ca.defnotean.pastelpetal.collection.CardBook;
import ca.defnotean.pastelpetal.collection.Blueprints;
import ca.defnotean.pastelpetal.studio.MusicBox;
import ca.defnotean.pastelpetal.studio.Workshop;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeTab {
    public static final ResourceKey<CreativeModeTab> COZY_TAB_KEY = ResourceKey.create(
        Registries.CREATIVE_MODE_TAB,
        Identifier.fromNamespaceAndPath(PastelPetalMod.MOD_ID, "cozy")
    );

    public static final CreativeModeTab COZY_TAB = Registry.register(
        BuiltInRegistries.CREATIVE_MODE_TAB,
        COZY_TAB_KEY,
        FabricCreativeModeTab.builder()
            .icon(() -> new ItemStack(ModItems.SPARKLE_WAND))
            .title(Component.translatable("itemGroup.pastelpetal.cozy"))
            .displayItems((params, output) -> {
                // Magic & Cozy Tools
                output.accept(ModItems.SPARKLE_WAND);
                output.accept(ModItems.FRIENDSHIP_BRACELET);
                output.accept(ModItems.WAYSTONE_CHARM);
                output.accept(ModItems.SPARKLE_CHARM);
                output.accept(ModItems.SAKURA_PARASOL);
                output.accept(ca.defnotean.pastelpetal.photo.Prints.CAMERA);
                output.accept(MusicBox.SCORE);
                output.accept(Blueprints.SHEET);
                output.accept(ca.defnotean.pastelpetal.nature.ButterflyNet.NET);
                output.accept(Garden.BOX);
                for(var f:Garden.all())if(f.seasonal())output.accept(f.item());

                // Wearables & Plushie Backpacks
                output.accept(ModItems.CAT_EARS);
                output.accept(ModItems.BUNNY_EARS);
                output.accept(ModItems.FLOWER_CROWN);
                output.accept(ModItems.RIBBON_BOW);
                output.accept(ModItems.PASTEL_BERET);
                output.accept(ModItems.HEART_SUNGLASSES);
                output.accept(ModItems.STAR_HALO);
                output.accept(ModItems.FAIRY_WINGS);
                output.accept(ModItems.BUNNY_BACKPACK);
                output.accept(ModItems.FOX_BACKPACK);
                output.accept(ModItems.BEAR_BACKPACK);
                output.accept(ModItems.MOOSE_BACKPACK);

                // Cafe Treats & Foods
                output.accept(ModItems.BOBA_TEA);
                output.accept(ModItems.STRAWBERRY_CAKE);
                output.accept(ModItems.MACARON_BOX);
                output.accept(ModItems.MATCHA_LATTE);
                output.accept(ModItems.STRAWBERRY);
                output.accept(ModItems.STAR_COOKIE);
                for (var food : Recipes.items()) {
                    if(food==Recipes.DRINK)output.accept(new Recipes.Design(true).create(""));
                    else if(food==Recipes.CAKE)output.accept(new Recipes.Design(false).create(""));
                    else if(food==Recipes.BOX)output.accept(Recipes.wrap(new ItemStack(ModItems.STAR_COOKIE),"A star for you"));
                    else output.accept(food);
                }

                // Furniture & Decor
                output.accept(ModItems.PASTEL_SOFA);
                output.accept(ModItems.PASTEL_CHAIR);
                output.accept(ModItems.CAFE_TABLE);
                output.accept(ModItems.BUNNY_PLUSHIE);
                output.accept(ModItems.BEAR_PLUSHIE);
                output.accept(ModItems.CAT_PLUSHIE);
                for (var toy:ca.defnotean.pastelpetal.collection.Plushies.all())if(!toy.classic())output.accept(toy.item());
                output.accept(ModItems.FAIRY_LIGHTS);
                output.accept(ModItems.FLOWER_BOX);
                output.accept(ModItems.PICNIC_BLANKET);
                output.accept(ModItems.PASTEL_CURTAIN);
                output.accept(ModItems.PASTEL_WAYSTONE);
                output.accept(ModItems.FIREFLY_JAR);
                output.accept(ModItems.VANITY_MIRROR);
                for (var design : Workshop.all()) output.accept(design.item());

                for (var keepsake : ca.defnotean.pastelpetal.petalborn.OriginItems.all()) output.accept(keepsake);

                // Spawn Eggs
                output.accept(ModItems.PASTEL_BUNNY_SPAWN_EGG);
                output.accept(ModItems.CORGI_PUP_SPAWN_EGG);
                output.accept(ModItems.SAKURA_KITTY_SPAWN_EGG);
                output.accept(ModItems.STAR_FAIRY_SPAWN_EGG);
                output.accept(ModItems.PEACH_FOX_SPAWN_EGG);
                output.accept(ModItems.MOCHI_MOOSE_SPAWN_EGG);
            })
            .build()
    );

    public static final CreativeModeTab KEEPSAKES=Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB,
        ResourceKey.create(Registries.CREATIVE_MODE_TAB,Workshop.id("keepsakes")),
        FabricCreativeModeTab.builder().icon(()->CardBook.cards().getFirst().print())
            .title(Component.translatable("itemGroup.pastelpetal.keepsakes"))
            .displayItems((params,output)->{
                output.accept(new MusicBox.Song("First Rain","CEG-cBAG-EFD-C--","PastelPetal").sheet());
                output.accept(new MusicBox.Song("Tea for Two","GG-AEG-CD-C-E-G-","PastelPetal").sheet());
                output.accept(Garden.create(Garden.all().subList(0,3)));
                for(var f:Garden.all())output.accept(Garden.create(java.util.List.of(f)));
                for(int i=0;i<Perfumery.COUNT;i++)output.accept(Perfumery.bottle(i));
                for(var card:CardBook.cards())output.accept(card.print());
                for(var piece:Workshop.all())output.accept(Blueprints.sheet(piece));
            }).build());

    private ModCreativeTab() {
    }

    public static void register() {
        PastelPetalMod.LOGGER.info("Registered PastelPetal creative tabs.");
    }
}
