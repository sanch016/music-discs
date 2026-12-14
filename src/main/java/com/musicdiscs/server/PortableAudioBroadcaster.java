package com.musicdiscs.server;

import com.musicdiscs.ModConfig;
import com.musicdiscs.data.PortablePlayerData;
import com.musicdiscs.item.ModItems;
import com.musicdiscs.network.PortablePlayPayload;
import com.musicdiscs.network.PortableStopPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Broadcasts public portable-record-player tracks to nearby players. The
 * source is the holder's entity, so the sound follows them around.
 */
public final class PortableAudioBroadcaster {

    private static final Map<UUID, Broadcast> ACTIVE = new HashMap<>();

    private PortableAudioBroadcaster() {
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ItemStack stack = findPlaying(player);
            if (stack == null) {
                Broadcast previous = ACTIVE.remove(player.getUUID());
                if (previous != null) {
                    sendStop(player, previous.entityId());
                }
                continue;
            }

            PortablePlayerData.State state = PortablePlayerData.readState(stack);
            long elapsed = Math.max(0L, (player.level().getGameTime() - state.startTick) * 50L);
            if (state.trackDurationMs > 0L) {
                elapsed = Math.min(elapsed, state.trackDurationMs);
            }
            Broadcast previous = ACTIVE.get(player.getUUID());
            boolean changed = previous == null
                    || previous.entityId() != player.getId()
                    || !previous.trackId().equals(state.trackId)
                    || !previous.format().equals(state.trackFormat)
                    || previous.startTick() != state.startTick
                    || previous.volume() != state.volume;
            boolean periodic = server.getTickCount() % 100 == 0;
            if (changed || periodic) {
                PortablePlayPayload payload = new PortablePlayPayload(player.getId(), state.trackId,
                        state.trackFormat, state.trackDurationMs, elapsed, state.volume);
                sendNear(player, payload, ModConfig.playRadius() + 32.0D);
                ACTIVE.put(player.getUUID(), new Broadcast(player.getId(), state.trackId,
                        state.trackFormat, state.startTick, state.volume));
            }
        }
    }

    public static void stop(ServerPlayer player) {
        Broadcast previous = ACTIVE.remove(player.getUUID());
        if (previous != null) {
            sendStop(player, previous.entityId());
        }
    }

    public static void stopAll() {
        ACTIVE.clear();
    }

    private static ItemStack findPlaying(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.is(ModItems.PORTABLE_RECORD_PLAYER.get())) {
                continue;
            }
            PortablePlayerData.State state = PortablePlayerData.readState(stack);
            if (state.playing && state.audible && !state.trackId.isEmpty()) {
                return stack;
            }
        }
        return null;
    }

    private static void sendNear(ServerPlayer source, PortablePlayPayload payload, double radius) {
        double radiusSq = radius * radius;
        for (ServerPlayer target : source.server.getPlayerList().getPlayers()) {
            if (target.distanceToSqr(source) <= radiusSq) {
                PacketDistributor.sendToPlayer(target, payload);
            }
        }
    }

    private static void sendStop(ServerPlayer source, int entityId) {
        PortableStopPayload payload = new PortableStopPayload(entityId);
        double radius = ModConfig.playRadius() + 64.0D;
        double radiusSq = radius * radius;
        for (ServerPlayer target : source.server.getPlayerList().getPlayers()) {
            if (target.distanceToSqr(source) <= radiusSq) {
                PacketDistributor.sendToPlayer(target, payload);
            }
        }
    }

    private record Broadcast(int entityId, String trackId, String format, long startTick, int volume) {
    }
}
