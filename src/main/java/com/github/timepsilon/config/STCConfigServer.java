package com.github.timepsilon.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

public class STCConfigServer {

    public static final STCConfigServer CONFIG;
    public static final ModConfigSpec CONFIG_SPEC;

    public final ModConfigSpec.IntValue BASE_TIME;
    public final ModConfigSpec.IntValue TIME_TO_MONEY;
    public final ModConfigSpec.IntValue SAFE_TIME;
    public final ModConfigSpec.IntValue DANGER_TIME;
    public final ModConfigSpec.IntValue DT_FOR_GAIN_1HP;
    public final ModConfigSpec.IntValue DT_FOR_LOSE_1HP;
    public final ModConfigSpec.IntValue MAX_HP;
    public final ModConfigSpec.IntValue MIN_HP;
    public final ModConfigSpec.IntValue SCT_REDUCTION_CHARACTERISTIC_AMOUNT;
    public final ModConfigSpec.DoubleValue SCT_REDUCTION_LIMIT_PROPORTION;
    public final ModConfigSpec.IntValue SCT_REDUCTION_TIME;
    public final ModConfigSpec.DoubleValue RANDOMIUM_LOG_MEAN;
    public final ModConfigSpec.DoubleValue RANDOMIUM_LOG_ERROR;
    public final ModConfigSpec.IntValue MALUS_AVERAGE_TIME;
    public final ModConfigSpec.IntValue DEATH_CAP;

    public final ModConfigSpec.DoubleValue DEATH_LOSS;
    public final ModConfigSpec.DoubleValue SRE_GAIN_AMOUNT;
    public final ModConfigSpec.DoubleValue SRE_GAIN_ERROR;
    public final ModConfigSpec.DoubleValue SRE_LOSS_AMOUNT;
    public final ModConfigSpec.DoubleValue SRE_LOSS_ERROR;
    public final ModConfigSpec.DoubleValue SRE_TP_DISTANCE;
    public final ModConfigSpec.DoubleValue SRE_TP_PROBABILITY;
    public final ModConfigSpec.IntValue SRE_LIFELINK_DURATION;
    public final ModConfigSpec.IntValue SRE_HOT_POTATO_DURATION;
    public final ModConfigSpec.DoubleValue SRE_SLOW_DOWN_FACTOR;
    public final ModConfigSpec.IntValue SRE_SLOW_DOWN_DURATION;
    public final ModConfigSpec.DoubleValue SRE_SPEED_UP_FACTOR;
    public final ModConfigSpec.IntValue SRE_SPEED_UP_DURATION;
    public final ModConfigSpec.IntValue SRE_LUCKY_SCT_DURATION;
    public final ModConfigSpec.IntValue SRE_TIMELESS_DURATION;
    public final ModConfigSpec.IntValue SRE_TIMELESS_LOSS;
    public final ModConfigSpec.IntValue SRE_GROWTH_SPURT_DURATION;
    public final ModConfigSpec.DoubleValue SRE_GROWTH_SPURT_FACTOR;
    public final ModConfigSpec.IntValue SRE_SHRINKFLATION_DURATION;
    public final ModConfigSpec.DoubleValue SRE_SHRINKFLATION_FACTOR;
    public final ModConfigSpec.IntValue SRE_MIRROR_DURATION;
    public final ModConfigSpec.DoubleValue SCT_GOLDEN_TICKET_PROBABILITY;
    public final ModConfigSpec.DoubleValue SCT_GOLDEN_TICKET_ADDITIONAL_PROBABILITY;

    public final ModConfigSpec.BooleanValue ENABLE_SQL_STATS;
    public final ModConfigSpec.IntValue BANK_SAVE_INTERVAL_SECONDS;
    public final ModConfigSpec.IntValue GRAFANA_SNAPSHOT_INTERVAL_SECONDS;
    public final ModConfigSpec.IntValue MONEY_GRAPH_WINDOW_MINUTES;

