package com.musicdiscs.client;

import com.musicdiscs.network.UploadAbortPayload;
import com.musicdiscs.network.UploadChunkPayload;
import com.musicdiscs.network.UploadStartPayload;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.File;
import java.io.RandomAccessFile;

/**
 * Client side of the chunked upload. Sends a small window of chunks and then
 * waits for the server acknowledgement, which keeps memory use flat and gives
 * a reliable progress bar even on a slow connection.
 */
public final class UploadClient {

    private static final long WINDOW = 256L * 1024L;
    private static final long ACK_TIMEOUT_MS = 30_000L;
    private static final int MAX_CHUNK = 30 * 1024;

    private static BlockPos pos;
    private static String hash = "";
    private static String format = "";
    private static long size;
    private static long sent;
    private static long acked;
    private static long lastAck;
    private static RandomAccessFile raf;
    private static String state = "idle";
    private static String message = "";
    private static boolean canSend;

    private UploadClient() {
    }

    public static void start(BlockPos blockPos, File file, String fileHash, String fileFormat,
                             long fileSize, long durationMs, String title, String artist, int color,
                             int[] palette) {
        abort();
        try {
            pos = blockPos.immutable();
            hash = fileHash;
            format = fileFormat;
            size = fileSize;
            sent = 0L;
            acked = 0L;
            lastAck = System.currentTimeMillis();
            message = "";
            raf = new RandomAccessFile(file, "r");
            state = "sending";
            canSend = false;
            PacketDistributor.sendToServer(new UploadStartPayload(pos, hash, format, title, artist,
                    size, durationMs, color, palette));
        } catch (Exception e) {
            close();
            state = "error";
            message = "musicdiscs.msg.read_error";
        }
    }

    public static void tick() {
        if (!"sending".equals(state) || !canSend) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastAck > ACK_TIMEOUT_MS) {
            state = "error";
            message = "musicdiscs.msg.timeout";
            close();
            return;
        }
        try {
            while (sent < size && sent - acked <= WINDOW) {
                int want = (int) Math.min((long) MAX_CHUNK, size - sent);
                byte[] data = new byte[want];
                raf.seek(sent);
                raf.readFully(data);
                PacketDistributor.sendToServer(new UploadChunkPayload(hash, (int) sent, data));
                sent += want;
            }
        } catch (Exception e) {
            state = "error";
            message = "musicdiscs.msg.upload_failed";
            abort();
        }
    }

    public static void onAck(long received, long total) {
        acked = Math.max(acked, received);
        lastAck = System.currentTimeMillis();
        canSend = true;
    }

    public static void onResult(boolean success, String resultMessage) {
        close();
        state = success ? "done" : "error";
        message = resultMessage == null ? "" : resultMessage;
    }

    /**
     * Returns a one-shot translation key for the GUI and resets the state.
     */
    public static String takeEvent() {
        if ("done".equals(state)) {
            state = "idle";
            return "musicdiscs.msg.disc_created";
        }
        if ("error".equals(state)) {
            state = "idle";
            return message.isEmpty() ? "musicdiscs.msg.upload_failed" : message;
        }
        return null;
    }

    public static void abort() {
        if ("sending".equals(state) && !hash.isEmpty()) {
            PacketDistributor.sendToServer(new UploadAbortPayload(hash));
        }
        close();
        if (!"done".equals(state) && !"error".equals(state)) {
            state = "idle";
        }
        canSend = false;
        sent = 0L;
        acked = 0L;
        size = 0L;
        hash = "";
    }

    public static void reset() {
        abort();
        state = "idle";
        message = "";
        pos = null;
    }

    public static boolean isSending() {
        return "sending".equals(state);
    }

    public static float progress() {
        if (size <= 0L) {
            return 0.0F;
        }
        return Math.min(1.0F, (float) acked / (float) size);
    }

    public static String getState() {
        return state;
    }

    private static void close() {
        if (raf != null) {
            try {
                raf.close();
            } catch (Exception ignored) {
            }
            raf = null;
        }
    }
}

