package com.musicdiscs.client;

import net.minecraft.client.Minecraft;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class DiscCache {

    private DiscCache() {
    }

    public static File directory() {
        File directory = new File(Minecraft.getInstance().gameDirectory, "musicdiscs");
        if (!directory.exists() && !directory.mkdirs()) {
            System.err.println("[MusicDiscs] Could not create client cache directory");
        }
        return directory;
    }

    public static File file(String hash, String format) {
        return new File(directory(), hash + "." + format);
    }

    public static File tempFile(String hash, String format) {
        return new File(directory(), hash + "." + format + ".part");
    }

    public static boolean has(String hash, String format) {
        if (hash == null || hash.isEmpty() || format == null || format.isEmpty()) {
            return false;
        }
        File file = file(hash, format);
        return file.isFile() && file.length() > 0L;
    }

    public static long totalSize() {
        long total = 0L;
        File[] files = directory().listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isFile()) {
                    total += file.length();
                }
            }
        }
        return total;
    }

    /**
     * Removes abandoned partial downloads and enforces a soft size limit for
     * the whole cache (oldest files go first).
     */
    public static void cleanup(long maxBytes) {
        File[] files = directory().listFiles();
        if (files == null) {
            return;
        }
        long now = System.currentTimeMillis();
        List<File> tracks = new ArrayList<>();
        long total = 0L;
        for (File file : files) {
            if (!file.isFile()) {
                continue;
            }
            if (file.getName().endsWith(".part")) {
                if (now - file.lastModified() > 3_600_000L) {
                    file.delete();
                }
                continue;
            }
            total += file.length();
            tracks.add(file);
        }
        if (total <= maxBytes) {
            return;
        }
        tracks.sort(Comparator.comparingLong(File::lastModified));
        for (File track : tracks) {
            if (total <= maxBytes) {
                break;
            }
            long length = track.length();
            if (track.delete()) {
                total -= length;
            }
        }
    }
}

