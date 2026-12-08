package com.musicdiscs.inventory;

import com.musicdiscs.item.ItemCustomDisc;
import com.musicdiscs.item.ModItems;
import com.musicdiscs.tile.TileEntityRecordLathe;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public class ContainerRecordLathe extends Container {

    private final TileEntityRecordLathe tile;

    public ContainerRecordLathe(InventoryPlayer playerInventory, TileEntityRecordLathe tile) {
        this.tile = tile;

        addSlotToContainer(new Slot(tile, 0, 172, 20) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return !stack.isEmpty() && stack.getItem() == ModItems.blankDisc;
            }
        });
        addSlotToContainer(new Slot(tile, 1, 172, 40) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return false;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(playerInventory, col + row * 9 + 9, 20 + col * 18, 165 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(playerInventory, col, 20 + col * 18, 219));
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer playerIn) {
        return tile.isUsableByPlayer(playerIn);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer playerIn, int index) {
        ItemStack original = ItemStack.EMPTY;
        Slot slot = inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        original = stack.copy();

        if (index < 2) {
            if (!mergeItemStack(stack, 2, inventorySlots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.getItem() == ModItems.blankDisc) {
            if (!mergeItemStack(stack, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.putStack(ItemStack.EMPTY);
        } else {
            slot.onSlotChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(playerIn, stack);
        return original;
    }

    public TileEntityRecordLathe getTile() {
        return tile;
    }

    public boolean isOutputEmpty() {
        return tile.getStackInSlot(1).isEmpty();
    }

    public boolean hasBlankDisc() {
        ItemStack stack = tile.getStackInSlot(0);
        return !stack.isEmpty() && stack.getItem() == ModItems.blankDisc;
    }

    public ItemStack getOutput() {
        return tile.getStackInSlot(1);
    }

    public boolean outputIsDisc() {
        ItemStack stack = tile.getStackInSlot(1);
        return !stack.isEmpty() && stack.getItem() instanceof ItemCustomDisc;
    }
}
