package com.cambiosdedificutltadmystrix.client.network;

import com.cambiosdedificutltadmystrix.client.ClientDifficultyState;
import com.cambiosdedificutltadmystrix.network.DifficultySyncPayload;
import com.cambiosdedificutltadmystrix.network.DifficultySyncRequestPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class ClientDifficultyNetworking {
    private ClientDifficultyNetworking() {
    }

    public static void register() {
        // Pre-world synchronization. Configuration handlers run on Netty, so schedule the
        // state mutation on the client thread. No world is required: the render mixins can read
        // the synchronized bitmask as soon as chunk rendering begins.
        ClientConfigurationNetworking.registerGlobalReceiver(DifficultySyncPayload.TYPE, (payload, context) -> {
            // The authoritative bitmask itself is only volatile primitive state, so publish it
            // immediately from Netty. This removes the race where first chunks could compile
            // with vanilla colors before the client-thread task ran.
            ClientDifficultyState.applyPreWorld(payload);

            // Renderer/cache interaction must stay on the Minecraft client thread.
            context.client().execute(ClientDifficultyState::afterPreWorldSync);
        });

        ClientPlayNetworking.registerGlobalReceiver(DifficultySyncPayload.TYPE, (payload, context) ->
                context.client().execute(() -> ClientDifficultyState.apply(payload))
        );

        // Client-driven handshake: JOIN is explicitly the stage where the play handler is
        // ready to send. This makes initial visual state deterministic instead of relying
        // solely on the ordering of server JOIN vs. client world/render initialization.
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) ->
                client.execute(() -> {
                    ClientDifficultyState.onWorldJoined();
                    if (ClientPlayNetworking.canSend(DifficultySyncRequestPayload.TYPE)) {
                        sender.sendPacket(new DifficultySyncRequestPayload(
                                DifficultySyncRequestPayload.CURRENT_PROTOCOL
                        ));
                    }
                })
        );

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                client.execute(ClientDifficultyState::reset)
        );

        ClientTickEvents.END_CLIENT_TICK.register(ClientDifficultyState::clientTick);
    }
}
