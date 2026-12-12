package com.github.timepsilon.time;

import com.github.timepsilon.Core;
import com.github.timepsilon.block.ModBlocks;
import com.github.timepsilon.config.STCConfigClient;
import com.github.timepsilon.config.STCConfigServer;
import com.github.timepsilon.debt.DebtData;
import com.github.timepsilon.debt.DebtHandler;
import com.github.timepsilon.packets.server.IsOutPacket;
import com.github.timepsilon.packets.server.PlayersAreOutPacket;
import com.github.timepsilon.sounds.ModSounds;
import com.github.timepsilon.time.client.ClientOutState;
import dev.ithundxr.createnumismatics.Numismatics;
import dev.ithundxr.createnumismatics.content.backend.BankAccount;
import dev.ithundxr.createnumismatics.registry.NumismaticsBlocks;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.UsernameCache;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.awt.*;
import java.util.Set;
import java.util.UUID;

import static com.github.timepsilon.debt.DebtHandler.confiscate;
import static com.github.timepsilon.time.TimerHandler.TIME_HP;

@EventBusSubscriber(modid = Core.MODID)
public class PlayerOutHandler {

    public static ResourceLocation DESATURATE_SHADER = ResourceLocation.fromNamespaceAndPath(Core.MODID, "shaders/post/desaturate.json");

    /** Set a player's out status
     * <p>
     *
     * Offline player logic
     *
     * @param uuid : the player's uuid, can be either of an offline or an online player
     */
    public static void setOut(UUID uuid, boolean out) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            PlayerOutData timer = PlayerOutData.getPlayerOutData(server);
            boolean wasOut = timer.isOut(uuid);
            timer.setOut(uuid, out);
            String username = UsernameCache.getLastKnownUsername(uuid);

            // Only a player who was not bankrupt yet goes bankrupt: setting it twice must not restart the debt
            if (out && !wasOut) {
                Core.LOGGER.info("{} is out of time", username);

                for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                    // Global chat message
                    p.sendSystemMessage(
                            Component.translatable("info.stonkstimecore.player_is_out", username)
                                    .withColor(Color.RED.getRGB()));
                }

                // Global sound
                server.overworld().playSound(null, 0,0,0, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 10000.0f, 0.6f);
                server.overworld().playSound(null, 0,0,0, ModSounds.TIME_OUT.value(), SoundSource.PLAYERS, 10000.0f, 0.8f);

                // Bankrupt means nothing left: money still on the account (an admin making a player bankrupt) is lost,
                // instead of paying the debt back on the next tick and getting the player out right away
                Numismatics.BANK.getOrCreateAccount(uuid, BankAccount.Type.PLAYER).setBalance(0);

                // Add debt to player (works both online and offline)
                DebtHandler.startDebt(server, uuid);

