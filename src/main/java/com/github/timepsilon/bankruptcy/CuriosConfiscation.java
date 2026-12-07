package com.github.timepsilon.bankruptcy;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.List;

/** Only loaded when Curios is there */
final class CuriosConfiscation {

    private CuriosConfiscation() {}

    static void takeAll(ServerPlayer player, List<ItemStack> pawned) {
        CuriosApi.getCuriosInventory(player).ifPresent(curios -> {
            for (ICurioStacksHandler handler : curios.getCurios().values()) {
                take(handler.getStacks(), pawned);
                take(handler.getCosmeticStacks(), pawned);
            }
        });
    }

    private static void take(IDynamicStackHandler stacks, List<ItemStack> pawned) {
        for (int slot = 0; slot < stacks.getSlots(); slot++) {
            ItemStack stack = stacks.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            pawned.add(stack.copy());
            stacks.setStackInSlot(slot, ItemStack.EMPTY);
        }
    }
}
