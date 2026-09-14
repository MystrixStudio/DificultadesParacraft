package com.cambiosdedificutltadmystrix.difficulty;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;

/**
 * Server-authoritative toxic-water rules.
 */
public final class ToxicWaterLogic {
    private ToxicWaterLogic() {
    }

    public static boolean isTouchingWater(ServerPlayer player) {
        if (WaterHazardProtection.isProtectedFromWaterHazards(player)) {
            return false;
        }

        if (player.isInWater() || player.isInWaterOrBubble() || player.isUnderWater()) {
            return true;
        }

        BlockPos feet = player.blockPosition();
        BlockPos body = BlockPos.containing(
                player.getX(),
                player.getY() + player.getBbHeight() * 0.5D,
                player.getZ()
        );
        BlockPos eyes = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());

        return player.serverLevel().getFluidState(feet).is(FluidTags.WATER)
                || player.serverLevel().getFluidState(body).is(FluidTags.WATER)
                || player.serverLevel().getFluidState(eyes).is(FluidTags.WATER);
    }

    /**
     * One toxic-water pulse:
     *  1) permanently removes exactly half a heart (1 HP) from MAX health;
     *  2) does NOT call hurt(), so there is no single burst hit, knockback or damage cooldown;
     *  3) the default cadence is one pulse every 2 seconds while actual water contact continues;
     *  4) MAX health can never be reduced below one remaining heart.
     */
    public static void applyPulse(ServerPlayer player) {
        if (WaterHazardProtection.isProtectedFromWaterHazards(player)) {
            return;
        }

        HealthPenalty.removeHalfHeart(player);
    }
}
