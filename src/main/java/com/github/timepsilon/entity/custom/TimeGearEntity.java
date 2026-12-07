package com.github.timepsilon.entity.custom;

import com.github.timepsilon.config.STCConfigServer;
import com.github.timepsilon.debt.BankruptcyData;
import com.github.timepsilon.debt.BankruptcyManager;
import com.github.timepsilon.debt.DebtMath;
import com.github.timepsilon.debt.DebtService;
import com.github.timepsilon.packets.server.DebtPaidPacket;
import com.github.timepsilon.time.PlayerOutHandler;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import com.github.timepsilon.items.ModItems;
import com.github.timepsilon.time.PlayerOutData;
import com.github.timepsilon.utils.TimeUtils;
import com.mojang.authlib.GameProfile;
import dev.ithundxr.createnumismatics.Numismatics;
import dev.ithundxr.createnumismatics.content.backend.BankAccount;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.common.UsernameCache;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class TimeGearEntity extends Entity implements GeoEntity {
    protected static final RawAnimation TICKING = RawAnimation.begin().thenLoop("clock");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private PlayerOutData outData;
    private BankAccount bank;
    /** Server side: ticks left for the debt ritual. Only counts down while the owner is online */
    private int debtTicks = -1;
    private final List<Item> debtItems = new ArrayList<>();
    private String parsedDebtItemsKey = "";
    private List<ItemStack> parsedDebtItems = List.of();

    // This ensures sync between client and server
    protected static final EntityDataAccessor<Optional<UUID>> DATA_OWNERUUID_ID;
    protected static final EntityDataAccessor<Byte> DATA_STATE;
    protected static final EntityDataAccessor<String> DATA_OWNER_NAME;
    /** Items still to bring for the debt ritual, as registry ids separated by commas. Empty when there is none */
    protected static final EntityDataAccessor<String> DATA_DEBT_ITEMS;
    /** Seconds left for the debt ritual, -1 when there is none */
    protected static final EntityDataAccessor<Integer> DATA_DEBT_SECONDS;

    static {
        DATA_OWNERUUID_ID = SynchedEntityData.defineId(TimeGearEntity.class, EntityDataSerializers.OPTIONAL_UUID);
        DATA_STATE = SynchedEntityData.defineId(TimeGearEntity.class, EntityDataSerializers.BYTE);
        DATA_OWNER_NAME = SynchedEntityData.defineId(TimeGearEntity.class, EntityDataSerializers.STRING);
        DATA_DEBT_ITEMS = SynchedEntityData.defineId(TimeGearEntity.class, EntityDataSerializers.STRING);
        DATA_DEBT_SECONDS = SynchedEntityData.defineId(TimeGearEntity.class, EntityDataSerializers.INT);
    }

    public TimeGearEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.refreshDimensions();
        this.blocksBuilding = true;

        this.setCustomName(Component.literal("00:00:00").withStyle(ChatFormatting.GOLD));

        if (this.getServer() != null) this.outData = PlayerOutData.getPlayerOutData(this.getServer());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_OWNERUUID_ID, Optional.empty());
        builder.define(DATA_STATE, (byte) State.OFFLINE.ordinal());
        builder.define(DATA_OWNER_NAME, "");
        builder.define(DATA_DEBT_ITEMS, "");
        builder.define(DATA_DEBT_SECONDS, -1);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        UUID uuid = compound.getUUID("Player");
        this.setPlayerUUID(uuid);

        State state = State.values()[compound.getByte("State")];
        this.setState(state);

        if (compound.contains("DebtTicks")) {
            this.debtTicks = compound.getInt("DebtTicks");
            this.debtItems.clear();
            for (Tag tag : compound.getList("DebtItems", Tag.TAG_STRING)) {
                Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(tag.getAsString()));
                this.debtItems.add(item);
            }
            syncDebt();
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        if (this.getPlayerUUID() != null) {
            compound.putUUID("Player", this.getPlayerUUID());
        }
        compound.putByte("State", (byte) this.getState().ordinal());
        if (isDebtRunning()) {
            compound.putInt("DebtTicks", this.debtTicks);
            ListTag items = new ListTag();
            for (Item item : this.debtItems) items.add(StringTag.valueOf(BuiltInRegistries.ITEM.getKey(item).toString()));
            compound.put("DebtItems", items);
        }
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide()) {
            setState(computeState());
            tickDebt();
        }

        if (this.getOwnerName() == null && this.tickCount % 20 == 0) refreshOwnerName();

        if (this.bank != null) {
            int seconds = this.bank.getBalance() / STCConfigServer.CONFIG.TIME_TO_MONEY.getAsInt();
            String time = TimeUtils.secondsToTime(seconds);
            this.setCustomName(Component.literal(time).withStyle(ChatFormatting.GOLD));

        }
    }

    // ---------------------------------------------------------------------------------------------
    // Debt ritual
    // ---------------------------------------------------------------------------------------------

    /** Server side */
    public boolean isDebtRunning() {
        return this.debtTicks >= 0;
    }

    /** Works on both sides: the client reads what the server synced */
    public int getDebtSeconds() {
        return this.entityData.get(DATA_DEBT_SECONDS);
    }

    /** Items still to bring, to be rendered around the gear. Works on both sides */
    public List<ItemStack> getDebtItems() {
        String key = this.entityData.get(DATA_DEBT_ITEMS);
        if (!key.equals(this.parsedDebtItemsKey)) {
            List<ItemStack> stacks = new ArrayList<>();
            for (String id : key.split(",")) {
                ResourceLocation location = ResourceLocation.tryParse(id);
                if (location != null && BuiltInRegistries.ITEM.containsKey(location)) {
                    stacks.add(new ItemStack(BuiltInRegistries.ITEM.get(location)));
                }
            }
            this.parsedDebtItems = stacks;
            this.parsedDebtItemsKey = key;
        }
        return this.parsedDebtItems;
    }

    private void syncDebt() {
        if (!isDebtRunning()) {
            this.entityData.set(DATA_DEBT_ITEMS, "");
            this.entityData.set(DATA_DEBT_SECONDS, -1);
            return;
        }
        StringBuilder ids = new StringBuilder();
        for (Item item : this.debtItems) {
            if (!ids.isEmpty()) ids.append(',');
            ids.append(BuiltInRegistries.ITEM.getKey(item));
        }
        this.entityData.set(DATA_DEBT_ITEMS, ids.toString());
        this.entityData.set(DATA_DEBT_SECONDS, (this.debtTicks + 19) / 20);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);

        boolean ticket = held.is(ModItems.GOLDEN_TICKET.get());
        boolean requested = isDebtRunning() && this.debtItems.contains(held.getItem());
        if (!ticket && !requested) return InteractionResult.PASS;

        if (!player.getUUID().equals(this.getPlayerUUID())) {
            serverPlayer.displayClientMessage(Component.translatable("debt.stonkstimecore.not_owner").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }

        if (requested) {
            giveItem(serverPlayer, held);
        } else {
            startDebt(serverPlayer, held);
        }
        return InteractionResult.SUCCESS;
    }

    private void startDebt(ServerPlayer player, ItemStack ticket) {
        if (isDebtRunning()) {
            player.displayClientMessage(Component.translatable("debt.stonkstimecore.already_running").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!PlayerOutData.getPlayerOutData(player.server).isOut(player.getUUID())) {
            player.displayClientMessage(Component.translatable("debt.stonkstimecore.not_out").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!DebtMath.canStartRitual(BankruptcyManager.getCount(player))) {
            player.displayClientMessage(Component.translatable("debt.stonkstimecore.refused").withStyle(ChatFormatting.RED), true);
            return;
        }

        long debt = DebtService.computeDebtSeconds(player.getUUID());
        List<Item> items = DebtService.pickItems(debt, new java.util.Random(player.getRandom().nextLong()), player.server);
        if (items.isEmpty()) {
            player.displayClientMessage(Component.translatable("debt.stonkstimecore.no_items").withStyle(ChatFormatting.RED), true);
            return;
        }

        if (!player.getAbilities().instabuild) ticket.shrink(1);
        this.debtItems.clear();
        this.debtItems.addAll(items);
        this.debtTicks = STCConfigServer.CONFIG.DEBT_DURATION.getAsInt() * 20;
        syncDebt();

        player.sendSystemMessage(Component.translatable("debt.stonkstimecore.started",
                items.size(), TimeUtils.secondsToTime((int) Math.min(Integer.MAX_VALUE, debt)),
                TimeUtils.secondsToTime(STCConfigServer.CONFIG.DEBT_DURATION.getAsInt())).withStyle(ChatFormatting.RED));
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BELL_RESONATE, this.getSoundSource(), 2.0F, 0.6F);
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 0.5, this.getZ(), 40, 0.8, 0.8, 0.8, 0.03);
        }
    }

    private void giveItem(ServerPlayer player, ItemStack held) {
        this.debtItems.remove(held.getItem());
        if (!player.getAbilities().instabuild) held.shrink(1);

        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, this.getSoundSource(), 1.0F, 1.2F);
            serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(held.getItem())),
                    this.getX(), this.getY() + 0.5, this.getZ(), 12, 0.4, 0.4, 0.4, 0.05);
        }

        if (this.debtItems.isEmpty()) {
            payDebt(player);
        } else {
            syncDebt();
            player.displayClientMessage(Component.translatable("debt.stonkstimecore.item_given", this.debtItems.size()).withStyle(ChatFormatting.GOLD), true);
        }
    }

    /** The debt is paid: the gear breaks like a totem, the player is back in the game with one more bankruptcy */
    private void payDebt(ServerPlayer player) {
        PlayerOutHandler.setOut(player, false);
        BankAccount account = Numismatics.BANK.getOrCreateAccount(player.getUUID(), BankAccount.Type.PLAYER);
        account.setBalance(STCConfigServer.CONFIG.DEBT_FLAT.getAsInt() * STCConfigServer.CONFIG.TIME_TO_MONEY.getAsInt());

        BankruptcyManager.setCount(player.server, player.getUUID(), BankruptcyData.get(player.server).getCount(player.getUUID()) + 1);

        player.sendSystemMessage(Component.translatable("debt.stonkstimecore.paid").withStyle(ChatFormatting.GOLD));
        CatnipServices.NETWORK.sendToClient(player, new DebtPaidPacket());
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.TOTEM_USE, this.getSoundSource(), 1.0F, 1.0F);
            serverLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, this.getX(), this.getY() + 0.5, this.getZ(), 60, 0.5, 0.8, 0.5, 0.4);
            serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(ModItems.TIME_GEAR.get())),
                    this.getX(), this.getY() + 0.5, this.getZ(), 30, 0.4, 0.4, 0.4, 0.1);
        }
        this.discard();
    }

    private void tickDebt() {
        if (!isDebtRunning()) return;
        UUID owner = this.getPlayerUUID();
        ServerPlayer player = owner == null ? null : this.getServer().getPlayerList().getPlayer(owner);
        if (player == null) return; // the time is frozen while the owner is offline

        this.debtTicks--;
        if (this.debtTicks <= 0) {
            failDebt(player);
        } else if (this.debtTicks % 20 == 0) {
            syncDebt();
        }
    }

    private void failDebt(ServerPlayer player) {
        this.debtTicks = -1;
        this.debtItems.clear();
        syncDebt();
        player.sendSystemMessage(Component.translatable("debt.stonkstimecore.failed").withStyle(ChatFormatting.DARK_RED));
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WITHER_SPAWN, this.getSoundSource(), 0.6F, 1.5F);
        }
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(ModItems.TIME_GEAR.get());
    }

    public void setState(State state) {
        this.entityData.set(DATA_STATE, (byte) state.ordinal());
    }

    public State getState() {
        return State.values()[this.entityData.get(DATA_STATE)];
    }

    public State computeState() {
        boolean isOut = this.outData.isOut(getPlayerUUID());
        if (isOut) {
            return State.OUT;
        } else {
            for (Player player : this.getServer().getPlayerList().getPlayers()) {
                if (player.getUUID().equals(this.getPlayerUUID())) return State.ONLINE;
            }
            return State.OFFLINE;
        }
    }

    public void setPlayerUUID(UUID uuid) {
        this.entityData.set(DATA_OWNERUUID_ID, Optional.of(uuid));

        // Update the bank
        this.bank = Numismatics.BANK.getOrCreateAccount(uuid, BankAccount.Type.PLAYER);
        this.refreshOwnerName();
    }

    public void setPlayer(Player player) {
        setPlayerUUID(player.getUUID());
    }

    @Nullable
    public UUID getPlayerUUID() {
        return (UUID)((Optional)this.entityData.get(DATA_OWNERUUID_ID)).orElse(null);
    }

    @Nullable
    public String getOwnerName() {
        String name = this.entityData.get(DATA_OWNER_NAME);
        return name.isEmpty() ? null : name;
    }

    private void refreshOwnerName() {
        UUID uuid = this.getPlayerUUID();
        if (uuid == null || this.level().isClientSide()) return;

        String name = UsernameCache.getLastKnownUsername(uuid);
        if (name == null && this.getServer() != null && this.getServer().getProfileCache() != null) {
            name = this.getServer().getProfileCache().get(uuid).map(GameProfile::getName).orElse(null);
        }
        this.entityData.set(DATA_OWNER_NAME, name != null ? name : "");
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        super.hurt(source, amount);
        if (this.isRemoved()) {
            return false;
        }

        if (this.level() instanceof ServerLevel) {

            if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                this.kill();
                return false;
            }

            if (source.getDirectEntity() instanceof Player) {
                if (!source.isCreativePlayer()) {
                    this.dropItem();
                }
                this.playBrokenSound();
                this.showBreakingParticles();
                this.kill();
                return true;
            }
        }
        return false;
    }

    private void showBreakingParticles() {
        if (this.level() instanceof ServerLevel) {
            ((ServerLevel)this.level())
                    .sendParticles(
                            new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(ModItems.TIME_GEAR.get())),
                            this.getX(),
                            this.getY(),
                            this.getZ(),
                            10,
                            this.getBbWidth() / 4.0F,
                            this.getBbHeight() / 4.0F,
                            this.getBbWidth() / 4.0F,
                            0.05);
        }
    }

    private void dropItem() {
        ItemStack itemstack = new ItemStack(ModItems.TIME_GEAR.get());
        Block.popResource(this.level(), this.blockPosition(), itemstack);
    }

    private void playBrokenSound() {
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, this.getSoundSource(), 1.0F, 1.0F);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "ticking", 1, this::predicate));
    }

    private <T extends GeoAnimatable> PlayState predicate(AnimationState<T> state) {
        if (this.getState().shouldSpin) {
            state.getController().setAnimation(TICKING);
            return PlayState.CONTINUE;
        }
        state.getController().stop();
        state.getController().forceAnimationReset();
        return PlayState.STOP;
    }


    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    public static enum State {
        ONLINE(true,false),
        OFFLINE(false,false),
        OUT(false,true);

        private final boolean shouldSpin;
        private final boolean isOut;

        State(boolean shouldSpin, boolean isOut) {
            this.shouldSpin = shouldSpin;
            this.isOut = isOut;
        }

        public boolean shouldSpin() {return shouldSpin;}

        public boolean isOut() {return isOut;}
    }


}
