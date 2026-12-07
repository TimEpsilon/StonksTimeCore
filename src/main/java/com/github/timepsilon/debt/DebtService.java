package com.github.timepsilon.debt;

import com.github.timepsilon.Core;
import com.github.timepsilon.config.STCConfigServer;
import com.github.timepsilon.database.MoneyDatabase;
import com.github.timepsilon.datamaps.SCTManager;
import com.github.timepsilon.items.ModItems;
import dev.ithundxr.createnumismatics.content.backend.Coin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Computes a debt and picks the items to bring to pay it back.
 */
public final class DebtService {

    public static final int MIN_ITEMS = 4;
    public static final int MAX_ITEMS = 8;
    /** The sum of the items may differ from the debt by this share at most */
    public static final double TOLERANCE = 0.1;

    private DebtService() {}

    /** @return the time (in seconds) the player has to pay back */
    public static long computeDebtSeconds(UUID player) {
        List<Instant> snapshots = MoneyDatabase.getDatabase().fetchSnapshotsSinceLastPositive(player);
        long bankruptSeconds = DebtMath.onlineSeconds(snapshots);
        long debt = DebtMath.effectiveDebt(bankruptSeconds, STCConfigServer.CONFIG.DEBT_FLAT.getAsInt(), STCConfigServer.CONFIG.DEBT_INTEREST.get());
        Core.LOGGER.info("Debt of {}: {}s spent bankrupt online, {}s to pay back", player, bankruptSeconds, debt);
        return debt;
    }

    /** The items that are the result of a crafting recipe: the ones that are not only found in loot */
    public static Set<Item> craftableItems(MinecraftServer server) {
        RegistryAccess access = server.registryAccess();
        Set<Item> items = new HashSet<>();
        for (RecipeHolder<CraftingRecipe> holder : server.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            ItemStack result = holder.value().getResultItem(access);
            if (!result.isEmpty()) items.add(result.getItem());
        }
        return items;
    }

    /**
     * Picks the items for the current SCT values: they are fixed for the whole ritual.
     * Only craftable items are asked, as an item that can only be looted could not be brought in time.
     *
     * @return the items to bring, empty if none of the combinations fits
     */
    public static List<Item> pickItems(long debtSeconds, Random random, MinecraftServer server) {
        Set<Item> craftable = craftableItems(server);
        List<Item> excluded = new ArrayList<>(List.of(ModItems.GOLDEN_TICKET.get(), ModItems.TIME_GEAR.get()));
        for (Coin coin : Coin.values()) excluded.add(coin.asStack().getItem());

        List<DebtItemPicker.Candidate> candidates = new ArrayList<>();
        for (Map.Entry<Item, Float> entry : SCTManager.SCT_MAP.entrySet()) {
            if (entry.getValue() == null || entry.getValue() <= 0 || excluded.contains(entry.getKey()) || !craftable.contains(entry.getKey())) continue;
            candidates.add(new DebtItemPicker.Candidate(BuiltInRegistries.ITEM.getKey(entry.getKey()).toString(), entry.getValue()));
        }

        return DebtItemPicker.pick(candidates, debtSeconds, MIN_ITEMS, MAX_ITEMS, TOLERANCE, random).stream()
                .map(id -> BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(id)))
                .toList();
    }
}
