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
 * Builds the final 16x16 disc texture (base record plus the eight tinted
 * label masks) and caches one dynamic texture per palette.
 */
public final class DiscTextureCache {

    private static final ResourceLocation BASE_TEXTURE =
            MusicDiscs.id("textures/item/record_vanilla.png");
    private static final ResourceLocation[] MASK_TEXTURES = new ResourceLocation[8];

    static {
        for (int i = 0; i < MASK_TEXTURES.length; i++) {
            MASK_TEXTURES[i] = MusicDiscs.id("textures/item/label_" + i + ".png");
        }
    }

    private static int[] basePixels;
    private static int[][] maskPixels;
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
        String key = key(palette, fallback);
        ResourceLocation cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }

        ensureAssets();
        if (basePixels == null) {
            return BASE_TEXTURE;
        }

        NativeImage image = new NativeImage(16, 16, false);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                image.setPixelRGBA(x, y, basePixels[y * 16 + x]);
            }
        }

        for (int i = 0; i < 8; i++) {
            int rgb = palette != null
                    ? CoverPalette.colorAt(palette, (i + 0.5D) / 8.0D)
                    : fallback;
            int abgr = FastColor.ABGR32.fromArgb32(0xFF000000 | (rgb & 0xFFFFFF));
            int[] mask = maskPixels[i];
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    if ((mask[y * 16 + x] >>> 24) != 0) {
                        image.setPixelRGBA(x, y, abgr);
                    }
                }
            }
        }
        // Keep a dark spindle hole in the middle of the label.
        image.setPixelRGBA(8, 7, 0xFF101010);

        DynamicTexture texture = new DynamicTexture(image);
        texture.setFilter(false, false);
        ResourceLocation location = Minecraft.getInstance().getTextureManager()
                .register("musicdiscs_disc_" + (counter++), texture);
        CACHE.put(key, location);
        return location;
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

    private static synchronized void ensureAssets() {
        if (loaded) {
            return;
        }
        loaded = true;
        basePixels = readPixels(BASE_TEXTURE);
        maskPixels = new int[8][];
        for (int i = 0; i < 8; i++) {
            maskPixels[i] = readPixels(MASK_TEXTURES[i]);
        }
        if (basePixels == null) {
            System.err.println("[MusicDiscs] Could not load the custom disc base texture");
        }
        for (int i = 0; i < 8; i++) {
            if (maskPixels[i] == null) {
                maskPixels[i] = new int[256];
            }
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
