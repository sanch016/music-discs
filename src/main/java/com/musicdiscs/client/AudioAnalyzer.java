package com.musicdiscs.client;

import com.musicdiscs.util.AudioFileInfo;
import net.minecraft.client.Minecraft;

import java.io.File;
import java.util.function.Consumer;

/**
 * Header/tag/duration parsing and hashing take a moment for larger files, so
 * they run off the render thread and the result is handed back on the client
 * thread.
 */
public final class AudioAnalyzer {

    private AudioAnalyzer() {
    }

    public static void analyze(File file, Consumer<AudioFileInfo> callback) {
        Thread thread = new Thread(() -> {
            AudioFileInfo info;
            try {
                if (file.length() > ClientConfig.maxFileBytes()) {
                    info = AudioFileInfo.error("musicdiscs.msg.too_big", file.length());
                } else {
                    info = AudioFileInfo.read(file);
                    if (info.ok) {
                        info.hash = AudioFileInfo.sha256(file);
                        if (info.hash.isEmpty()) {
                            info.ok = false;
                            info.error = "musicdiscs.msg.read_error";
                        } else if (info.cover != null) {
                            CoverPalette.Palette palette = CoverPalette.fromImage(info.cover);
                            if (palette != null) {
                                info.palette = palette.colors;
                                info.paletteBase = palette.baseColor;
                            }
                            info.cover = null;
                        }
                    }
                }
            } catch (Exception e) {
                info = null;
            }
            final AudioFileInfo result = info;
            if (result == null) {
                return;
            }
            Minecraft.getMinecraft().addScheduledTask(() -> callback.accept(result));
        }, "musicdiscs-analyzer");
        thread.setDaemon(true);
        thread.start();
    }
}
