package com.musicdiscs.data;

import com.musicdiscs.item.ItemCustomDisc;
import com.musicdiscs.item.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Persistent layout of the portable record player: 54 storage slots followed
 * by 9 queue slots, plus playback state.
 */
public final class PortablePlayerData {

    public static final int STORAGE_SLOTS = 54;
    public static final int QUEUE_SLOTS = 9;
    public static final int TOTAL_SLOTS = STORAGE_SLOTS + QUEUE_SLOTS;
    public static final int QUEUE_START = STORAGE_SLOTS;

    private static final String ITEMS = "Items";
    private static final String PLAYING = "Playing";
    private static final String AUDIBLE = "Audible";
    private static final String CURRENT_SLOT = "CurrentSlot";
    private static final String START_TICK = "StartTick";
    private static final String ELAPSED_MS = "ElapsedMs";
    private static final String TRACK_ID = "TrackId";
    private static final String TRACK_FORMAT = "TrackFormat";
    private static final String TRACK_DURATION = "TrackDuration";
    private static final String TRACK_TITLE = "TrackTitle";
    private static final String VOLUME = "Volume";

    private static final String[] LEGACY_KEYS = {
            "DiscId", "DiscFormat", "DiscTitle", "DiscArtist", "DiscDuration",
            "DiscSize", "DiscColor", "LabelPalette"
    };

    private PortablePlayerData() {
    }

    public static final class State {
        public boolean playing;
        public boolean audible;
        public int currentSlot = -1;
        public long startTick;
        public long elapsedMs;
        public String trackId = "";
        public String trackFormat = "";
        public long trackDurationMs;
        public String trackTitle = "";
        public int volume = 100;

        public State copy() {
            State copy = new State();
            copy.playing = playing;
            copy.audible = audible;
            copy.currentSlot = currentSlot;
            copy.startTick = startTick;
            copy.elapsedMs = elapsedMs;
            copy.trackId = trackId;
            copy.trackFormat = trackFormat;
            copy.trackDurationMs = trackDurationMs;
            copy.trackTitle = trackTitle;
            copy.volume = volume;
            return copy;
        }
    }

    public static State readState(ItemStack stack) {
        State state = new State();
        CompoundTag tag = customTag(stack);
        state.playing = tag.getBoolean(PLAYING);
        state.audible = tag.getBoolean(AUDIBLE);
        state.currentSlot = tag.contains(CURRENT_SLOT) ? tag.getInt(CURRENT_SLOT) : -1;
        state.startTick = tag.getLong(START_TICK);
        state.elapsedMs = tag.getLong(ELAPSED_MS);
        state.trackId = tag.getString(TRACK_ID);
        state.trackFormat = tag.getString(TRACK_FORMAT);
        state.trackDurationMs = tag.getLong(TRACK_DURATION);
        state.trackTitle = tag.getString(TRACK_TITLE);
        state.volume = tag.contains(VOLUME) ? tag.getInt(VOLUME) : 100;
        if (!tag.contains(ITEMS) && tag.contains("DiscId")) {
            // Old single-disc format: expose it until migration runs.
            state.currentSlot = 0;
            state.trackId = tag.getString("DiscId");
            state.trackFormat = tag.getString("DiscFormat");
            state.trackDurationMs = tag.getLong("DiscDuration");
            state.trackTitle = tag.getString("DiscTitle");
        }
        return state;
    }

    public static void writeState(ItemStack stack, State state) {
        CompoundTag tag = customTag(stack);
        tag.putBoolean(PLAYING, state.playing);
        tag.putBoolean(AUDIBLE, state.audible);
        tag.putInt(CURRENT_SLOT, state.currentSlot);
        tag.putLong(START_TICK, state.startTick);
        tag.putLong(ELAPSED_MS, state.elapsedMs);
        tag.putString(TRACK_ID, state.trackId);
        tag.putString(TRACK_FORMAT, state.trackFormat);
        tag.putLong(TRACK_DURATION, state.trackDurationMs);
        tag.putString(TRACK_TITLE, state.trackTitle);
        tag.putInt(VOLUME, state.volume);
        setCustomTag(stack, tag);
    }

    public static ItemStack[] readSlots(ItemStack stack, HolderLookup.Provider registries) {
        ItemStack[] items = new ItemStack[TOTAL_SLOTS];
        ListTag list = customTag(stack).getList(ITEMS, 10);
        for (int i = 0; i < TOTAL_SLOTS; i++) {
            if (i < list.size()) {
                items[i] = ItemStack.parseOptional(registries, list.getCompound(i));
            } else {
                items[i] = ItemStack.EMPTY;
            }
        }
        return items;
    }

