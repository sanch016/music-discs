package com.musicdiscs.client.audio;

import com.musicdiscs.client.ClientConfig;
import com.musicdiscs.client.DiscCache;
import com.musicdiscs.client.DownloadManager;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.io.File;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Streaming playback for custom discs. Each record player owns one decoder
 * thread and one stereo Java Sound line.
 *
 * <p>The output is always 16 bit stereo. Distance controls the overall volume
 * and the angle between the player's view and the record player controls a
 * balance pan, so turning the camera moves the sound towards one ear. Gains are
 * interpolated across every buffer to avoid clicks.</p>
 */
public final class AudioEngine {

    /** Gain of the far ear when the source is fully to one side. */
    private static final float FAR_EAR_GAIN = 0.3F;

    private static final Map<BlockPos, Track> TRACKS = new HashMap<>();
    private static final Map<Integer, Track> PORTABLE_TRACKS = new HashMap<>();
    private static Track preview;
    private static Track personal;
    private static String personalKey;
    private static String personalFinishedKey;
    private static boolean personalPending;

    private AudioEngine() {
    }

    public static void play(BlockPos pos, String hash, String format, long durationMs, long elapsedMs) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || pos == null || hash == null || hash.isEmpty()) {
            return;
        }
        String fmt = format == null || format.isEmpty() ? "ogg" : format;
        if (durationMs > 0L && elapsedMs > durationMs + 1000L) {
            return;
        }

        Track existing = TRACKS.get(pos);
        if (existing != null) {
            if (existing.hash.equals(hash)) {
                long drift = Math.abs(existing.currentPositionMs() - elapsedMs);
                if (drift < 2000L) {
                    return;
                }
            }
            existing.stop();
            TRACKS.remove(pos);
        }

        if (!DiscCache.has(hash, fmt)) {
            final long requestedAt = System.currentTimeMillis();
            DownloadManager.ensure(hash, fmt, () ->
                    play(pos, hash, fmt, durationMs, elapsedMs + (System.currentTimeMillis() - requestedAt)));
            return;
        }

        Track track = new Track(pos, -1, hash, DiscCache.file(hash, fmt), fmt, Math.max(0L, elapsedMs), durationMs, false, false);
        TRACKS.put(pos, track);
        track.start();
    }

    /**
     * Public playback for a portable record player, positioned at the holder.
     */
    public static void playPortable(int entityId, String hash, String format, long durationMs, long elapsedMs,
                                    float volume) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || hash == null || hash.isEmpty()) {
            return;
        }
        String fmt = format == null || format.isEmpty() ? "ogg" : format;
        if (durationMs > 0L && elapsedMs > durationMs + 1000L) {
            return;
        }

        Track existing = PORTABLE_TRACKS.get(entityId);
        if (existing != null) {
            existing.setVolume(volume);
            if (existing.hash.equals(hash)) {
                long drift = Math.abs(existing.currentPositionMs() - elapsedMs);
                if (drift < 2000L) {
                    return;
                }
            }
            existing.stop();
            PORTABLE_TRACKS.remove(entityId);
        }

        if (!DiscCache.has(hash, fmt)) {
            final long requestedAt = System.currentTimeMillis();
            DownloadManager.ensure(hash, fmt, () ->
                    playPortable(entityId, hash, fmt, durationMs,
                            elapsedMs + (System.currentTimeMillis() - requestedAt), volume));
            return;
        }

        Track track = new Track(null, entityId, hash, DiscCache.file(hash, fmt), fmt,
                Math.max(0L, elapsedMs), durationMs, false, false);
        track.setVolume(volume);
        PORTABLE_TRACKS.put(entityId, track);
        track.start();
    }

    public static void stopPortable(int entityId) {
        Track track = PORTABLE_TRACKS.remove(entityId);
        if (track != null) {
            track.stop();
        }
    }

    /**
     * Personal playback for the portable record player. The volume is not
     * attenuated by distance so the holder hears it like a walkman.
     */
    public static void playPersonal(String hash, String format, long durationMs, long elapsedMs, String key,
                                    float volume) {
        if (hash == null || hash.isEmpty() || key == null) {
            return;
        }
        if (key.equals(personalFinishedKey)) {
            return;
        }
        if (key.equals(personalKey)) {
            if (personal != null) {
                personal.setVolume(volume);
            }
            return;
        }
        stopPersonal();
        personalKey = key;
        ensurePersonal(hash, format, durationMs, Math.max(0L, elapsedMs), key, volume);
    }

    public static void stopPersonal() {
        if (personal != null) {
            personal.stop();
            personal = null;
        }
        personalKey = null;
        personalFinishedKey = null;
        personalPending = false;
    }

    private static void ensurePersonal(String hash, String format, long durationMs, long elapsedMs, String key,
                                       float volume) {
        if (!key.equals(personalKey)) {
            return;
        }
        String fmt = format == null || format.isEmpty() ? "ogg" : format;
        if (durationMs > 0L && elapsedMs > durationMs + 1000L) {
            personalKey = null;
            return;
        }
        if (!DiscCache.has(hash, fmt)) {
            personalPending = true;
            final long requestedAt = System.currentTimeMillis();
            DownloadManager.ensure(hash, fmt, () -> {
                if (!key.equals(personalKey)) {
                    return;
                }
                ensurePersonal(hash, fmt, durationMs,
                        elapsedMs + (System.currentTimeMillis() - requestedAt), key, volume);
            });
            return;
        }
        personalPending = false;
        personal = new Track(null, -1, hash, DiscCache.file(hash, fmt), fmt,
                Math.max(0L, elapsedMs), durationMs, false, true);
        personal.setVolume(volume);
        personal.start();
    }

    public static void stop(BlockPos pos) {
        Track track = TRACKS.remove(pos);
        if (track != null) {
            track.stop();
        }
    }

    public static void stopAll() {
        for (Track track : TRACKS.values()) {
            track.stop();
        }
        TRACKS.clear();
        for (Track track : PORTABLE_TRACKS.values()) {
            track.stop();
        }
        PORTABLE_TRACKS.clear();
        stopPreview();
        stopPersonal();
    }

    public static void playPreview(File file, String format) {
        stopPreview();
        if (file == null || !file.isFile()) {
            return;
        }
        preview = new Track(null, -1, "preview", file, format, 0L, Long.MAX_VALUE, true, false);
        preview.start();
    }

    public static void stopPreview() {
        if (preview != null) {
            preview.stop();
            preview = null;
        }
    }

    public static boolean isPreviewing() {
        return preview != null && !preview.finished;
    }

    public static void tick() {
        Iterator<Map.Entry<BlockPos, Track>> iterator = TRACKS.entrySet().iterator();
        while (iterator.hasNext()) {
            Track track = iterator.next().getValue();
            if (track.finished) {
                iterator.remove();
            }
        }
        Iterator<Map.Entry<Integer, Track>> portableIterator = PORTABLE_TRACKS.entrySet().iterator();
        while (portableIterator.hasNext()) {
            Track track = portableIterator.next().getValue();
            if (track.finished) {
                portableIterator.remove();
            }
        }
        if (Minecraft.getInstance().level == null) {
            stopAll();
        }
        if (personal != null && personal.finished) {
            personalFinishedKey = personalKey;
            personal = null;
            personalKey = null;
        }
    }

    private static final class Spatial {
        final float left;
        final float right;

        Spatial(float left, float right) {
            this.left = left;
            this.right = right;
        }
    }

    private static class Track implements Runnable {

        private final BlockPos pos;
        private final int entityId;
        private final String hash;
        private final File file;
        private final String format;
        private final long startMs;
        private final long durationMs;
        private final boolean preview;
        private final boolean personal;
        private final long wallStart = System.currentTimeMillis();

        private volatile boolean running = true;
        private volatile boolean finished;
        private volatile SourceDataLine line;
        private volatile float volume = 1.0F;
        private Thread thread;

        // Smoothed gains, carried from buffer to buffer.
        private float leftGain;
        private float rightGain;

        Track(BlockPos pos, int entityId, String hash, File file, String format, long startMs, long durationMs,
              boolean preview, boolean personal) {
            this.pos = pos;
            this.entityId = entityId;
            this.hash = hash;
            this.file = file;
            this.format = format;
            this.startMs = startMs;
            this.durationMs = durationMs;
            this.preview = preview;
            this.personal = personal;
        }

        long currentPositionMs() {
            return startMs + (System.currentTimeMillis() - wallStart);
        }

        void setVolume(float volume) {
            this.volume = Math.max(0.0F, Math.min(1.0F, volume));
        }

        void start() {
            thread = new Thread(this, "musicdiscs-audio");
            thread.setDaemon(true);
            thread.start();
        }

        void stop() {
            running = false;
            SourceDataLine current = line;
            if (current != null) {
                try {
                    current.stop();
                    current.flush();
                } catch (Exception ignored) {
                }
            }
            if (thread != null) {
                thread.interrupt();
            }
        }

        @Override
        public void run() {
            AudioDecoder decoder = null;
            SourceDataLine output = null;
            try {
                decoder = AudioDecoderFactory.open(file, format, Math.max(0L, startMs));
                AudioFormat sourceFormat = decoder.getFormat();
                int channels = Math.max(1, sourceFormat.getChannels());
                float sampleRate = sourceFormat.getSampleRate();
                if (sampleRate <= 0.0F || Float.isNaN(sampleRate)) {
                    sampleRate = 44100.0F;
                }
                AudioFormat stereoFormat = new AudioFormat(sampleRate, 16, 2, true, false);

                // Keep both the decoder chunk and the line buffer small so a
                // camera turn is audible almost immediately (~10 ms chunks,
                // ~50 ms line buffer) instead of a fifth of a second later.
                int frameSize = channels * 2;
                int framesPerChunk = Math.max(128, Math.round(sampleRate / 100.0F));
                int inputSize = framesPerChunk * frameSize;
                inputSize = Math.max(512, Math.min(8192, inputSize));
                inputSize = Math.max(frameSize, (inputSize / frameSize) * frameSize);
                int lineBuffer = Math.max(2048, Math.min(16384, Math.round(sampleRate * 0.05F) * 4));

                output = AudioSystem.getSourceDataLine(stereoFormat);
                output.open(stereoFormat, lineBuffer);
                output.start();
                line = output;

                byte[] input = new byte[inputSize];
                byte[] rendered = new byte[input.length * 2];

                while (running) {
                    Spatial target = personal ? personalTarget() : (preview ? previewTarget() : spatialTarget());
                    if (target == null) {
                        break;
                    }
                    int read = decoder.read(input);
                    if (read < 0) {
                        break;
                    }
                    int renderedLength = render(input, read, channels, target, rendered, !preview && !personal);
                    if (renderedLength > 0) {
                        output.write(rendered, 0, renderedLength);
                    }
                    if (durationMs > 0L && durationMs != Long.MAX_VALUE
                            && currentPositionMs() > durationMs + 1500L) {
                        break;
                    }
                }
            } catch (Exception e) {
                System.err.println("[MusicDiscs] Playback error for " + file.getName() + ": " + e.getMessage());
            } finally {
                finished = true;
                if (decoder != null) {
                    try {
                        decoder.close();
                    } catch (Exception ignored) {
                    }
                }
                if (output != null) {
                    try {
                        output.stop();
                        output.flush();
                        output.close();
                    } catch (Exception ignored) {
                    }
                }
                line = null;
            }
        }

        /**
         * @return target gains, or null when the player is too far away and the
         *         track should stop.
         */
        private Spatial spatialTarget() {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level == null || minecraft.player == null) {
                return null;
            }
            double range = Math.max(8, ClientConfig.playRadius);
            double sourceX;
            double sourceY;
            double sourceZ;
            if (entityId >= 0) {
                net.minecraft.world.entity.Entity source = minecraft.level.getEntity(entityId);
                if (source == null) {
                    return null;
                }
                sourceX = source.getX();
                sourceY = source.getY() + source.getBbHeight() * 0.5D;
                sourceZ = source.getZ();
            } else {
                if (pos == null) {
                    return null;
                }
                sourceX = pos.getX() + 0.5D;
                sourceY = pos.getY() + 0.5D;
                sourceZ = pos.getZ() + 0.5D;
            }
            double dx = sourceX - minecraft.player.getX();
            double dy = sourceY - (minecraft.player.getY() + minecraft.player.getEyeHeight());
            double dz = sourceZ - minecraft.player.getZ();
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (distance > range + 16.0D) {
                return null;
            }

            float master = minecraft.options.getSoundSourceVolume(SoundSource.MASTER);
            float category = minecraft.options.getSoundSourceVolume(SoundSource.RECORDS);
            double falloff = Math.max(0.0D, 1.0D - distance / range);
            float volume = (float) (master * category * falloff * this.volume);

            double horizontal = Math.sqrt(dx * dx + dz * dz);
            float pan = 0.0F;
            if (horizontal > 1.0E-4D) {
                double nx = dx / horizontal;
                double nz = dz / horizontal;

                double lookX = minecraft.player.getLookAngle().x;
                double lookZ = minecraft.player.getLookAngle().z;
                double lookLength = Math.sqrt(lookX * lookX + lookZ * lookZ);
                if (lookLength < 1.0E-3D) {
                    // Looking straight up/down still has a defined yaw.
                    float yaw = (float) Math.toRadians(minecraft.player.getYRot());
                    lookX = -Math.sin(yaw);
                    lookZ = Math.cos(yaw);
                } else {
                    lookX /= lookLength;
                    lookZ /= lookLength;
                }

                // Player's right vector in the horizontal plane.
                double rightX = -lookZ;
                double rightZ = lookX;
                pan = (float) (nx * rightX + nz * rightZ);
                pan = Math.max(-1.0F, Math.min(1.0F, pan));
            }

            // Balance pan: the near ear keeps full volume, the far ear stays
            // audible but noticeably quieter (FAR_EAR_GAIN), so panning does
            // not cut half of the music away.
            float rightAmount = Math.max(0.0F, pan);
            float leftAmount = Math.max(0.0F, -pan);
            float left = volume * (1.0F - (1.0F - FAR_EAR_GAIN) * rightAmount);
            float right = volume * (1.0F - (1.0F - FAR_EAR_GAIN) * leftAmount);
            return new Spatial(left, right);
        }

        private Spatial previewTarget() {
            Minecraft minecraft = Minecraft.getInstance();
            float master = minecraft.options.getSoundSourceVolume(SoundSource.MASTER);
            float category = minecraft.options.getSoundSourceVolume(SoundSource.RECORDS);
            float volume = master * category * 0.7F;
            return new Spatial(volume, volume);
        }

        private Spatial personalTarget() {
            Minecraft minecraft = Minecraft.getInstance();
            float master = minecraft.options.getSoundSourceVolume(SoundSource.MASTER);
            float category = minecraft.options.getSoundSourceVolume(SoundSource.RECORDS);
            float volume = master * category * this.volume;
            return new Spatial(volume, volume);
        }

        /**
         * Expands mono to stereo, pans stereo channels and smoothly ramps the
         * gains over the buffer so camera movement never produces clicks.
         *
         * <p>Positional playback downmixes to mono first: a record player is a
         * point source, and this way no instrument disappears when the track is
         * panned to one side. The GUI preview keeps the original stereo.</p>
         */
        private int render(byte[] input, int length, int channels, Spatial target, byte[] output, boolean downmix) {
            int frameBytes = channels * 2;
            int frames = length / frameBytes;
            if (frames <= 0) {
                return 0;
            }

            float startLeft = leftGain;
            float startRight = rightGain;
            float stepLeft = (target.left - startLeft) / frames;
            float stepRight = (target.right - startRight) / frames;

            int out = 0;
            for (int frame = 0; frame < frames; frame++) {
                float gainLeft = startLeft + stepLeft * frame;
                float gainRight = startRight + stepRight * frame;

                int offset = frame * frameBytes;
                short sampleLeft = (short) ((input[offset] & 0xFF) | (input[offset + 1] << 8));
                short sampleRight;
                if (channels == 1) {
                    sampleRight = sampleLeft;
                } else {
                    sampleRight = (short) ((input[offset + 2] & 0xFF) | (input[offset + 3] << 8));
                }

                int outLeft;
                int outRight;
                if (downmix) {
                    int mono = (sampleLeft + sampleRight) / 2;
                    outLeft = clamp((int) (mono * gainLeft));
                    outRight = clamp((int) (mono * gainRight));
                } else {
                    outLeft = clamp((int) (sampleLeft * gainLeft));
                    outRight = clamp((int) (sampleRight * gainRight));
                }

                output[out++] = (byte) (outLeft & 0xFF);
                output[out++] = (byte) ((outLeft >> 8) & 0xFF);
                output[out++] = (byte) (outRight & 0xFF);
                output[out++] = (byte) ((outRight >> 8) & 0xFF);
            }

            leftGain = target.left;
            rightGain = target.right;
            return out;
        }

        private int clamp(int sample) {
            if (sample > 32767) {
                return 32767;
            }
            if (sample < -32768) {
                return -32768;
            }
            return sample;
        }
    }
}

