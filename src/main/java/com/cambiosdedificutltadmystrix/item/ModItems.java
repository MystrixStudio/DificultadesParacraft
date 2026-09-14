package com.cambiosdedificutltadmystrix.item;

import com.cambiosdedificutltadmystrix.CambiosDificultadMystrix;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public final class ModItems {
    private static final FoodProperties QUICK_CONSUMABLE = new FoodProperties.Builder()
            .nutrition(0)
            .saturationModifier(0.0F)
            .alwaysEdible()
            .build();

    public static final Item GOLDEN_HEART = Registry.register(
            BuiltInRegistries.ITEM,
            CambiosDificultadMystrix.id("corazon_dorado"),
            new GoldenHeartItem(new Item.Properties().stacksTo(16).food(QUICK_CONSUMABLE))
    );

    /** Public infection item from 1.4.1 onward. */
    public static final Item INFECTION_VACCINE = Registry.register(
            BuiltInRegistries.ITEM,
            CambiosDificultadMystrix.id("vacuna_infeccion"),
            new InfectionVaccineItem(new Item.Properties().stacksTo(16).food(QUICK_CONSUMABLE))
    );

    /**
     * Legacy registry id retained so existing worlds/inventories do not lose the old item.
     * It behaves and renders exactly like the new vaccine, but is hidden from the creative tab.
     */
    @Deprecated
    public static final Item ZOMBIE_PILL = Registry.register(
            BuiltInRegistries.ITEM,
            CambiosDificultadMystrix.id("pildora_zombie"),
            new ZombiePillItem(new Item.Properties().stacksTo(16).food(QUICK_CONSUMABLE))
    );

    private ModItems() {
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(entries -> {
            entries.accept(GOLDEN_HEART);
            entries.accept(INFECTION_VACCINE);
        });
    }
}
