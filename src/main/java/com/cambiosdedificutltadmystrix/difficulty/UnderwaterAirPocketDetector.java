package com.cambiosdedificutltadmystrix.difficulty;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Detects artificial breathable pockets enclosed by a body of water without a
 * fixed 6-block directional probe. The scan is bounded and cached so it remains
 * safe with large player counts while still catching rooms substantially larger
 * than the old implementation.
 */
public final class UnderwaterAirPocketDetector {
    private static final int HORIZONTAL_RADIUS = 24;
    private static final int DOWN_RADIUS = 12;
    private static final int UP_RADIUS = 24;
    private static final int MAX_VISITED = 2048;
    private static final int OVERHEAD_WATER_SCAN = 48;
    private static final int WALL_PROBE_DEPTH = 6;
    private static final long CACHE_TTL_TICKS = 40L;
    private static final int CACHE_HARD_LIMIT = 4096;

    private static final Map<CacheKey, CacheEntry> CACHE = new HashMap<>();

    private UnderwaterAirPocketDetector() {
    }

    public static boolean isArtificialUnderwaterAirPocket(ServerPlayer player) {
        if (player.isUnderWater()) return false;

        ServerLevel level = player.serverLevel();
        BlockPos eye = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        if (level.getFluidState(eye).is(FluidTags.WATER) || !isBreathable(level, eye)) {
            return false;
        }

        long now = level.getGameTime();
        CacheKey key = new CacheKey(level.dimension().location().toString(), eye.asLong());
        CacheEntry cached = CACHE.get(key);
        if (cached != null && cached.expiresAtTick >= now) {
            return cached.underwater;
        }

        boolean result = compute(level, eye);
        if (CACHE.size() >= CACHE_HARD_LIMIT) {
            CACHE.clear();
        }
        CACHE.put(key, new CacheEntry(result, now + CACHE_TTL_TICKS));
        return result;
    }

    private static boolean compute(ServerLevel level, BlockPos start) {
        // Direct atmosphere access means this is ordinary breathable air, never an underwater pocket.
        if (level.canSeeSky(start)) return false;

        int minX = start.getX() - HORIZONTAL_RADIUS;
        int maxX = start.getX() + HORIZONTAL_RADIUS;
        int minY = start.getY() - DOWN_RADIUS;
        int maxY = start.getY() + UP_RADIUS;
        int minZ = start.getZ() - HORIZONTAL_RADIUS;
        int maxZ = start.getZ() + HORIZONTAL_RADIUS;

        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<Long> visited = new HashSet<>();
        Set<Long> waterBoundary = new HashSet<>();
        Set<WallProbe> wallProbes = new HashSet<>();
        queue.add(start.immutable());
        visited.add(start.asLong());

        boolean hitSearchBoundary = false;

        while (!queue.isEmpty() && visited.size() < MAX_VISITED) {
            BlockPos pos = queue.removeFirst();

            // If breathable cells can reach open sky, this pocket is connected to atmosphere.
            if (level.canSeeSky(pos)) {
                return false;
            }

            for (Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);

                if (level.getFluidState(next).is(FluidTags.WATER)) {
                    waterBoundary.add(next.asLong());
                    continue;
                }

                if (next.getX() < minX || next.getX() > maxX
                        || next.getY() < minY || next.getY() > maxY
                        || next.getZ() < minZ || next.getZ() > maxZ) {
                    hitSearchBoundary = true;
                    continue;
                }

                long packed = next.asLong();
                if (isBreathable(level, next)) {
                    if (!visited.contains(packed)) {
                        visited.add(packed);
                        queue.addLast(next.immutable());
                    }
                    continue;
                }

                // A real underwater room normally has a solid shell between its breathable
                // interior and the surrounding water. Probe a short distance through that wall
                // so ordinary 1-6 block-thick bunker walls cannot bypass Primer decreto.
                WallProbe probe = new WallProbe(packed, direction);
                if (wallProbes.add(probe)) {
                    long water = findWaterThroughWall(level, next, direction);
                    if (water != Long.MIN_VALUE) {
                        waterBoundary.add(water);
                    }
                }
            }
        }

        // Multiple distinct water boundary blocks are strong evidence that the enclosed air
        // pocket is genuinely touching a water mass, while avoiding a false positive from one
        // stray water source in a normal cave/house.
        if (waterBoundary.size() >= 2) {
            return true;
        }

        // A very large sealed room can hit our bounded scan before reaching its water walls.
        // In that case use a cheap vertical fallback. Forty-eight blocks is intentionally
        // enough for large underwater builds without classifying deep mines below an ocean.
        boolean truncated = hitSearchBoundary || visited.size() >= MAX_VISITED;
        return truncated && hasWaterAbove(level, start);
    }

    private static boolean isBreathable(ServerLevel level, BlockPos pos) {
        // No fluid cell is a breathable air-pocket cell. This prevents lava or modded fluids
        // with empty collision shapes from accidentally joining the dry flood-fill region.
        if (!level.getFluidState(pos).isEmpty()) return false;

        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return true;

        // Doors/trapdoors are common vanilla air-pocket tricks. They must count as part of
        // the breathable region even though their thin collision shape is not empty.
        if (state.getBlock() instanceof DoorBlock || state.getBlock() instanceof TrapDoorBlock) {
            return true;
        }

        // Torches, plants and other non-colliding dry blocks must not split the flood fill.
        return state.getCollisionShape(level, pos).isEmpty();
    }

    private static long findWaterThroughWall(ServerLevel level, BlockPos firstWall, Direction outward) {
        BlockPos.MutableBlockPos cursor = firstWall.mutable();
        for (int depth = 0; depth <= WALL_PROBE_DEPTH; depth++) {
            if (level.getFluidState(cursor).is(FluidTags.WATER)) {
                return cursor.asLong();
            }

            // If the wall opens into another dry breathable volume before reaching water, this
            // particular shell face is not evidence of an underwater exterior.
            if (depth > 0 && isBreathable(level, cursor)) {
                return Long.MIN_VALUE;
            }

            // Other fluids are not water evidence and should stop this directional probe.
            if (!level.getFluidState(cursor).isEmpty()) {
                return Long.MIN_VALUE;
            }
            cursor.move(outward);
        }
        return Long.MIN_VALUE;
    }

    private static boolean hasWaterAbove(ServerLevel level, BlockPos start) {
        for (int dy = 1; dy <= OVERHEAD_WATER_SCAN; dy++) {
            BlockPos pos = start.above(dy);
            if (level.getFluidState(pos).is(FluidTags.WATER)) {
                return true;
            }
            // Once this column reaches direct sky before finding water, it cannot be a sealed
            // underwater roof above the player.
            if (level.canSeeSky(pos) && level.getBlockState(pos).isAir()) {
                return false;
            }
        }
        return false;
    }

    public static void clearCache() {
        CACHE.clear();
    }

    private record WallProbe(long wallPos, Direction outward) {
    }

    private record CacheKey(String dimension, long blockPos) {
    }

    private record CacheEntry(boolean underwater, long expiresAtTick) {
    }
}
