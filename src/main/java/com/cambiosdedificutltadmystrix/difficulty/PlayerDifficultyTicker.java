package com.cambiosdedificutltadmystrix.difficulty;

import com.cambiosdedificutltadmystrix.damage.ModDamageTypes;
import com.cambiosdedificutltadmystrix.effect.ModEffects;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PlayerDifficultyTicker {
    private static final Map<UUID, Integer> TOXIC_EXPOSURE_SECONDS = new HashMap<>();
    private static final Map<UUID, Integer> AIR_POCKET_EXPOSURE_SECONDS = new HashMap<>();
    private static int secondTicker;

    private PlayerDifficultyTicker() {
    }

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                DifficultyManager.onPlayerJoin(handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID uuid = handler.getPlayer().getUUID();
            TOXIC_EXPOSURE_SECONDS.remove(uuid);
            AIR_POCKET_EXPOSURE_SECONDS.remove(uuid);
            InfectionEventManager.onPlayerDisconnect(handler.getPlayer());
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            DifficultyManager.onPlayerRespawn(newPlayer, alive);
            InfectionEventManager.onPlayerRespawn(newPlayer);
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) ->
                DifficultyManager.onPlayerChangedWorld(player));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            DifficultyManager.tickAutoSave(server);

            secondTicker++;
            if (secondTicker < 20) return;
            secondTicker = 0;

            // Una sola pasada por jugador/segundo: no hacemos un loop global por tick.
            int witherRepairs = 0;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                tickFirstDecree(player);
                tickToxicWater(player);
                tickZombification(player);
                if (DifficultyManager.enforceNetherWither(player)) {
                    witherRepairs++;
                }
            }
            DifficultyManager.recordNetherWitherWatchdogCycle(
                    server.overworld().getGameTime(),
                    witherRepairs
            );
        });
    }

    private static void tickFirstDecree(ServerPlayer player) {
        UUID uuid = player.getUUID();
        if (!DifficultyManager.isActive(Difficulty.FIRST_DECREE)
                || player.isCreative()
                || player.isSpectator()
                || player.isDeadOrDying()) {
            AIR_POCKET_EXPOSURE_SECONDS.remove(uuid);
            return;
        }

        // El submarino de BossMystrix es una cabina sellada. Mientras el jugador está montado
        // no debe recibir presión submarina, ahogamiento forzado ni perder aire por este mod.
        if (WaterHazardProtection.isProtectedFromWaterHazards(player)) {
            AIR_POCKET_EXPOSURE_SECONDS.remove(uuid);
            player.setAirSupply(player.getMaxAirSupply());
            return;
        }

        // Las pociones y el casco de tortuga dejan de servir; Respiration se neutraliza en el mixin.
        player.removeEffect(MobEffects.WATER_BREATHING);

        if (player.isUnderWater()) {
            // En agua real dejamos el sistema vanilla de aire/drowning, pero sin Water Breathing ni Respiration.
            AIR_POCKET_EXPOSURE_SECONDS.remove(uuid);
            return;
        }

        if (!UnderwaterAirPocketDetector.isArtificialUnderwaterAirPocket(player)) {
            AIR_POCKET_EXPOSURE_SECONDS.remove(uuid);
            return;
        }

        int maxAir = player.getMaxAirSupply();
        int inferredExposure = Math.max(0, (maxAir - Math.max(0, player.getAirSupply()) + 19) / 20);
        int exposure = Math.max(AIR_POCKET_EXPOSURE_SECONDS.getOrDefault(uuid, 0), inferredExposure) + 1;
        AIR_POCKET_EXPOSURE_SECONDS.put(uuid, exposure);

        int remaining = maxAir - exposure * 20;
        player.setAirSupply(Math.max(0, remaining));
        if (remaining <= 0) {
            // Puertas/antorchas/bolsas de aire no resetean el ahogamiento bajo una masa de agua.
            player.hurt(player.damageSources().drown(), 2.0F);
        }
    }

    private static void tickToxicWater(ServerPlayer player) {
        if (!DifficultyManager.isActive(Difficulty.TOXIC_WATER)
                || player.isCreative()
                || player.isSpectator()
                || player.isDeadOrDying()
                || WaterHazardProtection.isProtectedFromWaterHazards(player)
                || !ToxicWaterLogic.isTouchingWater(player)) {
            TOXIC_EXPOSURE_SECONDS.remove(player.getUUID());
            return;
        }

        int exposure = TOXIC_EXPOSURE_SECONDS.merge(player.getUUID(), 1, Integer::sum);
        int interval = Math.max(1, DifficultyManager.state().toxicWaterIntervalSeconds);
        if (exposure < interval) return;
        TOXIC_EXPOSURE_SECONDS.put(player.getUUID(), 0);

        ToxicWaterLogic.applyPulse(player);
    }

    private static void tickZombification(ServerPlayer player) {
        if (!DifficultyManager.isActive(Difficulty.ZOMBIFICATION)) return;
        if (player.isSpectator() || player.isCreative() || player.isDeadOrDying()) return;

        PlayerDifficultyState state = DifficultyManager.playerState(player);
        if (!state.zombified) {
            // La infección está propagada por el aire: todo jugador de supervivencia queda infectado.
            ZombificationLogic.infect(player);
            return;
        }

        if (player.getEffect(ModEffects.ZOMBIFICATION_HOLDER) != null) return;

        // El contador llegó a cero (o el efecto fue eliminado). El DamageType propio de Infección:
        // - atraviesa armadura, Resistance/efectos, encantamientos y cooldown de daño;
        // - NO atraviesa invulnerabilidad, por lo que vanilla aún puede activar un tótem;
        // - Tótem 50% sigue decidiendo su probabilidad antes del consumo.
        boolean lethalHitApplied = player.hurt(ModDamageTypes.infection(player.serverLevel()), Float.MAX_VALUE);

        // Important: if a totem actually saved the player, start a fresh configured countdown.
        // Without this, the effect remains absent and the 1-second ticker would pop another totem
        // every second until the player dies.
        if (lethalHitApplied && !player.isDeadOrDying() && player.getHealth() > 0.0F) {
            ZombificationLogic.applyFreshTimer(player);
        }
    }


    public static void resetToxicExposure() {
        TOXIC_EXPOSURE_SECONDS.clear();
    }

    public static void resetFirstDecreeExposure() {
        AIR_POCKET_EXPOSURE_SECONDS.clear();
        UnderwaterAirPocketDetector.clearCache();
    }

    public static void resetTransientCounters() {
        TOXIC_EXPOSURE_SECONDS.clear();
        AIR_POCKET_EXPOSURE_SECONDS.clear();
        UnderwaterAirPocketDetector.clearCache();
    }
}
