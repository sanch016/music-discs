package com.musicdiscs.menu;

import com.musicdiscs.data.PortablePlayerData;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Server-side view of the 63 slots stored inside a portable record player.
 * Every slot change is written back into the item's data component.
 */
public class PortableDiscContainer implements Container {

    private final ItemStack portable;
    private final Player player;
    private final HolderLookup.Provider registries;
    private final ItemStack[] items = new ItemStack[PortablePlayerData.TOTAL_SLOTS];

    public PortableDiscContainer(ItemStack portable, Player player) {
        this.portable = portable;
        this.player = player;
        this.registries = player.level().registryAccess();
        PortablePlayerData.migrate(portable, registries);
        ItemStack[] loaded = PortablePlayerData.readSlots(portable, registries);
        System.arraycopy(loaded, 0, items, 0, items.length);
    }

    public ItemStack portable() {
        return portable;
    }

    @Override
    public int getContainerSize() {
        return items.length;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack item : items) {
            if (!item.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < items.length ? items[slot] : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot < 0 || slot >= items.length || amount <= 0 || items[slot].isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack result = items[slot].split(amount);
        if (items[slot].isEmpty()) {
            items[slot] = ItemStack.EMPTY;
        }
        setChanged();
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        if (slot < 0 || slot >= items.length) {
            return ItemStack.EMPTY;
        }
        ItemStack result = items[slot];
        items[slot] = ItemStack.EMPTY;
        return result;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= items.length) {
            return;
        }
        items[slot] = stack;
        setChanged();
    }

    @Override
    public void setChanged() {
        PortablePlayerData.writeSlots(portable, items, registries);
        player.getInventory().setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < items.length; i++) {
            items[i] = ItemStack.EMPTY;
        }
        setChanged();
    }

    public void flush() {
        setChanged();
    }
}
