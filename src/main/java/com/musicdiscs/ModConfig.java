package com.musicdiscs;

import net.minecraftforge.common.config.Configuration;

import java.io.File;

/**
 * Server side settings. Only the dedicated/integrated server reads the file,
 * but the values are also synced to clients so the GUI can validate files
 * before uploading them.
 */
public final class ModConfig {

    public static int maxFileMb = 20;
    public static int maxDurationMinutes = 10;
    public static boolean onlyOps = false;
    public static int playRadius = 64;
    public static int maxLibraryMb = 2048;
    public static int uploadCooldownSeconds = 5;

    private static Configuration configuration;

    private ModConfig() {
    }

    public static void load(File file) {
        configuration = new Configuration(file);
        configuration.load();

        maxFileMb = configuration.getInt("maxFileMb", Configuration.CATEGORY_GENERAL, maxFileMb, 1, 200,
                "Maximum size of a single music file in megabytes.");
        maxDurationMinutes = configuration.getInt("maxDurationMinutes", Configuration.CATEGORY_GENERAL, maxDurationMinutes, 1, 120,
                "Maximum duration of a single track in minutes.");
        onlyOps = configuration.getBoolean("onlyOpsCanCut", Configuration.CATEGORY_GENERAL, onlyOps,
                "If true only players with permission level 2 (operators) may cut discs.");
        playRadius = configuration.getInt("playRadius", Configuration.CATEGORY_GENERAL, playRadius, 8, 512,
                "Radius in blocks in which a record player is audible.");
        maxLibraryMb = configuration.getInt("maxLibraryMb", Configuration.CATEGORY_GENERAL, maxLibraryMb, 1, 1024 * 1024,
                "Upper bound for the total size of the music library on disk.");
        uploadCooldownSeconds = configuration.getInt("uploadCooldownSeconds", Configuration.CATEGORY_GENERAL, uploadCooldownSeconds, 0, 3600,
                "Minimum delay between two uploads by the same player.");

        if (configuration.hasChanged()) {
            configuration.save();
        }
    }

    public static long maxFileBytes() {
        return (long) maxFileMb * 1024L * 1024L;
    }

    public static long maxDurationMs() {
        return (long) maxDurationMinutes * 60_000L;
    }

    public static long maxLibraryBytes() {
        return (long) maxLibraryMb * 1024L * 1024L;
    }
}
