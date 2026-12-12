package com.github.timepsilon.items.custom;

import com.github.timepsilon.items.ModItems;
import com.github.timepsilon.time.PlayerOutData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.*;

public class VaultItem extends Item {

    public static final int CAPACITY = 256;
    private static final int TOOLTIP_LINES = 6;
    private static final String OWNER_KEY = "owner";

    public VaultItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(List<ItemStack> items, UUID owner) {
        ItemStack vault = new ItemStack(ModItems.VAULT.get());
        vault.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
        CustomData.update(DataComponents.CUSTOM_DATA, vault, tag -> tag.putUUID(OWNER_KEY, owner));
        return vault;
    }

    private static UUID owner(ItemStack vault) {
        CompoundTag tag = vault.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag.hasUUID(OWNER_KEY) ? tag.getUUID(OWNER_KEY) : null;
    }

    private static List<ItemStack> contents(ItemStack vault) {
        List<ItemStack> list = new ArrayList<>();
        vault.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemsCopy().forEach(list::add);
        return list;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack vault = player.getItemInHand(usedHand);
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResultHolder.sidedSuccess(vault,true);

        UUID owner = owner(vault);
        if (owner != null && !owner.equals(serverPlayer.getUUID())) {
            player.displayClientMessage(Component.translatable("item.stronkstimecore.vault.not_owner").withStyle(ChatFormatting.RED), true);
            level.playSound(null, player.blockPosition(), SoundEvents.CHEST_LOCKED, SoundSource.PLAYERS, 1, 1);
            return InteractionResultHolder.fail(vault);
        }

        if (PlayerOutData.getPlayerOutData(serverPlayer.server).isOut(serverPlayer.getUUID())) {
            player.displayClientMessage(Component.translatable("item.stonkstimecore.vault.locked").withStyle(ChatFormatting.RED), true);
            level.playSound(null, player.blockPosition(), SoundEvents.CHEST_LOCKED, SoundSource.PLAYERS, 1, 1);
            return InteractionResultHolder.fail(vault);
        }

        List<ItemStack> items = contents(vault);
        for (ItemStack item : items) {
            EquipmentSlot slot = player.getEquipmentSlotForItem(item);
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR && player.getItemBySlot(slot).isEmpty()) player.setItemSlot(slot, item);
            else player.getInventory().placeItemBackInInventory(item);
        }
        vault.shrink(1);

        level.playSound(null, player.blockPosition(), SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.PLAYERS, 1, 1);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.2f);
        ((ServerLevel) level).sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1, player.getZ(), 20, 0.5, 0.6, 0.5, 0);
        player.displayClientMessage(Component.translatable("item.stonkstimecore.vault.opened", items.size()).withStyle(ChatFormatting.GREEN), true);
        return InteractionResultHolder.success(vault);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.stonkstimecore.vault.tooltip").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));

        // Same items are added up: "12x Diamond"
        Map<String, Integer> counts = new LinkedHashMap<>();
        Map<String, Component> names = new LinkedHashMap<>();
        for (ItemStack item : contents(stack)) {
            String key = item.getHoverName().getString();
            counts.merge(key, item.getCount(), Integer::sum);
            names.putIfAbsent(key, item.getHoverName());
        }
        int shown = 0;
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (shown++ == TOOLTIP_LINES) break;
            tooltip.add(Component.literal(entry.getValue() + "x ").append(names.get(entry.getKey())).withStyle(ChatFormatting.GOLD));
        }
        if (counts.size() > TOOLTIP_LINES) {
            tooltip.add(Component.translatable("item.stonkstimecore.vault.more", counts.size() - TOOLTIP_LINES).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (counts.isEmpty()) tooltip.add(Component.translatable("item.stonkstimecore.vault.empty").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        entity.setUnlimitedLifetime();
        entity.setInvulnerable(true);
        Level level = entity.level();
        if (!level.isClientSide && entity.getY() < level.getMinBuildHeight() - 16) {
            BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, entity.blockPosition());
            if (ground.getY() <= level.getMinBuildHeight()) {
                ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.ZERO);
            }
            entity.teleportTo(ground.getX() + 0.5, Math.max(ground.getY(), level.getMinBuildHeight()) + 1, ground.getZ() + 0.5);
            entity.setDeltaMovement(0, 0, 0);
            if (ground.getY() <= level.getMinBuildHeight()) entity.setNoGravity(true); // nothing to land on, it floats
        }
        return false;
    }
}
