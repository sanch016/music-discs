package com.musicdiscs.client.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.File;
import java.io.IOException;

public class WavDecoder implements AudioDecoder {

    private final AudioInputStream stream;
    private final AudioFormat format;

    public WavDecoder(File file, long startMs) throws Exception {
        AudioInputStream raw = AudioSystem.getAudioInputStream(file);
        AudioFormat base = raw.getFormat();
        AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, base.getSampleRate(), 16,
                base.getChannels(), base.getChannels() * 2, base.getSampleRate(), false);
        if (base.getEncoding().equals(AudioFormat.Encoding.PCM_SIGNED)
                && base.getSampleSizeInBits() == 16
                && !base.isBigEndian()
                && base.getFrameSize() == base.getChannels() * 2) {
            stream = raw;
            format = base;
        } else {
            stream = AudioSystem.getAudioInputStream(pcm, raw);
            format = pcm;
        }
        long frames = startMs * (long) format.getSampleRate() / 1000L;
        long bytes = frames * format.getFrameSize();
        while (bytes > 0L) {
            long skipped = stream.skip(bytes);
            if (skipped <= 0L) {
                break;
            }
            bytes -= skipped;
        }
    }

    @Override
    public AudioFormat getFormat() {
        return format;
    }

    @Override
    public int read(byte[] buffer) throws IOException {
        return stream.read(buffer);
    }

    @Override
    public void close() throws IOException {
        stream.close();
    }
}
