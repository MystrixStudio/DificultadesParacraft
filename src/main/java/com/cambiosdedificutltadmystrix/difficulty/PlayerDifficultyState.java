package com.cambiosdedificutltadmystrix.difficulty;

public final class PlayerDifficultyState {
    /**
     * Toxic-water MAX-health loss expressed in health points.
     * 1 point = half a heart, 2 points = one full heart.
     * Kept in JSON as the authoritative persistence source; the attribute modifier itself
     * is transient and is reconstructed when the player joins/respawns.
     */
    public int lostHealthPoints = 0;
    public boolean zombified = false;

    /** Estado persistente del evento manual de Infección de una sola aplicación. */
    public boolean infectionEventActive = false;
    /** Deadline absoluto en ticks de gameTime del Overworld. 0 cuando no hay evento. */
    public long infectionEventDeadlineGameTime = 0L;

    public int sanitizedLostHealthPoints() {
        // Half-heart precision is intentional. Keep only a safe non-negative bounded value.
        return Math.max(0, Math.min(2046, lostHealthPoints));
    }
}
