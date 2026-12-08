package com.musicdiscs.client;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

/**
 * Turns an album cover into a ring palette: 16 colours taken from the
 * dominant colour of each angular sector, plus the overall dominant colour.
 * The image itself never leaves the client.
 */
public final class CoverPalette {

    public static final int SECTORS = 16;
    private static final int SIZE = 64;
    private static final int MAX_IMAGE_BYTES = 4 * 1024 * 1024;

    private CoverPalette() {
    }

    public static final class Palette {
        public final int[] colors;
        public final int baseColor;

        public Palette(int[] colors, int baseColor) {
            this.colors = colors;
            this.baseColor = baseColor;
        }
    }

    public static Palette fromFile(File file) {
        try {
            if (file == null || !file.isFile() || file.length() > MAX_IMAGE_BYTES) {
                return null;
            }
            return fromImage(Files.readAllBytes(file.toPath()));
        } catch (Exception e) {
            return null;
        }
    }

    public static Palette fromImage(byte[] data) {
        if (data == null || data.length == 0 || data.length > MAX_IMAGE_BYTES) {
            return null;
        }
        try {
            BufferedImage source = ImageIO.read(new ByteArrayInputStream(data));
            if (source == null || source.getWidth() <= 0 || source.getHeight() <= 0) {
                return null;
            }
            int side = Math.min(source.getWidth(), source.getHeight());
            BufferedImage square = source.getSubimage(
                    (source.getWidth() - side) / 2, (source.getHeight() - side) / 2, side, side);

            BufferedImage scaled = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = scaled.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(square, 0, 0, SIZE, SIZE, null);
            graphics.dispose();

            @SuppressWarnings("unchecked")
            Map<Integer, Bin>[] sectors = new Map[SECTORS];
            for (int i = 0; i < SECTORS; i++) {
                sectors[i] = new HashMap<>();
            }
            Map<Integer, Bin> all = new HashMap<>();

            double center = (SIZE - 1) / 2.0D;
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    int argb = scaled.getRGB(x, y);
                    int alpha = (argb >>> 24) & 0xFF;
                    if (alpha < 32) {
                        continue;
                    }
                    int r = (argb >>> 16) & 0xFF;
                    int g = (argb >>> 8) & 0xFF;
                    int b = argb & 0xFF;

                    float max = Math.max(r, Math.max(g, b)) / 255.0F;
                    float min = Math.min(r, Math.min(g, b)) / 255.0F;
                    float saturation = max <= 0.0F ? 0.0F : (max - min) / max;
                    double pixelWeight = 0.15D + saturation;

                    double dx = x - center;
                    double dy = center - y;
                    double angle = Math.atan2(dy, dx);
                    double turn = angle / (Math.PI * 2.0D);
                    if (turn < 0.0D) {
                        turn += 1.0D;
                    }
                    int sector = (int) (turn * SECTORS);
                    if (sector < 0 || sector >= SECTORS) {
                        sector = 0;
                    }

                    int key = ((r >> 4) << 8) | ((g >> 4) << 4) | (b >> 4);
                    sectors[sector].computeIfAbsent(key, k -> new Bin()).add(r, g, b, pixelWeight);
                    all.computeIfAbsent(key, k -> new Bin()).add(r, g, b, pixelWeight);
                }
            }

            if (all.isEmpty()) {
                return null;
            }

            int base = boost(dominant(all));
            int[] colors = new int[SECTORS];
            for (int i = 0; i < SECTORS; i++) {
                colors[i] = sectors[i].isEmpty() ? base : boost(dominant(sectors[i]));
            }
            return new Palette(colors, base);
        } catch (Exception e) {
            return null;
        }
    }

    private static int dominant(Map<Integer, Bin> bins) {
        Bin best = null;
        for (Bin bin : bins.values()) {
            if (best == null || bin.weight > best.weight) {
                best = bin;
            }
        }
        if (best == null || best.weight <= 0.0D) {
            return 0x808080;
        }
        return pack(best.red / best.weight, best.green / best.weight, best.blue / best.weight);
    }

    private static int boost(int color) {
        int r = (color >>> 16) & 0xFF;
        int g = (color >>> 8) & 0xFF;
        int b = color & 0xFF;
        float[] hsb = Color.RGBtoHSB(r, g, b, null);
        hsb[1] = Math.min(1.0F, hsb[1] * 1.4F + 0.05F);
        hsb[2] = Math.min(1.0F, hsb[2] * 1.05F + 0.02F);
        return Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]) & 0xFFFFFF;
    }

    private static int pack(double r, double g, double b) {
        int red = clamp((int) Math.round(r));
        int green = clamp((int) Math.round(g));
        int blue = clamp((int) Math.round(b));
        return (red << 16) | (green << 8) | blue;
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }

    public static int mix(int first, int second, float amount) {
        float inverse = 1.0F - amount;
        int r = Math.round(((first >>> 16) & 0xFF) * inverse + ((second >>> 16) & 0xFF) * amount);
        int g = Math.round(((first >>> 8) & 0xFF) * inverse + ((second >>> 8) & 0xFF) * amount);
        int b = Math.round((first & 0xFF) * inverse + (second & 0xFF) * amount);
        return (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    public static int darken(int color, float factor) {
        int r = Math.round(((color >>> 16) & 0xFF) * factor);
        int g = Math.round(((color >>> 8) & 0xFF) * factor);
        int b = Math.round((color & 0xFF) * factor);
        return (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    public static int colorAt(int[] palette, double position) {
        if (palette == null || palette.length == 0) {
            return 0xFFFFFF;
        }
        double wrapped = position - Math.floor(position);
        double scaled = wrapped * palette.length;
        int index = (int) scaled;
        float fraction = (float) (scaled - index);
        int first = palette[index % palette.length];
        int second = palette[(index + 1) % palette.length];
        return mix(first, second, fraction);
    }

    private static final class Bin {
        double weight;
        double red;
        double green;
        double blue;

        void add(int r, int g, int b, double amount) {
            weight += amount;
            red += r * amount;
            green += g * amount;
            blue += b * amount;
        }
    }
}
