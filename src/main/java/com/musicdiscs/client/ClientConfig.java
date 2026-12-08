package com.musicdiscs.client;

/**
 * Values received from the server on join. Used only for client side
 * validation; the server checks everything again.
 */
public final class ClientConfig {

    public static int maxFileMb = 20;
    public static int maxDurationMinutes = 10;
    public static boolean onlyOps = false;
    public static int playRadius = 64;

    private ClientConfig() {
    }

    public static long maxFileBytes() {
        return (long) maxFileMb * 1024L * 1024L;
    }

    public static long maxDurationMs() {
        return (long) maxDurationMinutes * 60_000L;
    }
}
