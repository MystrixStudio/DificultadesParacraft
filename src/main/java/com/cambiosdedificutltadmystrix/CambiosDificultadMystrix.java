package com.cambiosdedificutltadmystrix;

import com.cambiosdedificutltadmystrix.command.DifficultyCommands;
import com.cambiosdedificutltadmystrix.difficulty.DifficultyManager;
import com.cambiosdedificutltadmystrix.difficulty.InfectionEventManager;
import com.cambiosdedificutltadmystrix.difficulty.PlayerDifficultyTicker;
import com.cambiosdedificutltadmystrix.effect.ModEffects;
import com.cambiosdedificutltadmystrix.item.ModItems;
import com.cambiosdedificutltadmystrix.network.DifficultyNetworking;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CambiosDificultadMystrix implements ModInitializer {
    public static final String MOD_ID = "cambiosdedificutltadmystrix";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModEffects.register();
        ModItems.register();
        DifficultyNetworking.registerCommon();
        DifficultyManager.registerLifecycle();
        InfectionEventManager.register();
        PlayerDifficultyTicker.register();
        DifficultyCommands.register();
        LOGGER.info("Dificultades Mystrix cargado para Fabric 1.21.1");
    }
}
