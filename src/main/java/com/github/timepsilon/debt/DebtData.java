package com.github.timepsilon.debt;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DebtData extends SavedData {

    private final Map<UUID,Float> debts = new HashMap<>(); // Debt is stored in money
    private final Map<UUID,Integer> bankruptAmount = new HashMap<>();
    private final Map<UUID,Integer> gracePeriod = new HashMap<>();

    private static final String KEY_DEBT = "debts";
    private static final String KEY_BANKRUPT_NUMBER = "bankrupt_amounts";
    private static final String KEY_GRACE_PERIOD = "grace_period";
    private static final String DATA_ID = "player_debts";

    public DebtData() {}

    public static DebtData getPlayerDebtData(MinecraftServer level) {
        return level.overworld().getDataStorage().computeIfAbsent(
                new Factory<>(DebtData::create, DebtData::load),
                DATA_ID
        );
    }

    public static DebtData create() {
        return new DebtData();
    }

    public static DebtData load(CompoundTag tag, HolderLookup.Provider provider) {
        DebtData t = DebtData.create();

        CompoundTag outDebt = tag.getCompound(KEY_DEBT);
        for (String s : outDebt.getAllKeys()) {
            t.debts.put(UUID.fromString(s), outDebt.getFloat(s));
        }

        CompoundTag outBankrupt = tag.getCompound(KEY_BANKRUPT_NUMBER);
        for (String s : outBankrupt.getAllKeys()) {
            t.bankruptAmount.put(UUID.fromString(s), outBankrupt.getInt(s));
        }

        CompoundTag outGrace = tag.getCompound(KEY_GRACE_PERIOD);
        for (String s : outGrace.getAllKeys()) {
            t.gracePeriod.put(UUID.fromString(s), outGrace.getInt(s));
        }
        return t;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CompoundTag outDebt = new CompoundTag();
        for (Map.Entry<UUID, Float> entry : debts.entrySet()) {
            outDebt.putFloat(entry.getKey().toString(), entry.getValue());
        }
        tag.put(KEY_DEBT, outDebt);

        CompoundTag outBankrupt = new CompoundTag();
        for (Map.Entry<UUID, Integer> entry : bankruptAmount.entrySet()) {
            outBankrupt.putInt(entry.getKey().toString(), entry.getValue());
        }
        tag.put(KEY_BANKRUPT_NUMBER, outBankrupt);

        CompoundTag outGrace = new CompoundTag();
        for (Map.Entry<UUID, Integer> entry : gracePeriod.entrySet()) {
            outGrace.putInt(entry.getKey().toString(), entry.getValue());
        }
        tag.put(KEY_GRACE_PERIOD, outGrace);

        return tag;
    }

    public Map<UUID, Float> getDebts() {
        return debts;
    }

    public float getDebt(UUID uuid) {
        return debts.getOrDefault(uuid, 0f);
    }

    public void setDebt(UUID uuid, float debt) {
        debts.put(uuid, debt);
        setDirty();
    }

    public void addDebt(UUID uuid, float debt) {
        debts.put(uuid, getDebt(uuid) + debt);
        setDirty();
    }

    public int getBankruptAmount(UUID uuid) {
        return bankruptAmount.getOrDefault(uuid,0);
    }

    public void setBankruptAmount(UUID uuid, int amount) {
        bankruptAmount.put(uuid,amount);
        setDirty();
    }

    public void addBankruptAmount(UUID uuid, int amount) {
        bankruptAmount.put(uuid,getBankruptAmount(uuid) + amount);
        setDirty();
    }

    public int getGracePeriod(UUID uuid) {
        return gracePeriod.getOrDefault(uuid,0);
    }

    public void setGracePeriod(UUID uuid, int amount) {
        gracePeriod.put(uuid, amount);
        setDirty();
    }

    public void addGracePeriod(UUID uuid, int amount) {
        gracePeriod.put(uuid,getGracePeriod(uuid) + amount);
        setDirty();
    }
}
