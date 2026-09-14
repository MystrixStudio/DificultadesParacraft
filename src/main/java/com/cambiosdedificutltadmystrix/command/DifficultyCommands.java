package com.cambiosdedificutltadmystrix.command;

import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import com.cambiosdedificutltadmystrix.difficulty.DifficultyManager;
import com.cambiosdedificutltadmystrix.difficulty.InfectionEventManager;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;

import java.util.Collection;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class DifficultyCommands {
    private DifficultyCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            LiteralArgumentBuilder<CommandSourceStack> root = literal("dificultad")
                    .requires(source -> source.hasPermission(2));

            root.then(literal("listar").executes(context -> list(context.getSource())));
            root.then(literal("ayuda").executes(context -> help(context.getSource())));
            root.then(literal("sincronizar").executes(context -> syncClients(context.getSource())));
            root.then(literal("sync").executes(context -> syncClients(context.getSource())));
            root.then(literal("todos")
                    .then(literal("on").executes(context -> setAll(context.getSource(), true)))
                    .then(literal("off").executes(context -> setAll(context.getSource(), false)))
                    .then(literal("activar").executes(context -> setAll(context.getSource(), true)))
                    .then(literal("desactivar").executes(context -> setAll(context.getSource(), false))));

            root.then(literal("nether")
                    .executes(context -> netherStatus(context.getSource()))
                    .then(literal("on").executes(context -> setNether(context.getSource(), true)))
                    .then(literal("off").executes(context -> setNether(context.getSource(), false)))
                    .then(literal("activar").executes(context -> setNether(context.getSource(), true)))
                    .then(literal("desactivar").executes(context -> setNether(context.getSource(), false)))
                    .then(literal("toggle").executes(context -> setNether(
                            context.getSource(), !DifficultyManager.isNetherEnabled()
                    ))));

            for (Difficulty difficulty : Difficulty.values()) {
                root.then(difficultyNode(difficulty.id(), difficulty));
            }

            // Backwards-compatible command aliases for existing scripts/world automation.
            root.then(difficultyNode("zombificacion", Difficulty.ZOMBIFICATION));
            root.then(difficultyNode("marchitamiento_overworld", Difficulty.NETHER_WITHER));

            dispatcher.register(root);
            dispatcher.register(infectionEventAdminRoot());
            dispatcher.register(infectionEventStartRoot());
        });
    }


    private static LiteralArgumentBuilder<CommandSourceStack> infectionEventStartRoot() {
        LiteralArgumentBuilder<CommandSourceStack> root = literal("eventoinffeccion12")
                .requires(source -> source.hasPermission(2));

        root.executes(context -> startInfectionEvent(
                context.getSource(),
                context.getSource().getServer().getPlayerList().getPlayers(),
                InfectionEventManager.DEFAULT_SECONDS
        ));

        root.then(argument("jugadores", EntityArgument.players())
                .executes(context -> startInfectionEvent(
                        context.getSource(),
                        EntityArgument.getPlayers(context, "jugadores"),
                        InfectionEventManager.DEFAULT_SECONDS
                ))
                .then(argument("segundos", IntegerArgumentType.integer(1, InfectionEventManager.MAX_SECONDS))
                        .executes(context -> startInfectionEvent(
                                context.getSource(),
                                EntityArgument.getPlayers(context, "jugadores"),
                                IntegerArgumentType.getInteger(context, "segundos")
                        ))));

        return root;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> infectionEventAdminRoot() {
        LiteralArgumentBuilder<CommandSourceStack> root = literal("infeccion")
                .requires(source -> source.hasPermission(2));

        root.then(literal("cancelar")
                .then(argument("jugadores", EntityArgument.players())
                        .executes(context -> cancelInfectionEvent(
                                context.getSource(),
                                EntityArgument.getPlayers(context, "jugadores")
                        ))));

        root.then(literal("estado")
                .then(argument("jugadores", EntityArgument.players())
                        .executes(context -> infectionEventStatus(
                                context.getSource(),
                                EntityArgument.getPlayers(context, "jugadores")
                        ))));

        root.then(literal("lista")
                .executes(context -> infectionEventList(context.getSource())));

        return root;
    }


    private static LiteralArgumentBuilder<CommandSourceStack> difficultyNode(String commandId, Difficulty difficulty) {
        LiteralArgumentBuilder<CommandSourceStack> node = literal(commandId);
        node.then(literal("on").executes(context -> set(context.getSource(), difficulty, true)));
        node.then(literal("off").executes(context -> set(context.getSource(), difficulty, false)));
        node.then(literal("activar").executes(context -> set(context.getSource(), difficulty, true)));
        node.then(literal("desactivar").executes(context -> set(context.getSource(), difficulty, false)));
        node.then(literal("toggle").executes(context -> toggle(context.getSource(), difficulty)));
        node.executes(context -> status(context.getSource(), difficulty));

        if (difficulty == Difficulty.ZOMBIFICATION) {
            node.then(literal("minutos")
                    .then(argument("minutos", IntegerArgumentType.integer(1, 1440))
                            .executes(context -> setZombificationMinutes(
                                    context.getSource(),
                                    IntegerArgumentType.getInteger(context, "minutos")
                            ))));
            node.then(literal("tiempo")
                    .then(argument("minutos", IntegerArgumentType.integer(1, 1440))
                            .executes(context -> setZombificationMinutes(
                                    context.getSource(),
                                    IntegerArgumentType.getInteger(context, "minutos")
                            ))));
            node.then(literal("vacuna")
                    .then(argument("minutos", IntegerArgumentType.integer(1, 1440))
                            .executes(context -> setZombificationVaccineMinutes(
                                    context.getSource(),
                                    IntegerArgumentType.getInteger(context, "minutos")
                            ))));
            // Legacy command alias for old scripts/configs.
            node.then(literal("pildora")
                    .then(argument("minutos", IntegerArgumentType.integer(1, 1440))
                            .executes(context -> setZombificationVaccineMinutes(
                                    context.getSource(),
                                    IntegerArgumentType.getInteger(context, "minutos")
                            ))));
        }

        if (difficulty == Difficulty.TOXIC_WATER) {
            node.then(literal("intervalo")
                    .then(argument("segundos", IntegerArgumentType.integer(1, 3600))
                            .executes(context -> setToxicInterval(
                                    context.getSource(),
                                    IntegerArgumentType.getInteger(context, "segundos")
                            ))));
        }

        if (difficulty == Difficulty.NETHER_WITHER) {
            node.then(literal("force")
                    .executes(context -> forceNetherWitherAll(context.getSource()))
                    .then(argument("jugador", EntityArgument.player())
                            .executes(context -> forceNetherWitherPlayer(
                                    context.getSource(),
                                    EntityArgument.getPlayer(context, "jugador")
                            ))));
            node.then(literal("forzar")
                    .executes(context -> forceNetherWitherAll(context.getSource()))
                    .then(argument("jugador", EntityArgument.player())
                            .executes(context -> forceNetherWitherPlayer(
                                    context.getSource(),
                                    EntityArgument.getPlayer(context, "jugador")
                            ))));
            node.then(literal("repair").executes(context -> repairNetherWither(context.getSource())));
            node.then(literal("reparar").executes(context -> repairNetherWither(context.getSource())));
            node.then(literal("status").executes(context -> netherWitherStatus(context.getSource())));
            node.then(literal("estado").executes(context -> netherWitherStatus(context.getSource())));
        }

        return node;
    }

    private static int setAll(CommandSourceStack source, boolean active) {
        DifficultyManager.setAllActive(active);
        source.sendSuccess(() -> Component.literal("[Mystrix] Todas las dificultades: " + stateText(active)), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int set(CommandSourceStack source, Difficulty difficulty, boolean active) {
        DifficultyManager.setActive(difficulty, active);
        source.sendSuccess(() -> Component.literal("[Mystrix] " + difficulty.displayName() + ": " + stateText(active)), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int toggle(CommandSourceStack source, Difficulty difficulty) {
        return set(source, difficulty, !DifficultyManager.state().isActive(difficulty));
    }

    private static int status(CommandSourceStack source, Difficulty difficulty) {
        boolean active = DifficultyManager.state().isActive(difficulty);
        source.sendSuccess(() -> Component.literal("[Mystrix] " + difficulty.displayName() + ": " + stateText(active)), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int list(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("§6[Dificultades Mystrix]§r"), false);
        for (Difficulty difficulty : Difficulty.values()) {
            boolean active = DifficultyManager.state().isActive(difficulty);
            source.sendSuccess(() -> Component.literal(" - " + difficulty.id() + " = " + stateText(active)), false);
        }
        source.sendSuccess(() -> Component.literal(
                " - nether = " + (DifficultyManager.isNetherEnabled() ? "§aHABILITADO§r" : "§cDESHABILITADO§r")
        ), false);
        source.sendSuccess(() -> Component.literal(
                "Infección/Vacuna: " + DifficultyManager.state().zombificationMinutes
                        + " min | Agua tóxica: cada "
                        + DifficultyManager.state().toxicWaterIntervalSeconds + " s"
        ), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int help(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("§6[Dificultades Mystrix] Comandos OP§r"), false);
        source.sendSuccess(() -> Component.literal("/dificultad listar"), false);
        source.sendSuccess(() -> Component.literal("/dificultad <id> <on|off|toggle>"), false);
        source.sendSuccess(() -> Component.literal("/dificultad todos <on|off>"), false);
        source.sendSuccess(() -> Component.literal("/dificultad nether <on|off|toggle>  (off bloquea entrada y evacúa jugadores al Overworld)"), false);
        source.sendSuccess(() -> Component.literal("/dificultad aldeanos_fertiles <on|off|toggle>  (on elimina requisito de comida; mantiene edad/cooldown/camas)"), false);
        source.sendSuccess(() -> Component.literal("/dificultad marchitamiento_nether <on|off|toggle>  (Wither I suave solo en Nether; al volver al Overworld se elimina)"), false);
        source.sendSuccess(() -> Component.literal("/dificultad marchitamiento_nether force [jugador]  (repara inmediatamente; alias: forzar)"), false);
        source.sendSuccess(() -> Component.literal("/dificultad marchitamiento_nether repair  (revalida config + repara a todos; alias: reparar)"), false);
        source.sendSuccess(() -> Component.literal("/dificultad marchitamiento_nether status  (diagnóstico del watchdog; alias: estado)"), false);
        source.sendSuccess(() -> Component.literal("/dificultad sincronizar  (fuerza resync + rebuild visual en clientes)"), false);
        source.sendSuccess(() -> Component.literal("/dificultad infeccion minutos <1-1440>"), false);
        source.sendSuccess(() -> Component.literal("/dificultad infeccion vacuna <1-1440>  (resetea al mismo tiempo global)"), false);
        source.sendSuccess(() -> Component.literal("/dificultad agua_toxica intervalo <1-3600>  (por defecto: 2 s; pierde 1/2 corazón máximo por pulso)"), false);
        source.sendSuccess(() -> Component.literal("/eventoinffeccion12  (10 s; cura: Debilidad + manzana dorada)"), false);
        source.sendSuccess(() -> Component.literal("/eventoinffeccion12 <jugadores> [segundos]  (cura: Debilidad + manzana dorada)"), false);
        source.sendSuccess(() -> Component.literal("/infeccion cancelar <jugadores>"), false);
        source.sendSuccess(() -> Component.literal("/infeccion estado <jugadores> | /infeccion lista"), false);
        source.sendSuccess(() -> Component.literal("Corazón Dorado: 1 unidad restaura TODOS los corazones máximos perdidos por agua tóxica."), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int syncClients(CommandSourceStack source) {
        DifficultyManager.syncClients();
        source.sendSuccess(() -> Component.literal("[Mystrix] Estado reenviado a todos los clientes; el render se reconstruirá."), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int setZombificationMinutes(CommandSourceStack source, int minutes) {
        DifficultyManager.setZombificationMinutes(minutes);
        source.sendSuccess(() -> Component.literal("[Mystrix] Tiempo base de infección: " + minutes + " minutos (reiniciado también para infectados actuales)."), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int setZombificationVaccineMinutes(CommandSourceStack source, int minutes) {
        DifficultyManager.setZombificationVaccineMinutes(minutes);
        source.sendSuccess(() -> Component.literal("[Mystrix] Tiempo global de infección: " + minutes + " min. La vacuna resetea exactamente a ese mismo tiempo."), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int setToxicInterval(CommandSourceStack source, int seconds) {
        DifficultyManager.setToxicWaterIntervalSeconds(seconds);
        source.sendSuccess(() -> Component.literal("[Mystrix] Agua tóxica: pierde 1/2 corazón máximo cada " + seconds + " s en el agua."), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int forceNetherWitherAll(CommandSourceStack source) {
        if (!DifficultyManager.state().isActive(Difficulty.NETHER_WITHER)) {
            source.sendFailure(Component.literal("[Mystrix] marchitamiento_nether está DESACTIVADO. Actívalo antes de usar force."));
            return 0;
        }
        int repaired = DifficultyManager.forceNetherWitherAll();
        source.sendSuccess(() -> Component.literal(
                "[Mystrix] Force completado: " + repaired + " jugador(es) corregidos inmediatamente."
        ), true);
        return Math.max(Command.SINGLE_SUCCESS, repaired);
    }

    private static int forceNetherWitherPlayer(CommandSourceStack source, ServerPlayer player) {
        if (!DifficultyManager.state().isActive(Difficulty.NETHER_WITHER)) {
            source.sendFailure(Component.literal("[Mystrix] marchitamiento_nether está DESACTIVADO. Actívalo antes de usar force."));
            return 0;
        }
        boolean repaired = DifficultyManager.forceNetherWither(player);
        source.sendSuccess(() -> Component.literal(
                "[Mystrix] " + player.getGameProfile().getName() + ": "
                        + (repaired ? "estado corregido." : "ya estaba correcto.")
        ), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int repairNetherWither(CommandSourceStack source) {
        DifficultyManager.NetherWitherRepairResult result = DifficultyManager.repairNetherWither();
        source.sendSuccess(() -> Component.literal(
                "[Mystrix] Repair completado: config="
                        + (result.configurationReloaded() ? "RECARGADA" : "RUNTIME CONSERVADO")
                        + ", jugadores corregidos=" + result.repairedPlayers() + "."
        ), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int netherWitherStatus(CommandSourceStack source) {
        DifficultyManager.NetherWitherStatus status = DifficultyManager.netherWitherStatus();
        source.sendSuccess(() -> Component.literal("§6[Marchitamiento Nether]§r"), false);
        source.sendSuccess(() -> Component.literal(
                "Estado: " + stateText(status.active())
                        + " | Watchdog: " + (status.watchdogHealthy() ? "§aOK§r" : "§eESPERANDO/ATRASADO§r")
                        + " | intervalo: 20 ticks"
        ), false);
        source.sendSuccess(() -> Component.literal(
                "Online=" + status.onlinePlayers()
                        + " | Nether elegibles=" + status.netherEligiblePlayers()
                        + " | correctos=" + status.netherCorrectPlayers()
                        + " | faltantes=" + status.netherMissingPlayers()
        ), false);
        source.sendSuccess(() -> Component.literal(
                "Wither incorrecto fuera del Nether/excluidos=" + status.outsidePlayersWithWither()
                        + " | Creative/Spectator/muertos=" + status.excludedPlayers()
        ), false);
        source.sendSuccess(() -> Component.literal(
                "Ciclos watchdog=" + status.watchdogCycles()
                        + " | reparados último ciclo=" + status.lastCycleRepairs()
                        + " | reparaciones totales=" + status.totalRepairs()
        ), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int setNether(CommandSourceStack source, boolean enabled) {
        DifficultyManager.setNetherEnabled(enabled);
        source.sendSuccess(() -> Component.literal(
                "[Mystrix] Nether: " + (enabled ? "§aHABILITADO§r" : "§cDESHABILITADO§r")
        ), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int netherStatus(CommandSourceStack source) {
        boolean enabled = DifficultyManager.isNetherEnabled();
        source.sendSuccess(() -> Component.literal(
                "[Mystrix] Nether: " + (enabled ? "§aHABILITADO§r" : "§cDESHABILITADO§r")
        ), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int startInfectionEvent(CommandSourceStack source, Collection<ServerPlayer> players, int seconds) {
        int started = 0;
        int skipped = 0;
        for (ServerPlayer player : players) {
            if (InfectionEventManager.start(player, seconds)) started++;
            else skipped++;
        }

        int finalStarted = started;
        int finalSkipped = skipped;
        source.sendSuccess(() -> Component.literal(
                "[Mystrix] Evento Infección: " + finalStarted + " jugador(es) infectados por "
                        + seconds + " s" + (finalSkipped > 0 ? " | omitidos: " + finalSkipped : "")
        ), true);
        DifficultyManager.saveNow();
        return Math.max(Command.SINGLE_SUCCESS, started);
    }

    private static int cancelInfectionEvent(CommandSourceStack source, Collection<ServerPlayer> players) {
        int cancelled = 0;
        for (ServerPlayer player : players) {
            if (InfectionEventManager.cancel(player, true)) cancelled++;
        }

        int finalCancelled = cancelled;
        source.sendSuccess(() -> Component.literal(
                "[Mystrix] Evento Infección cancelado para " + finalCancelled + " jugador(es)."
        ), true);
        DifficultyManager.saveNow();
        return Math.max(Command.SINGLE_SUCCESS, cancelled);
    }

    private static int infectionEventStatus(CommandSourceStack source, Collection<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            if (InfectionEventManager.isActive(player)) {
                int seconds = InfectionEventManager.remainingSeconds(player);
                source.sendSuccess(() -> Component.literal(
                        "[Mystrix] " + player.getGameProfile().getName()
                                + ": §5INFECTADO§r | " + seconds + " s restantes"
                ), false);
            } else {
                source.sendSuccess(() -> Component.literal(
                        "[Mystrix] " + player.getGameProfile().getName() + ": sin infección de evento"
                ), false);
            }
        }
        return Command.SINGLE_SUCCESS;
    }

    private static int infectionEventList(CommandSourceStack source) {
        int count = 0;
        for (ServerPlayer player : source.getServer().getPlayerList().getPlayers()) {
            if (!InfectionEventManager.isActive(player)) continue;
            count++;
            int seconds = InfectionEventManager.remainingSeconds(player);
            source.sendSuccess(() -> Component.literal(
                    " - " + player.getGameProfile().getName() + ": " + seconds + " s"
            ), false);
        }
        int finalCount = count;
        source.sendSuccess(() -> Component.literal(
                "[Mystrix] Infecciones de evento activas online: " + finalCount
        ), false);
        return Command.SINGLE_SUCCESS;
    }

    private static String stateText(boolean active) {
        return active ? "§aACTIVADA§r" : "§cDESACTIVADA§r";
    }
}
