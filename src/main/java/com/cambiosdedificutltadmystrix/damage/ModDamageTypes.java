package com.cambiosdedificutltadmystrix.damage;

import com.cambiosdedificutltadmystrix.CambiosDificultadMystrix;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;

/**
 * Data-driven damage types used by difficulty mechanics that need deterministic
 * damage semantics instead of borrowing a vanilla source with unrelated rules.
 *
 * The actual DamageType entries live under data/.../damage_type. This class only
 * owns their stable keys and resolves the world registry holder at runtime.
 */
public final class ModDamageTypes {
    public static final ResourceKey<DamageType> TOXIC_WATER = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            CambiosDificultadMystrix.id("toxic_water")
    );
    public static final ResourceKey<DamageType> INFECTION = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            CambiosDificultadMystrix.id("infection")
    );

    private ModDamageTypes() {
    }

    public static DamageSource toxicWater(ServerLevel level) {
        return source(level, TOXIC_WATER);
    }

    public static DamageSource infection(ServerLevel level) {
        return source(level, INFECTION);
    }

    private static DamageSource source(ServerLevel level, ResourceKey<DamageType> key) {
        Registry<DamageType> registry = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        return new DamageSource(registry.getHolderOrThrow(key));
    }
}
