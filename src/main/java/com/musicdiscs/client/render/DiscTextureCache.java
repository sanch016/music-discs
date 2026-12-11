package com.musicdiscs.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.musicdiscs.MusicDiscs;
import com.musicdiscs.client.CoverPalette;
import com.musicdiscs.data.DiscInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.FastColor;

import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Builds the finished disc texture: the original record is copied pixel by
 * pixel and only its white label pixels are replaced with the cover palette.
 * Nothing outside the white label is touched.
 */
public final class DiscTextureCache {

    private static final ResourceLocation BASE_TEXTURE =
            MusicDiscs.id("textures/item/record_vanilla.png");

    private static int[] basePixels;
    private static boolean loaded;
    private static int counter;

    private static final Map<String, ResourceLocation> CACHE =
            new LinkedHashMap<>(16, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, ResourceLocation> eldest) {
                    if (size() > 64) {
                        Minecraft.getInstance().getTextureManager().release(eldest.getValue());
                        return true;
                    }
                    return false;
                }
            };

    private DiscTextureCache() {
    }

    public static ResourceLocation get(DiscInfo info) {
        int[] palette = info != null && info.palette != null && info.palette.length >= 16
                ? info.palette : null;
        int fallback = info != null ? info.color & 0xFFFFFF : 0xE8D3A2;
        return get(palette, fallback);
    }

    public static ResourceLocation get(int[] palette, int fallback) {
        int[] safePalette = palette != null && palette.length >= 16 ? palette : null;
        int safeFallback = fallback & 0xFFFFFF;
        String key = key(safePalette, safeFallback);
        ResourceLocation cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }

        ensureBase();
        if (basePixels == null) {
            return BASE_TEXTURE;
        }

        NativeImage image = new NativeImage(16, 16, false);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int pixel = basePixels[y * 16 + x];
                if (isWhiteLabelPixel(pixel)) {
                    int rgb = safePalette != null
                            ? CoverPalette.colorAt(safePalette, sectorPosition(x, y))
                            : safeFallback;
                    image.setPixelRGBA(x, y,
                            FastColor.ABGR32.fromArgb32(0xFF000000 | (rgb & 0xFFFFFF)));
                } else {
                    image.setPixelRGBA(x, y, pixel);
                }
            }
        }

        DynamicTexture texture = new DynamicTexture(image);
        texture.setFilter(false, false);
        ResourceLocation location = Minecraft.getInstance().getTextureManager()
                .register("musicdiscs_disc_" + (counter++), texture);
        CACHE.put(key, location);
        return location;
    }

    private static boolean isWhiteLabelPixel(int abgr) {
        int alpha = abgr >>> 24;
        int red = abgr & 0xFF;
        int green = (abgr >>> 8) & 0xFF;
        int blue = (abgr >>> 16) & 0xFF;
        return alpha > 0 && red >= 240 && green >= 235 && blue >= 210;
    }

    private static double sectorPosition(int x, int y) {
        double dx = (x + 0.5D) - 7.5D;
        double dy = (y + 0.5D) - 7.5D;
        double angle = Math.atan2(dy, dx);
        if (angle < 0.0D) {
            angle += Math.PI * 2.0D;
        }
        int sector = (int) (angle / (Math.PI * 2.0D) * 8.0D);
        sector = Math.max(0, Math.min(7, sector));
        return (sector + 0.5D) / 8.0D;
    }

    private static String key(int[] palette, int fallback) {
        StringBuilder builder = new StringBuilder();
        builder.append(Integer.toHexString(fallback));
        if (palette != null) {
            for (int color : palette) {
                builder.append('_').append(Integer.toHexString(color));
            }
        }
        return builder.toString();
    }

    private static synchronized void ensureBase() {
        if (loaded) {
            return;
        }
        loaded = true;
        basePixels = readPixels(BASE_TEXTURE);
        if (basePixels == null) {
            System.err.println("[MusicDiscs] Could not load the custom disc base texture");
        }
    }

    private static int[] readPixels(ResourceLocation location) {
        try {
            Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(location);
            if (resource.isEmpty()) {
                return null;
            }
            try (InputStream stream = resource.get().open();
                 NativeImage image = NativeImage.read(stream)) {
                if (image.getWidth() != 16 || image.getHeight() != 16) {
                    return null;
                }
                int[] pixels = new int[256];
                for (int y = 0; y < 16; y++) {
                    for (int x = 0; x < 16; x++) {
                        pixels[y * 16 + x] = image.getPixelRGBA(x, y);
                    }
                }
                return pixels;
            }
        } catch (Exception e) {
            System.err.println("[MusicDiscs] Could not load " + location + ": " + e.getMessage());
            return null;
        }
    }
}
