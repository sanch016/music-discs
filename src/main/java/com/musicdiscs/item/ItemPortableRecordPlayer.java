package com.musicdiscs.item;

import com.musicdiscs.data.DiscInfo;
import com.musicdiscs.data.PortablePlayerData;
import com.musicdiscs.menu.PortablePlayerMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Portable record player. A scrollable library of discs and a nine-track
 * playback queue are stored inside the item; right-clicking opens the menu.
 */
public class ItemPortableRecordPlayer extends Item {

    public ItemPortableRecordPlayer(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide) {
            player.openMenu(new SimpleMenuProvider(
                    (id, inventory, p) -> new PortablePlayerMenu(id, inventory, hand),
                    Component.translatable("container.musicdiscs.portable_record_player")),
                    buffer -> buffer.writeBoolean(hand == InteractionHand.OFF_HAND));
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        return use(context.getLevel(), player, context.getHand()).getResult();
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (level.isClientSide || !(entity instanceof Player player)) {
            return;
        }
        tickQueue(player, stack);
    }

    @Override
    public boolean onDroppedByPlayer(ItemStack item, Player player) {
        if (!player.level().isClientSide) {
            PortablePlayerData.State state = PortablePlayerData.readState(item);
            if (state.playing) {
                state.playing = false;
                state.elapsedMs = 0L;
                PortablePlayerData.writeState(item, state);
            }
        }
        return true;
    }

    // ------------------------------------------------------------------
    // Playback / queue
    // ------------------------------------------------------------------

    public static void togglePlayback(Player player, ItemStack stack) {
        Level level = player.level();
        HolderLookup.Provider registries = level.registryAccess();
        PortablePlayerData.migrate(stack, registries);
        PortablePlayerData.State state = PortablePlayerData.readState(stack);
        long now = level.getGameTime();

        if (state.playing) {
            long elapsed = Math.max(0L, (now - state.startTick) * 50L);
            if (state.trackDurationMs > 0L) {
                elapsed = Math.min(elapsed, state.trackDurationMs);
            }
            state.elapsedMs = elapsed;
            state.playing = false;
            PortablePlayerData.writeState(stack, state);
            sync(player);
            return;
        }

        int slot = state.currentSlot;
        DiscInfo active = PortablePlayerData.activeInfo(stack, state, registries);
        if (active == null) {
            slot = PortablePlayerData.firstQueueSlot(stack);
            if (slot < 0) {
                return;
            }
            active = PortablePlayerData.activeInfo(stack, withSlot(state, slot), registries);
            if (active == null) {
                return;
            }
            state.elapsedMs = 0L;
        }
        if (!active.id.equals(state.trackId)
                || !active.format.equals(state.trackFormat)
                || active.durationMs != state.trackDurationMs) {
            state.elapsedMs = 0L;
        }
        if (active.durationMs > 0L && state.elapsedMs >= active.durationMs) {
            state.elapsedMs = 0L;
        }

        state.currentSlot = slot;
        state.trackId = active.id;
        state.trackFormat = active.format;
        state.trackDurationMs = active.durationMs;
        state.trackTitle = active.title;
        state.startTick = now - Math.max(0L, state.elapsedMs / 50L);
        state.playing = true;
        stopOtherPlayers(player, stack, registries);
        PortablePlayerData.writeState(stack, state);
        sync(player);
    }

    public static void toggleAudible(Player player, ItemStack stack) {
        PortablePlayerData.State state = PortablePlayerData.readState(stack);
        state.audible = !state.audible;
        PortablePlayerData.writeState(stack, state);
        sync(player);
    }

    public static void previous(Player player, ItemStack stack) {
        step(player, stack, false);
    }

    public static void next(Player player, ItemStack stack) {
        step(player, stack, true);
    }

    private static void step(Player player, ItemStack stack, boolean forward) {
        HolderLookup.Provider registries = player.level().registryAccess();
        PortablePlayerData.migrate(stack, registries);
        PortablePlayerData.State state = PortablePlayerData.readState(stack);
        int current = state.currentSlot;
        int target;
        if (current < 0 || current >= PortablePlayerData.QUEUE_SLOTS) {
            target = PortablePlayerData.firstQueueSlot(stack);
        } else {
            target = forward
                    ? PortablePlayerData.nextQueueSlot(stack, current)
                    : PortablePlayerData.previousQueueSlot(stack, current);
        }
        if (target < 0) {
            return;
        }
        DiscInfo info = PortablePlayerData.activeInfo(stack, withSlot(state, target), registries);
        if (info == null) {
            return;
        }
        state.currentSlot = target;
        state.trackId = info.id;
        state.trackFormat = info.format;
        state.trackDurationMs = info.durationMs;
        state.trackTitle = info.title;
        state.startTick = player.level().getGameTime();
        state.elapsedMs = 0L;
        PortablePlayerData.writeState(stack, state);
        sync(player);
    }

