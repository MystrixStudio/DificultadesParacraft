package com.cambiosdedificutltadmystrix.item;

/**
 * Legacy compatibility class. New code should use {@link InfectionVaccineItem}.
 */
@Deprecated
public final class ZombiePillItem extends InfectionVaccineItem {
    public ZombiePillItem(Properties properties) {
        super(properties);
    }
}