    public final ModConfigSpec.IntValue BANKRUPTCY_INITIAL_DEBT;
    public final ModConfigSpec.IntValue BANKRUPTCY_SPEED;
    public final ModConfigSpec.IntValue BANKRUPTCY_MALUS_STEP;
    public final ModConfigSpec.IntValue BANKRUPTCY_AD_INTERVAL;
    public final ModConfigSpec.IntValue BANKRUPTCY_DETONATION_DELAY;
    public final ModConfigSpec.IntValue BANKRUPTCY_SCALE_HOURS;
    public final ModConfigSpec.DoubleValue BANKRUPTCY_SCALE_MAX;
    public final ModConfigSpec.DoubleValue BANKRUPTCY_NEWCOMER_FACTOR;

    static {
        Pair<STCConfigServer,ModConfigSpec> pair = new ModConfigSpec.Builder().configure(STCConfigServer::new);
        CONFIG = pair.getLeft();
        CONFIG_SPEC = pair.getRight();
    }

    private STCConfigServer(ModConfigSpec.Builder builder) {
        builder.translation("config.stonkstimecore.timer").push("timer");
        BASE_TIME = builder
                .comment("The starting time that a new player starts at. (s)")
                .translation("config.stonkstimecore.baseTime")
                .defineInRange("baseTime", 4*60*60, 0, Integer.MAX_VALUE);
        TIME_TO_MONEY = builder
                .comment("Conversion factor to convert the player's time (s) to the player's money.")
                .translation("config.stonkstimecore.timeToMoney")
                .defineInRange("timeToMoney", 1, 1, Integer.MAX_VALUE);
        SAFE_TIME = builder
                .comment("Time above which the player starts gaining max HP. (s)")
                .translation("config.stonkstimecore.safeTime")
                .defineInRange("safeTime", 6*60*60, 0, Integer.MAX_VALUE);
        DANGER_TIME = builder
                .comment("Time under which the player starts losing max HP. (s)")
                .translation("config.stonkstimecore.dangerTime")
                .defineInRange("dangerTime", 30*60, 0, Integer.MAX_VALUE);
        DT_FOR_GAIN_1HP = builder
                .comment("Time needed to get 1 additional max HP once above safeTime. (s)")
                .translation("config.stonkstimecore.dtForGain1HP")
                .defineInRange("dtForGain1HP", 2*60*60, 1, Integer.MAX_VALUE);
        DT_FOR_LOSE_1HP = builder
                .comment("Time needed to lose 1 additional max HP once below dangerTime. (s)")
                .translation("config.stonkstimecore.dtForLose1HP")
                .defineInRange("dtForLose1HP", 3*60, 1, Integer.MAX_VALUE);
        MAX_HP = builder
                .comment("Maximum HP a player can achieve through time.")
                .translation("config.stonkstimecore.maxHP")
                .defineInRange("maxHP",20, 0, 60);
        MIN_HP = builder
                .comment("Minimum HP a player can lose through time.")
                .translation("config.stonkstimecore.minHP")
                .defineInRange("minHP",10, 0, 20);
        DEATH_LOSS = builder
                .comment("Fraction of money that should be lost on player death.")
                .translation("config.stonkstimecore.deathLoss")
                .defineInRange("deathLoss",0.1, 0, 1);
        DEATH_CAP = builder
                .comment("Maximum amount of time that can be lost on death, in seconds")
                .translation("config.stonkstimecore.deathCap")
                .defineInRange("deathCap", 3600, 0, Integer.MAX_VALUE);
        SCT_REDUCTION_CHARACTERISTIC_AMOUNT = builder
                .comment("For an item with a default SCT of 1, how many items should be sold before losing 50% of the price compared to the minimum?")
                .translation("config.stonkstimecore.SCTReductionCharacteristicAmount")
                .defineInRange("SCTReductionCharacteristicAmount", 8000, 1, Integer.MAX_VALUE);
        SCT_REDUCTION_LIMIT_PROPORTION = builder
                .comment("For an item with price P, how low can its value fall, as a fraction of P. A value of 0.1 means that the item will not fall lower than 10% of P.")
                .translation("config.stonkstimecore.SCTReductionLimitProportion")
                .defineInRange("SCTReductionLimitProportion", 0.1f, 0, 1);
        SCT_REDUCTION_TIME = builder
                .comment("How many hours should a transaction count towards decreasing an item's price?")
                .translation("config.stonkstimecore.SCTReductionTime")
                .defineInRange("SCTReductionTime", 72, 1, 720);
        RANDOMIUM_LOG_MEAN = builder
                .comment("When converting randomium, what is the average of the conversion value, in log scale. A value of 2 means that 50% of values lie under 10^2 = 100.")
                .translation("config.stonkstimecore.RandomiumLogMean")
                .defineInRange("RandomiumLogMean",2f, -3,5);
        RANDOMIUM_LOG_ERROR = builder
                .comment("When converting randomium, what is the standard deviation of the conversion value, in log scale.")
                .translation("config.stonkstimecore.RandomiumLogStd")
                .defineInRange("RandomiumLogStd",0.8f, 0.00001f,3.5f);
        MALUS_AVERAGE_TIME = builder
                .comment("How long, in seconds, should a malus apply to a bankrupt player on average.")
                .translation("config.stonkstimecore.malusTime")
                .defineInRange("malusTime", 1800, 1, Integer.MAX_VALUE);

        builder.pop();
        builder.translation("config.stonkstimecore.sre").push("SRE");

        SCT_GOLDEN_TICKET_PROBABILITY = builder
                .comment("Probability for a single item to turn into a golden ticket upon deconstruction.")
                .translation("config.stonkstimecore.goldenTicketProbability")
                .defineInRange("goldenTicketProbability", 0.0002, 0, 1);
        SCT_GOLDEN_TICKET_ADDITIONAL_PROBABILITY = builder
                .comment("Max additional probability for a single item to turn into a golden ticket upon deconstruction, based on the Item's price.")
                .translation("config.stonkstimecore.goldenTicketAdditionalProbability")
                .defineInRange("goldenTicketAdditionalProbability", 0.0008, 0, 1);
        SRE_GAIN_AMOUNT = builder
                .comment("Average amount of time (in seconds) gained for event WinMoney.")
                .translation("config.stonkstimecore.sre.gainAmount")
                .defineInRange("gainAmount", 3600f, 0, Integer.MAX_VALUE);
        SRE_GAIN_ERROR = builder
                .comment("Standard deviation of time (in seconds) gained for event WinMoney.")
                .translation("config.stonkstimecore.sre.gainError")
                .defineInRange("gainError", 600f, 0, Integer.MAX_VALUE);
        SRE_LOSS_AMOUNT = builder
                .comment("Average amount of time (in seconds) lost for event WinMoney.")
                .translation("config.stonkstimecore.sre.lossAmount")
                .defineInRange("lossAmount", 1800f, 0, Integer.MAX_VALUE);
        SRE_LOSS_ERROR = builder
                .comment("Standard deviation of time (in seconds) lost for event WinMoney.")
                .translation("config.stonkstimecore.sre.lossError")
                .defineInRange("lossError", 300f, 0, Integer.MAX_VALUE);
        SRE_TP_DISTANCE = builder
                .comment("Radius in which the player will be teleported.")
                .translation("config.stonkstimecore.sre.tpDistance")
                .defineInRange("tpDistance", 1000f, 0, 10000);
        SRE_TP_PROBABILITY = builder
                .comment("Probability for the player to be teleported in front of a moving train.")
                .translation("config.stonkstimecore.sre.tpProbability")
                .defineInRange("tpProbability", 0.8f, 0, 1);
        SRE_LIFELINK_DURATION = builder
                .comment("Duration (in seconds) for the lifelink effect.")
                .translation("config.stonkstimecore.sre.lifelinkDuration")
                .defineInRange("lifelinkDuration", 3600, 1, Integer.MAX_VALUE);
        SRE_HOT_POTATO_DURATION = builder
                .comment("Duration (in seconds) until the hot potato kills the player.")
                .translation("config.stonkstimecore.sre.hotPotatoDuration")
                .defineInRange("hotPotatoDuration", 600, 1, Integer.MAX_VALUE);
        SRE_SLOW_DOWN_FACTOR = builder
                .comment("Factor by which to slow down time. 1 is 20tps, 0 freezes time completely.")
                .translation("config.stonkstimecore.sre.slowDownFactor")
                .defineInRange("slowDownFactor", 0.25, 0, 1);
        SRE_SLOW_DOWN_DURATION = builder
                .comment("Duration (in seconds, absolute time) during which time will be slowed down.")
                .translation("config.stonkstimecore.sre.slowDownDuration")
                .defineInRange("slowDownDuration", 60, 1, Integer.MAX_VALUE);
        SRE_SPEED_UP_FACTOR = builder
                .comment("Factor by which to speed up time. 1 is 20tps.")
                .translation("config.stonkstimecore.sre.speedUpFactor")
                .defineInRange("speedUpFactor", 4f, 1, 100);
        SRE_SPEED_UP_DURATION = builder
                .comment("Duration (in seconds, absolute time) during which time will be sped up.")
                .translation("config.stonkstimecore.sre.speedUpDuration")
                .defineInRange("speedUpDuration", 60, 1, Integer.MAX_VALUE);
        SRE_LUCKY_SCT_DURATION = builder
                .comment("Duration (in seconds) during which SCT generation is multiplied.")
                .translation("config.stonkstimecore.sre.luckySCTDuration")
                .defineInRange("luckySCTDuration", 900, 1, Integer.MAX_VALUE);
        SRE_TIMELESS_DURATION = builder
                .comment("Duration (in seconds) during which incoming damage drops money.")
                .translation("config.stonkstimecore.sre.timelessDuration")
                .defineInRange("timelessDuration", 600, 1, Integer.MAX_VALUE);
        SRE_TIMELESS_LOSS = builder
                .comment("Amount of money to lose on incoming damage.")
                .translation("config.stonkstimecore.sre.timelessLoss")
                .defineInRange("timelessLoss", 30, 0, Integer.MAX_VALUE);
        SRE_GROWTH_SPURT_DURATION = builder
                .comment("Duration (in seconds) during which the entity will be taller.")
                .translation("config.stonkstimecore.sre.growthSpurtDuration")
                .defineInRange("growthSpurtDuration",120, 1, Integer.MAX_VALUE);
        SRE_GROWTH_SPURT_FACTOR = builder
                .comment("Percent by which to increment the size of the entity, so at 0.5, a 2m tall player will be 3m at level 1, 4m at level 2, etc.")
                .translation("config.stonkstimecore.sre.growthSpurtFactor")
                .defineInRange("growthSpurtFactor",0.5f, 0, 10);
        SRE_SHRINKFLATION_DURATION = builder
                .comment("Duration (in seconds) during which the entity will be shorter.")
                .translation("config.stonkstimecore.sre.shrinkflationDuration")
                .defineInRange("shrinkflationDuration",120, 1, Integer.MAX_VALUE);
        SRE_SHRINKFLATION_FACTOR = builder
                .comment("Factor by which to divide the base size of the entity, multiplied by the level, so at 1.25, a 2m tall player will be 1.6m at level 1, 0.8m at level 2, etc.")
                .translation("config.stonkstimecore.sre.shrinkflationFactor")
                .defineInRange("shrinkflationFactor",1.25f, 1, Integer.MAX_VALUE);
        SRE_MIRROR_DURATION = builder
                .comment("Duration (in seconds) during which the camera will be flipped.")
                .translation("config.stonkstimecore.sre.mirrorDuration")
                .defineInRange("mirrorDuration",180, 0, Integer.MAX_VALUE);

        builder.pop();
        builder.translation("config.stonkstimecore.database").push("Database");
        ENABLE_SQL_STATS = builder
                .comment("Enable analytics writes to the embedded SQLite database (bank snapshots + SCT transactions).",
                        "The database is a single file (stonkstime.db) inside the world save — no external server required,",
                        "so this works the same in singleplayer and on a dedicated server.",
                        "Enabled by default; set to false to skip all analytics SQL.")
                .translation("config.stonkstimecore.database.enableSqlStats")
                .define("enableSqlStats", true);
        BANK_SAVE_INTERVAL_SECONDS = builder
                .comment("Cron interval (wall-clock seconds) for periodic bank balance snapshots to SQLite.",
                        "Uses a background scheduler, not server ticks. Minimum 1 second.")
                .translation("config.stonkstimecore.database.bankSaveIntervalSeconds")
                .defineInRange("bankSaveIntervalSeconds", 1, 1, Integer.MAX_VALUE);
        GRAFANA_SNAPSHOT_INTERVAL_SECONDS = builder
                .comment("Cron interval (wall-clock seconds) for writing a non-WAL copy of the database",
                        "(stonkstime-export.db) that Grafana can read. The live DB uses WAL, whose shared",
                        "memory cannot be mmap'd over Docker bind mounts, so Grafana must read this copy.",
                        "Set to 0 to disable the snapshot (e.g. if Grafana reads the live file natively).")
                .translation("config.stonkstimecore.database.grafanaSnapshotIntervalSeconds")
                .defineInRange("grafanaSnapshotIntervalSeconds", 15, 0, Integer.MAX_VALUE);
        MONEY_GRAPH_WINDOW_MINUTES = builder
                .comment("Time span (minutes) of the money graph shown in the player list (tab), e.g. 30, 60 or 240.",
                        "Needs enableSqlStats.")
                .translation("config.stonkstimecore.database.moneyGraphWindowMinutes")
                .defineInRange("moneyGraphWindowMinutes", 240, 5, 24 * 60);

        builder.pop();

        builder.push("Bankruptcy");
        BANKRUPTCY_INITIAL_DEBT = builder
                .comment("Debt (in seconds) a player starts with when they reach 0s and go bankrupt.")
                .translation("config.stonkstimecore.bankruptcy.initialDebt")
                .defineInRange("bankruptcyInitialDebt", 60 * 60, 0, Integer.MAX_VALUE);
        BANKRUPTCY_SPEED = builder
                .comment("While bankrupt, the time runs this many times faster: 1 minute of play consumes this many minutes of debt.")
                .translation("config.stonkstimecore.bankruptcy.speed")
                .defineInRange("bankruptcySpeed", 4, 1, 100);
        BANKRUPTCY_MALUS_STEP = builder
                .comment("A permanent malus is given each time the debt grows by this amount (in seconds), after the initial debt.")
                .translation("config.stonkstimecore.bankruptcy.malusStep")
                .defineInRange("bankruptcyMalusStep", 5 * 60, 1, Integer.MAX_VALUE);
        BANKRUPTCY_AD_INTERVAL = builder
                .comment("A fake advertisement pops up on the screen of bankrupt players every this many seconds. 0 disables them.")
                .translation("config.stonkstimecore.bankruptcy.adInterval")
                .defineInRange("bankruptcyAdInterval", 3 * 60, 0, Integer.MAX_VALUE);
        BANKRUPTCY_DETONATION_DELAY = builder
                .comment("Detonation malus: seconds a player may stand still at level 1 before exploding. Divided by the level (at least 5 s).")
                .translation("config.stonkstimecore.bankruptcy.detonationDelay")
                .defineInRange("bankruptcyDetonationDelay", 60, 5, 3600);
        BANKRUPTCY_SCALE_HOURS = builder
                .comment("The more a player has played, the harder their bankruptcy: scale = log2(1 + hours played / this), up to bankruptcyScaleMax.",
                        "Factor = bankruptcyNewcomerFactor at 0h, rising to 1 (the base values) at this many hours played, then 2 x scale - 1.",
                        "The initial debt is multiplied by the factor and the speed by its square root. 0 disables the scaling.")
                .translation("config.stonkstimecore.bankruptcy.scaleHours")
                .defineInRange("bankruptcyScaleHours", 20, 0, Integer.MAX_VALUE);
        BANKRUPTCY_SCALE_MAX = builder
                .comment("Highest scale, reached at 3 x bankruptcyScaleHours played with the default 2: factor x3.")
                .translation("config.stonkstimecore.bankruptcy.scaleMax")
                .defineInRange("bankruptcyScaleMax", 2.0, 0.0, 10.0);
        BANKRUPTCY_NEWCOMER_FACTOR = builder
                .comment("Factor for a player who has not played yet: their initial debt is multiplied by this, their speed by its square root.")
                .translation("config.stonkstimecore.bankruptcy.newcomerFactor")
                .defineInRange("bankruptcyNewcomerFactor", 0.5, 0.05, 1.0);
        builder.pop();
    }

}
