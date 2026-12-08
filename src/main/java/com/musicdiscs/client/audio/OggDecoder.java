package com.musicdiscs.client.audio;

import org.lwjgl.stb.STBVorbis;
import org.lwjgl.stb.STBVorbisInfo;
import org.lwjgl.system.MemoryStack;

import javax.sound.sampled.AudioFormat;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;

/**
 * Ogg Vorbis decoder backed by LWJGL's STB Vorbis, which ships with Minecraft.
 */
public class OggDecoder implements AudioDecoder {

    private final long decoder;
    private final AudioFormat format;
    private final int channels;
    private boolean finished;
    private boolean closed;

    public OggDecoder(File file, long startMs) throws Exception {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer name = stack.UTF8(file.getAbsolutePath());
            IntBuffer error = stack.mallocInt(1);
            long handle = STBVorbis.stb_vorbis_open_filename(name, error, null);
            if (handle == 0L) {
                throw new IOException("Ogg decoder rejected the file (error " + error.get(0) + ")");
            }
            STBVorbisInfo info = STBVorbisInfo.malloc(stack);
            STBVorbis.stb_vorbis_get_info(handle, info);
            channels = info.channels();
            format = new AudioFormat(info.sample_rate(), 16, channels, true, false);
            long sample = startMs * (long) info.sample_rate() / 1000L;
            if (sample > 0L) {
                STBVorbis.stb_vorbis_seek(handle, (int) Math.min(Integer.MAX_VALUE, sample));
            }
            decoder = handle;
        }
    }

    @Override
    public AudioFormat getFormat() {
        return format;
    }

    @Override
    public int read(byte[] buffer) throws IOException {
        if (finished || closed) {
            return -1;
        }
        int frames = buffer.length / (channels * 2);
        if (frames <= 0) {
            return 0;
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ShortBuffer samples = stack.mallocShort(frames * channels);
            int read = STBVorbis.stb_vorbis_get_samples_short_interleaved(decoder, channels, samples);
            if (read <= 0) {
                finished = true;
                return -1;
            }
            int count = read * channels;
            int offset = 0;
            samples.position(0);
            for (int i = 0; i < count; i++) {
                short sample = samples.get();
                buffer[offset++] = (byte) (sample & 0xFF);
                buffer[offset++] = (byte) ((sample >> 8) & 0xFF);
            }
            return offset;
        }
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            STBVorbis.stb_vorbis_close(decoder);
        }
    }
}
