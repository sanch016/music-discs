package com.musicdiscs.data;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Everything a finished disc carries. Stored in the item's custom data
 * component so it is saved and synced by vanilla.
 */
public class DiscInfo {

    public String id = "";
    public String format = "ogg";
    public String title = "";
    public String artist = "";
    public long durationMs;
    public long size;
    public int color = 0xFFFFFF;
    public int[] palette = new int[0];

    public static DiscInfo read(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return null;
        }
        CompoundTag tag = data.copyTag();
        if (!tag.contains("DiscId") || tag.getString("DiscId").isEmpty()) {
            return null;
        }
        DiscInfo info = new DiscInfo();
        info.id = tag.getString("DiscId");
        info.format = tag.getString("DiscFormat");
        info.title = tag.getString("DiscTitle");
        info.artist = tag.getString("DiscArtist");
        info.durationMs = tag.getLong("DiscDuration");
        info.size = tag.getLong("DiscSize");
        info.color = tag.getInt("DiscColor");
        if (tag.contains("LabelPalette", 11)) {
            info.palette = tag.getIntArray("LabelPalette");
        }
        return info;
    }

    public void write(ItemStack stack) {
        CompoundTag tag = new CompoundTag();
        tag.putString("DiscId", id);
        tag.putString("DiscFormat", format);
        tag.putString("DiscTitle", title);
        tag.putString("DiscArtist", artist);
        tag.putLong("DiscDuration", durationMs);
        tag.putLong("DiscSize", size);
        tag.putInt("DiscColor", color);
        if (palette != null && palette.length > 0) {
            tag.putIntArray("LabelPalette", palette);
        }
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public String durationText() {
        long totalSeconds = durationMs / 1000L;
        return String.format("%d:%02d", totalSeconds / 60L, totalSeconds % 60L);
    }

    public boolean hasPalette() {
        return palette != null && palette.length > 0;
    }
}
