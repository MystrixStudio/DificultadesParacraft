package com.cambiosdedificutltadmystrix.difficulty;

/**
 * Narrow execution context for intentional Fuego eterno extinguish sources.
 *
 * <p>Normal water, rain and bubble columns are still blocked by the Entity mixin.
 * Vanilla water cauldrons and splash water potions enter this context while they
 * execute their own extinguish path, so their clearFire call is deliberately
 * allowed even when the entity is also wet/rained-on.</p>
 */
public final class EternalFireExtinguishContext {
    private static final ThreadLocal<Integer> DEPTH = ThreadLocal.withInitial(() -> 0);

    private EternalFireExtinguishContext() {
    }

    public static void beginIntentionalExtinguish() {
        DEPTH.set(DEPTH.get() + 1);
    }

    public static void endIntentionalExtinguish() {
        int next = DEPTH.get() - 1;
        if (next <= 0) {
            DEPTH.remove();
        } else {
            DEPTH.set(next);
        }
    }

    public static boolean isIntentionalExtinguish() {
        return DEPTH.get() > 0;
    }
}
