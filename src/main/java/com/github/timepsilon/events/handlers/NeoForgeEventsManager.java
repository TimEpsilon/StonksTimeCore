package com.github.timepsilon.events.handlers;

import com.github.timepsilon.Core;
import com.github.timepsilon.commands.STCCommand;
import com.github.timepsilon.config.SqlStatsGate;
import com.github.timepsilon.database.BankSaveScheduler;
import com.github.timepsilon.database.GrafanaSnapshotScheduler;
import com.github.timepsilon.database.MoneyDatabase;
import com.github.timepsilon.database.SCTTransactionDatabase;
import com.github.timepsilon.database.pending.PendingWritesStore;
import com.github.timepsilon.datamaps.DataMaps;
import com.github.timepsilon.datamaps.SCTManager;
import com.github.timepsilon.datamaps.SCTMap;
import com.github.timepsilon.utils.TimeUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.awt.*;

@EventBusSubscriber(modid = Core.MODID)
public class NeoForgeEventsManager {

    public static final Color COLOR = Color.decode("#4f913f");
    public static final Color COLOR_TIME = Color.decode("#4a5c46");
    public static final Color COLOR_PERCENT = Color.decode("#5a5e59");

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        Float sct = SCTManager.SCT_MAP.get(stack.getItem());
        SCTMap sctMap = stack.getItem().builtInRegistryHolder().getData(DataMaps.SCT_MAP);

        if (sct != null) {
            float original = sctMap.SCT();
            System.out.println(stack.getItem());
            if (sct < 0) {
                event.getToolTip()
                        .add(Component.literal("SCT : ")
                                .withStyle(Style.EMPTY.withColor(COLOR.getRGB()))
                                .append(Component.literal("NaN")
                                        .withStyle(Style.EMPTY.withColor(COLOR.getRGB()))
                                        .withStyle(ChatFormatting.OBFUSCATED)));
            } else {
                event.getToolTip()
                        .add(Component.literal("SCT : ")
                                .append(Float.toString(Math.round(sct*1000)/1000f))
                                .withStyle(Style.EMPTY.withColor(COLOR.getRGB()))
                                .append(Component.literal(" (" + TimeUtils.SCTToTime(sct) + ")").withStyle(Style.EMPTY.withColor(COLOR_TIME.getRGB())))
                                .append(Component.literal(" (" + Math.round(sct/original*100) + "%)").withStyle(Style.EMPTY.withColor(COLOR_PERCENT.getRGB())))
                        );
            }
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        STCCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerLoad(ServerStartedEvent event) {
        PendingWritesStore.get().bindServer(event.getServer());
        if (!SqlStatsGate.isEnabled()) {
            Core.LOGGER.info("SQL stats disabled — skipping PostgreSQL connection and bank save scheduler.");
            return;
        }
        Core.LOGGER.info("Database Setup...");
        SCTTransactionDatabase.getDatabase().load(event.getServer());
        MoneyDatabase.getDatabase().load(event.getServer());
        BankSaveScheduler.start(event.getServer());
        GrafanaSnapshotScheduler.start(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStop(ServerStoppedEvent event) {
        if (!SqlStatsGate.isEnabled()) {
            PendingWritesStore.get().clearServer();
            return;
        }
        GrafanaSnapshotScheduler.stop();
        BankSaveScheduler.stop();
        MoneyDatabase.getDatabase().saveBanks();

        Core.LOGGER.info("Database Shutdown...");
        SCTTransactionDatabase.getDatabase().unload();
        MoneyDatabase.getDatabase().unload();
        PendingWritesStore.get().clearServer();
    }
}
