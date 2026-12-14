package ca.defnotean.pastelpetal;

import ca.defnotean.pastelpetal.block.ModBlocks;
import ca.defnotean.pastelpetal.command.CozyCommand;
import ca.defnotean.pastelpetal.entity.ModEntities;
import ca.defnotean.pastelpetal.gameplay.BestieSocialSystem;
import ca.defnotean.pastelpetal.gameplay.CozyGachaSystem;
import ca.defnotean.pastelpetal.gameplay.CozyHomeSystem;
import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.gameplay.CozyWorldEventManager;
import ca.defnotean.pastelpetal.gameplay.ModAttachments;
import ca.defnotean.pastelpetal.item.ModCreativeTab;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.magic.AuraManager;
import ca.defnotean.pastelpetal.magic.CozyPlayerEffects;
import ca.defnotean.pastelpetal.network.ModNetworking;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PastelPetalMod implements ModInitializer {
    public static final String MOD_ID = "pastelpetal";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ca.defnotean.pastelpetal.journal.PetalSounds.register();
        ModAttachments.register();
        ModNetworking.register();
        ca.defnotean.pastelpetal.journal.JournalPackets.register();
        ModBlocks.register();
        ModEntities.register();
        ModItems.register();
        ca.defnotean.pastelpetal.studio.Workshop.register();
        ca.defnotean.pastelpetal.cafe.Recipes.register();
        ca.defnotean.pastelpetal.cafe.Cookbook.register();
        ca.defnotean.pastelpetal.cafe.Cafe.register();
        ca.defnotean.pastelpetal.cafe.Picnic.register();
        ca.defnotean.pastelpetal.photo.Prints.register();
        ca.defnotean.pastelpetal.studio.Cinema.register();
        ca.defnotean.pastelpetal.studio.MusicBox.register();
        ca.defnotean.pastelpetal.journal.Comfort.register();
        ca.defnotean.pastelpetal.season.FestivalGames.register();
        ca.defnotean.pastelpetal.season.Almanac.register();
        ca.defnotean.pastelpetal.season.Marigold.register();
        ca.defnotean.pastelpetal.collection.Plushies.register();
        ca.defnotean.pastelpetal.collection.Blueprints.register();
        ca.defnotean.pastelpetal.nature.FieldGuide.register();
        ca.defnotean.pastelpetal.nature.Garden.register();
        ca.defnotean.pastelpetal.nature.Perfumery.register();
        ca.defnotean.pastelpetal.collection.CardBook.register();
        ca.defnotean.pastelpetal.petalborn.OriginItems.register();
        ModCreativeTab.register();
        AuraManager.register();
        CozyPlayerEffects.register();
        CozyProfileManager.register();
        ca.defnotean.pastelpetal.social.Social.register();
        ca.defnotean.pastelpetal.entity.PetJournal.register();
        ca.defnotean.pastelpetal.fashion.Salon.register();
        ca.defnotean.pastelpetal.petalborn.Petalborn.register();
        CozyGachaSystem.register();
        CozyWorldEventManager.register();
        CozyHomeSystem.register();
        BestieSocialSystem.register();
        CozyCommand.register();
        LOGGER.info("PastelPetal initialized with cozy decor, café treats, sparkle magic, and companions!");
    }
}
