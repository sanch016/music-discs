package com.musicdiscs.tile;

import com.musicdiscs.item.ModItems;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;

public class TileEntityRecordLathe extends TileEntity implements IInventory {

    private final ItemStack[] items = new ItemStack[]{ItemStack.EMPTY, ItemStack.EMPTY};

    public TileEntityRecordLathe() {
        super();
    }

    @Override
    public int getSizeInventory() {
        return items.length;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getStackInSlot(int index) {
        return index >= 0 && index < items.length ? items[index] : ItemStack.EMPTY;
    }

    @Override
    public ItemStack decrStackSize(int index, int count) {
        if (index < 0 || index >= items.length || items[index].isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = items[index];
        if (stack.getCount() <= count) {
            items[index] = ItemStack.EMPTY;
            markDirty();
            return stack;
        }
        ItemStack split = stack.splitStack(count);
        if (stack.isEmpty()) {
            items[index] = ItemStack.EMPTY;
        }
        markDirty();
        return split;
    }

    @Override
    public ItemStack removeStackFromSlot(int index) {
        if (index < 0 || index >= items.length) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = items[index];
        items[index] = ItemStack.EMPTY;
        markDirty();
        return stack;
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        if (index < 0 || index >= items.length) {
            return;
        }
        items[index] = stack == null ? ItemStack.EMPTY : stack;
        if (!items[index].isEmpty() && items[index].getCount() > getInventoryStackLimit()) {
            items[index].setCount(getInventoryStackLimit());
        }
        markDirty();
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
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
        if (index == 0) {
            return !stack.isEmpty() && stack.getItem() == ModItems.blankDisc;
        }
        return false;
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
        for (int i = 0; i < items.length; i++) {
            items[i] = ItemStack.EMPTY;
        }
        markDirty();
    }

    @Override
    public String getName() {
        return "record_lathe";
    }

    @Override
    public boolean hasCustomName() {
        return false;
    }

    @Override
    public ITextComponent getDisplayName() {
        return new TextComponentTranslation("container.musicdiscs.record_lathe");
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < items.length; i++) {
            if (!items[i].isEmpty()) {
                NBTTagCompound itemTag = new NBTTagCompound();
                itemTag.setByte("Slot", (byte) i);
                items[i].writeToNBT(itemTag);
                list.appendTag(itemTag);
            }
        }
        compound.setTag("Items", list);
        return compound;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        for (int i = 0; i < items.length; i++) {
            items[i] = ItemStack.EMPTY;
        }
        NBTTagList list = compound.getTagList("Items", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound itemTag = list.getCompoundTagAt(i);
            int slot = itemTag.getByte("Slot") & 255;
            if (slot >= 0 && slot < items.length) {
                items[slot] = new ItemStack(itemTag);
                if (items[slot].isEmpty()) {
                    items[slot] = ItemStack.EMPTY;
                }
            }
        }
    }
}
