package com.musicdiscs.menu;

import com.musicdiscs.data.PortablePlayerData;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * One of the 18 visible storage slots. On the server the slot points into the
 * current scroll page, while the client keeps a fixed 18-slot mirror.
 */
public class StorageSlot extends Slot {

    private final PortablePlayerMenu menu;
    private final int relative;
    private final boolean live;

    public StorageSlot(Container container, int relative, int x, int y,
                       PortablePlayerMenu menu, boolean live) {
        super(container, relative, x, y);
        this.menu = menu;
        this.relative = relative;
        this.live = live;
    }

    private int index() {
        return live ? menu.getScrollRow() * 9 + relative : relative;
    }

    @Override
    public int getContainerSlot() {
        return index();
    }

    @Override
    public ItemStack getItem() {
        return this.container.getItem(index());
    }

    @Override
    public boolean hasItem() {
        return !getItem().isEmpty();
    }

    @Override
    public void set(ItemStack stack) {
        this.container.setItem(index(), stack);
    }

    @Override
    public ItemStack remove(int amount) {
        return this.container.removeItem(index(), amount);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return PortablePlayerData.isValidDisc(stack);
    }

    @Override
    public boolean mayPickup(Player player) {
        return true;
    }
}
