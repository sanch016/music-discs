package com.musicdiscs.tile;

import com.musicdiscs.ModConfig;
import com.musicdiscs.MusicDiscs;
import com.musicdiscs.data.DiscInfo;
import com.musicdiscs.network.PacketPlay;
import com.musicdiscs.network.PacketStop;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;

public class TileEntityRecordPlayer extends TileEntity implements IInventory, ITickable {

    private ItemStack disc = ItemStack.EMPTY;
    private boolean playing;
    private long startTick;
    private long durationMs;

    @Override
    public void update() {
        if (world == null || world.isRemote) {
            return;
        }
        if (disc.isEmpty()) {
            if (playing) {
                stopPlayback();
            }
            return;
        }
        if (!playing) {
            return;
        }
        if (elapsedMs() > durationMs + 1500L) {
            stopPlayback();
            return;
        }
        if (world.getTotalWorldTime() % 100L == 0L) {
            broadcastPlay();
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
        if (!playing || world == null) {
            return 0L;
        }
        return Math.max(0L, (world.getTotalWorldTime() - startTick) * 50L);
    }

    public void insert(ItemStack stack) {
        DiscInfo info = DiscInfo.read(stack);
        if (info == null) {
            return;
        }
        disc = stack.copy();
        disc.setCount(1);
        durationMs = info.durationMs;
        startTick = world != null ? world.getTotalWorldTime() : 0L;
        playing = true;
        markDirty();
        notifyClient();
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
        markDirty();
        notifyClient();
        return result;
    }

    public void stopPlayback() {
        if (!playing) {
            return;
        }
        playing = false;
        markDirty();
        notifyClient();
        sendStop();
    }

    private void broadcastPlay() {
        if (world == null || world.isRemote || disc.isEmpty()) {
            return;
        }
        DiscInfo info = DiscInfo.read(disc);
        if (info == null) {
            return;
        }
        double rangeSq = (ModConfig.playRadius + 32.0D) * (ModConfig.playRadius + 32.0D);
        PacketPlay packet = new PacketPlay(pos, info, elapsedMs());
        for (EntityPlayer player : world.playerEntities) {
            if (player instanceof EntityPlayerMP && player.getDistanceSq(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= rangeSq) {
                MusicDiscs.NETWORK.sendTo(packet, (EntityPlayerMP) player);
            }
        }
    }

    private void sendStop() {
        if (world == null || world.isRemote) {
            return;
        }
        double rangeSq = (ModConfig.playRadius + 64.0D) * (ModConfig.playRadius + 64.0D);
        PacketStop packet = new PacketStop(pos);
        for (EntityPlayer player : world.playerEntities) {
            if (player instanceof EntityPlayerMP && player.getDistanceSq(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= rangeSq) {
                MusicDiscs.NETWORK.sendTo(packet, (EntityPlayerMP) player);
            }
        }
    }

    private void notifyClient() {
        if (world != null) {
            IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 3);
        }
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
        readFromNBT(pkt.getNbtCompound());
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 3, getUpdateTag());
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Override
    public boolean shouldRefresh(net.minecraft.world.World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    @Override
    public int getSizeInventory() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return disc.isEmpty();
    }

    @Override
    public ItemStack getStackInSlot(int index) {
        return index == 0 ? disc : ItemStack.EMPTY;
    }

    @Override
    public ItemStack decrStackSize(int index, int count) {
        if (index != 0 || disc.isEmpty()) {
            return ItemStack.EMPTY;
        }
        stopPlayback();
        ItemStack result = disc;
        removeDisc();
        return result;
    }

    @Override
    public ItemStack removeStackFromSlot(int index) {
        if (index != 0) {
            return ItemStack.EMPTY;
        }
        stopPlayback();
        return removeDisc();
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        if (index != 0) {
            return;
        }
        if (stack == null || stack.isEmpty()) {
            stopPlayback();
        }
        disc = stack == null ? ItemStack.EMPTY : stack.copy();
        if (!disc.isEmpty()) {
            DiscInfo info = DiscInfo.read(disc);
            if (info != null) {
                durationMs = info.durationMs;
            }
        }
        markDirty();
        notifyClient();
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    public boolean isUsableByPlayer(EntityPlayer player) {
        return world != null && world.getTileEntity(pos) == this
                && player.getDistanceSq(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void openInventory(EntityPlayer player) {
    }

    @Override
    public void closeInventory(EntityPlayer player) {
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack stack) {
        return index == 0 && !stack.isEmpty() && DiscInfo.read(stack) != null;
    }

    @Override
    public int getField(int id) {
        return 0;
    }

    @Override
    public void setField(int id, int value) {
    }

    @Override
    public int getFieldCount() {
        return 0;
    }

    @Override
    public void clear() {
        disc = ItemStack.EMPTY;
        playing = false;
        markDirty();
    }

    @Override
    public String getName() {
        return "record_player";
    }

    @Override
    public boolean hasCustomName() {
        return false;
    }

    @Override
    public ITextComponent getDisplayName() {
        return new TextComponentTranslation("container.musicdiscs.record_player");
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        if (!disc.isEmpty()) {
            NBTTagCompound discTag = new NBTTagCompound();
            disc.writeToNBT(discTag);
            compound.setTag("Disc", discTag);
        }
        compound.setBoolean("Playing", playing);
        compound.setLong("StartTick", startTick);
        compound.setLong("Duration", durationMs);
        return compound;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        disc = compound.hasKey("Disc") ? new ItemStack(compound.getCompoundTag("Disc")) : ItemStack.EMPTY;
        if (disc.isEmpty()) {
            disc = ItemStack.EMPTY;
        }
        playing = compound.getBoolean("Playing");
        startTick = compound.getLong("StartTick");
        durationMs = compound.getLong("Duration");
    }
}
