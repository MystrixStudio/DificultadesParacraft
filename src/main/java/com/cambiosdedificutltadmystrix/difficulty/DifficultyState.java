package com.cambiosdedificutltadmystrix.difficulty;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class DifficultyState {
    public int schemaVersion = 11;
    /**
     * Single source of truth for zombification duration.
     * Infection, respawn, totem recovery and the infection vaccine all reset to this exact value.
     */
    public int zombificationMinutes = 30;
    public int toxicWaterIntervalSeconds = 2;
    /** Runtime access gate. True preserves vanilla behavior for existing worlds. */
    public boolean netherEnabled = true;
    public Map<String, Boolean> active = new LinkedHashMap<>();
    public Map<String, PlayerDifficultyState> players = new LinkedHashMap<>();

    public DifficultyState() {
        ensureDefaults();
    }

    public void ensureDefaults() {
        // v3: Agua Tóxica cadence changed from the old 10 s prototype to 1 s.
        if (schemaVersion < 3) {
            toxicWaterIntervalSeconds = 1;
        }

        // v7: toxic water was softened to gradual permanent erosion: half a heart every 2 s
        // instead of a full-heart MAX-health loss plus a direct damage hit. Existing worlds
        // are migrated to the new 2-second cadence so the fix takes effect immediately.
        if (schemaVersion < 7) {
            toxicWaterIntervalSeconds = 2;
        }

        // v8: Nether access defaults to vanilla-enabled for worlds created before this setting existed.
        if (schemaVersion < 8) {
            netherEnabled = true;
        }

        // v4: toxic max-health modifiers became transient; JSON is authoritative.
        // v5: removed the independent 50-minute pill timer. The vaccine now always resets
        //     to zombificationMinutes, exactly as configured by the operator.
        // v6: public difficulty id renamed from "zombificacion" to "infeccion".
        //     Preserve old worlds by migrating the stored activation bit once.
        // v7: Agua tóxica now removes 0.5 heart per pulse and defaults to 2-second pulses.
        // v8: Corazón Dorado restores all toxic-water max-health loss at once;
        //     adds aldeanos_fertiles and a persistent runtime Nether access gate.
        // v9: Added marchitamiento_overworld.
        // v10: The rule is inverted and renamed to marchitamiento_nether: Wither I applies
        //      only in the Nether and is removed immediately when the player returns to Overworld/other dimensions.
        // v11: restores the persistent one-shot Infection event state from the 1.4.4 branch.
        if (active == null) active = new LinkedHashMap<>();
        // Migrate the legacy key even if a manually edited/partial state file already reports
        // schema 6. Never let an old activation bit silently turn Infección off.
        Boolean legacyInfection = active.remove("zombificacion");
        if (legacyInfection != null && !active.containsKey("infeccion")) {
            active.put("infeccion", legacyInfection);
        }

        // v10 migration: keep the activation state of the old Overworld rule, but move it
        // to the new canonical Nether key. This is intentionally done even if schemaVersion
        // was manually edited so old worlds/scripts cannot silently lose the setting.
        Boolean legacyOverworldWither = active.remove("marchitamiento_overworld");
        if (legacyOverworldWither != null && !active.containsKey("marchitamiento_nether")) {
            active.put("marchitamiento_nether", legacyOverworldWither);
        }

        schemaVersion = 11;
        for (Difficulty difficulty : Difficulty.values()) {
            active.putIfAbsent(difficulty.id(), false);
        }

        zombificationMinutes = Math.max(1, Math.min(1440, zombificationMinutes));
        toxicWaterIntervalSeconds = Math.max(1, Math.min(3600, toxicWaterIntervalSeconds));

        if (players == null) players = new LinkedHashMap<>();
        players.values().removeIf(value -> value == null);
        for (PlayerDifficultyState player : players.values()) {
            player.lostHealthPoints = player.sanitizedLostHealthPoints();
            if (!player.infectionEventActive || player.infectionEventDeadlineGameTime <= 0L) {
                player.infectionEventActive = false;
                player.infectionEventDeadlineGameTime = 0L;
            }
        }
    }

    public boolean isActive(Difficulty difficulty) {
        return Boolean.TRUE.equals(active.get(difficulty.id()));
    }

    public void setActive(Difficulty difficulty, boolean enabled) {
        active.put(difficulty.id(), enabled);
    }

    public PlayerDifficultyState player(UUID uuid) {
        return players.computeIfAbsent(uuid.toString(), ignored -> new PlayerDifficultyState());
    }
}
