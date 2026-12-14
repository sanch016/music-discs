package com.musicdiscs.menu;

import com.musicdiscs.data.PortablePlayerData;
import com.musicdiscs.item.ItemPortableRecordPlayer;
import com.musicdiscs.item.ModItems;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class PortablePlayerMenu extends AbstractContainerMenu {

    private static final int PLAY_BUTTON = 0;
    private static final int AUDIBLE_BUTTON = 1;
    private static final int PREVIOUS_BUTTON = 2;
    private static final int NEXT_BUTTON = 3;
    private static final int SCROLL_BUTTON_BASE = 100;
    private static final int VOLUME_BUTTON_BASE = 200;
    private static final int VISIBLE_STORAGE = 18;
    private static final int QUEUE_MENU_START = VISIBLE_STORAGE;
    private static final int QUEUE_MENU_END = QUEUE_MENU_START + PortablePlayerData.QUEUE_SLOTS;
    private static final int PLAYER_MENU_START = QUEUE_MENU_END;
    private static final int SCROLL_ROWS = PortablePlayerData.STORAGE_SLOTS / 9 - 2;

    private final Inventory playerInventory;
    private final net.minecraft.world.InteractionHand hand;
    private final Container container;

    private boolean playing;
    private boolean audible;
    private int currentSlot;
    private int queued;
    private int scrollRow;
    private int volume = 100;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> playing ? 1 : 0;
                case 1 -> audible ? 1 : 0;
                case 2 -> currentSlot + 1;
                case 3 -> queued;
                case 4 -> scrollRow;
                case 5 -> volume;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> playing = value != 0;
                case 1 -> audible = value != 0;
                case 2 -> currentSlot = value - 1;
                case 3 -> queued = value;
                case 4 -> scrollRow = value;
                case 5 -> volume = value;
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return 6;
        }
    };

    /**
     * Server-side constructor. The slots and the live item stack are used
     * directly, and every change is written back into the item.
     */
    public PortablePlayerMenu(int id, Inventory playerInventory, net.minecraft.world.InteractionHand hand) {
        super(ModMenus.PORTABLE_RECORD_PLAYER.get(), id);
        this.playerInventory = playerInventory;
        this.hand = hand;
        this.container = new PortableDiscContainer(playerInventory.player.getItemInHand(hand),
                playerInventory.player);
        addSlots();
        addDataSlots(data);
        refreshState();
    }

    /**
     * Client-side constructor used by the menu type. Slot contents and state
     * are filled in by the server.
     */
    public PortablePlayerMenu(int id, Inventory playerInventory, boolean offhand) {
        super(ModMenus.PORTABLE_RECORD_PLAYER.get(), id);
        this.playerInventory = playerInventory;
        this.hand = offhand
                ? net.minecraft.world.InteractionHand.OFF_HAND
                : net.minecraft.world.InteractionHand.MAIN_HAND;
        this.container = new SimpleContainer(PortablePlayerData.TOTAL_SLOTS);
        addSlots();
        addDataSlots(data);
    }

    private void addSlots() {
        boolean live = container instanceof PortableDiscContainer;
        for (int i = 0; i < VISIBLE_STORAGE; i++) {
            this.addSlot(new StorageSlot(container, i, 8 + (i % 9) * 18, 32 + (i / 9) * 18,
                    this, live));
        }
        for (int i = 0; i < PortablePlayerData.QUEUE_SLOTS; i++) {
            this.addSlot(new Slot(container, PortablePlayerData.QUEUE_START + i, 8 + i * 18, 82) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return PortablePlayerData.isValidDisc(stack);
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 164 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 222));
        }
    }

    @Override
    public void broadcastChanges() {
        refreshState();
        super.broadcastChanges();
    }

    private void refreshState() {
        if (!(container instanceof PortableDiscContainer serverContainer)) {
            return;
        }
        PortablePlayerData.State state = PortablePlayerData.readState(serverContainer.portable());
        this.playing = state.playing;
        this.audible = state.audible;
        this.currentSlot = state.currentSlot;
        this.queued = PortablePlayerData.countFilled(serverContainer.portable(),
                PortablePlayerData.QUEUE_START, PortablePlayerData.TOTAL_SLOTS);
        this.volume = state.volume;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(container instanceof PortableDiscContainer serverContainer)) {
            return false;
        }
        if (id == PLAY_BUTTON) {
            ItemPortableRecordPlayer.togglePlayback(player, serverContainer.portable());
        } else if (id == AUDIBLE_BUTTON) {
            ItemPortableRecordPlayer.toggleAudible(player, serverContainer.portable());
        } else if (id == PREVIOUS_BUTTON) {
            ItemPortableRecordPlayer.previous(player, serverContainer.portable());
        } else if (id == NEXT_BUTTON) {
            ItemPortableRecordPlayer.next(player, serverContainer.portable());
        } else if (id >= SCROLL_BUTTON_BASE && id < VOLUME_BUTTON_BASE) {
            int row = Mth.clamp(id - SCROLL_BUTTON_BASE, 0, SCROLL_ROWS);
            if (row != scrollRow) {
                scrollRow = row;
                refreshState();
                broadcastChanges();
            }
            return true;
        } else if (id >= VOLUME_BUTTON_BASE) {
            ItemPortableRecordPlayer.setVolume(player, serverContainer.portable(), id - VOLUME_BUTTON_BASE);
        } else {
            return false;
        }
        refreshState();
        broadcastChanges();
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.getItemInHand(hand).is(ModItems.PORTABLE_RECORD_PLAYER.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= this.slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index >= PLAYER_MENU_START) {
            if (!PortablePlayerData.isValidDisc(stack)) {
                return ItemStack.EMPTY;
            }
            if (!placeFrom(slot, stack, 0, PortablePlayerData.QUEUE_START)
                    && !placeFrom(slot, stack, PortablePlayerData.QUEUE_START,
                    PortablePlayerData.TOTAL_SLOTS)) {
                return ItemStack.EMPTY;
            }
        } else if (index < QUEUE_MENU_START) {
            if (!placeFrom(slot, stack, PortablePlayerData.QUEUE_START, PortablePlayerData.TOTAL_SLOTS)
                    && !this.moveItemStackTo(stack, PLAYER_MENU_START, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!placeFrom(slot, stack, 0, PortablePlayerData.QUEUE_START)
                    && !this.moveItemStackTo(stack, PLAYER_MENU_START, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        }

        if (slot.getItem().isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    private boolean placeFrom(Slot source, ItemStack stack, int from, int to) {
        int target = findEmpty(from, to);
        if (target < 0) {
            return false;
        }
        container.setItem(target, stack.copy());
        source.set(ItemStack.EMPTY);
        return true;
    }

    private int findEmpty(int from, int to) {
        for (int i = Math.max(0, from); i < Math.min(container.getContainerSize(), to); i++) {
            if (container.getItem(i).isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void removed(Player player) {
        if (container instanceof PortableDiscContainer serverContainer) {
            serverContainer.flush();
        }
        super.removed(player);
    }

    public boolean isPlaying() {
        return playing;
    }

    public boolean isAudible() {
        return audible;
    }

    public int getCurrentSlot() {
        return currentSlot;
    }

    public int getQueued() {
        return queued;
    }

    public int getScrollRow() {
        return scrollRow;
    }

    public int getVolume() {
        return volume;
    }

    public int getMaxScrollRow() {
        return SCROLL_ROWS;
    }
}
