package com.github.timepsilon.commands;


import com.github.timepsilon.commands.equivalency.GenerateEquivalency;
import com.github.timepsilon.commands.events.EventsLogic;
import com.github.timepsilon.commands.isout.OutLogic;
import com.github.timepsilon.commands.loot.IterateLoots;
import com.github.timepsilon.commands.timegear.TimeGearLogic;
import com.github.timepsilon.commands.timer.TimerLogic;
import com.github.timepsilon.stonksevent.StonksEventType;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.UuidArgument;

public class STCCommand {

    /**
     * The admin command for the mod
     * <p>
     * Syntax is as follows :
     * <p>
     * /stc (equiv|timer|out|events) ...
     * <ul>
     *     <li>... equiv generate</li>
     *     <li>... timer &lt;player&gt; (get|set|add|stop)</li>
     *     <li>... out &lt;player&gt; (get|set)</li>
     *     <li>... list | add &lt;player&gt; &lt;EventType&gt; | remove &lt;player&gt; &lt;EventType&gt; </li>
     * </ul>
     */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {

        LiteralArgumentBuilder<CommandSourceStack> literalargumentbuilder =
                Commands.literal("stc").requires(p -> p.hasPermission(2))
                        .then(Commands.literal("equiv")
                                .then(Commands.literal("generate")
                                        .executes(GenerateEquivalency::generateFiles)))
                        .then(Commands.literal("loots")
                                .then(Commands.literal("generate")
                                    .executes(IterateLoots::iterateLoots))
                                .then(Commands.literal("match")
                                        .executes(IterateLoots::PatternMatch)))
                        .then(Commands.literal("timer")
                                .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                        .then(Commands.literal("get")
                                                .executes(TimerLogic::getTime))
                                        .then(Commands.literal("set")
                                                .then(Commands.argument("value", IntegerArgumentType.integer(0))
                                                    .executes(TimerLogic::setTime)))
                                        .then(Commands.literal("add")
                                                .then(Commands.argument("value", IntegerArgumentType.integer())
                                                    .executes(TimerLogic::addTime)))
                                        .then(Commands.literal("running")
                                                .then(Commands.argument("boolean", BoolArgumentType.bool())
                                                    .executes(TimerLogic::toggleTimer)))))
                        .then(Commands.literal("out")
                                .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                        .then(Commands.literal("get")
                                                .executes(OutLogic::getOut))
                                        .then(Commands.literal("set")
                                                .then(Commands.argument("boolean", BoolArgumentType.bool())
                                                        .executes(OutLogic::setOut)))
                                        .then(Commands.literal("debt")
                                                .executes(OutLogic::getDebt))
                                        .then(Commands.literal("maluses")
                                                .then(Commands.literal("clear")
                                                        .executes(OutLogic::clearMaluses)))
                                        .then(Commands.literal("ad")
                                                .executes(ctx -> OutLogic.showAd(ctx, com.github.timepsilon.bankruptcy.BankruptcyManager.AD_COUNTDOWN))
                                                .then(Commands.argument("countdown", IntegerArgumentType.integer(0, 600))
                                                        .executes(ctx -> OutLogic.showAd(ctx, IntegerArgumentType.getInteger(ctx, "countdown")))))))
                        .then(Commands.literal("events")
                                .then(Commands.literal("list")
                                        .executes(EventsLogic::listEvents))
                                .then(Commands.literal("add")
                                        .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                                .then(Commands.argument("event", StringArgumentType.word())
                                                        .suggests((ctx, builder) -> {
                                                            for (StonksEventType stonksEventType : StonksEventType.values()) {
                                                                builder.suggest(stonksEventType.name());
                                                            }
                                                            return builder.buildFuture();
                                                        })
                                                        .executes(EventsLogic::addEvent))))
                                .then(Commands.literal("remove")
                                        .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                                .then(Commands.argument("event", StringArgumentType.word())
                                                        .suggests((ctx, builder) -> {
                                                            for (StonksEventType stonksEventType : StonksEventType.values()) {
                                                                builder.suggest(stonksEventType.name());
                                                            }
                                                            return builder.buildFuture();
                                                        })
                                                        .executes(EventsLogic::removeEvent)))))
                        .then(Commands.literal("timegear")
                                .then(Commands.argument("gear", UuidArgument.uuid())
                                        .suggests(TimeGearLogic::suggestLookedAtGear)
                                        .then(Commands.argument("player", UuidArgument.uuid())
                                                .suggests(TimeGearLogic::suggestBankPlayers)
                                                .executes(TimeGearLogic::setOwner))));


        dispatcher.register(literalargumentbuilder);
    }

}
