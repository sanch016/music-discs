package com.musicdiscs.menu;

import com.musicdiscs.block.ModBlocks;
import com.musicdiscs.blockentity.RecordLatheBlockEntity;
import com.musicdiscs.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

public class RecordLatheMenu extends AbstractContainerMenu {

    private final Container lathe;

    public RecordLatheMenu(int id, Inventory playerInventory, RecordLatheBlockEntity lathe) {
        this(id, playerInventory, (Container) lathe);
    }

    public RecordLatheMenu(int id, Inventory playerInventory, BlockPos pos) {
        this(id, playerInventory, resolve(playerInventory, pos));
    }

    private static Container resolve(Inventory playerInventory, BlockPos pos) {
        BlockEntity blockEntity = playerInventory.player.level().getBlockEntity(pos);
        if (blockEntity instanceof RecordLatheBlockEntity lathe) {
            return lathe;
        }
        return new SimpleContainer(2);
    }

    private RecordLatheMenu(int id, Inventory playerInventory, Container lathe) {
        super(ModMenus.RECORD_LATHE.get(), id);
        this.lathe = lathe;

        this.addSlot(new Slot(lathe, 0, 172, 20) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return !stack.isEmpty() && stack.is(ModItems.BLANK_DISC.get());
            }
        });
        this.addSlot(new Slot(lathe, 1, 172, 40) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 20 + col * 18, 165 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 20 + col * 18, 219));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return lathe.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack original = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        original = stack.copy();

        if (index < 2) {
            if (!this.moveItemStackTo(stack, 2, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.is(ModItems.BLANK_DISC.get())) {
            if (!this.moveItemStackTo(stack, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }

    public RecordLatheBlockEntity getTile() {
        return lathe instanceof RecordLatheBlockEntity blockEntity ? blockEntity : null;
    }

    public boolean isOutputEmpty() {
        return lathe.getItem(1).isEmpty();
    }

    public boolean hasBlankDisc() {
        ItemStack stack = lathe.getItem(0);
        return !stack.isEmpty() && stack.is(ModItems.BLANK_DISC.get());
    }

    public ItemStack getOutput() {
        return lathe.getItem(1);
    }

    public boolean outputIsDisc() {
        ItemStack stack = lathe.getItem(1);
        return !stack.isEmpty() && stack.is(ModItems.CUSTOM_DISC.get());
    }
}
