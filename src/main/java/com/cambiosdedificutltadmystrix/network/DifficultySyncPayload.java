package com.cambiosdedificutltadmystrix.network;

import com.cambiosdedificutltadmystrix.CambiosDificultadMystrix;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record DifficultySyncPayload(
        int activeMask,
        int zombificationMinutes,
        int zombificationPillMinutes,
        int toxicWaterIntervalSeconds
) implements CustomPacketPayload {
    public static final Type<DifficultySyncPayload> TYPE =
            new Type<>(CambiosDificultadMystrix.id("difficulty_sync"));

    public static final StreamCodec<FriendlyByteBuf, DifficultySyncPayload> CODEC =
            CustomPacketPayload.codec(DifficultySyncPayload::write, DifficultySyncPayload::new);

    private DifficultySyncPayload(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(activeMask);
        buffer.writeVarInt(zombificationMinutes);
        buffer.writeVarInt(zombificationPillMinutes);
        buffer.writeVarInt(toxicWaterIntervalSeconds);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
