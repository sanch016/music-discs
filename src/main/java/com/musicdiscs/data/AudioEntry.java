package com.musicdiscs.data;

/**
 * Metadata of an audio file stored on the server. One entry per unique file
 * (deduplicated by SHA-256). Disc items only reference the id, while title,
 * artist and colour live on the item itself.
 */
public class AudioEntry {

    public String id;
    public String format;
    public long size;
    public long durationMs;
    public String title = "";
    public String artist = "";
    public String uploadedBy = "";
    public long created;
}
