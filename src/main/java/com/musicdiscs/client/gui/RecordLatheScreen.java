package com.musicdiscs.client.gui;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.client.AudioAnalyzer;
import com.musicdiscs.client.ClientConfig;
import com.musicdiscs.client.CoverPalette;
import com.musicdiscs.client.UploadClient;
import com.musicdiscs.client.audio.AudioEngine;
import com.musicdiscs.item.ItemCustomDisc;
import com.musicdiscs.menu.RecordLatheMenu;
import com.musicdiscs.util.AudioFileInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.io.File;
import java.util.List;
import java.util.Optional;

public class RecordLatheScreen extends AbstractContainerScreen<RecordLatheMenu> {

    private static final ResourceLocation TEXTURE =
            MusicDiscs.id("textures/gui/record_lathe.png");

    private static final int DEFAULT_LABEL_COLOR = 0xE8D3A2;
    private static final int STATUS_INFO = 0xE8D8B8;
    private static final int STATUS_OK = 0x8FD98F;
    private static final int STATUS_ERROR = 0xE07A6A;

    private static final int PREVIEW_LEFT = 153;
    private static final int PREVIEW_TOP = 82;
    private static final int PREVIEW_CENTER_X = 171;
    private static final int PREVIEW_CENTER_Y = 100;
    private static final int PREVIEW_SIZE = 36;

    private static final int PROGRESS_LEFT = 10;
    private static final int PROGRESS_TOP = 129;
    private static final int PROGRESS_WIDTH = 128;
    private static final int PROGRESS_SEGMENTS = 16;

    private EditBox titleField;
    private EditBox artistField;
    private Button playButton;
    private Button cutButton;

    private File selectedFile;
    private AudioFileInfo analysis;
    private boolean analyzing;
    private int labelColor = DEFAULT_LABEL_COLOR;
    private String status = "";
    private int statusColor = STATUS_INFO;
    private String cachedTitle = "";
    private String cachedArtist = "";
    private boolean openingBrowser;

    private boolean manualPalette;
    private String coverName = "";
    private int[] palette;

    public RecordLatheScreen(RecordLatheMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 200;
        this.imageHeight = 240;
        this.inventoryLabelY = 10000;
        this.status = Component.translatable("musicdiscs.msg.ready").getString();
    }

