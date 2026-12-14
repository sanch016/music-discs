package com.musicdiscs.item;

import com.musicdiscs.data.DiscInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Portable record player. A custom disc can be stored inside the item just
 * like a bundle stores its contents. Right-click inserts a disc from the
 * inventory (or toggles playback when a disc is already inside), while
 * sneaking and right-clicking ejects the disc.
 */
public class ItemPortableRecordPlayer extends Item {

    private static final String PLAYING = "Playing";
    private static final String START_TICK = "StartTick";
    private static final String ELAPSED_MS = "ElapsedMs";

    public ItemPortableRecordPlayer(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack portable = player.getItemInHand(hand);
        DiscInfo info = DiscInfo.read(portable);
        if (info != null) {
            if (!level.isClientSide) {
                if (player.isSecondaryUseActive()) {
                    eject(player, portable, info);
                } else {
                    toggle(level, player, portable, info);
                }
            }
            return InteractionResultHolder.sidedSuccess(portable, level.isClientSide);
        }

        ItemStack disc = findDisc(player, portable);
        if (disc == null) {
            return InteractionResultHolder.pass(portable);
        }
        if (!level.isClientSide) {
            insert(level, player, portable, disc);
        }
        return InteractionResultHolder.sidedSuccess(portable, level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        return use(context.getLevel(), player, context.getHand()).getResult();
    }

    private static ItemStack findDisc(Player player, ItemStack portable) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack candidate = inventory.getItem(i);
            if (candidate == portable || candidate.isEmpty()) {
                continue;
            }
            if (candidate.is(ModItems.CUSTOM_DISC.get()) && DiscInfo.read(candidate) != null) {
                return candidate;
            }
        }
        return null;
    }

    private static void insert(Level level, Player player, ItemStack portable, ItemStack disc) {
        CustomData data = disc.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return;
        }
        CompoundTag tag = data.copyTag();
        if (!tag.contains("DiscId") || tag.getString("DiscId").isEmpty()) {
            return;
        }
        tag.putBoolean(PLAYING, true);
        tag.putLong(START_TICK, level.getGameTime());
        tag.putLong(ELAPSED_MS, 0L);
        portable.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        if (!player.isCreative()) {
            disc.shrink(1);
        }
        stopOtherPlayers(player, portable);
        sync(player);
    }

    private static void toggle(Level level, Player player, ItemStack portable, DiscInfo info) {
        CustomData data = portable.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return;
        }
        CompoundTag tag = data.copyTag();
        boolean playing = tag.getBoolean(PLAYING);
        long now = level.getGameTime();
        if (playing) {
            long elapsed = Math.max(0L, (now - tag.getLong(START_TICK)) * 50L);
            if (info.durationMs > 0L) {
                elapsed = Math.min(elapsed, info.durationMs);
            }
            tag.putLong(ELAPSED_MS, elapsed);
            tag.putBoolean(PLAYING, false);
        } else {
            long elapsed = tag.getLong(ELAPSED_MS);
            if (info.durationMs > 0L && elapsed >= info.durationMs) {
                elapsed = 0L;
            }
            tag.putLong(START_TICK, now - Math.max(0L, elapsed / 50L));
            tag.putBoolean(PLAYING, true);
            stopOtherPlayers(player, portable);
        }
        portable.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        sync(player);
    }

    private static void eject(Player player, ItemStack portable, DiscInfo info) {
        ItemStack disc = ItemCustomDisc.createFromInfo(info);
        portable.remove(DataComponents.CUSTOM_DATA);
        if (!player.getInventory().add(disc)) {
            player.drop(disc, false);
        }
        sync(player);
    }

    private static void stopOtherPlayers(Player player, ItemStack current) {
        Inventory inventory = player.getInventory();
        long now = player.level().getGameTime();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack other = inventory.getItem(i);
            if (other == current || !other.is(ModItems.PORTABLE_RECORD_PLAYER.get())) {
                continue;
            }
            CustomData data = other.get(DataComponents.CUSTOM_DATA);
            if (data == null) {
                continue;
            }
            CompoundTag tag = data.copyTag();
            if (!tag.getBoolean(PLAYING)) {
                continue;
            }
            DiscInfo info = DiscInfo.read(other);
            long elapsed = Math.max(0L, (now - tag.getLong(START_TICK)) * 50L);
            if (info != null && info.durationMs > 0L) {
                elapsed = Math.min(elapsed, info.durationMs);
            }
            tag.putLong(ELAPSED_MS, elapsed);
            tag.putBoolean(PLAYING, false);
            other.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
    }

    private static void sync(Player player) {
        player.getInventory().setChanged();
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.inventoryMenu.broadcastChanges();
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (level.isClientSide || !(entity instanceof Player player)) {
            return;
        }
        DiscInfo info = DiscInfo.read(stack);
        if (info == null) {
            return;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return;
        }
        CompoundTag tag = data.copyTag();
        if (!tag.getBoolean(PLAYING)) {
            return;
        }
        long elapsed = Math.max(0L, (level.getGameTime() - tag.getLong(START_TICK)) * 50L);
        if (info.durationMs > 0L && elapsed > info.durationMs + 1500L) {
            tag.putBoolean(PLAYING, false);
            tag.putLong(ELAPSED_MS, 0L);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            sync(player);
        }
    }

    @Override
    public boolean onDroppedByPlayer(ItemStack item, Player player) {
        CustomData data = item.get(DataComponents.CUSTOM_DATA);
        if (data != null) {
            CompoundTag tag = data.copyTag();
            if (tag.getBoolean(PLAYING)) {
                tag.putBoolean(PLAYING, false);
                item.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            }
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        DiscInfo info = DiscInfo.read(stack);
        if (info == null) {
            tooltip.add(Component.translatable("musicdiscs.tooltip.portable.empty")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.add((info.title.isEmpty()
                ? Component.translatable("item.musicdiscs.custom_disc")
                : Component.literal(info.title)).withStyle(ChatFormatting.AQUA));
        if (!info.artist.isEmpty()) {
            tooltip.add(Component.literal(info.artist).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.literal(info.durationText() + "  •  " + info.format.toUpperCase())
                .withStyle(ChatFormatting.DARK_GRAY));
        boolean playing = isPlaying(stack);
        tooltip.add(Component.translatable(playing
                        ? "musicdiscs.tooltip.portable.playing"
                        : "musicdiscs.tooltip.portable.stopped")
                .withStyle(playing ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        tooltip.add(Component.translatable("musicdiscs.tooltip.portable.hint")
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    public static boolean isPlaying(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBoolean(PLAYING);
    }

    public static long startTick(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0L : data.copyTag().getLong(START_TICK);
    }
}
