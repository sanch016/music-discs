package com.musicdiscs.client.audio;

import java.io.File;

public final class AudioDecoderFactory {

    private AudioDecoderFactory() {
    }

    public static AudioDecoder open(File file, String format, long startMs) throws Exception {
        if ("mp3".equals(format)) {
            return new Mp3Decoder(file, startMs);
        }
        if ("wav".equals(format)) {
            return new WavDecoder(file, startMs);
        }
        return new OggDecoder(file, startMs);
    }
}
