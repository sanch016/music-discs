package com.musicdiscs.server;

import com.musicdiscs.data.AudioEntry;
import com.musicdiscs.network.DiscChunkPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Streams library files to clients over the regular game connection. The
 * transfer is tick driven and globally rate limited so a single download can
 * never block the server thread.
 */
public final class ServerDownloadManager {

    private static final int CHUNK_SIZE = 30 * 1024;
    private static final int CHUNKS_PER_TICK = 6;
    private static final int MAX_SESSIONS = 32;

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private ServerDownloadManager() {
    }

    public static void request(ServerPlayer player, String hash) {
        if (!DiscStorage.ready()) {
            return;
        }
        AudioEntry entry = DiscStorage.get(hash);
        if (entry == null || !DiscStorage.fileFor(entry).isFile()) {
            return;
        }
        Session old = SESSIONS.remove(player.getUUID());
        if (old != null) {
            old.close();
        }
        if (SESSIONS.size() >= MAX_SESSIONS) {
            return;
        }
        try {
            SESSIONS.put(player.getUUID(), new Session(player, entry, DiscStorage.fileFor(entry)));
        } catch (IOException ignored) {
        }
    }

    public static void cancel(ServerPlayer player) {
        Session session = SESSIONS.remove(player.getUUID());
        if (session != null) {
            session.close();
        }
    }

    public static void tick() {
        int budget = CHUNKS_PER_TICK;
        Iterator<Map.Entry<UUID, Session>> iterator = SESSIONS.entrySet().iterator();
        while (iterator.hasNext()) {
            Session session = iterator.next().getValue();
            if (session.done || session.player == null || session.player.isDeadOrDying()) {
                session.close();
                iterator.remove();
                continue;
            }
            try {
                while (!session.done && budget > 0) {
                    int want = (int) Math.min(CHUNK_SIZE, session.total - session.offset);
                    if (want <= 0) {
                        session.done = true;
                        break;
                    }
                    int read = session.in.read(session.buffer, 0, want);
                    if (read <= 0) {
                        session.done = true;
                        break;
                    }
                    byte[] data = Arrays.copyOf(session.buffer, read);
                    PacketDistributor.sendToPlayer(session.player,
                            new DiscChunkPayload(session.entry.id, session.entry.format, session.total,
                                    session.offset, data));
                    session.offset += read;
                    budget--;
                    if (session.offset >= session.total) {
                        session.done = true;
                    }
                }
            } catch (IOException e) {
                session.done = true;
            }
            if (session.done) {
                session.close();
                iterator.remove();
            }
        }
    }

    private static class Session {
        final ServerPlayer player;
        final AudioEntry entry;
        final FileInputStream in;
        final long total;
        final byte[] buffer = new byte[CHUNK_SIZE];
        int offset;
        boolean done;

        Session(ServerPlayer player, AudioEntry entry, File file) throws IOException {
            this.player = player;
            this.entry = entry;
            this.in = new FileInputStream(file);
            this.total = file.length();
        }

        void close() {
            try {
                in.close();
            } catch (IOException ignored) {
            }
        }
    }
}
