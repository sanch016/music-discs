package com.musicdiscs.client.audio;

import com.musicdiscs.data.PortablePlayerData;
import com.musicdiscs.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Starts and stops private playback for a portable record player in the
 * local player's inventory. Public mode is driven by the server instead.
 */
public final class PortablePlayerAudio {

    private PortablePlayerAudio() {
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.level == null) {
            AudioEngine.stopPersonal();
            return;
        }

        ItemStack playing = findPrivatePlaying(player.getInventory());
        if (playing == null) {
            AudioEngine.stopPersonal();
            return;
        }

        PortablePlayerData.State state = PortablePlayerData.readState(playing);
        long elapsed = Math.max(0L, (minecraft.level.getGameTime() - state.startTick) * 50L);
        if (state.trackDurationMs > 0L && elapsed > state.trackDurationMs + 1500L) {
            AudioEngine.stopPersonal();
            return;
        }
        String key = state.trackId + "|" + state.trackFormat + "|" + state.startTick;
        AudioEngine.playPersonal(state.trackId, state.trackFormat, state.trackDurationMs, elapsed, key,
                state.volume / 100.0F);
    }

    private static ItemStack findPrivatePlaying(Inventory inventory) {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.is(ModItems.PORTABLE_RECORD_PLAYER.get())) {
                continue;
            }
            PortablePlayerData.State state = PortablePlayerData.readState(stack);
            if (state.playing && !state.audible && !state.trackId.isEmpty()) {
                return stack;
            }
        }
        return null;
    }
}
