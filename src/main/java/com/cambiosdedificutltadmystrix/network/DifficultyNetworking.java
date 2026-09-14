package com.cambiosdedificutltadmystrix.network;

import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import com.cambiosdedificutltadmystrix.difficulty.DifficultyManager;
import com.cambiosdedificutltadmystrix.difficulty.DifficultyState;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class DifficultyNetworking {
    private DifficultyNetworking() {
    }

    public static void registerCommon() {
        // Register the same authoritative state payload for CONFIGURATION and PLAY.
        // CONFIGURATION happens before the client builds the world, so visual difficulty bits
        // are already known when initial chunks are rendered after a server restart.
        PayloadTypeRegistry.configurationS2C().register(DifficultySyncPayload.TYPE, DifficultySyncPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(DifficultySyncPayload.TYPE, DifficultySyncPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(DifficultySyncRequestPayload.TYPE, DifficultySyncRequestPayload.CODEC);

        ServerConfigurationConnectionEvents.CONFIGURE.register((handler, minecraftServer) -> {
            if (ServerConfigurationNetworking.canSend(handler, DifficultySyncPayload.TYPE)) {
                ServerConfigurationNetworking.send(handler, payload(DifficultyManager.state()));
            }
        });

        // The client sends this only after ClientPlayConnectionEvents.JOIN, i.e. when
        // the PLAY connection is ready. The Fabric handler already runs on the server thread.
        ServerPlayNetworking.registerGlobalReceiver(DifficultySyncRequestPayload.TYPE, (payload, context) ->
                send(context.player(), DifficultyManager.state())
        );
    }

    public static boolean send(ServerPlayer player, DifficultyState state) {
        if (player == null || state == null) return false;

        // Only send after the client advertised the S2C payload type.
        if (!ServerPlayNetworking.canSend(player, DifficultySyncPayload.TYPE)) {
            return false;
        }

        ServerPlayNetworking.send(player, payload(state));
        return true;
    }

    public static void broadcast(MinecraftServer server, DifficultyState state) {
        if (server == null) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            send(player, state);
        }
    }

    private static DifficultySyncPayload payload(DifficultyState state) {
        int mask = 0;
        for (Difficulty difficulty : Difficulty.values()) {
            if (state.isActive(difficulty)) {
                mask |= 1 << difficulty.ordinal();
            }
        }
        return new DifficultySyncPayload(
                mask,
                state.zombificationMinutes,
                state.zombificationMinutes, // legacy wire slot: vaccine uses the same global timer
                state.toxicWaterIntervalSeconds
        );
    }
}
