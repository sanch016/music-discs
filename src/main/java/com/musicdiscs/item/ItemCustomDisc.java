package com.musicdiscs.item;

import com.musicdiscs.data.AudioEntry;
import com.musicdiscs.data.DiscInfo;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;

public class ItemCustomDisc extends Item {

    public ItemCustomDisc() {
        setMaxStackSize(1);
    }

    public static ItemStack create(AudioEntry audio, String title, String artist, int color) {
        return create(audio, title, artist, color, new int[0]);
    }

    public static ItemStack create(AudioEntry audio, String title, String artist, int color, int[] palette) {
        ItemStack stack = new ItemStack(ModItems.customDisc);
        DiscInfo info = new DiscInfo();
        info.id = audio.id;
        info.format = audio.format;
        info.title = title == null || title.trim().isEmpty() ? audio.title : title.trim();
        info.artist = artist == null ? "" : artist.trim();
        info.durationMs = audio.durationMs;
        info.size = audio.size;
        info.color = color & 0xFFFFFF;
        if (palette != null && palette.length > 0) {
            info.palette = palette.clone();
        }
        info.write(stack);
        if (!info.title.isEmpty()) {
            stack.setStackDisplayName(TextFormatting.AQUA + info.title);
        }
        return stack;
    }

    @Override
    public void addInformation(ItemStack stack, @Nullable World worldIn, List<String> tooltip, ITooltipFlag flagIn) {
        DiscInfo info = DiscInfo.read(stack);
        if (info == null) {
            tooltip.add(TextFormatting.RED + "Invalid disc data");
            return;
        }
        if (!info.artist.isEmpty()) {
            tooltip.add(TextFormatting.GRAY + info.artist);
        }
        tooltip.add(TextFormatting.DARK_GRAY + info.durationText() + "  \u2022  " + info.format.toUpperCase());
        String shortId = info.id.length() > 12 ? info.id.substring(0, 12) : info.id;
        tooltip.add(TextFormatting.DARK_GRAY + "ID " + shortId);
        if (info.hasPalette()) {
            tooltip.add(TextFormatting.DARK_PURPLE + net.minecraft.util.text.translation.I18n
                    .translateToLocal("musicdiscs.tooltip.cover_colors"));
        }
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        DiscInfo info = DiscInfo.read(stack);
        if (info != null && !info.title.isEmpty()) {
            return TextFormatting.AQUA + info.title;
        }
        return super.getItemStackDisplayName(stack);
    }

    public static boolean hasValidData(ItemStack stack) {
        DiscInfo info = DiscInfo.read(stack);
        return info != null && !info.id.isEmpty() && !info.format.isEmpty();
    }

    @Override
    public boolean hasEffect(ItemStack stack) {
        return false;
    }
}
