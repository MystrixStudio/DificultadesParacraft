package com.cambiosdedificutltadmystrix.difficulty;

import com.cambiosdedificutltadmystrix.CambiosDificultadMystrix;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class HealthPenalty {
    private static final ResourceLocation PENALTY_ID = CambiosDificultadMystrix.id("toxic_water_health_penalty");
    private static final double MIN_MAX_HEALTH = 2.0D; // one heart remains as the absolute floor

    private HealthPenalty() {
    }

    /** Rebuilds the server-authoritative toxic-water health penalty from JSON state. */
    public static void apply(ServerPlayer player, PlayerDifficultyState playerState) {
        AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) return;

        int storedLoss = playerState.sanitizedLostHealthPoints();
        playerState.lostHealthPoints = storedLoss;

        // Remove both the old permanent implementation and our current transient copy.
        // JSON is the single persistence source, preventing a stale duplicate modifier in player NBT.
        maxHealth.removeModifier(PENALTY_ID);

        double unpenalizedMax = maxHealth.getValue();
        int effectiveLoss = Math.min(storedLoss, maxRemovablePoints(unpenalizedMax));
        if (effectiveLoss > 0) {
            maxHealth.addOrUpdateTransientModifier(new AttributeModifier(
                    PENALTY_ID,
                    -effectiveLoss,
                    AttributeModifier.Operation.ADD_VALUE
            ));
        }

        // Clamp silently instead of using hurt(): no knockback, red-hit flash, invulnerability frames,
        // armor interaction or burst damage. At full health this appears as exactly half a heart lost.
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    /** Removes exactly half a MAX-health heart (1 HP), down to a minimum of one remaining heart. */
    public static boolean removeHalfHeart(ServerPlayer player) {
        PlayerDifficultyState state = DifficultyManager.playerState(player);
        AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) return false;

        int storedLoss = state.sanitizedLostHealthPoints();

        // Read MAX_HEALTH without our own penalty so this also works with modded extra hearts.
        maxHealth.removeModifier(PENALTY_ID);
        double unpenalizedMax = maxHealth.getValue();
        int maxLossNow = maxRemovablePoints(unpenalizedMax);

        if (storedLoss >= maxLossNow) {
            apply(player, state);
            return false;
        }

        state.lostHealthPoints = Math.min(2046, storedLoss + 1);
        apply(player, state);
        DifficultyManager.markDirty();
        return true;
    }

    /**
     * Legacy method retained for binary/source compatibility with older internal calls.
     * The toxic-water mechanic is intentionally half-heart based now.
     */
    @Deprecated
    public static boolean removeHeart(ServerPlayer player) {
        return removeHalfHeart(player);
    }

    /**
     * Restores ALL MAX-health points removed by toxic water with one Golden Heart.
     * Only the health that was actually removed by this mechanic is healed back; unrelated
     * combat/environmental damage is intentionally not turned into a full heal.
     */
    public static boolean restoreAll(ServerPlayer player) {
        PlayerDifficultyState state = DifficultyManager.playerState(player);
        int storedLoss = state.sanitizedLostHealthPoints();
        if (storedLoss <= 0) return false;

        float healthBefore = player.getHealth();
        float maxBefore = player.getMaxHealth();

        state.lostHealthPoints = 0;
        apply(player, state);

        // Restore the same amount of current HP that became available again, without
        // healing unrelated damage beyond that recovered toxic-water capacity.
        float restoredCapacity = Math.max(0.0F, player.getMaxHealth() - maxBefore);
        player.setHealth(Math.min(player.getMaxHealth(), healthBefore + restoredCapacity));

        DifficultyManager.markDirty();
        // Persist immediately so a restart/crash cannot consume the item while restoring
        // the old penalty from an unsaved JSON snapshot.
        DifficultyManager.saveNow();
        return true;
    }

    /** Legacy internal API: since v1.4.4 one call restores the full toxic-water penalty. */
    @Deprecated
    public static boolean restoreHeart(ServerPlayer player) {
        return restoreAll(player);
    }

    private static int maxRemovablePoints(double unpenalizedMax) {
        // Preserve one full heart, but allow half-heart precision for every removable step.
        return (int) Math.floor(Math.max(0.0D, unpenalizedMax - MIN_MAX_HEALTH));
    }
}
