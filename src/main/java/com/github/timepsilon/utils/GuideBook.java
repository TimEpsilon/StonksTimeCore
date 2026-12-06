package com.github.timepsilon.utils;

import com.github.timepsilon.Core;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;

/**
 * The StonksLand guide book, made with Patchouli when it is installed.
 * Patchouli is not a dependency: everything is looked up from the registries.
 */
public final class GuideBook {

    public static final ResourceLocation BOOK_ID = ResourceLocation.fromNamespaceAndPath(Core.MODID, "guide");
    private static final ResourceLocation GUIDE_BOOK_ITEM = ResourceLocation.fromNamespaceAndPath("patchouli", "guide_book");
    private static final ResourceLocation BOOK_COMPONENT = ResourceLocation.fromNamespaceAndPath("patchouli", "book");

    private GuideBook() {}

    /** @return the guide book, or an empty stack if Patchouli is not installed */
    @SuppressWarnings("unchecked")
    public static ItemStack create() {
        if (!ModList.get().isLoaded("patchouli")) return ItemStack.EMPTY;

        Item item = BuiltInRegistries.ITEM.get(GUIDE_BOOK_ITEM);
        DataComponentType<?> component = BuiltInRegistries.DATA_COMPONENT_TYPE.get(BOOK_COMPONENT);
        if (item == Items.AIR || component == null) return ItemStack.EMPTY;

        ItemStack book = new ItemStack(item);
        book.set((DataComponentType<ResourceLocation>) component, BOOK_ID);
        return book;
    }

    public static void give(ServerPlayer player) {
        ItemStack book = create();
        if (book.isEmpty()) return;
        if (!player.getInventory().add(book)) {
            player.drop(book, false);
        }
    }
}
