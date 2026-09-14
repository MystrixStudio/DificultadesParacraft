package com.cambiosdedificutltadmystrix.network;

import com.cambiosdedificutltadmystrix.CambiosDificultadMystrix;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Small C2S handshake used after the client has fully entered PLAY state.
 *
 * The server still pushes state on join and when an operator changes a difficulty,
 * but this request removes the race where the first S2C packet can arrive while the
 * client world/render graph is still being created.
 */
public record DifficultySyncRequestPayload(int protocolVersion) implements CustomPacketPayload {
    public static final int CURRENT_PROTOCOL = 1;

    public static final Type<DifficultySyncRequestPayload> TYPE =
            new Type<>(CambiosDificultadMystrix.id("difficulty_sync_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DifficultySyncRequestPayload> CODEC =
            CustomPacketPayload.codec(DifficultySyncRequestPayload::write, DifficultySyncRequestPayload::new);

    private DifficultySyncRequestPayload(RegistryFriendlyByteBuf buffer) {
        this(buffer.readVarInt());
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(protocolVersion);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