    public static void writeSlots(ItemStack stack, ItemStack[] items, HolderLookup.Provider registries) {
        CompoundTag tag = customTag(stack);
        ListTag list = new ListTag();
        for (int i = 0; i < TOTAL_SLOTS; i++) {
            ItemStack item = i < items.length ? items[i] : ItemStack.EMPTY;
            if (item == null || item.isEmpty()) {
                list.add(new CompoundTag());
            } else {
                list.add(item.save(registries, new CompoundTag()));
            }
        }
        tag.put(ITEMS, list);
        setCustomTag(stack, tag);
    }

    public static ItemStack readSlot(ItemStack stack, int index, HolderLookup.Provider registries) {
        if (index < 0 || index >= TOTAL_SLOTS) {
            return ItemStack.EMPTY;
        }
        ListTag list = customTag(stack).getList(ITEMS, 10);
        if (index >= list.size()) {
            return ItemStack.EMPTY;
        }
        return ItemStack.parseOptional(registries, list.getCompound(index));
    }

    public static boolean isSlotEmpty(ItemStack stack, int index) {
        if (index < 0 || index >= TOTAL_SLOTS) {
            return true;
        }
        ListTag list = customTag(stack).getList(ITEMS, 10);
        if (index >= list.size()) {
            return true;
        }
        CompoundTag item = list.getCompound(index);
        return item.isEmpty() || !item.contains("id");
    }

    public static int countFilled(ItemStack stack, int from, int to) {
        int count = 0;
        ListTag list = customTag(stack).getList(ITEMS, 10);
        for (int i = Math.max(0, from); i < Math.min(TOTAL_SLOTS, to); i++) {
            if (i < list.size()) {
                CompoundTag item = list.getCompound(i);
                if (!item.isEmpty() && item.contains("id")) {
                    count++;
                }
            }
        }
        return count;
    }

    public static int firstQueueSlot(ItemStack stack) {
        for (int i = QUEUE_START; i < TOTAL_SLOTS; i++) {
            if (!isSlotEmpty(stack, i)) {
                return i - QUEUE_START;
            }
        }
        return -1;
    }

    public static int nextQueueSlot(ItemStack stack, int current) {
        for (int step = 1; step <= QUEUE_SLOTS; step++) {
            int slot = Math.floorMod(current + step, QUEUE_SLOTS);
            if (!isSlotEmpty(stack, QUEUE_START + slot)) {
                return slot;
            }
        }
        return -1;
    }

    public static int previousQueueSlot(ItemStack stack, int current) {
        for (int step = 1; step <= QUEUE_SLOTS; step++) {
            int slot = Math.floorMod(current - step, QUEUE_SLOTS);
            if (!isSlotEmpty(stack, QUEUE_START + slot)) {
                return slot;
            }
        }
        return -1;
    }

    public static boolean isValidDisc(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && stack.is(ModItems.CUSTOM_DISC.get())
                && DiscInfo.read(stack) != null;
    }

    public static DiscInfo activeInfo(ItemStack stack, State state, HolderLookup.Provider registries) {
        if (state.currentSlot < 0 || state.currentSlot >= QUEUE_SLOTS) {
            return null;
        }
        ItemStack disc = readSlot(stack, QUEUE_START + state.currentSlot, registries);
        return DiscInfo.read(disc);
    }

    /**
     * Moves the old single-disc item into queue slot 1 so existing items keep
     * their disc after the update.
     */
    public static void migrate(ItemStack stack, HolderLookup.Provider registries) {
        CompoundTag tag = customTag(stack);
        if (tag.contains(ITEMS) || !tag.contains("DiscId")) {
            return;
        }
        DiscInfo info = DiscInfo.read(stack);
        if (info == null) {
            return;
        }
        State state = readState(stack);
        ItemStack disc = ItemCustomDisc.createFromInfo(info);
        ItemStack[] items = new ItemStack[TOTAL_SLOTS];
        for (int i = 0; i < TOTAL_SLOTS; i++) {
            items[i] = ItemStack.EMPTY;
        }
        items[QUEUE_START] = disc;
        state.currentSlot = 0;
        state.trackId = info.id;
        state.trackFormat = info.format;
        state.trackDurationMs = info.durationMs;
        state.trackTitle = info.title;
        for (String key : LEGACY_KEYS) {
            tag.remove(key);
        }
        setCustomTag(stack, tag);
        writeSlots(stack, items, registries);
        writeState(stack, state);
    }

    private static CompoundTag customTag(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag();
    }

    private static void setCustomTag(ItemStack stack, CompoundTag tag) {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }
}
