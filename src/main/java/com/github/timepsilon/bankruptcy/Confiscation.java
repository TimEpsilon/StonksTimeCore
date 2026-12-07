package com.github.timepsilon.bankruptcy;

import com.github.timepsilon.items.ModItems;
import com.github.timepsilon.items.custom.VaultItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.List;

/**
 * Going bankrupt pawns the whole inventory: armor, offhand, Curios slots (relics, backpacks...) and every item carried.
 * It all goes into vaults that the player keeps but can only open once out of debt.
 */
public final class Confiscation {

    private Confiscation() {}

    public static void confiscate(ServerPlayer player) {
        // Gives back the items held by the cursor or left in the crafting grid, so they are pawned too
        player.closeContainer();

        List<ItemStack> pawned = new ArrayList<>();
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty() || stack.is(ModItems.VAULT.get())) continue; // an older vault stays with its owner
            pawned.add(stack.copy());
            inventory.setItem(slot, ItemStack.EMPTY);
        }
        if (ModList.get().isLoaded("curios")) CuriosConfiscation.takeAll(player, pawned);
        if (pawned.isEmpty()) return;

        int vaults = 0;
        for (int from = 0; from < pawned.size(); from += VaultItem.CAPACITY) {
            List<ItemStack> part = pawned.subList(from, Math.min(pawned.size(), from + VaultItem.CAPACITY));
            inventory.placeItemBackInInventory(VaultItem.create(new ArrayList<>(part), player.getUUID()));
            vaults++;
        }

        player.level().playSound(null, player.blockPosition(), SoundEvents.VAULT_CLOSE_SHUTTER, SoundSource.PLAYERS, 1, 0.8f);
        player.level().playSound(null, player.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1, 0.6f);
        player.sendSystemMessage(Component.translatable("bankruptcy.stonkstimecore.confiscated", pawned.size(), vaults)
                .withStyle(ChatFormatting.DARK_RED));
    }
}
