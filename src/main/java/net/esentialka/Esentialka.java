package net.esentialka;

import net.esentialka.item.ModItems;
import net.esentialka.item.SphereEffects;
import net.esentialka.update.AutoUpdater;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Esentialka implements ModInitializer {
    public static final String MOD_ID = "esentialka";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModItems.initialize();
        SphereEffects.initialize();
        AutoUpdater.initialize();
        LOGGER.info("Esentialka initialized.");
    }
}
