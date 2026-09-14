package com.cambiosdedificutltadmystrix.difficulty;

import com.cambiosdedificutltadmystrix.effect.ModEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;

public final class ZombificationLogic {
    private static final int TICKS_PER_MINUTE = 20 * 60;

    private ZombificationLogic() {
    }

    public static void infect(ServerPlayer player) {
        if (!DifficultyManager.isActive(Difficulty.ZOMBIFICATION)) return;
        PlayerDifficultyState state = DifficultyManager.playerState(player);
        // Do NOT silently recreate a missing effect for an already-infected player.
        // Otherwise milk + reconnect would become a free full timer reset.
        if (state.zombified) return;
        state.zombified = true;
        DifficultyManager.markDirty();
        applyFreshTimer(player);
    }

    public static void applyFreshTimer(ServerPlayer player) {
        int ticks = safeMinutesToTicks(DifficultyManager.state().zombificationMinutes);
        player.addEffect(new MobEffectInstance(ModEffects.ZOMBIFICATION_HOLDER, ticks, 0, false, true, true));
    }

    /**
     * La vacuna NO acumula tiempo. Resetea el contador exactamente al mismo tiempo global
     * de infección configurado por el operador, independientemente del tiempo restante.
     */
    public static boolean resetWithVaccine(ServerPlayer player) {
        if (!DifficultyManager.isActive(Difficulty.ZOMBIFICATION)) return false;
        PlayerDifficultyState state = DifficultyManager.playerState(player);
        if (!state.zombified) return false;

        int duration = safeMinutesToTicks(DifficultyManager.state().zombificationMinutes);
        player.removeEffect(ModEffects.ZOMBIFICATION_HOLDER);
        player.addEffect(new MobEffectInstance(ModEffects.ZOMBIFICATION_HOLDER, duration, 0, false, true, true));
        return true;
    }

    /** Legacy source compatibility for older project code. */
    @Deprecated
    public static boolean resetWithPill(ServerPlayer player) {
        return resetWithVaccine(player);
    }

    private static int safeMinutesToTicks(int minutes) {
        return Math.max(TICKS_PER_MINUTE, Math.min(1440, minutes) * TICKS_PER_MINUTE);
    }
}
