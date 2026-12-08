package com.musicdiscs;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server side settings. Only the dedicated/integrated server reads the file,
 * but the values are also synced to clients so the GUI can validate files
 * before uploading them.
 */
public final class ModConfig {

    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.IntValue MAX_FILE_MB;
    private static final ModConfigSpec.IntValue MAX_DURATION_MINUTES;
    private static final ModConfigSpec.BooleanValue ONLY_OPS;
    private static final ModConfigSpec.IntValue PLAY_RADIUS;
    private static final ModConfigSpec.IntValue MAX_LIBRARY_MB;
    private static final ModConfigSpec.IntValue UPLOAD_COOLDOWN_SECONDS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        MAX_FILE_MB = builder.comment("Maximum size of a single music file in megabytes.")
                .defineInRange("maxFileMb", 20, 1, 200);
        MAX_DURATION_MINUTES = builder.comment("Maximum duration of a single track in minutes.")
                .defineInRange("maxDurationMinutes", 10, 1, 120);
        ONLY_OPS = builder.comment("If true only players with permission level 2 may cut discs.")
                .define("onlyOpsCanCut", false);
        PLAY_RADIUS = builder.comment("Radius in blocks in which a record player is audible.")
                .defineInRange("playRadius", 64, 8, 512);
        MAX_LIBRARY_MB = builder.comment("Upper bound for the total size of the music library on disk.")
                .defineInRange("maxLibraryMb", 2048, 1, 1024 * 1024);
        UPLOAD_COOLDOWN_SECONDS = builder.comment("Minimum delay between two uploads by the same player.")
                .defineInRange("uploadCooldownSeconds", 5, 0, 3600);
        SPEC = builder.build();
    }

    private ModConfig() {
    }

    public static int maxFileMb() {
        return MAX_FILE_MB.get();
    }

    public static int maxDurationMinutes() {
        return MAX_DURATION_MINUTES.get();
    }

    public static boolean onlyOps() {
        return ONLY_OPS.get();
    }

    public static int playRadius() {
        return PLAY_RADIUS.get();
    }

    public static int uploadCooldownSeconds() {
        return UPLOAD_COOLDOWN_SECONDS.get();
    }

    public static long maxFileBytes() {
        return (long) maxFileMb() * 1024L * 1024L;
    }

    public static long maxDurationMs() {
        return (long) maxDurationMinutes() * 60_000L;
    }

    public static long maxLibraryBytes() {
        return (long) MAX_LIBRARY_MB.get() * 1024L * 1024L;
    }
}