    public static void setVolume(Player player, ItemStack stack, int volume) {
        PortablePlayerData.State state = PortablePlayerData.readState(stack);
        state.volume = Math.max(0, Math.min(100, volume));
        PortablePlayerData.writeState(stack, state);
        sync(player);
    }

    private static PortablePlayerData.State withSlot(PortablePlayerData.State state, int slot) {
        PortablePlayerData.State copy = state.copy();
        copy.currentSlot = slot;
        return copy;
    }

    private static void tickQueue(Player player, ItemStack stack) {
        HolderLookup.Provider registries = player.level().registryAccess();
        PortablePlayerData.migrate(stack, registries);
        PortablePlayerData.State state = PortablePlayerData.readState(stack);
        if (!state.playing) {
            return;
        }
        long now = player.level().getGameTime();
        DiscInfo active = PortablePlayerData.activeInfo(stack, state, registries);
        if (active == null) {
            advanceOrStop(stack, state, registries, now);
            sync(player);
            return;
        }
        if (!active.id.equals(state.trackId)
                || !active.format.equals(state.trackFormat)
                || active.durationMs != state.trackDurationMs) {
            // The active queue disc was replaced: restart with the new one.
            state.trackId = active.id;
            state.trackFormat = active.format;
            state.trackDurationMs = active.durationMs;
            state.trackTitle = active.title;
            state.startTick = now;
            state.elapsedMs = 0L;
            PortablePlayerData.writeState(stack, state);
            sync(player);
            return;
        }
        long elapsed = Math.max(0L, (now - state.startTick) * 50L);
        if (state.trackDurationMs > 0L && elapsed > state.trackDurationMs + 1500L) {
            advanceOrStop(stack, state, registries, now);
            sync(player);
        }
    }

    private static void advanceOrStop(ItemStack stack, PortablePlayerData.State state,
                                      HolderLookup.Provider registries, long now) {
        int next = PortablePlayerData.nextQueueSlot(stack, state.currentSlot);
        if (next < 0) {
            state.playing = false;
            state.currentSlot = -1;
            state.elapsedMs = 0L;
            PortablePlayerData.writeState(stack, state);
            return;
        }
        state.currentSlot = next;
        DiscInfo info = PortablePlayerData.activeInfo(stack, state, registries);
        if (info == null) {
            state.playing = false;
            state.currentSlot = -1;
            state.elapsedMs = 0L;
        } else {
            state.trackId = info.id;
            state.trackFormat = info.format;
            state.trackDurationMs = info.durationMs;
            state.trackTitle = info.title;
            state.startTick = now;
            state.elapsedMs = 0L;
            state.playing = true;
        }
        PortablePlayerData.writeState(stack, state);
    }

    private static void stopOtherPlayers(Player player, ItemStack current, HolderLookup.Provider registries) {
        Inventory inventory = player.getInventory();
        long now = player.level().getGameTime();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack other = inventory.getItem(i);
            if (other == current || !other.is(ModItems.PORTABLE_RECORD_PLAYER.get())) {
                continue;
            }
            PortablePlayerData.State state = PortablePlayerData.readState(other);
            if (!state.playing) {
                continue;
            }
            long elapsed = Math.max(0L, (now - state.startTick) * 50L);
            if (state.trackDurationMs > 0L) {
                elapsed = Math.min(elapsed, state.trackDurationMs);
            }
            state.elapsedMs = elapsed;
            state.playing = false;
            PortablePlayerData.writeState(other, state);
        }
    }

    /**
     * Marks the player inventory (and the open menu) as changed so the item
     * data component reaches the client immediately.
     */
    public static void sync(Player player) {
        player.getInventory().setChanged();
        if (player.containerMenu != null) {
            player.containerMenu.broadcastChanges();
        }
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.inventoryMenu.broadcastChanges();
        }
    }

    // ------------------------------------------------------------------
    // Tooltip
    // ------------------------------------------------------------------

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        PortablePlayerData.State state = PortablePlayerData.readState(stack);
        int storage = PortablePlayerData.countFilled(stack, 0, PortablePlayerData.QUEUE_START);
        int queue = PortablePlayerData.countFilled(stack, PortablePlayerData.QUEUE_START,
                PortablePlayerData.TOTAL_SLOTS);

        tooltip.add(Component.translatable("musicdiscs.tooltip.portable.storage", storage)
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("musicdiscs.tooltip.portable.queue", queue)
                .withStyle(ChatFormatting.GRAY));
        if (queue > 0) {
            if (!state.trackTitle.isEmpty()) {
                tooltip.add(Component.literal(state.trackTitle).withStyle(ChatFormatting.AQUA));
            }
            tooltip.add(Component.translatable(state.playing
                            ? "musicdiscs.tooltip.portable.playing"
                            : "musicdiscs.tooltip.portable.stopped")
                    .withStyle(state.playing ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.translatable(state.audible
                        ? "musicdiscs.tooltip.portable.public"
                        : "musicdiscs.tooltip.portable.private")
                .withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.translatable("musicdiscs.tooltip.portable.hint")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
