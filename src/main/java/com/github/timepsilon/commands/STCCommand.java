package com.github.timepsilon.commands;


import com.github.timepsilon.commands.bankrupt.BankruptLogic;
import com.github.timepsilon.commands.collector.CollectorLogic;
import com.github.timepsilon.commands.debt.DebtLogic;
import com.github.timepsilon.commands.equivalency.GenerateEquivalency;
import com.github.timepsilon.commands.events.EventsLogic;
import com.github.timepsilon.commands.grace.GraceLogic;
import com.github.timepsilon.commands.isout.OutLogic;
import com.github.timepsilon.commands.loot.IterateLoots;
import com.github.timepsilon.commands.timegear.TimeGearLogic;
import com.github.timepsilon.commands.timer.TimerLogic;
import com.github.timepsilon.debt.BankruptcyAds;
import com.github.timepsilon.stonksevent.StonksEventType;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.UuidArgument;

public class STCCommand {

    /**
     * The admin command for the mod. Requires permission level 2.
     * <p>
     * Syntax:
     * <pre>
     * /stc equiv generate
     * /stc loots (generate | match)
     * /stc timer    &lt;player&gt; (get | set &lt;seconds&gt; | add &lt;seconds&gt; | running &lt;true|false&gt;)
     * /stc out      &lt;player&gt; (get | set &lt;true|false&gt;)
     * /stc events   (list | add &lt;player&gt; &lt;EventType&gt; | remove &lt;player&gt; &lt;EventType&gt;)
     * /stc timegear &lt;gearUUID&gt; &lt;playerUUID&gt;
     * /stc debt     &lt;player&gt; (get | set &lt;seconds&gt; | add &lt;seconds&gt;)
     * /stc grace    &lt;player&gt; (get | set &lt;seconds&gt; | add &lt;seconds&gt;)
     * /stc bankrupt &lt;player&gt; (get | set &lt;count&gt; | add &lt;count&gt;)
     * /stc ad        &lt;players&gt; [countdown]
     * /stc collector &lt;players&gt; (get | hunt | dismiss)
     * </pre>
     * <ul>
     *     <li><b>equiv generate</b>: generates the equivalency files.</li>
     *     <li><b>loots generate | match</b>: iterates over the loot tables / matches loot patterns.</li>
     *     <li><b>timer</b>: reads or edits a player's remaining time (in seconds).
     *         {@code running} starts or stops the timer for everyone.</li>
     *     <li><b>out</b>: reads or sets whether a player is out (bankrupt).</li>
     *     <li><b>events</b>: lists, adds or removes a {@link StonksEventType} for a player.
     *         The event name is tab-completed.</li>
     *     <li><b>timegear</b>: sets the owner of a time gear. The gear UUID is suggested from the
     *         gear the sender is looking at, and the player UUID from the known bank accounts.</li>
     *     <li><b>debt</b>: reads or edits a player's debt, given in seconds
     *         (stored internally as M-Cents). {@code set} accepts negative
     *         values, and a negative debt counts as "paid" on the next tick.</li>
     *     <li><b>grace</b>: reads or edits the remaining grace period after leaving bankruptcy,
     *         in seconds. {@code set} must be &gt;= 0 and {@code add} may be negative.</li>
     *     <li><b>bankrupt</b>: reads or edits how many times a player went bankrupt.
     *         {@code set} must be &gt;= 0 and {@code add} may be negative.</li>
     *     <li><b>ad</b>: shows a random fake ad to online players, bankrupt or not, after a countdown of
     *         10 s by default (0 to 600).</li>
     *     <li><b>collector</b>: shows the Debt Collector hunt of online players and the seconds before the next one,
     *         sends it after them (a bankrupt player is hunted until caught, any other player like on a night
     *         hunt, which gives up after {@code debtCollectorNightDuration}), or calls it off.</li>
     * </ul>
     * <p>
     * {@code <player>} is a game profile (name, selector or offline player known to the server),
     * so the player does not have to be online.
     * <p>
     * Examples:
     * <pre>
     * /stc debt Steve add 3600      adds 1h of debt
     * /stc grace Steve set 14400    gives 4h of SCT grace
     * /stc bankrupt Steve set 0     resets the bankruptcy count
     * </pre>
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
                                                        .executes(OutLogic::setOut)))))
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
                                                .executes(TimeGearLogic::setOwner))))
                        .then(Commands.literal("debt")
                                .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                        .then(Commands.literal("get").executes(DebtLogic::getDebt))
                                        .then(Commands.literal("set")
                                                .then(Commands.argument("value", IntegerArgumentType.integer())
                                                        .executes(DebtLogic::setDebt)))
                                        .then(Commands.literal("add")
                                                .then(Commands.argument("value", IntegerArgumentType.integer())
                                                        .executes(DebtLogic::addDebt)))))
                        .then(Commands.literal("grace")
                                .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                        .then(Commands.literal("get").executes(GraceLogic::getGrace))
                                        .then(Commands.literal("set")
                                                .then(Commands.argument("value", IntegerArgumentType.integer(0))
                                                        .executes(GraceLogic::setGrace)))
                                        .then(Commands.literal("add")
                                                .then(Commands.argument("value", IntegerArgumentType.integer())
                                                        .executes(GraceLogic::addGrace)))))
                        .then(Commands.literal("bankrupt")
                                .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                        .then(Commands.literal("get").executes(BankruptLogic::getBankrupt))
                                        .then(Commands.literal("set")
                                                .then(Commands.argument("value", IntegerArgumentType.integer(0))
                                                        .executes(BankruptLogic::setBankrupt)))
                                        .then(Commands.literal("add")
                                                .then(Commands.argument("value", IntegerArgumentType.integer())
                                                        .executes(BankruptLogic::addBankrupt)))))
                        .then(Commands.literal("ad")
                                .then(Commands.argument("player", EntityArgument.players())
                                        .executes(ctx -> CollectorLogic.showAd(ctx, BankruptcyAds.AD_COUNTDOWN))
                                        .then(Commands.argument("countdown", IntegerArgumentType.integer(0, 600))
                                                .executes(ctx -> CollectorLogic.showAd(ctx, IntegerArgumentType.getInteger(ctx, "countdown"))))))
                        .then(Commands.literal("collector")
                                .then(Commands.argument("player", EntityArgument.players())
                                        .then(Commands.literal("get").executes(CollectorLogic::get))
                                        .then(Commands.literal("hunt").executes(CollectorLogic::hunt))
                                        .then(Commands.literal("dismiss").executes(CollectorLogic::dismiss))));


        dispatcher.register(literalargumentbuilder);
    }

}
