package com.musicdiscs.data;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Everything a finished disc carries. Stored in the item's NBT tag.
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
        if (stack.isEmpty() || !stack.hasTagCompound()) {
            return null;
        }
        NBTTagCompound tag = stack.getTagCompound();
        if (!tag.hasKey("DiscId") || tag.getString("DiscId").isEmpty()) {
            return null;
        }
        DiscInfo info = new DiscInfo();
        info.id = tag.getString("DiscId");
        info.format = tag.getString("DiscFormat");
        info.title = tag.getString("DiscTitle");
        info.artist = tag.getString("DiscArtist");
        info.durationMs = tag.getLong("DiscDuration");
        info.size = tag.getLong("DiscSize");
        info.color = tag.getInteger("DiscColor");
        if (tag.hasKey("LabelPalette", 11)) {
            info.palette = tag.getIntArray("LabelPalette");
        }
        return info;
    }

    public void write(ItemStack stack) {
        NBTTagCompound tag = stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound();
        tag.setString("DiscId", id);
        tag.setString("DiscFormat", format);
        tag.setString("DiscTitle", title);
        tag.setString("DiscArtist", artist);
        tag.setLong("DiscDuration", durationMs);
        tag.setLong("DiscSize", size);
        tag.setInteger("DiscColor", color);
        if (palette != null && palette.length > 0) {
            tag.setIntArray("LabelPalette", palette);
        }
        stack.setTagCompound(tag);
    }

    public String durationText() {
        long totalSeconds = durationMs / 1000L;
        return String.format("%d:%02d", totalSeconds / 60L, totalSeconds % 60L);
    }

    public boolean hasPalette() {
        return palette != null && palette.length > 0;
    }
}
