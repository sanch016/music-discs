package com.musicdiscs.item;

import com.musicdiscs.data.AudioEntry;
import com.musicdiscs.data.DiscInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class ItemCustomDisc extends Item {

    public ItemCustomDisc(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static ItemStack create(AudioEntry audio, String title, String artist, int color) {
        return create(audio, title, artist, color, new int[0]);
    }

    public static ItemStack create(AudioEntry audio, String title, String artist, int color, int[] palette) {
        ItemStack stack = new ItemStack(ModItems.CUSTOM_DISC.get());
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
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(info.title).withStyle(ChatFormatting.AQUA));
        }
        return stack;
    }

    /**
     * Rebuilds a disc from the information stored inside a portable player.
     */
    public static ItemStack createFromInfo(DiscInfo source) {
        DiscInfo info = new DiscInfo();
        info.id = source.id;
        info.format = source.format;
        info.title = source.title;
        info.artist = source.artist;
        info.durationMs = source.durationMs;
        info.size = source.size;
        info.color = source.color;
        info.palette = source.palette == null ? new int[0] : source.palette.clone();

        ItemStack stack = new ItemStack(ModItems.CUSTOM_DISC.get());
        info.write(stack);
        if (!info.title.isEmpty()) {
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(info.title).withStyle(ChatFormatting.AQUA));
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        DiscInfo info = DiscInfo.read(stack);
        if (info == null) {
            tooltip.add(Component.literal("Invalid disc data").withStyle(ChatFormatting.RED));
            return;
        }
        if (!info.artist.isEmpty()) {
            tooltip.add(Component.literal(info.artist).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.literal(info.durationText() + "  \u2022  " + info.format.toUpperCase())
                .withStyle(ChatFormatting.DARK_GRAY));
        String shortId = info.id.length() > 12 ? info.id.substring(0, 12) : info.id;
        tooltip.add(Component.literal("ID " + shortId).withStyle(ChatFormatting.DARK_GRAY));
        if (info.hasPalette()) {
            tooltip.add(Component.translatable("musicdiscs.tooltip.cover_colors").withStyle(ChatFormatting.DARK_PURPLE));
        }
    }

    public static boolean hasValidData(ItemStack stack) {
        DiscInfo info = DiscInfo.read(stack);
        return info != null && !info.id.isEmpty() && !info.format.isEmpty();
    }
}
