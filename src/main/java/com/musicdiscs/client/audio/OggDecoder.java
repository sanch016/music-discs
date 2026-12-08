package com.musicdiscs.client.audio;

import paulscode.sound.SoundBuffer;
import paulscode.sound.codecs.CodecJOrbis;

import javax.sound.sampled.AudioFormat;
import java.io.File;
import java.io.IOException;

/**
 * Uses the Ogg Vorbis decoder that ships with Minecraft, so no extra codec is
 * needed for .ogg files.
 */
public class OggDecoder implements AudioDecoder {

    private final CodecJOrbis codec = new CodecJOrbis();
    private final AudioFormat format;
    private byte[] pending;
    private int pendingPosition;
    private long skipBytes;

    public OggDecoder(File file, long startMs) throws Exception {
        boolean initialized = codec.initialize(file.toURI().toURL());
        if (!initialized) {
            throw new IOException("Ogg decoder rejected the file");
        }
        format = codec.getAudioFormat();
        if (format == null) {
            throw new IOException("Ogg decoder did not report a format");
        }
        int frameSize = format.getChannels() * 2;
        skipBytes = startMs * (long) format.getSampleRate() / 1000L * frameSize;
    }

    @Override
    public AudioFormat getFormat() {
        return format;
    }

    @Override
    public int read(byte[] buffer) throws IOException {
        int written = 0;
        while (written < buffer.length) {
            if (pending == null || pendingPosition >= pending.length) {
                SoundBuffer soundBuffer = codec.read();
                if (soundBuffer == null || soundBuffer.audioData == null || soundBuffer.audioData.length == 0) {
                    break;
                }
                pending = soundBuffer.audioData;
                pendingPosition = 0;
            }
            if (skipBytes > 0L) {
                int available = pending.length - pendingPosition;
                int skip = (int) Math.min(skipBytes, available);
                pendingPosition += skip;
                skipBytes -= skip;
                if (skipBytes > 0L) {
                    continue;
                }
            }
            int take = Math.min(buffer.length - written, pending.length - pendingPosition);
            System.arraycopy(pending, pendingPosition, buffer, written, take);
            pendingPosition += take;
            written += take;
        }
        return written == 0 ? -1 : written;
    }

    @Override
    public void close() {
        codec.cleanup();
    }
}
