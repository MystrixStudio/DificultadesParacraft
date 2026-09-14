package com.cambiosdedificutltadmystrix.difficulty;

import com.cambiosdedificutltadmystrix.CambiosDificultadMystrix;
import com.cambiosdedificutltadmystrix.effect.ModEffects;
import com.cambiosdedificutltadmystrix.network.DifficultyNetworking;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class DifficultyManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static MinecraftServer server;
    private static DifficultyState state = new DifficultyState();
    private static boolean dirty;
    private static long lastSaveGameTime;

    // Runtime diagnostics for the Nether Wither watchdog. These values are intentionally
    // transient: they describe the current server process and are not world configuration.
    private static long netherWitherWatchdogCycles;
    private static int netherWitherLastCycleRepairs;
    private static long netherWitherTotalRepairs;
    private static long netherWitherLastCycleGameTime = -1L;

    private DifficultyManager() {
    }

    public static void registerLifecycle() {
        if (Difficulty.values().length > 31) {
            throw new IllegalStateException("Dificultades Mystrix excede los 31 bits disponibles del protocolo de sincronización");
        }

        ServerLifecycleEvents.SERVER_STARTED.register(DifficultyManager::load);
        ServerLifecycleEvents.SERVER_STOPPING.register(DifficultyManager::saveNow);
        ServerLifecycleEvents.SERVER_STOPPED.register(stopped -> {
            server = null;
            state = new DifficultyState();
            dirty = false;
            lastSaveGameTime = 0L;
            resetNetherWitherWatchdogStats();
            PlayerDifficultyTicker.resetTransientCounters();
            InfectionEventManager.clearRuntimeTracking();
        });
    }

    public static DifficultyState state() {
        return state;
    }

    public static boolean isActive(Difficulty difficulty) {
        return server != null && state.isActive(difficulty);
    }

    /** True means Nether travel behaves normally; false blocks all server-side entry paths. */
    public static boolean isNetherEnabled() {
        return state.netherEnabled;
    }

    public static void setNetherEnabled(boolean enabled) {
        boolean changed = state.netherEnabled != enabled;
        state.netherEnabled = enabled;

        if (!enabled && server != null) {
            evacuatePlayersFromNether();
        }

        if (changed) {
            markDirty();
            saveNow();
        }
    }

    /**
     * Runtime disabling never unloads the dimension (unsafe on a live dedicated server).
     * Instead it closes access and moves online players already there to the Overworld spawn.
     */
    private static void evacuatePlayersFromNether() {
        if (server == null) return;
        ServerLevel overworld = server.overworld();
        BlockPos spawn = overworld.getSharedSpawnPos();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.serverLevel().dimension() == Level.NETHER) {
                player.teleportTo(
                        overworld,
                        spawn.getX() + 0.5D,
                        spawn.getY() + 1.0D,
                        spawn.getZ() + 0.5D,
                        player.getYRot(),
                        player.getXRot()
                );
            }
        }
    }

    private static void enforceNetherGate(ServerPlayer player) {
        if (state.netherEnabled || player.serverLevel().dimension() != Level.NETHER || server == null) return;
        ServerLevel overworld = server.overworld();
        BlockPos spawn = overworld.getSharedSpawnPos();
        player.teleportTo(
                overworld,
                spawn.getX() + 0.5D,
                spawn.getY() + 1.0D,
                spawn.getZ() + 0.5D,
                player.getYRot(),
                player.getXRot()
        );
    }

    /**
     * Authoritative server-side enforcement for marchitamiento_nether.
     *
     * @return true when this call had to repair the player's state.
     */
    public static boolean enforceNetherWither(ServerPlayer player) {
        // When the difficulty is disabled we deliberately do not continuously clear Wither:
        // another mod or vanilla gameplay may legitimately have applied it. setActive(false)
        // performs the one-time cleanup for effects owned by this difficulty.
        if (!state.isActive(Difficulty.NETHER_WITHER)) {
            return false;
        }

        boolean shouldHaveWither = !player.isCreative()
                && !player.isSpectator()
                && !player.isDeadOrDying()
                && player.serverLevel().dimension() == Level.NETHER;

        net.minecraft.world.effect.MobEffectInstance current = player.getEffect(MobEffects.WITHER);
        if (shouldHaveWither) {
            // Four seconds of buffer, refreshed by a one-second watchdog. Wither I (amplifier 0)
            // keeps damage deliberately low while the watchdog guarantees the Nether-only rule.
            if (current == null || current.getDuration() <= 40) {
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        MobEffects.WITHER, 80, 0, false, true, true
                ));
                return true;
            }
            return false;
        }

        if (current != null) {
            // Requested rule: Overworld/other dimensions and Creative/Spectator must not keep Wither
            // while this difficulty is active.
            player.removeEffect(MobEffects.WITHER);
            return true;
        }
        return false;
    }

    /** Immediate event-path correction (join/respawn/world change). */
    private static void refreshNetherWither(ServerPlayer player) {
        if (!state.isActive(Difficulty.NETHER_WITHER)) return;
        enforceNetherWither(player);
    }

    public static void onPlayerChangedWorld(ServerPlayer player) {
        // The world-change event is the fastest repair path. The one-second watchdog remains as
        // a fallback for teleports/mod interactions that leave an unexpected effect state.
        enforceNetherGate(player);
        refreshNetherWither(player);
    }

    public static int forceNetherWitherAll() {
        if (server == null || !state.isActive(Difficulty.NETHER_WITHER)) return 0;
        int repaired = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (enforceNetherWither(player)) repaired++;
        }
        return repaired;
    }

    public static boolean forceNetherWither(ServerPlayer player) {
        return state.isActive(Difficulty.NETHER_WITHER) && enforceNetherWither(player);
    }

    public static void recordNetherWitherWatchdogCycle(long gameTime, int repairs) {
        netherWitherWatchdogCycles++;
        netherWitherLastCycleRepairs = repairs;
        netherWitherTotalRepairs += repairs;
        netherWitherLastCycleGameTime = gameTime;
    }

    private static void resetNetherWitherWatchdogStats() {
        netherWitherWatchdogCycles = 0L;
        netherWitherLastCycleRepairs = 0;
        netherWitherTotalRepairs = 0L;
        netherWitherLastCycleGameTime = -1L;
    }

    /**
     * Repairs runtime state and reloads only global configuration from disk when possible.
     * Per-player persistent data stays in memory so an emergency repair cannot roll back recent
     * toxic-water/infection progress that may still be waiting for autosave.
     */
    public static NetherWitherRepairResult repairNetherWither() {
        boolean activeBeforeReload = state.isActive(Difficulty.NETHER_WITHER);
        boolean reloaded = reloadGlobalConfigurationForRepair();

        int repaired = 0;
        if (state.isActive(Difficulty.NETHER_WITHER)) {
            repaired = forceNetherWitherAll();
        } else if (activeBeforeReload && server != null) {
            // If an external JSON edit turned the difficulty off, remove the effects that the
            // previously-active runtime owned. Do not do this for an already-inactive difficulty.
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (player.hasEffect(MobEffects.WITHER)) {
                    player.removeEffect(MobEffects.WITHER);
                    repaired++;
                }
            }
        }

        DifficultyNetworking.broadcast(server, state);
        return new NetherWitherRepairResult(reloaded, repaired);
    }

    private static boolean reloadGlobalConfigurationForRepair() {
        if (server == null) return false;
        Path path = statePath(server);
        if (!Files.isRegularFile(path)) {
            state.ensureDefaults();
            return false;
        }

        try (Reader reader = Files.newBufferedReader(path)) {
            DifficultyState disk = GSON.fromJson(reader, DifficultyState.class);
            if (disk == null) return false;
            disk.ensureDefaults();

            // Preserve live per-player state; reload only operator/global configuration.
            state.schemaVersion = disk.schemaVersion;
            state.zombificationMinutes = disk.zombificationMinutes;
            state.toxicWaterIntervalSeconds = disk.toxicWaterIntervalSeconds;
            state.netherEnabled = disk.netherEnabled;
            state.active.clear();
            state.active.putAll(disk.active);
            state.ensureDefaults();
            return true;
        } catch (Exception exception) {
            CambiosDificultadMystrix.LOGGER.error(
                    "No se pudo recargar la configuración durante repair; se conserva el estado runtime.",
                    exception
            );
            state.ensureDefaults();
            return false;
        }
    }

    public static NetherWitherStatus netherWitherStatus() {
        int online = 0;
        int netherEligible = 0;
        int netherCorrect = 0;
        int netherMissing = 0;
        int outsideWither = 0;
        int excluded = 0;

        if (server != null) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                online++;
                boolean excludedPlayer = player.isCreative() || player.isSpectator() || player.isDeadOrDying();
                if (excludedPlayer) {
                    excluded++;
                    if (player.hasEffect(MobEffects.WITHER)) outsideWither++;
                    continue;
                }

                if (player.serverLevel().dimension() == Level.NETHER) {
                    netherEligible++;
                    if (player.hasEffect(MobEffects.WITHER)) netherCorrect++;
                    else netherMissing++;
                } else if (player.hasEffect(MobEffects.WITHER)) {
                    outsideWither++;
                }
            }
        }

        long now = server == null ? -1L : server.overworld().getGameTime();
        boolean watchdogHealthy = netherWitherWatchdogCycles > 0
                && netherWitherLastCycleGameTime >= 0
                && now >= 0
                && now - netherWitherLastCycleGameTime <= 40L;

        return new NetherWitherStatus(
                state.isActive(Difficulty.NETHER_WITHER),
                watchdogHealthy,
                netherWitherWatchdogCycles,
                netherWitherLastCycleRepairs,
                netherWitherTotalRepairs,
                online,
                netherEligible,
                netherCorrect,
                netherMissing,
                outsideWither,
                excluded
        );
    }

    public record NetherWitherRepairResult(boolean configurationReloaded, int repairedPlayers) {
    }

    public record NetherWitherStatus(
            boolean active,
            boolean watchdogHealthy,
            long watchdogCycles,
            int lastCycleRepairs,
            long totalRepairs,
            int onlinePlayers,
            int netherEligiblePlayers,
            int netherCorrectPlayers,
            int netherMissingPlayers,
            int outsidePlayersWithWither,
            int excludedPlayers
    ) {
    }

    public static PlayerDifficultyState playerState(ServerPlayer player) {
        return state.player(player.getUUID());
    }

    public static void setActive(Difficulty difficulty, boolean enabled) {
        boolean changed = state.isActive(difficulty) != enabled;
        state.setActive(difficulty, enabled);

        if (difficulty == Difficulty.TOXIC_WATER && changed) {
            // A new activation always starts a new exposure window; no stale half-finished timer.
            PlayerDifficultyTicker.resetToxicExposure();
        }
        if (difficulty == Difficulty.FIRST_DECREE && changed) {
            PlayerDifficultyTicker.resetFirstDecreeExposure();
        }

        if (difficulty == Difficulty.FIRST_DECREE && enabled && server != null) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                player.removeEffect(MobEffects.WATER_BREATHING);
            }
        }

        if (difficulty == Difficulty.ZOMBIFICATION && server != null) {
            if (enabled) {
                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    if (!player.isCreative() && !player.isSpectator()) {
                        ZombificationLogic.infect(player);
                    }
                }
            } else {
                for (PlayerDifficultyState playerState : state.players.values()) {
                    playerState.zombified = false;
                }
                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    player.removeEffect(ModEffects.ZOMBIFICATION_HOLDER);
                }
            }
        }

        if (difficulty == Difficulty.NETHER_WITHER && server != null) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (enabled) enforceNetherWither(player);
                else player.removeEffect(MobEffects.WITHER);
            }
        }

        if (changed) {
            markDirty();
            saveNow();
        }
        // Always rebroadcast: repeating ON/OFF can intentionally repair a stale client render.
        DifficultyNetworking.broadcast(server, state);
    }

    public static void setAllActive(boolean enabled) {
        boolean changed = false;
        for (Difficulty difficulty : Difficulty.values()) {
            changed |= state.isActive(difficulty) != enabled;
            state.setActive(difficulty, enabled);
        }
        PlayerDifficultyTicker.resetTransientCounters();

        if (server != null) {
            if (enabled) {
                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    player.removeEffect(MobEffects.WATER_BREATHING);
                    if (!player.isCreative() && !player.isSpectator()) {
                        ZombificationLogic.infect(player);
                    }
                }
            } else {
                for (PlayerDifficultyState playerState : state.players.values()) {
                    if (playerState.zombified) {
                        changed = true;
                        playerState.zombified = false;
                    }
                }
                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    player.removeEffect(ModEffects.ZOMBIFICATION_HOLDER);
                }
            }
        }

        if (server != null) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (enabled) enforceNetherWither(player);
                else player.removeEffect(MobEffects.WITHER);
            }
        }

        if (changed) {
            markDirty();
            saveNow();
        }
        DifficultyNetworking.broadcast(server, state);
    }

    public static void setZombificationMinutes(int minutes) {
        state.zombificationMinutes = Math.max(1, Math.min(1440, minutes));

        // Operator changes are effective immediately for currently infected players as well,
        // making the configured value deterministic instead of "only for the next infection".
        if (server != null && state.isActive(Difficulty.ZOMBIFICATION)) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                PlayerDifficultyState playerState = playerState(player);
                if (playerState.zombified && !player.isCreative() && !player.isSpectator() && !player.isDeadOrDying()) {
                    ZombificationLogic.applyFreshTimer(player);
                }
            }
        }

        markDirty();
        saveNow();
        DifficultyNetworking.broadcast(server, state);
    }

    /**
     * There is no independent vaccine duration. The vaccine always resets to the same
     * globally configured infection duration.
     */
    public static void setZombificationVaccineMinutes(int minutes) {
        setZombificationMinutes(minutes);
    }

    /** Legacy source compatibility for old scripts/project revisions. */
    @Deprecated
    public static void setZombificationPillMinutes(int minutes) {
        setZombificationVaccineMinutes(minutes);
    }

    public static void setToxicWaterIntervalSeconds(int seconds) {
        state.toxicWaterIntervalSeconds = Math.max(1, Math.min(3600, seconds));
        PlayerDifficultyTicker.resetToxicExposure();
        markDirty();
        saveNow();
        DifficultyNetworking.broadcast(server, state);
    }

    public static void markDirty() {
        dirty = true;
    }

    public static void tickAutoSave(MinecraftServer currentServer) {
        if (!dirty) return;
        long gameTime = currentServer.overworld().getGameTime();
        if (gameTime - lastSaveGameTime >= 200L) {
            saveNow(currentServer);
        }
    }

    public static void onPlayerJoin(ServerPlayer player) {
        enforceNetherGate(player);
        PlayerDifficultyState playerState = playerState(player);
        HealthPenalty.apply(player, playerState);
        if (state.isActive(Difficulty.FIRST_DECREE)) {
            player.removeEffect(MobEffects.WATER_BREATHING);
        }
        refreshNetherWither(player);
        if (!state.isActive(Difficulty.ZOMBIFICATION)) {
            clearZombification(player);
        } else if (!player.isCreative() && !player.isSpectator()) {
            if (!playerState.zombified) {
                ZombificationLogic.infect(player);
            }
            // If the persistent infection flag is already true but the effect is missing,
            // leave it missing: the one-second ticker treats that as an expired/removed timer.
            // This prevents milk/reconnect from granting a free reset.
        }
        InfectionEventManager.onPlayerJoin(player);
        DifficultyNetworking.send(player, state);
    }

    public static void onPlayerRespawn(ServerPlayer newPlayer, boolean alive) {
        enforceNetherGate(newPlayer);
        PlayerDifficultyState playerState = playerState(newPlayer);
        if (!alive) {
            playerState.zombified = false;
            markDirty();
        }
        HealthPenalty.apply(newPlayer, playerState);
        refreshNetherWither(newPlayer);
        if (state.isActive(Difficulty.ZOMBIFICATION)
                && !newPlayer.isCreative()
                && !newPlayer.isSpectator()) {
            ZombificationLogic.infect(newPlayer);
        }
        DifficultyNetworking.send(newPlayer, state);
    }

    public static void syncClients() {
        DifficultyNetworking.broadcast(server, state);
    }

    public static void clearZombification(ServerPlayer player) {
        PlayerDifficultyState playerState = playerState(player);
        if (playerState.zombified) {
            playerState.zombified = false;
            markDirty();
        }
        player.removeEffect(ModEffects.ZOMBIFICATION_HOLDER);
    }

    private static Path statePath(MinecraftServer currentServer) {
        return currentServer.getWorldPath(LevelResource.ROOT)
                .resolve("data")
                .resolve(CambiosDificultadMystrix.MOD_ID)
                .resolve("dificultades.json");
    }

    private static void load(MinecraftServer currentServer) {
        server = currentServer;
        PlayerDifficultyTicker.resetTransientCounters();
        Path path = statePath(currentServer);
        DifficultyState loaded = null;
        if (Files.isRegularFile(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                loaded = GSON.fromJson(reader, DifficultyState.class);
            } catch (Exception exception) {
                CambiosDificultadMystrix.LOGGER.error("No se pudo leer {}. Se usarán valores seguros.", path, exception);
            }
        }
        state = loaded == null ? new DifficultyState() : loaded;
        state.ensureDefaults();
        resetNetherWitherWatchdogStats();
        dirty = false;
        lastSaveGameTime = currentServer.overworld().getGameTime();
        CambiosDificultadMystrix.LOGGER.info("Estado de dificultades cargado desde {}", path);
    }

    public static void saveNow() {
        if (server != null) saveNow(server);
    }

    private static void saveNow(MinecraftServer currentServer) {
        Path path = statePath(currentServer);
        Path temp = path.resolveSibling(path.getFileName() + ".tmp");
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(temp)) {
                GSON.toJson(state, writer);
            }
            try {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicUnsupported) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
            lastSaveGameTime = currentServer.overworld().getGameTime();
        } catch (IOException exception) {
            CambiosDificultadMystrix.LOGGER.error("No se pudo guardar el estado de dificultades en {}", path, exception);
        }
    }
}
