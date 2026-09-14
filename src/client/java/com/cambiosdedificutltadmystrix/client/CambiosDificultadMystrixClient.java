package com.cambiosdedificutltadmystrix.client;

import com.cambiosdedificutltadmystrix.client.network.ClientDifficultyNetworking;
import net.fabricmc.api.ClientModInitializer;

public final class CambiosDificultadMystrixClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientDifficultyNetworking.register();
    }
}
