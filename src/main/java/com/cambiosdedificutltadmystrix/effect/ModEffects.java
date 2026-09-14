package com.cambiosdedificutltadmystrix.effect;

import com.cambiosdedificutltadmystrix.CambiosDificultadMystrix;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;

public final class ModEffects {
    public static final MobEffect ZOMBIFICATION = Registry.register(
            BuiltInRegistries.MOB_EFFECT,
            CambiosDificultadMystrix.id("zombificacion"),
            new ZombificationEffect()
    );
    public static final Holder<MobEffect> ZOMBIFICATION_HOLDER = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(ZOMBIFICATION);

    /** Evento manual de Infección. Mismo nombre/icono visible, estado separado del modo permanente. */
    public static final MobEffect INFECTION_EVENT = Registry.register(
            BuiltInRegistries.MOB_EFFECT,
            CambiosDificultadMystrix.id("infeccion_evento"),
            new ZombificationEffect()
    );
    public static final Holder<MobEffect> INFECTION_EVENT_HOLDER = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(INFECTION_EVENT);

    private ModEffects() {
    }

    public static void register() {
        // Fuerza la carga estática antes de que se registren paquetes/ticks.
        ZOMBIFICATION.getColor();
        INFECTION_EVENT.getColor();
    }
}
