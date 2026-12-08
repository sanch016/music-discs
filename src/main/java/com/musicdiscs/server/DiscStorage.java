package com.musicdiscs.server;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.musicdiscs.data.AudioEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Owns the world/musicdiscs directory: audio files plus a JSON index.
 */
public final class DiscStorage {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static File directory;
    private static File indexFile;
    private static MinecraftServer server;
    private static final Map<String, AudioEntry> ENTRIES = new LinkedHashMap<>();

    private DiscStorage() {
    }

    public static synchronized void serverStarted(MinecraftServer minecraftServer) {
        server = minecraftServer;
        if (server == null) {
            return;
        }
        File worldDirectory = server.getWorldPath(LevelResource.ROOT).toFile();
        directory = new File(worldDirectory, "musicdiscs");
        indexFile = new File(directory, "index.json");
        if (!directory.exists() && !directory.mkdirs()) {
            System.err.println("[MusicDiscs] Could not create " + directory.getAbsolutePath());
        }
        File[] staleUploads = directory.listFiles((dir, name) -> name.startsWith(".upload-") && name.endsWith(".part"));
        if (staleUploads != null) {
            for (File stale : staleUploads) {
                stale.delete();
            }
        }
        ENTRIES.clear();
        if (indexFile.isFile()) {
            try (Reader reader = new InputStreamReader(new FileInputStream(indexFile), StandardCharsets.UTF_8)) {
                IndexData data = GSON.fromJson(reader, IndexData.class);
                if (data != null && data.entries != null) {
                    for (Map.Entry<String, AudioEntry> entry : data.entries.entrySet()) {
                        AudioEntry value = entry.getValue();
                        if (value != null && value.id != null) {
                            ENTRIES.put(value.id, value);
                        }
                    }
                }
            } catch (Exception e) {
                System.err.println("[MusicDiscs] Could not read index.json: " + e.getMessage());
            }
        }
        System.out.println("[MusicDiscs] Storage ready: " + directory.getAbsolutePath() + " (" + ENTRIES.size() + " tracks)");
    }

    public static synchronized void serverStopping() {
        save();
        ENTRIES.clear();
        directory = null;
        indexFile = null;
        server = null;
    }

    public static synchronized boolean ready() {
        return directory != null;
    }

    public static synchronized File directory() {
        return directory;
    }

    public static synchronized AudioEntry get(String id) {
        return id == null ? null : ENTRIES.get(id);
    }

    public static synchronized Collection<AudioEntry> all() {
        return new LinkedHashMap<>(ENTRIES).values();
    }

    public static synchronized File fileFor(AudioEntry entry) {
        return new File(directory, entry.id + "." + entry.format);
    }

    public static synchronized boolean hasFile(String id) {
        AudioEntry entry = ENTRIES.get(id);
        return entry != null && directory != null && fileFor(entry).isFile();
    }

    public static synchronized long totalBytes() {
        long total = 0L;
        for (AudioEntry entry : ENTRIES.values()) {
            if (directory != null) {
                File file = fileFor(entry);
                if (file.isFile()) {
                    total += file.length();
                }
            }
        }
        return total;
    }

    public static synchronized void put(AudioEntry entry) {
        ENTRIES.put(entry.id, entry);
        save();
    }

    public static synchronized boolean remove(String id) {
        AudioEntry entry = ENTRIES.remove(id);
        if (entry == null) {
            return false;
        }
        File file = fileFor(entry);
        if (file.isFile() && !file.delete()) {
            System.err.println("[MusicDiscs] Could not delete " + file.getAbsolutePath());
        }
        File cover = new File(directory, id + ".png");
        if (cover.isFile()) {
            cover.delete();
        }
        save();
        return true;
    }

    public static synchronized void save() {
        if (indexFile == null) {
            return;
        }
        IndexData data = new IndexData();
        data.entries = new LinkedHashMap<>(ENTRIES);
        File temp = new File(indexFile.getParentFile(), "index.json.tmp");
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(temp), StandardCharsets.UTF_8)) {
            GSON.toJson(data, writer);
            writer.flush();
        } catch (IOException e) {
            System.err.println("[MusicDiscs] Could not write index: " + e.getMessage());
            return;
        }
        try {
            Files.move(temp.toPath(), indexFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("[MusicDiscs] Could not replace index: " + e.getMessage());
        }
    }

    private static class IndexData {
        int version = 1;
        Map<String, AudioEntry> entries = new LinkedHashMap<>();
    }
}
