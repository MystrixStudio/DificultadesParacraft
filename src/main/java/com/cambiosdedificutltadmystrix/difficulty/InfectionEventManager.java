package com.cambiosdedificutltadmystrix.difficulty;

import com.cambiosdedificutltadmystrix.damage.ModDamageTypes;
import com.cambiosdedificutltadmystrix.effect.ModEffects;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.UUID;

/**
 * Evento manual de Infección de una sola aplicación.
 *
 * <p>No depende de que la dificultad permanente {@link Difficulty#ZOMBIFICATION} esté activa.
 * Solo rastrea UUIDs que participan en el evento; no escanea la lista global de jugadores.</p>
 *
 * <p>El plazo se guarda como gameTime absoluto del Overworld. Así, desconectarse no reinicia ni
 * congela el contador mientras el servidor siga encendido. Si el jugador vuelve después del plazo,
 * el evento expira en el siguiente tick. El tiempo que el servidor esté apagado no cuenta.</p>
 */
public final class InfectionEventManager {
    public static final int DEFAULT_SECONDS = 10;
    public static final int MAX_SECONDS = 3600;

    private static final Set<UUID> ONLINE_ACTIVE = new HashSet<>();

    private InfectionEventManager() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(InfectionEventManager::tick);
    }

    public static boolean start(ServerPlayer player, int seconds) {
        if (player.isCreative() || player.isSpectator() || player.isDeadOrDying()) {
            return false;
        }

        PlayerDifficultyState state = DifficultyManager.playerState(player);
        if (state.infectionEventActive) {
            // Una ejecución no apila ni reinicia una infección ya activa.
            return false;
        }

        int clampedSeconds = Math.max(1, Math.min(MAX_SECONDS, seconds));
        long now = serverGameTime(player.serverLevel().getServer());
        state.infectionEventActive = true;
        state.infectionEventDeadlineGameTime = now + clampedSeconds * 20L;
        ONLINE_ACTIVE.add(player.getUUID());

        applyVisibleEffect(player, clampedSeconds * 20);
        DifficultyManager.markDirty();

        player.sendSystemMessage(Component.literal(
                "§5[Infección] §fTienes §d" + clampedSeconds
                        + " s§f. Necesitas §7Debilidad§f y después comer una §6manzana dorada§f para curarte."
        ));
        return true;
    }

    /**
     * Se llama al terminar de consumir un objeto, no al iniciar el clic derecho.
     */
    public static boolean tryCureWithConsumedItem(ServerPlayer player, ItemStack consumedStack) {
        if (!isGoldenAppleCure(consumedStack)) return false;

        PlayerDifficultyState state = DifficultyManager.playerState(player);
        if (!state.infectionEventActive) return false;

        // Cura estilo aldeano zombi: la manzana solo funciona mientras Debilidad está activa.
        if (!player.hasEffect(MobEffects.WEAKNESS)) {
            player.sendSystemMessage(Component.literal(
                    "§c[Infección] La manzana dorada no funcionó: necesitas tener §7Debilidad§c activa."
            ));
            return false;
        }

        clearState(player);
        player.sendSystemMessage(Component.literal(
                "§a[Infección] Debilidad + manzana dorada: te has curado a tiempo."
        ));
        return true;
    }

    public static boolean cancel(ServerPlayer player, boolean notify) {
        PlayerDifficultyState state = DifficultyManager.playerState(player);
        if (!state.infectionEventActive) return false;

        clearState(player);
        if (notify) {
            player.sendSystemMessage(Component.literal("§e[Infección] El evento fue cancelado para ti."));
        }
        return true;
    }

    public static void onPlayerJoin(ServerPlayer player) {
        PlayerDifficultyState state = DifficultyManager.playerState(player);
        if (!state.infectionEventActive) return;

        ONLINE_ACTIVE.add(player.getUUID());
        long remaining = remainingTicks(player, state);
        if (remaining > 0L) {
            applyVisibleEffect(player, safeEffectDuration(remaining));
        }
        // Si remaining <= 0, el tick del manager resolverá el daño letal inmediatamente
        // después de que el jugador termine de entrar, evitando resets por reconnect.
    }

    public static void onPlayerDisconnect(ServerPlayer player) {
        // El estado persistente NO se limpia. Solo dejamos de tickearlo mientras está offline.
        ONLINE_ACTIVE.remove(player.getUUID());
    }

    public static void onPlayerRespawn(ServerPlayer player) {
        // El evento es de una sola oportunidad. Cualquier muerte previa a la expiración también lo termina.
        cancel(player, false);
    }

    public static boolean isActive(ServerPlayer player) {
        return DifficultyManager.playerState(player).infectionEventActive;
    }

    public static int remainingSeconds(ServerPlayer player) {
        PlayerDifficultyState state = DifficultyManager.playerState(player);
        if (!state.infectionEventActive) return 0;
        long ticks = Math.max(0L, remainingTicks(player, state));
        return (int) Math.min(Integer.MAX_VALUE, (ticks + 19L) / 20L);
    }

    public static int onlineActiveCount() {
        return ONLINE_ACTIVE.size();
    }

    public static void clearRuntimeTracking() {
        ONLINE_ACTIVE.clear();
    }

    private static void tick(MinecraftServer server) {
        if (ONLINE_ACTIVE.isEmpty()) return;

        Iterator<UUID> iterator = ONLINE_ACTIVE.iterator();
        while (iterator.hasNext()) {
            UUID uuid = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player == null) {
                // Desconectado: no lo mantengas en el set runtime. El deadline queda en JSON.
                iterator.remove();
                continue;
            }

            PlayerDifficultyState state = DifficultyManager.playerState(player);
            if (!state.infectionEventActive) {
                iterator.remove();
                continue;
            }

            if (player.isDeadOrDying() || player.isCreative() || player.isSpectator()) {
                iterator.remove();
                clearPersistentState(player);
                player.removeEffect(ModEffects.INFECTION_EVENT_HOLDER);
                continue;
            }

            long remaining = remainingTicks(player, state);
            if (remaining <= 0L) {
                // Limpiar ANTES del golpe letal: si un tótem salva al jugador, no hay segundo intento.
                iterator.remove();
                clearPersistentState(player);
                player.removeEffect(ModEffects.INFECTION_EVENT_HOLDER);

                player.hurt(ModDamageTypes.infection(player.serverLevel()), Float.MAX_VALUE);
                continue;
            }

            // Leche, /effect clear u otros mods no curan este evento. Solo Debilidad + manzana dorada.
            if (player.getEffect(ModEffects.INFECTION_EVENT_HOLDER) == null) {
                applyVisibleEffect(player, safeEffectDuration(remaining));
            }
        }
    }

    private static void clearState(ServerPlayer player) {
        ONLINE_ACTIVE.remove(player.getUUID());
        clearPersistentState(player);
        player.removeEffect(ModEffects.INFECTION_EVENT_HOLDER);
    }

    private static void clearPersistentState(ServerPlayer player) {
        PlayerDifficultyState state = DifficultyManager.playerState(player);
        state.infectionEventActive = false;
        state.infectionEventDeadlineGameTime = 0L;
        DifficultyManager.markDirty();
    }

    private static boolean isGoldenAppleCure(ItemStack stack) {
        // Intencionalmente solo la manzana dorada normal, igual que la cura vanilla del aldeano zombi.
        return stack.is(Items.GOLDEN_APPLE);
    }

    private static void applyVisibleEffect(ServerPlayer player, int ticks) {
        player.removeEffect(ModEffects.INFECTION_EVENT_HOLDER);
        player.addEffect(new MobEffectInstance(
                ModEffects.INFECTION_EVENT_HOLDER,
                Math.max(1, ticks),
                0,
                false,
                true,
                true
        ));
    }

    private static long remainingTicks(ServerPlayer player, PlayerDifficultyState state) {
        return state.infectionEventDeadlineGameTime - serverGameTime(player.serverLevel().getServer());
    }

    private static long serverGameTime(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    private static int safeEffectDuration(long ticks) {
        return (int) Math.max(1L, Math.min(Integer.MAX_VALUE, ticks));
    }
}
