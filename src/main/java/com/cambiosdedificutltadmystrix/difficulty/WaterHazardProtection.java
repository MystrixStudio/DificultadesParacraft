package com.cambiosdedificutltadmystrix.difficulty;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/**
 * Cross-mod immunity for water hazards while the player is riding a protected water vehicle.
 *
 * No direct dependency on BossMystrix or boat classes is required: vehicle entity types are
 * resolved by registry id, so Dificultades Mystrix remains independent and can also recognize
 * modded boats/rafts that follow conventional entity ids.
 */
public final class WaterHazardProtection {
    private static final ResourceLocation BOSSMYSTRIX_SUBMARINE =
            ResourceLocation.fromNamespaceAndPath("bossmystrix", "submarine");

    private WaterHazardProtection() {
    }

    /**
     * True while the entity is riding a vehicle that should isolate the rider from water hazards.
     *
     * Protected:
     * - bossmystrix:submarine
     * - vanilla boat/chest_boat
     * - modded boat/raft ids such as *_boat, *_chest_boat, *_raft, *_chest_raft
     *
     * We inspect a short vehicle chain so nested passenger setups remain safe without an
     * unbounded traversal.
     */
    public static boolean isProtectedFromWaterHazards(Entity entity) {
        if (entity == null) return false;

        Entity vehicle = entity.getVehicle();
        int depth = 0;
        while (vehicle != null && depth++ < 4) {
            ResourceLocation typeId = BuiltInRegistries.ENTITY_TYPE.getKey(vehicle.getType());
            if (isProtectedWaterVehicleId(typeId)) {
                return true;
            }
            vehicle = vehicle.getVehicle();
        }
        return false;
    }

    /** Backwards-compatible helper retained for existing call sites/tests. */
    public static boolean isInsideProtectedSubmarine(Entity entity) {
        if (entity == null) return false;

        Entity vehicle = entity.getVehicle();
        int depth = 0;
        while (vehicle != null && depth++ < 4) {
            ResourceLocation typeId = BuiltInRegistries.ENTITY_TYPE.getKey(vehicle.getType());
            if (BOSSMYSTRIX_SUBMARINE.equals(typeId)) {
                return true;
            }
            vehicle = vehicle.getVehicle();
        }
        return false;
    }

    /** True when the rider is inside a vanilla or conventional modded boat/raft entity. */
    public static boolean isInsideProtectedBoat(Entity entity) {
        if (entity == null) return false;

        Entity vehicle = entity.getVehicle();
        int depth = 0;
        while (vehicle != null && depth++ < 4) {
            ResourceLocation typeId = BuiltInRegistries.ENTITY_TYPE.getKey(vehicle.getType());
            if (isBoatOrRaftId(typeId)) {
                return true;
            }
            vehicle = vehicle.getVehicle();
        }
        return false;
    }

    private static boolean isProtectedWaterVehicleId(ResourceLocation id) {
        return BOSSMYSTRIX_SUBMARINE.equals(id) || isBoatOrRaftId(id);
    }

    private static boolean isBoatOrRaftId(ResourceLocation id) {
        if (id == null) return false;
        String path = id.getPath();

        // Vanilla family ids.
        if ("boat".equals(path) || "chest_boat".equals(path)
                || "raft".equals(path) || "chest_raft".equals(path)) {
            return true;
        }

        // Compatibility with mods that register one entity type per wood/vehicle variant.
        return path.endsWith("_boat")
                || path.endsWith("_chest_boat")
                || path.endsWith("_raft")
                || path.endsWith("_chest_raft");
    }
}
