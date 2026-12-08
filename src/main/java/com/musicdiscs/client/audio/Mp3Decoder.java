package com.musicdiscs.client.audio;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;

import javax.sound.sampled.AudioFormat;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

/**
 * JLayer based MP3 decoder. JLayer is embedded in the mod jar (LGPL 2.1).
 */
public class Mp3Decoder implements AudioDecoder {

    private final Bitstream bitstream;
    private final Decoder decoder = new Decoder();
    private final AudioFormat format;
    private final int channels;

    private short[] samples;
    private int samplePosition;
    private int sampleLength;
    private long skipBytes;
    private boolean finished;

    public Mp3Decoder(File file, long startMs) throws Exception {
        bitstream = new Bitstream(new BufferedInputStream(new FileInputStream(file)));
        Header header = bitstream.readFrame();
        if (header == null) {
            throw new IOException("No MPEG frame found");
        }
        sampleLength = 0;
        channels = header.mode() == Header.SINGLE_CHANNEL ? 1 : 2;
        format = new AudioFormat(header.frequency(), 16, channels, true, false);
        skipBytes = startMs * (long) header.frequency() / 1000L * channels * 2L;
        decodeFrame(header);
    }

    private boolean decodeFrame(Header header) throws Exception {
        if (header == null) {
            finished = true;
            return false;
        }
        SampleBuffer buffer = (SampleBuffer) decoder.decodeFrame(header, bitstream);
        bitstream.closeFrame();
        if (buffer == null) {
            samples = null;
            sampleLength = 0;
            return false;
        }
        samples = buffer.getBuffer();
        sampleLength = buffer.getBufferLength();
        samplePosition = 0;
        return true;
    }

    private boolean nextFrame() throws Exception {
        Header header = bitstream.readFrame();
        if (header == null) {
            finished = true;
            return false;
        }
        return decodeFrame(header);
    }

    @Override
    public AudioFormat getFormat() {
        return format;
    }

    @Override
    public int read(byte[] buffer) throws IOException {
        if (finished && (samples == null || samplePosition >= sampleLength)) {
            return -1;
        }
        int written = 0;
        try {
            while (written < buffer.length) {
                if (samples == null || samplePosition >= sampleLength) {
                    if (!nextFrame()) {
                        break;
                    }
                    continue;
                }
                if (skipBytes > 0L) {
                    int availableSamples = sampleLength - samplePosition;
                    long skipSamples = Math.min(skipBytes / 2L, availableSamples);
                    samplePosition += (int) skipSamples;
                    skipBytes -= skipSamples * 2L;
                    if (samplePosition >= sampleLength) {
                        continue;
                    }
                }
                int sampleCount = sampleLength - samplePosition;
                int maxSamples = (buffer.length - written) / 2;
                int take = Math.min(sampleCount, maxSamples);
                for (int i = 0; i < take; i++) {
                    short value = samples[samplePosition + i];
                    buffer[written++] = (byte) (value & 0xFF);
                    buffer[written++] = (byte) ((value >> 8) & 0xFF);
                }
                samplePosition += take;
                if (take == 0) {
                    break;
                }
            }
        } catch (Exception e) {
            throw new IOException("MP3 decoding failed", e);
        }
        return written == 0 ? -1 : written;
    }

    @Override
    public void close() throws IOException {
        try {
            bitstream.close();
        } catch (Exception ignored) {
        }
    }
}
