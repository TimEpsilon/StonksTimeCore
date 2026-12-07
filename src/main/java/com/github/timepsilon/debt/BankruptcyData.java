package com.github.timepsilon.debt;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.UUID;

/**
 * Number of bankruptcies each player went through, i.e. how many times they paid their debt.
 * Stored by uuid so that it can also be edited for offline players.
 */
public class BankruptcyData extends SavedData {

    private static final String DATA_ID = "player_bankruptcies";
    private static final String KEY_COUNTS = "counts";

    private final HashMap<UUID, Integer> counts = new HashMap<>();

    public static BankruptcyData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new Factory<>(BankruptcyData::new, BankruptcyData::load),
                DATA_ID
        );
    }

    public static BankruptcyData load(CompoundTag tag, HolderLookup.Provider provider) {
        BankruptcyData data = new BankruptcyData();
        CompoundTag stored = tag.getCompound(KEY_COUNTS);
        for (String key : stored.getAllKeys()) {
            data.counts.put(UUID.fromString(key), stored.getInt(key));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CompoundTag stored = new CompoundTag();
        counts.forEach((uuid, count) -> stored.putInt(uuid.toString(), count));
        tag.put(KEY_COUNTS, stored);
        return tag;
    }

    public int getCount(UUID uuid) {
        return counts.getOrDefault(uuid, 0);
    }

    public void setCount(UUID uuid, int count) {
        counts.put(uuid, Math.max(0, count));
        setDirty();
    }
}
