import com.cambiosdedificutltadmystrix.difficulty.*;
import java.util.UUID;

public final class StateAudit {
    public static void main(String[] args) {
        DifficultyState s = new DifficultyState();
        if (Difficulty.values().length != 12) throw new AssertionError("difficulty count");
        for (Difficulty d : Difficulty.values()) if (s.isActive(d)) throw new AssertionError("default active " + d);
        if (s.zombificationMinutes != 30 || s.toxicWaterIntervalSeconds != 1) throw new AssertionError("defaults");

        s.zombificationMinutes = -9;
        s.toxicWaterIntervalSeconds = 0;
        s.active = null;
        s.ensureDefaults();
        if (s.zombificationMinutes != 1) throw new AssertionError("zombi min clamp");
        if (s.toxicWaterIntervalSeconds != 1) throw new AssertionError("toxic clamp");
        if (s.active.size() != 12) throw new AssertionError("active repair");
        if (s.schemaVersion != 5) throw new AssertionError("schema migration");

        s.zombificationMinutes = 9000;
        s.ensureDefaults();
        if (s.zombificationMinutes != 1440) throw new AssertionError("zombi max clamp");

        UUID u = UUID.randomUUID();
        PlayerDifficultyState p = s.player(u);
        p.lostHealthPoints = 19;
        if (p.sanitizedLostHealthPoints() != 18) throw new AssertionError("heart even clamp");
        p.lostHealthPoints = 9999;
        if (p.sanitizedLostHealthPoints() != 2046) throw new AssertionError("heart upper clamp");
        p.lostHealthPoints = -2;
        if (p.sanitizedLostHealthPoints() != 0) throw new AssertionError("heart lower clamp");
        if (s.player(u) != p) throw new AssertionError("uuid persistence map");

        System.out.println("PASS StateAudit: defaults, schema v5, clamps, UUID state, 12 difficulties");
    }
}
