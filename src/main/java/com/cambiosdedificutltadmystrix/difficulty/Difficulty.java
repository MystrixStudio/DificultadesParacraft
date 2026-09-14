package com.cambiosdedificutltadmystrix.difficulty;

import java.util.Arrays;
import java.util.Optional;

public enum Difficulty {
    FIRST_DECREE("primer_decreto", "Primer decreto"),
    PURIFYING_LAVA("lava_purificadora", "Lava purificadora"),
    TOXIC_WATER("agua_toxica", "Agua tóxica"),
    INFERNAL_FIRE("fuego_infernal", "Fuego infernal"),
    TOTEM_50("totem_50", "Tótem 50%"),
    RADIATION("radiacion", "Radiación"),
    SLIPPERY_LAVA("lava_resbaladiza", "Lava resbaladiza"),
    DEADLY_LAVA("lava_mortal", "Lava mortal"),
    FALL_X3("caida_x3", "Caída aumentada x3"),
    ETERNAL_FIRE("fuego_eterno", "Fuego eterno"),
    HUNGER_X2("hambre_x2", "Hambre x2"),
    ZOMBIFICATION("infeccion", "Infección", "zombificacion"),
    FERTILE_VILLAGERS("aldeanos_fertiles", "Aldeanos fértiles"),
    NETHER_WITHER("marchitamiento_nether", "Marchitamiento del Nether", "marchitamiento_overworld", "wither_nether", "whiter_nether", "wither_overworld", "whiter_overworld");

    private final String id;
    private final String displayName;
    private final String[] aliases;

    Difficulty(String id, String displayName, String... aliases) {
        this.id = id;
        this.displayName = displayName;
        this.aliases = aliases;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public boolean matchesId(String candidate) {
        if (candidate == null) return false;
        if (id.equalsIgnoreCase(candidate)) return true;
        return Arrays.stream(aliases).anyMatch(alias -> alias.equalsIgnoreCase(candidate));
    }

    public static Optional<Difficulty> byId(String id) {
        return Arrays.stream(values()).filter(value -> value.matchesId(id)).findFirst();
    }
}