    @Override
    protected void init() {
        if (titleField != null) {
            cachedTitle = titleField.getValue();
        }
        if (artistField != null) {
            cachedArtist = artistField.getValue();
        }
        super.init();
        int left = leftPos;
        int top = topPos;

        titleField = new EditBox(font, left + 8, top + 21, 150, 14, Component.empty());
        titleField.setBordered(false);
        titleField.setMaxLength(64);
        titleField.setTextColor(0xEAD9B0);
        titleField.setHint(Component.translatable("musicdiscs.gui.title_hint"));
        titleField.setValue(cachedTitle);
        addRenderableWidget(titleField);

        artistField = new EditBox(font, left + 8, top + 39, 150, 14, Component.empty());
        artistField.setBordered(false);
        artistField.setMaxLength(64);
        artistField.setTextColor(0xEAD9B0);
        artistField.setHint(Component.translatable("musicdiscs.gui.artist_hint"));
        artistField.setValue(cachedArtist);
        addRenderableWidget(artistField);

        addRenderableWidget(new LatheButton(left + 8, top + 57, 88, 18,
                Component.translatable("musicdiscs.gui.choose_file_button"), button -> chooseFile(), false));
        playButton = addRenderableWidget(new LatheButton(left + 100, top + 57, 46, 18,
                Component.translatable("musicdiscs.gui.play"), button -> togglePreview(), false));
        addRenderableWidget(new LatheButton(left + 150, top + 57, 44, 18,
                Component.translatable("musicdiscs.gui.cover"), button -> openCoverBrowser(), false));
        cutButton = addRenderableWidget(new LatheButton(left + 8, top + 144, 120, 18,
                Component.translatable("musicdiscs.gui.cut"), button -> cutDisc(), true));
        addRenderableWidget(new LatheButton(left + 136, top + 144, 56, 18,
                Component.translatable("musicdiscs.gui.close"), button -> onClose(), false));
        openingBrowser = false;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        cachedTitle = titleField.getValue();
        cachedArtist = artistField.getValue();

        String event = UploadClient.takeEvent();
        if (event != null) {
            boolean created = "musicdiscs.msg.disc_created".equals(event);
            setStatus(event, created ? STATUS_OK : STATUS_ERROR);
            if (created) {
                analysis = null;
                selectedFile = null;
                palette = null;
                manualPalette = false;
                coverName = "";
                labelColor = DEFAULT_LABEL_COLOR;
            }
        }
        playButton.setMessage(Component.translatable(AudioEngine.isPreviewing()
                ? "musicdiscs.gui.stop" : "musicdiscs.gui.play"));
        cutButton.active = analysis != null && !analyzing && !UploadClient.isSending();
        playButton.active = selectedFile != null && analysis != null;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        drawRingPreview(graphics);
        drawPaletteStrip(graphics);

        if (isHovering(mouseX, mouseY, PREVIEW_LEFT - 2, PREVIEW_TOP - 2, PREVIEW_SIZE + 4, PREVIEW_SIZE + 4)) {
            graphics.renderTooltip(font, List.of(
                    Component.translatable("musicdiscs.gui.cover"),
                    Component.literal(coverName.isEmpty()
                            ? Component.translatable("musicdiscs.gui.no_cover").getString() : coverName)),
                    Optional.empty(), mouseX, mouseY);
        } else if (isHovering(mouseX, mouseY, 170, 18, 20, 20)) {
            graphics.renderTooltip(font, List.of(Component.translatable("musicdiscs.gui.input_slot")),
                    Optional.empty(), mouseX, mouseY);
        } else if (isHovering(mouseX, mouseY, 170, 38, 20, 20)) {
            graphics.renderTooltip(font, List.of(Component.translatable("musicdiscs.gui.output_slot")),
                    Optional.empty(), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, 200, 240);
        drawUploadProgress(graphics);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, Component.translatable("musicdiscs.gui.lathe_title"),
                10, 7, 0xE8C27A, true);

        graphics.drawString(font, Component.translatable("musicdiscs.gui.file"),
                10, 81, 0x9A7A4A, false);
        String fileName = selectedFile == null
                ? Component.translatable("musicdiscs.gui.no_file").getString() : selectedFile.getName();
        graphics.drawString(font, font.plainSubstrByWidth(fileName, 128), 10, 92, 0xEAD9B0, false);

        if (!analyzing && analysis != null) {
            graphics.drawString(font, formatDuration(analysis.durationMs) + "  \u2022  " + sizeText(analysis.size),
                    10, 103, 0x9FD79F, false);
        }
        graphics.drawString(font, font.plainSubstrByWidth(status, 128), 10, 114, statusColor, false);
        graphics.drawCenteredString(font, Component.translatable("musicdiscs.gui.palette"),
                171, 122, 0x9A7A4A);
    }

    private void drawUploadProgress(GuiGraphics graphics) {
        if (!UploadClient.isSending()) {
            return;
        }
        float progress = UploadClient.progress();
        for (int i = 0; i < PROGRESS_SEGMENTS; i++) {
            if (progress * PROGRESS_SEGMENTS <= i) {
                break;
            }
            int x = leftPos + PROGRESS_LEFT + i * (PROGRESS_WIDTH / PROGRESS_SEGMENTS);
            graphics.fill(x, topPos + PROGRESS_TOP, x + 7, topPos + PROGRESS_TOP + 5, 0xFFC7944E);
            graphics.fill(x, topPos + PROGRESS_TOP, x + 7, topPos + PROGRESS_TOP + 1, 0xFFE4B971);
            graphics.fill(x, topPos + PROGRESS_TOP + 4, x + 7, topPos + PROGRESS_TOP + 5, 0xFF8A5C28);
        }
    }

    private void drawRingPreview(GuiGraphics graphics) {
        int cx = leftPos + PREVIEW_CENTER_X;
        int cy = topPos + PREVIEW_CENTER_Y;
        fillCircle(graphics, cx, cy, 15, 0xFF171717);
        fillCircle(graphics, cx, cy, 9, 0xFF151515);
        for (int y = -8; y <= 8; y++) {
            for (int x = -8; x <= 8; x++) {
                if (x * x + y * y > 64) {
                    continue;
                }
                int color = labelColor;
                if (palette != null && palette.length >= 16) {
                    double angle = Math.atan2(-y, x);
                    if (angle < 0.0D) {
                        angle += Math.PI * 2.0D;
                    }
                    double position = (angle / (Math.PI * 2.0D) + 0.5D / 8.0D) % 1.0D;
                    color = CoverPalette.colorAt(palette, position);
                }
                graphics.fill(cx + x, cy + y, cx + x + 1, cy + y + 1, 0xFF000000 | color);
            }
        }
        fillCircle(graphics, cx, cy, 2, 0xFF050505);
    }

