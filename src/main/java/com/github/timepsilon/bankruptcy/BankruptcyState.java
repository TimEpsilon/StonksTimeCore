package com.github.timepsilon.bankruptcy;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The negative time of the players. The bank account of Numismatics cannot go below 0, so the debt of a
 * bankrupt player is kept here, along with their permanent maluses.
 */
public class BankruptcyState extends SavedData {

    private static final String DATA_ID = "player_bankruptcy";

    private final Map<UUID, Integer> debts = new HashMap<>();
    private final Set<UUID> permanent = new HashSet<>();
    /** Number of maluses already given, whatever they were: a level is never given twice */
    private final Map<UUID, Integer> malusLevels = new HashMap<>();
    private final Map<UUID, Map<String, Integer>> maluses = new HashMap<>();
    /** The initial debt and speed of a bankruptcy, set when it starts from the time the player had played */
    private final Map<UUID, Integer> initialDebts = new HashMap<>();
    private final Map<UUID, Integer> speeds = new HashMap<>();

    public static BankruptcyState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new Factory<>(BankruptcyState::new, BankruptcyState::load),
                DATA_ID
        );
    }

    public static BankruptcyState load(CompoundTag tag, HolderLookup.Provider provider) {
        BankruptcyState state = new BankruptcyState();
        CompoundTag debtTag = tag.getCompound("debts");
        for (String key : debtTag.getAllKeys()) state.debts.put(UUID.fromString(key), debtTag.getInt(key));
        CompoundTag permanentTag = tag.getCompound("permanent");
        for (String key : permanentTag.getAllKeys()) state.permanent.add(UUID.fromString(key));
        CompoundTag levelTag = tag.getCompound("levels");
        for (String key : levelTag.getAllKeys()) state.malusLevels.put(UUID.fromString(key), levelTag.getInt(key));
        CompoundTag malusTag = tag.getCompound("maluses");
        for (String key : malusTag.getAllKeys()) {
            Map<String, Integer> counts = new HashMap<>();
            CompoundTag playerTag = malusTag.getCompound(key);
            for (String malus : playerTag.getAllKeys()) counts.put(malus, playerTag.getInt(malus));
            state.maluses.put(UUID.fromString(key), counts);
        }
        CompoundTag initialTag = tag.getCompound("initial");
        for (String key : initialTag.getAllKeys()) state.initialDebts.put(UUID.fromString(key), initialTag.getInt(key));
        CompoundTag speedTag = tag.getCompound("speed");
        for (String key : speedTag.getAllKeys()) state.speeds.put(UUID.fromString(key), speedTag.getInt(key));
        return state;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CompoundTag debtTag = new CompoundTag();
        debts.forEach((uuid, debt) -> debtTag.putInt(uuid.toString(), debt));
        tag.put("debts", debtTag);
        CompoundTag permanentTag = new CompoundTag();
        permanent.forEach(uuid -> permanentTag.putBoolean(uuid.toString(), true));
        tag.put("permanent", permanentTag);
        CompoundTag levelTag = new CompoundTag();
        malusLevels.forEach((uuid, level) -> levelTag.putInt(uuid.toString(), level));
        tag.put("levels", levelTag);
        CompoundTag malusTag = new CompoundTag();
        maluses.forEach((uuid, counts) -> {
            CompoundTag playerTag = new CompoundTag();
            counts.forEach(playerTag::putInt);
            malusTag.put(uuid.toString(), playerTag);
        });
        tag.put("maluses", malusTag);
        CompoundTag initialTag = new CompoundTag();
        initialDebts.forEach((uuid, debt) -> initialTag.putInt(uuid.toString(), debt));
        tag.put("initial", initialTag);
        CompoundTag speedTag = new CompoundTag();
        speeds.forEach((uuid, speed) -> speedTag.putInt(uuid.toString(), speed));
        tag.put("speed", speedTag);
        return tag;
    }

    public int getDebt(UUID uuid) {
        return debts.getOrDefault(uuid, 0);
    }

    public void setDebt(UUID uuid, int debt) {
        if (debt <= 0) debts.remove(uuid);
        else debts.put(uuid, debt);
        setDirty();
    }

    public boolean isPermanent(UUID uuid) {
        return permanent.contains(uuid);
    }

    public void setPermanent(UUID uuid, boolean value) {
        if (value) permanent.add(uuid);
        else permanent.remove(uuid);
        setDirty();
    }

    public int getMalusLevel(UUID uuid) {
        return malusLevels.getOrDefault(uuid, 0);
    }

    public void setMalusLevel(UUID uuid, int level) {
        malusLevels.put(uuid, level);
        setDirty();
    }

    public Map<String, Integer> getMaluses(UUID uuid) {
        return maluses.getOrDefault(uuid, Map.of());
    }

    public int addMalus(UUID uuid, String malus) {
        int count = maluses.computeIfAbsent(uuid, k -> new HashMap<>()).merge(malus, 1, Integer::sum);
        setDirty();
        return count;
    }

    /** @param fallback for a bankruptcy started before the terms were kept */
    public int getInitialDebt(UUID uuid, int fallback) {
        return initialDebts.getOrDefault(uuid, fallback);
    }

    public int getSpeed(UUID uuid, int fallback) {
        return speeds.getOrDefault(uuid, fallback);
    }

    public void setTerms(UUID uuid, int initialDebt, int speed) {
        initialDebts.put(uuid, initialDebt);
        speeds.put(uuid, speed);
        setDirty();
    }

    public void clearTerms(UUID uuid) {
        initialDebts.remove(uuid);
        speeds.remove(uuid);
        setDirty();
    }

    public void clearMaluses(UUID uuid) {
        maluses.remove(uuid);
        malusLevels.remove(uuid);
        setDirty();
    }
}
