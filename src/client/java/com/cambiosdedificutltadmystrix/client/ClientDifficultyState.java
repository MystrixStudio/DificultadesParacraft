package com.cambiosdedificutltadmystrix.client;

import com.cambiosdedificutltadmystrix.client.render.PurpleRenderSpriteCache;
import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import com.cambiosdedificutltadmystrix.network.DifficultySyncPayload;
import net.minecraft.client.Minecraft;

public final class ClientDifficultyState {
    private static volatile int activeMask;
    private static volatile int zombificationMinutes = 30;
    private static volatile int toxicWaterIntervalSeconds = 1;

    private static final int VISUAL_MASK = bit(Difficulty.TOXIC_WATER)
            | bit(Difficulty.DEADLY_LAVA)
            | bit(Difficulty.INFERNAL_FIRE)
            | bit(Difficulty.ETERNAL_FIRE);

    // Immediate pass + two bounded repair passes. There is no permanent chunk scan.
    private static final int[] DEFERRED_REFRESH_DELAYS = {2, 20};
    private static boolean pendingDeferredRefresh;
    private static int deferredRefreshTicks;
    private static int deferredRefreshPass;

    private ClientDifficultyState() {
    }

    public static void apply(DifficultySyncPayload payload) {
        applyNetworkFields(payload);

        // Every authoritative PLAY packet doubles as a visual repair request. This is deliberate:
        // /dificultad sincronizar must repair stale render even when the ON/OFF bit did not change.
        requestVisualRefresh();
    }

    /**
     * CONFIGURATION packets arrive before the client world exists and their handler runs on Netty.
     * Only volatile primitive fields are written here, so render mixins can see the authoritative
     * difficulty mask immediately when the first chunks begin compiling.
     */
    public static void applyPreWorld(DifficultySyncPayload payload) {
        applyNetworkFields(payload);
    }

    /** Schedules the bounded cache/chunk refresh after a pre-world state packet. */
    public static void afterPreWorldSync() {
        requestVisualRefresh();
    }

    private static void applyNetworkFields(DifficultySyncPayload payload) {
        activeMask = payload.activeMask();
        zombificationMinutes = Math.max(1, Math.min(1440, payload.zombificationMinutes()));
        toxicWaterIntervalSeconds = Math.max(1, Math.min(3600, payload.toxicWaterIntervalSeconds()));
    }

    public static void reset() {
        int previousMask = activeMask;
        activeMask = 0;
        zombificationMinutes = 30;
        toxicWaterIntervalSeconds = 1;

        if ((previousMask & VISUAL_MASK) != 0) {
            requestVisualRefresh();
        } else {
            cancelDeferredRefresh();
        }
    }

    public static void onWorldJoined() {
        requestVisualRefresh();
    }

    public static void clientTick(Minecraft minecraft) {
        if (!pendingDeferredRefresh) return;
        if (minecraft.level == null || minecraft.levelRenderer == null) return;

        if (deferredRefreshTicks > 0) {
            deferredRefreshTicks--;
            return;
        }

        refreshWorldRenderer(minecraft);
        deferredRefreshPass++;
        if (deferredRefreshPass >= DEFERRED_REFRESH_DELAYS.length) {
            cancelDeferredRefresh();
            return;
        }
        deferredRefreshTicks = DEFERRED_REFRESH_DELAYS[deferredRefreshPass];
    }

    public static boolean isActive(Difficulty difficulty) {
        return (activeMask & bit(difficulty)) != 0;
    }

    public static int zombificationMinutes() {
        return zombificationMinutes;
    }

    /** Legacy accessor: vaccine duration is exactly the global infection duration. */
    public static int zombificationPillMinutes() {
        return zombificationMinutes;
    }

    public static int toxicWaterIntervalSeconds() {
        return toxicWaterIntervalSeconds;
    }

    private static int bit(Difficulty difficulty) {
        return 1 << difficulty.ordinal();
    }

    private static void requestVisualRefresh() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.levelRenderer != null) {
            refreshWorldRenderer(minecraft);
        }

        pendingDeferredRefresh = true;
        deferredRefreshPass = 0;
        deferredRefreshTicks = DEFERRED_REFRESH_DELAYS[0];
    }

    private static void cancelDeferredRefresh() {
        pendingDeferredRefresh = false;
        deferredRefreshPass = 0;
        deferredRefreshTicks = 0;
    }

    private static void refreshWorldRenderer(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.levelRenderer == null) return;
        PurpleRenderSpriteCache.refresh();
        minecraft.level.clearTintCaches();
        minecraft.levelRenderer.allChanged();
    }
}
