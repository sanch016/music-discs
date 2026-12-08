package com.musicdiscs.blockentity;

import com.musicdiscs.ModConfig;
import com.musicdiscs.block.ModBlocks;
import com.musicdiscs.data.DiscInfo;
import com.musicdiscs.item.ModItems;
import com.musicdiscs.network.ModNetwork;
import com.musicdiscs.network.PlayPayload;
import com.musicdiscs.network.StopPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

public class RecordPlayerBlockEntity extends BlockEntity implements Container {

    private ItemStack disc = ItemStack.EMPTY;
    private boolean playing;
    private long startTick;
    private long durationMs;

    public RecordPlayerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RECORD_PLAYER.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, RecordPlayerBlockEntity player) {
        if (level.isClientSide) {
            return;
        }
        if (player.disc.isEmpty()) {
            if (player.playing) {
                player.stopPlayback();
            }
            return;
        }
        if (!player.playing) {
            return;
        }
        if (player.elapsedMs() > player.durationMs + 1500L) {
            player.stopPlayback();
            return;
        }
        if (level.getGameTime() % 100L == 0L) {
            player.broadcastPlay();
        }
    }

    public boolean hasDisc() {
        return !disc.isEmpty();
    }

    public boolean isPlaying() {
        return playing && !disc.isEmpty();
    }

    public ItemStack getDisc() {
        return disc;
    }

    public long elapsedMs() {
        if (!playing || level == null) {
            return 0L;
        }
        return Math.max(0L, (level.getGameTime() - startTick) * 50L);
    }

    public void insert(ItemStack stack) {
        DiscInfo info = DiscInfo.read(stack);
        if (info == null) {
            return;
        }
        disc = stack.copy();
        disc.setCount(1);
        durationMs = info.durationMs;
        startTick = level != null ? level.getGameTime() : 0L;
        playing = true;
        sync();
        broadcastPlay();
    }

    public ItemStack eject() {
        stopPlayback();
        return removeDisc();
    }

    public ItemStack removeDisc() {
        ItemStack result = disc;
        disc = ItemStack.EMPTY;
        playing = false;
        durationMs = 0L;
        sync();
        return result;
    }

    public void stopPlayback() {
        if (!playing) {
            return;
        }
        playing = false;
        sync();
        sendStop();
    }

    private void broadcastPlay() {
        if (!(level instanceof ServerLevel serverLevel) || disc.isEmpty()) {
            return;
        }
        DiscInfo info = DiscInfo.read(disc);
        if (info == null) {
            return;
        }
        double radius = ModConfig.playRadius() + 32.0D;
        PlayPayload payload = new PlayPayload(worldPosition, info.id, info.format, info.durationMs, elapsedMs());
        for (ServerPlayer player : serverLevel.players()) {
            if (player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D,
                    worldPosition.getZ() + 0.5D) <= radius * radius) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    private void sendStop() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        double radius = ModConfig.playRadius() + 64.0D;
        StopPayload payload = new StopPayload(worldPosition);
        for (ServerPlayer player : serverLevel.players()) {
            if (player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D,
                    worldPosition.getZ() + 0.5D) <= radius * radius) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    private void sync() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        NonNullList<ItemStack> list = NonNullList.withSize(1, ItemStack.EMPTY);
        list.set(0, disc);
        ContainerHelper.saveAllItems(tag, list, registries);
        tag.putBoolean("Playing", playing);
        tag.putLong("StartTick", startTick);
        tag.putLong("Duration", durationMs);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        NonNullList<ItemStack> list = NonNullList.withSize(1, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, list, registries);
        disc = list.get(0);
        playing = tag.getBoolean("Playing");
        startTick = tag.getLong("StartTick");
        durationMs = tag.getLong("Duration");
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return disc.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot == 0 ? disc : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot != 0 || disc.isEmpty()) {
            return ItemStack.EMPTY;
        }
        stopPlayback();
        return removeDisc();
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        if (slot != 0) {
            return ItemStack.EMPTY;
        }
        stopPlayback();
        return removeDisc();
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot != 0) {
            return;
        }
        if (stack.isEmpty()) {
            stopPlayback();
        }
        disc = stack.copy();
        if (!disc.isEmpty()) {
            DiscInfo info = DiscInfo.read(disc);
            if (info != null) {
                durationMs = info.durationMs;
            }
        }
        sync();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        disc = ItemStack.EMPTY;
        playing = false;
        sync();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 && !stack.isEmpty() && stack.is(ModItems.CUSTOM_DISC.get())
                && DiscInfo.read(stack) != null;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide
                && !level.getBlockState(worldPosition).is(getBlockState().getBlock())) {
            stopPlayback();
            if (!disc.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(),
                        worldPosition.getZ(), disc);
            }
            disc = ItemStack.EMPTY;
        }
        super.setRemoved();
    }
}