    private void fillCircle(GuiGraphics graphics, int cx, int cy, int radius, int color) {
        for (int y = -radius; y <= radius; y++) {
            int half = (int) Math.sqrt(radius * radius - y * y);
            graphics.fill(cx - half, cy + y, cx + half + 1, cy + y + 1, color);
        }
    }

    private void drawPaletteStrip(GuiGraphics graphics) {
        int x = leftPos + 151;
        int y = topPos + 131;
        if (palette != null && palette.length > 0) {
            for (int i = 0; i < 8; i++) {
                int color = CoverPalette.colorAt(palette, (i + 0.5D) / 8.0D) & 0xFFFFFF;
                graphics.fill(x + i * 5, y, x + i * 5 + 5, y + 6, 0xFF000000 | color);
            }
        } else {
            graphics.fill(x + 18, y + 2, x + 38, y + 4, 0xFF4A3A28);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isHovering((int) mouseX, (int) mouseY, PREVIEW_LEFT - 2, PREVIEW_TOP - 2,
                PREVIEW_SIZE + 4, PREVIEW_SIZE + 4)) {
            openCoverBrowser();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private boolean isHovering(int mouseX, int mouseY, int x, int y, int width, int height) {
        int absoluteX = leftPos + x;
        int absoluteY = topPos + y;
        return mouseX >= absoluteX && mouseX < absoluteX + width
                && mouseY >= absoluteY && mouseY < absoluteY + height;
    }

    private void chooseFile() {
        if (UploadClient.isSending()) {
            return;
        }
        openingBrowser = true;
        Minecraft.getInstance().setScreen(new FileBrowserScreen(this,
                selectedFile != null ? selectedFile.getParentFile() : defaultDirectory(), false));
    }

    private void openCoverBrowser() {
        if (UploadClient.isSending()) {
            return;
        }
        openingBrowser = true;
        Minecraft.getInstance().setScreen(new FileBrowserScreen(this, coverDirectory(), true));
    }

    private void togglePreview() {
        if (AudioEngine.isPreviewing()) {
            AudioEngine.stopPreview();
            setStatus("musicdiscs.msg.ready", STATUS_INFO);
        } else if (selectedFile != null && analysis != null) {
            AudioEngine.playPreview(selectedFile, analysis.format);
            setStatus("musicdiscs.msg.preview", STATUS_INFO);
        }
    }

    private void cutDisc() {
        if (UploadClient.isSending() || analysis == null || selectedFile == null) {
            setStatus("musicdiscs.msg.choose_file", STATUS_ERROR);
            return;
        }
        if (analysis.size > ClientConfig.maxFileBytes()) {
            setStatus("musicdiscs.msg.too_big", STATUS_ERROR);
            return;
        }
        if (analysis.durationMs > ClientConfig.maxDurationMs()) {
            setStatus("musicdiscs.msg.too_long", STATUS_ERROR);
            return;
        }
        if (!menu.hasBlankDisc()) {
            setStatus("musicdiscs.msg.no_blank", STATUS_ERROR);
            return;
        }
        if (!menu.isOutputEmpty()) {
            setStatus("musicdiscs.msg.output_busy", STATUS_ERROR);
            return;
        }
        if (menu.getTile() == null) {
            setStatus("musicdiscs.msg.no_lathe", STATUS_ERROR);
            return;
        }
        String title = titleField.getValue().trim();
        if (title.isEmpty()) {
            title = analysis.title.isEmpty() ? "Untitled" : analysis.title;
        }
        AudioEngine.stopPreview();
        UploadClient.start(menu.getTile().getBlockPos(), selectedFile, analysis.hash, analysis.format,
                analysis.size, analysis.durationMs, title, artistField.getValue().trim(), labelColor, palette);
        setStatus("musicdiscs.msg.uploading", STATUS_INFO);
    }

    @Override
    public void onClose() {
        if (openingBrowser) {
            openingBrowser = false;
            return;
        }
        AudioEngine.stopPreview();
        UploadClient.abort();
        super.onClose();
    }

    public void onFileChosen(File file) {
        if (file == null || !file.isFile()) {
            return;
        }
        selectedFile = file;
        analysis = null;
        analyzing = true;
        setStatus("musicdiscs.msg.analyzing", STATUS_INFO);
        AudioAnalyzer.analyze(file, info -> {
            if (Minecraft.getInstance().screen != this) {
                return;
            }
            analyzing = false;
            if (!info.ok) {
                setStatus(info.error, STATUS_ERROR);
                return;
            }
            analysis = info;
            if (!manualPalette) {
                if (info.palette != null && info.palette.length > 0) {
                    palette = info.palette;
                    labelColor = info.paletteBase & 0xFFFFFF;
                    coverName = Component.translatable("musicdiscs.msg.cover_tag").getString();
                } else {
                    palette = null;
                    labelColor = DEFAULT_LABEL_COLOR;
                    coverName = "";
                }
            }
            if (titleField.getValue().trim().isEmpty() && !info.title.isEmpty()) {
                titleField.setValue(info.title);
                cachedTitle = info.title;
            }
            if (artistField.getValue().trim().isEmpty() && !info.artist.isEmpty()) {
                artistField.setValue(info.artist);
                cachedArtist = info.artist;
            }
            setStatus("musicdiscs.msg.ready", STATUS_INFO);
        });
    }

    public void onCoverChosen(File file) {
        if (file == null || !file.isFile()) {
            return;
        }
        setStatus("musicdiscs.msg.analyzing_cover", STATUS_INFO);
        Thread thread = new Thread(() -> {
            final CoverPalette.Palette chosen = CoverPalette.fromFile(file);
            Minecraft.getInstance().execute(() -> {
                if (Minecraft.getInstance().screen != this) {
                    return;
                }
                if (chosen == null) {
                    setStatus("musicdiscs.msg.cover_error", STATUS_ERROR);
                    return;
                }
                palette = chosen.colors;
                labelColor = chosen.baseColor & 0xFFFFFF;
                manualPalette = true;
                coverName = file.getName();
                setStatus("musicdiscs.msg.cover_ready", STATUS_OK);
            });
        }, "musicdiscs-cover");
        thread.setDaemon(true);
        thread.start();
    }

    private void setStatus(String key, int color) {
        status = Component.translatable(key).getString();
        statusColor = color;
    }

    private File defaultDirectory() {
        File music = new File(System.getProperty("user.home", "."), "Music");
        return music.isDirectory() ? music : new File(System.getProperty("user.home", "."));
    }

    private File coverDirectory() {
        File pictures = new File(System.getProperty("user.home", "."), "Pictures");
        return pictures.isDirectory() ? pictures : new File(System.getProperty("user.home", "."));
    }

    private String formatDuration(long milliseconds) {
        long seconds = milliseconds / 1000L;
        return String.format("%d:%02d", seconds / 60L, seconds % 60L);
    }

    private String sizeText(long bytes) {
        if (bytes >= 1024L * 1024L) {
            return String.format("%.1f MB", bytes / 1024.0 / 1024.0);
        }
        return (bytes / 1024L) + " KB";
    }

    private static class LatheButton extends Button {

        private final boolean primary;

        LatheButton(int x, int y, int width, int height, Component message, OnPress onPress, boolean primary) {
            super(x, y, width, height, message, onPress, Button.DEFAULT_NARRATION);
            this.primary = primary;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            boolean hovered = isHoveredOrFocused() && active;
            int outline;
            int body;
            int highlight;
            int shadow;
            int textColor;

            if (!active) {
                outline = 0xFF1C150F;
                body = 0xFF352C23;
                highlight = 0xFF443A2E;
                shadow = 0xFF241D16;
                textColor = 0xFF7B7062;
            } else if (primary) {
                outline = hovered ? 0xFFFFE0A0 : 0xFF5D3D17;
                body = hovered ? 0xFFD2A154 : 0xFFB8843F;
                highlight = hovered ? 0xFFF3D397 : 0xFFE0B96E;
                shadow = hovered ? 0xFF8E5E26 : 0xFF7C4F1F;
                textColor = 0xFF2A1A0A;
            } else {
                outline = hovered ? 0xFFD9A85E : 0xFF241810;
                body = hovered ? 0xFF5E432B : 0xFF49331F;
                highlight = hovered ? 0xFF84613E : 0xFF62472C;
                shadow = hovered ? 0xFF3A2817 : 0xFF2F2013;
                textColor = hovered ? 0xFFFFE9BE : 0xFFE4D0A8;
            }

            int x = getX();
            int y = getY();
            int width = getWidth();
            int height = getHeight();
            graphics.fill(x, y, x + width, y + height, outline);
            graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, body);
            graphics.fill(x + 1, y + 1, x + width - 1, y + 2, highlight);
            graphics.fill(x + 1, y + 1, x + 2, y + height - 1, highlight);
            graphics.fill(x + 1, y + height - 2, x + width - 1, y + height - 1, shadow);
            graphics.fill(x + width - 2, y + 1, x + width - 1, y + height - 1, shadow);
            graphics.drawCenteredString(Minecraft.getInstance().font, getMessage(),
                    x + width / 2, y + (height - 8) / 2, textColor);
        }
    }
}