                // An offline player has their items pawned when they come back
                if (server.getPlayerList().getPlayer(uuid) == null) {
                    DebtData.getPlayerDebtData(server).setPendingConfiscation(uuid, true);
                }
            }
        } else {
            Core.LOGGER.error("Player status couldn't be set to out : server is null");
        }
    }

    /** Set a player's out status
     * <p>
     *
     * Online player logic
     *
     * @param player : an online server player
     */
    public static void setOut(ServerPlayer player, boolean out) {
        boolean wasOut = PlayerOutData.getPlayerOutData(player.server).isOut(player.getUUID());
        setOut(player.getUUID(), out);

        // Vault items, only when going bankrupt (not when getting out of it, nor when already bankrupt)
        if (out && !wasOut) confiscate(player);

        // Updates the "semi-transparent" list to every player
        Set<UUID> playerOutSet = PlayersAreOutPacket.getOutPlayers(player.server);
        for (ServerPlayer p : player.server.getPlayerList().getPlayers()) {
            CatnipServices.NETWORK.sendToClient(p, new PlayersAreOutPacket(playerOutSet));
        }

        if (out) {
            // outPlayer desaturated visual
            CatnipServices.NETWORK.sendToClient(player, new IsOutPacket(true));
            // Player chat message
            player.sendSystemMessage(Component.translatable("info.stonkstimecore.self_is_out", player.getName())
                    .withColor(Color.GRAY.getRGB())
                    .withStyle(ChatFormatting.ITALIC));
            // Low HP
            setLowHp(player);

        } else {
            CatnipServices.NETWORK.sendToClient(player, new IsOutPacket(false));
        }
    }

    /**
     * When a player is out, this tries to apply the desaturate shader every tick
     * <p> However, in order to not block other post shaders effect,
     * when a player isn't out, the shader is only removed once </p>
     */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().player == null) return;
        if (Minecraft.getInstance().level == null) return;
        if (!STCConfigClient.CONFIG.APPLY_SHADER.getAsBoolean()) return;

        GameRenderer renderer = Minecraft.getInstance().gameRenderer;

        if (ClientOutState.IS_OUT) {
            if (renderer.currentEffect() == null) {
                renderer.loadEffect(DESATURATE_SHADER);
            }
        } else {
            if  (renderer.currentEffect() == null) return;
            // If the player is not out but has the desaturate effect (right after being set to not out)
            // Remove the effect
            if (renderer.currentEffect().getName().equals(DESATURATE_SHADER.toString())) {
                renderer.shutdownEffect();
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MinecraftServer level = player.server;
        PlayerOutData timer = PlayerOutData.getPlayerOutData(level);

        // If the player is out, send them the desaturate packet, else, removes it
        CatnipServices.NETWORK.sendToClient(player, new IsOutPacket(timer.isOut(player.getUUID())));

        // If out, set HP to low
        if (timer.isOut(player.getUUID())) {
            setLowHp(player);

            DebtData debtData = DebtData.getPlayerDebtData(level);
            // Bankrupt before the debt system: they get the debt they never had
            if (!debtData.hasDebt(player.getUUID())) {
                Core.LOGGER.info("{} was bankrupt before the debt system, starting their debt", player.getGameProfile().getName());
                DebtHandler.startDebt(level, player.getUUID());
                debtData.setPendingConfiscation(player.getUUID(), true);
            }
            // Made bankrupt while offline: their items are pawned now
            if (debtData.isPendingConfiscation(player.getUUID())) {
                debtData.setPendingConfiscation(player.getUUID(), false);
                confiscate(player);
            }
        }

        // Send the list of out players to a joining player
        Set<UUID> playerOutSet = PlayersAreOutPacket.getOutPlayers(player.server);
        CatnipServices.NETWORK.sendToClient(player, new PlayersAreOutPacket(playerOutSet));
    }

    @SubscribeEvent
    public static void onPlayerLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        // Remove any kind of post effect to the player when they leave
        if (!(event.getEntity().isLocalPlayer())) return;
        Minecraft.getInstance().gameRenderer.shutdownEffect();
    }

    @SubscribeEvent
    public static void onBankInteraction(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        Player player = event.getEntity();
        boolean isOut = player.isLocalPlayer()
                ? ClientOutState.IS_OUT
                : PlayerOutData.getPlayerOutData(level.getServer()).isOut(player.getUUID());

        if  (!isOut) return;

        BlockPos pos = event.getPos();
        Block block = level.getBlockState(pos).getBlock();
        if (block.equals(NumismaticsBlocks.BANK_TERMINAL.get())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
            if (player.isLocalPlayer()) {
                player.sendSystemMessage(Component.translatable("error.stonkstimecore.banking_while_out").withStyle(ChatFormatting.RED));
                player.playNotifySound(SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1, 2);
            }
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MinecraftServer level = player.server;
        PlayerOutData timer = PlayerOutData.getPlayerOutData(level);

        if (timer.isOut(player.getUUID())) {
            setLowHp(player);
        }
    }

    public static void setLowHp(ServerPlayer player) {
        AttributeModifier timeHPModifier = new AttributeModifier(TIME_HP, -STCConfigServer.CONFIG.MIN_HP.get(), AttributeModifier.Operation.ADD_VALUE);
        player.getAttribute(Attributes.MAX_HEALTH).addOrReplacePermanentModifier(timeHPModifier);
    }

}
