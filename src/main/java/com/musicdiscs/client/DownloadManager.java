package com.musicdiscs.client;

import com.musicdiscs.network.DiscChunkPayload;
import com.musicdiscs.network.RequestDiscPayload;
import com.musicdiscs.util.AudioFileInfo;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Downloads missing tracks from the server, verifies the SHA-256 and only then
 * moves the file into the cache. A track is downloaded at most once even if
 * several record players ask for it at the same time.
 */
public final class DownloadManager {

    private static final long RETRY_AFTER_MS = 8_000L;
    private static final long ABORT_AFTER_MS = 60_000L;
    private static final int MAX_RETRIES = 4;

    private static final Map<String, Download> DOWNLOADS = new HashMap<>();

    private DownloadManager() {
    }

    public static void ensure(String hash, String format, Runnable callback) {
        if (hash == null || format == null) {
            return;
        }
        if (DiscCache.has(hash, format)) {
            callback.run();
            return;
        }
        Download download = DOWNLOADS.get(hash);
        if (download == null) {
            download = new Download(hash, format);
            DOWNLOADS.put(hash, download);
            PacketDistributor.sendToServer(new RequestDiscPayload(hash));
        }
        if (callback != null) {
            download.callbacks.add(callback);
        }
        download.lastActivity = System.currentTimeMillis();
    }

    public static void onChunk(DiscChunkPayload message) {
        if (message.hash() == null || message.format() == null || message.data() == null) {
            return;
        }
        Download download = DOWNLOADS.get(message.hash());
        if (download == null) {
            if (DiscCache.has(message.hash(), message.format())) {
                return;
            }
            download = new Download(message.hash(), message.format());
            DOWNLOADS.put(message.hash(), download);
        }
        if (!download.format.equals(message.format())) {
            return;
        }
        if (message.offset() == 0 && download.received > 0L) {
            download.reset();
        }
        try {
            download.write(message.offset(), message.data(), message.total());
            download.lastActivity = System.currentTimeMillis();
            if (download.total > 0L && download.received >= download.total) {
                complete(download);
            }
        } catch (Exception e) {
            download.delete();
            DOWNLOADS.remove(message.hash());
        }
    }

    private static void complete(Download download) {
        DOWNLOADS.remove(download.hash);
        download.close();
        final File temp = download.file;
        final long expectedSize = download.total;
        final List<Runnable> callbacks = new ArrayList<>(download.callbacks);
        final String hash = download.hash;
        final String format = download.format;
        download.callbacks.clear();

        Thread verifier = new Thread(() -> {
            final String actual = AudioFileInfo.sha256(temp);
            final boolean valid = actual.equalsIgnoreCase(hash) && temp.length() == expectedSize;
            Minecraft.getInstance().execute(() -> {
                if (!valid) {
                    temp.delete();
                    return;
                }
                File target = DiscCache.file(hash, format);
                try {
                    Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
                } catch (Exception e) {
                    temp.delete();
                    return;
                }
                for (Runnable callback : callbacks) {
                    try {
                        callback.run();
                    } catch (Exception ignored) {
                    }
                }
            });
        }, "musicdiscs-verify");
        verifier.setDaemon(true);
        verifier.start();
    }

    public static void tick() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<String, Download>> iterator = DOWNLOADS.entrySet().iterator();
        while (iterator.hasNext()) {
            Download download = iterator.next().getValue();
            if (now - download.lastActivity > ABORT_AFTER_MS) {
                download.delete();
                iterator.remove();
                continue;
            }
            if (now - download.lastActivity > RETRY_AFTER_MS && download.retries < MAX_RETRIES) {
                download.retries++;
                download.lastActivity = now;
                PacketDistributor.sendToServer(new RequestDiscPayload(download.hash));
            }
        }
    }

    public static void reset() {
        for (Download download : DOWNLOADS.values()) {
            download.delete();
        }
        DOWNLOADS.clear();
    }

    private static class Download {

        final String hash;
        final String format;
        final File file;
        final List<Runnable> callbacks = new ArrayList<>();
        RandomAccessFile raf;
        long total = -1L;
        long received;
        long lastActivity = System.currentTimeMillis();
        int retries;

        Download(String hash, String format) {
            this.hash = hash;
            this.format = format;
            this.file = DiscCache.tempFile(hash, format);
        }

        void write(int offset, byte[] data, long reportedTotal) throws Exception {
            if (total < 0L) {
                total = reportedTotal;
            }
            if (raf == null) {
                raf = new RandomAccessFile(file, "rw");
            }
            raf.seek(offset);
            raf.write(data);
            received = Math.max(received, (long) offset + data.length);
        }

        void close() {
            if (raf != null) {
                try {
                    raf.close();
                } catch (Exception ignored) {
                }
                raf = null;
            }
        }

        void delete() {
            close();
            if (file.isFile()) {
                file.delete();
            }
        }

        void reset() {
            delete();
            total = -1L;
            received = 0L;
        }
    }
}


