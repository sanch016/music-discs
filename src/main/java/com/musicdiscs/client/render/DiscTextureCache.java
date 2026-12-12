package com.musicdiscs.client.render;

import com.musicdiscs.client.CoverPalette;
import com.musicdiscs.data.DiscInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Builds the finished disc icon from the original record. Only pixels that
 * are white in the base texture are replaced with the cover palette.
 */
public final class DiscTextureCache {

    private static final ResourceLocation BASE_TEXTURE =
            new ResourceLocation("musicdiscs", "textures/items/record_vanilla.png");

    private static int[] basePixels;
    private static boolean loaded;

    private static final Map<String, ResourceLocation> CACHE =
            new LinkedHashMap<String, ResourceLocation>(16, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, ResourceLocation> eldest) {
                    if (size() > 64) {
                        Minecraft.getMinecraft().getTextureManager().deleteTexture(eldest.getValue());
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

        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int pixel = basePixels[y * 16 + x];
                if (isWhiteLabelPixel(pixel)) {
                    int rgb = safePalette != null
                            ? CoverPalette.colorAt(safePalette, sectorPosition(x, y))
                            : safeFallback;
                    image.setRGB(x, y, 0xFF000000 | (rgb & 0xFFFFFF));
                } else {
                    image.setRGB(x, y, pixel);
                }
            }
        }

        TextureManager textureManager = Minecraft.getMinecraft().getTextureManager();
        DynamicTexture texture = new DynamicTexture(image);
        texture.setBlurMipmap(false, false);
        ResourceLocation location = textureManager.getDynamicTextureLocation("musicdiscs_disc", texture);
        CACHE.put(key, location);
        return location;
    }

    /**
     * Drops every composed texture. Called after a resource reload, when the
     * texture manager has thrown away the dynamically registered textures.
     */
    public static void clear() {
        TextureManager textureManager = Minecraft.getMinecraft().getTextureManager();
        for (ResourceLocation location : CACHE.values()) {
            textureManager.deleteTexture(location);
        }
        CACHE.clear();
        basePixels = null;
        loaded = false;
    }

    private static boolean isWhiteLabelPixel(int argb) {
        int alpha = (argb >>> 24) & 0xFF;
        int red = (argb >>> 16) & 0xFF;
        int green = (argb >>> 8) & 0xFF;
        int blue = argb & 0xFF;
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
            IResource resource = Minecraft.getMinecraft().getResourceManager().getResource(location);
            try (InputStream stream = resource.getInputStream()) {
                BufferedImage image = ImageIO.read(stream);
                if (image == null || image.getWidth() != 16 || image.getHeight() != 16) {
                    return null;
                }
                int[] pixels = new int[256];
                image.getRGB(0, 0, 16, 16, pixels, 0, 16);
                return pixels;
            }
        } catch (Exception e) {
            System.err.println("[MusicDiscs] Could not load " + location + ": " + e.getMessage());
            return null;
        }
    }
}
