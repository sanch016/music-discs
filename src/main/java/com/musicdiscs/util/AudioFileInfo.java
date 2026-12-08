package com.musicdiscs.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;

/**
 * Format detection, duration and (basic) tag extraction for mp3/ogg/wav.
 * Runs on both sides: the client uses it to validate a file before upload,
 * the server uses it again to check what actually arrived.
 */
public final class AudioFileInfo {

    private static final int[] MPEG1_LAYER3 = {0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320, 0};
    private static final int[] MPEG2_LAYER3 = {0, 8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160, 0};
    private static final int[][] SAMPLE_RATES = {
            {44100, 48000, 32000},
            {22050, 24000, 16000},
            {11025, 12000, 8000}
    };

    public boolean ok;
    public String error = "";
    public String format = "";
    public long durationMs;
    public long size;
    public String title = "";
    public String artist = "";
    public String hash = "";
    public byte[] cover;
    public int[] palette;
    public int paletteBase;

    private static final int MAX_COVER_BYTES = 4 * 1024 * 1024;

    private AudioFileInfo() {
    }

    public static AudioFileInfo error(String error, long size) {
        AudioFileInfo info = new AudioFileInfo();
        info.error = error;
        info.size = size;
        return info;
    }

    public static String formatOf(File file) {
        String name = file.getName().toLowerCase();
        int dot = name.lastIndexOf('.');
        if (dot < 0) {
            return "";
        }
        String ext = name.substring(dot + 1);
        if (ext.equals("mp3") || ext.equals("ogg") || ext.equals("wav")) {
            return ext;
        }
        return "";
    }

    public static AudioFileInfo read(File file) {
        String format = formatOf(file);
        if (format.isEmpty()) {
            AudioFileInfo bad = new AudioFileInfo();
            bad.error = "musicdiscs.msg.bad_format";
            return bad;
        }
        return read(file, format, true);
    }

    public static AudioFileInfo read(File file, String format) {
        return read(file, format, false);
    }

