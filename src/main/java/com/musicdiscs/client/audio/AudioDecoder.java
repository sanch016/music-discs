package com.musicdiscs.client.audio;

import javax.sound.sampled.AudioFormat;
import java.io.Closeable;
import java.io.IOException;

public interface AudioDecoder extends Closeable {

    AudioFormat getFormat();

    /**
     * @return number of bytes written into the buffer, or -1 at the end.
     */
    int read(byte[] buffer) throws IOException;
}
