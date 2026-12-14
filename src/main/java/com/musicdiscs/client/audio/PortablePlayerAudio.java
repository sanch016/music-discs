package com.musicdiscs.client.audio;

import com.musicdiscs.data.DiscInfo;
import com.musicdiscs.item.ItemPortableRecordPlayer;
import com.musicdiscs.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Starts and stops personal playback for the portable record player found in
 * the local player's inventory. The server only stores the disc and the
 * playing flag; the audio itself is client-side so it behaves like a walkman.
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

        ItemStack playing = findPlaying(player.getInventory());
        if (playing == null) {
            AudioEngine.stopPersonal();
            return;
        }

        DiscInfo info = DiscInfo.read(playing);
        if (info == null) {
            AudioEngine.stopPersonal();
            return;
        }
        long start = ItemPortableRecordPlayer.startTick(playing);
        long elapsed = Math.max(0L, (minecraft.level.getGameTime() - start) * 50L);
        if (info.durationMs > 0L && elapsed > info.durationMs + 1500L) {
            AudioEngine.stopPersonal();
            return;
        }
        String key = info.id + "|" + info.format + "|" + start;
        AudioEngine.playPersonal(info.id, info.format, info.durationMs, elapsed, key);
    }

    private static ItemStack findPlaying(Inventory inventory) {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(ModItems.PORTABLE_RECORD_PLAYER.get())
                    && ItemPortableRecordPlayer.isPlaying(stack)
                    && DiscInfo.read(stack) != null) {
                return stack;
            }
        }
        return null;
    }
}