    private static AudioFileInfo read(File file, String format, boolean withCover) {
        AudioFileInfo info = new AudioFileInfo();
        info.format = format;
        info.size = file.length();
        if (info.size <= 0) {
            info.error = "musicdiscs.msg.empty_file";
            return info;
        }
        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            if ("mp3".equals(format)) {
                info.durationMs = mp3Duration(raf, info.size);
                readMp3Tags(raf, info, withCover);
            } else if ("ogg".equals(format)) {
                info.durationMs = oggDuration(raf, info.size);
                oggTags(file, info, withCover);
            } else if ("wav".equals(format)) {
                info.durationMs = wavDuration(raf);
            } else {
                info.error = "musicdiscs.msg.bad_format";
                return info;
            }
        } catch (Exception e) {
            info.error = "musicdiscs.msg.read_error";
            return info;
        }
        if (info.durationMs <= 0L) {
            info.error = "musicdiscs.msg.read_error";
            return info;
        }
        info.ok = true;
        return info;
    }

    public static String sha256(File file) {
        try (FileInputStream in = new FileInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) > 0) {
                digest.update(buffer, 0, read);
            }
            return toHex(digest.digest());
        } catch (Exception e) {
            return "";
        }
    }

    public static String toHex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            builder.append(Character.forDigit((b >> 4) & 0xF, 16));
            builder.append(Character.forDigit(b & 0xF, 16));
        }
        return builder.toString();
    }

    // ------------------------------------------------------------------ mp3

    private static long mp3Duration(RandomAccessFile raf, long size) throws IOException {
        long audioStart = id3Size(raf);
        long scanStart = Math.min(audioStart, size);
        raf.seek(scanStart);
        byte[] buffer = new byte[(int) Math.min(128 * 1024L, size - scanStart)];
        int read = raf.read(buffer);
        int offset = -1;
        for (int i = 0; i + 3 < read; i++) {
            if ((buffer[i] & 0xFF) == 0xFF && (buffer[i + 1] & 0xE0) == 0xE0) {
                int first = buffer[i + 1] & 0xFF;
                int second = buffer[i + 2] & 0xFF;
                int version = (first >> 3) & 3;
                int layer = (first >> 1) & 3;
                int bitrateIndex = (second >> 4) & 0xF;
                int sampleRateIndex = (second >> 2) & 3;
                if (version != 1 && layer != 0 && bitrateIndex > 0 && bitrateIndex < 0xF && sampleRateIndex < 3) {
                    offset = i;
                    break;
                }
            }
        }
        if (offset < 0) {
            return 0L;
        }
        int b1 = buffer[offset + 1] & 0xFF;
        int b2 = buffer[offset + 2] & 0xFF;
        int b3 = buffer[offset + 3] & 0xFF;
        int versionBits = (b1 >> 3) & 3;
        int layerBits = (b1 >> 1) & 3;
        int bitrateIndex = (b2 >> 4) & 0xF;
        int sampleRateIndex = (b2 >> 2) & 3;
        if (versionBits == 1 || layerBits == 0 || bitrateIndex == 0 || bitrateIndex == 0xF || sampleRateIndex == 3) {
            return 0L;
        }
        int bitrate = versionBits == 3 ? MPEG1_LAYER3[bitrateIndex] : MPEG2_LAYER3[bitrateIndex];
        int sampleRate = SAMPLE_RATES[versionBits == 3 ? 0 : (versionBits == 2 ? 1 : 2)][sampleRateIndex];
        if (bitrate <= 0 || sampleRate <= 0) {
            return 0L;
        }
        int channels = (b3 >> 6) == 3 ? 1 : 2;
        int sideInfo = versionBits == 3 ? (channels == 1 ? 17 : 32) : (channels == 1 ? 9 : 17);
        int xing = offset + 4 + sideInfo;
        if (xing + 12 <= read) {
            String tag = new String(buffer, xing, 4, StandardCharsets.US_ASCII);
            if ("Xing".equals(tag) || "Info".equals(tag)) {
                int flags = bigEndianInt(buffer, xing + 4);
                if ((flags & 1) != 0) {
                    int frames = bigEndianInt(buffer, xing + 8);
                    int samplesPerFrame = versionBits == 3 ? 1152 : 576;
                    return (long) frames * samplesPerFrame * 1000L / sampleRate;
                }
            }
        }
        long audioBytes = Math.max(0L, size - scanStart);
        return audioBytes * 8L / bitrate;
    }

    private static long id3Size(RandomAccessFile raf) throws IOException {
        raf.seek(0);
        byte[] head = new byte[10];
        if (raf.read(head) != 10 || head[0] != 'I' || head[1] != 'D' || head[2] != '3') {
            return 0L;
        }
        int major = head[3] & 0xFF;
        int size = ((head[6] & 0x7F) << 21) | ((head[7] & 0x7F) << 14) | ((head[8] & 0x7F) << 7) | (head[9] & 0x7F);
        long total = 10L + size;
        if (major == 4 && (head[5] & 0x10) != 0) {
            total += 10L;
        }
        return total;
    }

    private static void readMp3Tags(RandomAccessFile raf, AudioFileInfo info, boolean withCover) throws IOException {
        raf.seek(0);
        byte[] head = new byte[10];
        if (raf.read(head) != 10 || head[0] != 'I' || head[1] != 'D' || head[2] != '3') {
            return;
        }
        int major = head[3] & 0xFF;
        int size = ((head[6] & 0x7F) << 21) | ((head[7] & 0x7F) << 14) | ((head[8] & 0x7F) << 7) | (head[9] & 0x7F);
        int readSize = Math.min(size, 2 * 1024 * 1024);
        byte[] data = new byte[readSize];
        int read = raf.read(data);
        if (read <= 0) {
            return;
        }
        int coverType = -1;
        int pos = 0;
        while (pos + 10 <= read) {
            String id = new String(data, pos, 4, StandardCharsets.US_ASCII);
            if (id.charAt(0) == 0 || !id.matches("[A-Z0-9]{4}")) {
                break;
            }
            int frameSize = major == 4 ? syncSafeInt(data, pos + 4) : bigEndianInt(data, pos + 4);
            int frameEnd = pos + 10 + frameSize;
            if (frameSize <= 0 || frameEnd > read) {
                break;
            }
            if ("TIT2".equals(id) || "TPE1".equals(id)) {
                int encoding = data[pos + 10] & 0xFF;
                String text = decodeId3Text(data, pos + 11, frameSize - 1, encoding);
                if ("TIT2".equals(id)) {
                    info.title = text;
                } else {
                    info.artist = text;
                }
            } else if (withCover && "APIC".equals(id)) {
                Picture picture = parseApic(data, pos + 10, frameEnd);
                if (picture != null && (coverType == -1 || (coverType != 3 && picture.type == 3))) {
                    info.cover = picture.data;
                    coverType = picture.type;
                }
            }
            pos = frameEnd;
        }
    }

    private static Picture parseApic(byte[] data, int offset, int end) {
        try {
            int encoding = data[offset] & 0xFF;
            int pos = offset + 1;

            int mimeEnd = pos;
            while (mimeEnd < end && data[mimeEnd] != 0) {
                mimeEnd++;
            }
            pos = mimeEnd + 1;
            if (pos >= end) {
                return null;
            }
            int pictureType = data[pos++] & 0xFF;

            if (encoding == 1 || encoding == 2) {
                while (pos + 1 < end && !(data[pos] == 0 && data[pos + 1] == 0)) {
                    pos += 2;
                }
                pos += 2;
            } else {
                while (pos < end && data[pos] != 0) {
                    pos++;
                }
                pos++;
            }
            if (pos < 0 || pos >= end) {
                return null;
            }
            int length = end - pos;
            if (length <= 0 || length > MAX_COVER_BYTES) {
                return null;
            }
            return new Picture(Arrays.copyOfRange(data, pos, end), pictureType);
        } catch (Exception e) {
            return null;
        }
    }

    private static class Picture {
        final byte[] data;
        final int type;

        Picture(byte[] data, int type) {
            this.data = data;
            this.type = type;
        }
    }

    private static String decodeId3Text(byte[] data, int offset, int length, int encoding) {
        if (length <= 0) {
            return "";
        }
        try {
            String text;
            if (encoding == 1 || encoding == 2) {
                if (encoding == 1 && length >= 2) {
                    // BOM aware; UTF-16 decoder handles the BOM automatically.
                    text = new String(data, offset, length, StandardCharsets.UTF_16);
                } else {
                    text = new String(data, offset, length, StandardCharsets.UTF_16BE);
                }
            } else if (encoding == 3) {
                text = new String(data, offset, length, StandardCharsets.UTF_8);
            } else {
                text = new String(data, offset, length, StandardCharsets.ISO_8859_1);
            }
            text = text.replace("\u0000", "").trim();
            return text.length() > 64 ? text.substring(0, 64) : text;
        } catch (Exception e) {
            return "";
        }
    }

    // ------------------------------------------------------------------ ogg

    private static long oggDuration(RandomAccessFile raf, long size) throws IOException {
        raf.seek(0);
        byte[] head = new byte[(int) Math.min(128 * 1024L, size)];
        int read = raf.read(head);
        if (read < 40 || head[0] != 'O' || head[1] != 'g' || head[2] != 'g' || head[3] != 'S') {
            return 0L;
        }
        int segments = head[26] & 0xFF;
        int packet = 27 + segments;
        if (packet + 16 > read || (head[packet] & 0xFF) != 1) {
            return 0L;
        }
        int sampleRate = littleEndianInt(head, packet + 12);
        if (sampleRate <= 0) {
            return 0L;
        }
        long from = Math.max(0L, size - 128L * 1024L);
        raf.seek(from);
        byte[] tail = new byte[(int) (size - from)];
        int tailRead = raf.read(tail);
        for (int i = tailRead - 4; i >= 0; i--) {
            if (tail[i] == 'O' && tail[i + 1] == 'g' && tail[i + 2] == 'g' && tail[i + 3] == 'S' && i + 14 <= tailRead) {
                long granule = littleEndianLong(tail, i + 6);
                if (granule > 0 && granule != -1L) {
                    return granule * 1000L / sampleRate;
                }
            }
        }
        return 0L;
    }

    private static void oggTags(File file, AudioFileInfo info, boolean withCover) {
        try (FileInputStream in = new FileInputStream(file)) {
            byte[] data = new byte[(int) Math.min(2 * 1024 * 1024L, file.length())];
            int read = in.read(data);
            info.title = findComment(data, read, "TITLE=");
            info.artist = findComment(data, read, "ARTIST=");
            if (withCover) {
                String picture = findRawComment(data, read, "METADATA_BLOCK_PICTURE=");
                if (picture != null) {
                    info.cover = decodeFlacPicture(picture);
                }
                if (info.cover == null) {
                    String cover = findRawComment(data, read, "COVERART=");
                    if (cover != null) {
                        info.cover = decodeBase64Image(cover);
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static String findRawComment(byte[] data, int length, String key) {
        byte[] needle = key.getBytes(StandardCharsets.US_ASCII);
        outer:
        for (int i = 0; i + needle.length < length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (data[i + j] != needle[j]) {
                    continue outer;
                }
            }
            int end = i + needle.length;
            while (end < length && data[end] != 0) {
                end++;
            }
            if (end > i + needle.length) {
                return new String(data, i + needle.length, end - i - needle.length, StandardCharsets.US_ASCII).trim();
            }
        }
        return null;
    }

    private static byte[] decodeFlacPicture(String encoded) {
        try {
            byte[] block = Base64.getDecoder().decode(encoded);
            if (block.length < 32) {
                return null;
            }
            int mimeLength = bigEndianInt(block, 4);
            int pos = 8 + mimeLength;
            if (pos < 0 || pos + 4 > block.length) {
                return null;
            }
            int descriptionLength = bigEndianInt(block, pos);
            pos += 4 + descriptionLength;
            pos += 16;
            if (pos < 0 || pos + 4 > block.length) {
                return null;
            }
            int dataLength = bigEndianInt(block, pos);
            pos += 4;
            if (dataLength <= 0 || dataLength > MAX_COVER_BYTES || pos + dataLength > block.length) {
                return null;
            }
            return Arrays.copyOfRange(block, pos, pos + dataLength);
        } catch (Exception e) {
            return null;
        }
    }

    private static byte[] decodeBase64Image(String encoded) {
        try {
            byte[] image = Base64.getDecoder().decode(encoded);
            if (image.length == 0 || image.length > MAX_COVER_BYTES) {
                return null;
            }
            return image;
        } catch (Exception e) {
            return null;
        }
    }

    private static String findComment(byte[] data, int length, String key) {
        byte[] needle = key.getBytes(StandardCharsets.US_ASCII);
        outer:
        for (int i = 0; i + needle.length < length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (data[i + j] != needle[j]) {
                    continue outer;
                }
            }
            int end = i + needle.length;
            while (end < length && data[end] != 0) {
                end++;
            }
            if (end > i + needle.length) {
                String value = new String(data, i + needle.length, end - i - needle.length, StandardCharsets.UTF_8).trim();
                return value.length() > 64 ? value.substring(0, 64) : value;
            }
        }
        return "";
    }

    // ------------------------------------------------------------------ wav

    private static long wavDuration(RandomAccessFile raf) throws IOException {
        raf.seek(0);
        byte[] header = new byte[12];
        if (raf.read(header) != 12 || header[0] != 'R' || header[1] != 'I' || header[2] != 'F' || header[3] != 'F'
                || header[8] != 'W' || header[9] != 'A' || header[10] != 'V' || header[11] != 'E') {
            return 0L;
        }
        long byteRate = 0L;
        long dataSize = 0L;
        long position = 12L;
        long length = raf.length();
        byte[] chunk = new byte[8];
        while (position + 8 <= length) {
            raf.seek(position);
            if (raf.read(chunk) != 8) {
                break;
            }
            String id = new String(chunk, 0, 4, StandardCharsets.US_ASCII);
            long chunkSize = littleEndianInt(chunk, 4) & 0xFFFFFFFFL;
            if ("fmt ".equals(id) && chunkSize >= 16) {
                byte[] fmt = new byte[16];
                raf.read(fmt);
                byteRate = littleEndianInt(fmt, 8) & 0xFFFFFFFFL;
            } else if ("data".equals(id)) {
                dataSize = chunkSize;
                if (byteRate > 0L) {
                    break;
                }
            }
            position += 8L + chunkSize + (chunkSize & 1L);
        }
        if (byteRate <= 0L || dataSize <= 0L) {
            return 0L;
        }
        return dataSize * 1000L / byteRate;
    }

    // ------------------------------------------------------------------ helpers

    private static int bigEndianInt(byte[] data, int offset) {
        return ((data[offset] & 0xFF) << 24) | ((data[offset + 1] & 0xFF) << 16)
                | ((data[offset + 2] & 0xFF) << 8) | (data[offset + 3] & 0xFF);
    }

    private static int syncSafeInt(byte[] data, int offset) {
        return ((data[offset] & 0x7F) << 21) | ((data[offset + 1] & 0x7F) << 14)
                | ((data[offset + 2] & 0x7F) << 7) | (data[offset + 3] & 0x7F);
    }

    private static int littleEndianInt(byte[] data, int offset) {
        return (data[offset] & 0xFF) | ((data[offset + 1] & 0xFF) << 8)
                | ((data[offset + 2] & 0xFF) << 16) | ((data[offset + 3] & 0xFF) << 24);
    }

    private static long littleEndianLong(byte[] data, int offset) {
        long value = 0L;
        for (int i = 7; i >= 0; i--) {
            value = (value << 8) | (data[offset + i] & 0xFFL);
        }
        return value;
    }
}
