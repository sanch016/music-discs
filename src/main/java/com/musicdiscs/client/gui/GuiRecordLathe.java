package com.musicdiscs.client.gui;

import com.musicdiscs.client.AudioAnalyzer;
import com.musicdiscs.client.ClientConfig;
import com.musicdiscs.client.CoverPalette;
import com.musicdiscs.client.UploadClient;
import com.musicdiscs.client.audio.AudioEngine;
import com.musicdiscs.inventory.ContainerRecordLathe;
import com.musicdiscs.tile.TileEntityRecordLathe;
import com.musicdiscs.util.AudioFileInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;

@SideOnly(Side.CLIENT)
public class GuiRecordLathe extends GuiContainer {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation("musicdiscs", "textures/gui/record_lathe.png");

    /**
     * Used when a track has no embedded cover and the player has not picked
     * one explicitly. The old colour swatches are gone, so this warm cream is
     * the single fallback label colour.
     */
    private static final int DEFAULT_LABEL_COLOR = 0xE8D3A2;

    private static final int STATUS_INFO = 0xE8D8B8;
    private static final int STATUS_OK = 0x8FD98F;
    private static final int STATUS_ERROR = 0xE07A6A;

    private static final int PREVIEW_LEFT = 153;
    private static final int PREVIEW_TOP = 82;
    private static final int PREVIEW_SIZE = 36;
    private static final int PREVIEW_CENTER_X = 171;
    private static final int PREVIEW_CENTER_Y = 100;
    private static final int PREVIEW_OUTER = 15;
    private static final int RING_SEGMENTS = 48;

    private static final int PROGRESS_LEFT = 10;
    private static final int PROGRESS_TOP = 129;
    private static final int PROGRESS_WIDTH = 128;
    private static final int PROGRESS_SEGMENTS = 16;

    private final ContainerRecordLathe container;
    private GuiTextField titleField;
    private GuiTextField artistField;
    private GuiButton cutButton;
    private GuiButton playButton;

    private File selectedFile;
    private AudioFileInfo analysis;
    private boolean analyzing;
    private int labelColor = DEFAULT_LABEL_COLOR;
    private String status;
    private int statusColor = STATUS_INFO;
    private String cachedTitle = "";
    private String cachedArtist = "";
    private boolean openingBrowser;

    private boolean manualPalette;
    private String coverName = "";
    private int[] palette;

    public GuiRecordLathe(InventoryPlayer playerInventory, TileEntityRecordLathe tile) {
        super(new ContainerRecordLathe(playerInventory, tile));
        this.container = (ContainerRecordLathe) this.inventorySlots;
        this.xSize = 200;
        this.ySize = 240;
        this.status = I18n.format("musicdiscs.msg.ready");
    }

    @Override
    public void initGui() {
        if (titleField != null) {
            cachedTitle = titleField.getText();
        }
        if (artistField != null) {
            cachedArtist = artistField.getText();
        }
        super.initGui();
        int left = guiLeft;
        int top = guiTop;

        titleField = createField(0, left + 8, top + 21, 150, 14);
        titleField.setText(cachedTitle);
        artistField = createField(1, left + 8, top + 39, 150, 14);
        artistField.setText(cachedArtist);

        buttonList.add(new LatheButton(1, left + 8, top + 57, 88, 18,
                I18n.format("musicdiscs.gui.choose_file_button"), false));
        playButton = new LatheButton(2, left + 100, top + 57, 46, 18,
                I18n.format("musicdiscs.gui.play"), false);
        buttonList.add(playButton);
        buttonList.add(new LatheButton(3, left + 150, top + 57, 44, 18,
                I18n.format("musicdiscs.gui.cover"), false));
        cutButton = new LatheButton(4, left + 8, top + 144, 120, 18,
                I18n.format("musicdiscs.gui.cut"), true);
        buttonList.add(cutButton);
        buttonList.add(new LatheButton(5, left + 136, top + 144, 56, 18,
                I18n.format("musicdiscs.gui.close"), false));
        openingBrowser = false;
    }

    private GuiTextField createField(int id, int x, int y, int width, int height) {
        GuiTextField field = new GuiTextField(id, fontRenderer, x, y, width, height);
        field.setMaxStringLength(64);
        field.setEnableBackgroundDrawing(false);
        field.setTextColor(0xEAD9B0);
        field.setDisabledTextColour(0x776B5A);
        return field;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        titleField.drawTextBox();
        artistField.drawTextBox();
        drawPlaceholder(titleField, I18n.format("musicdiscs.gui.title_hint"), guiLeft + 12, guiTop + 24);
        drawPlaceholder(artistField, I18n.format("musicdiscs.gui.artist_hint"), guiLeft + 12, guiTop + 42);
        drawRingPreview();
        drawPaletteStrip();

        if (isHoveringPreview(mouseX, mouseY)) {
            drawHoveringText(Arrays.asList(I18n.format("musicdiscs.gui.cover"),
                    coverName.isEmpty() ? I18n.format("musicdiscs.gui.no_cover") : coverName), mouseX, mouseY);
        } else if (isHovering(mouseX, mouseY, 170, 18, 20, 20)) {
            drawHoveringText(Arrays.asList(I18n.format("musicdiscs.gui.input_slot")), mouseX, mouseY);
        } else if (isHovering(mouseX, mouseY, 170, 38, 20, 20)) {
            drawHoveringText(Arrays.asList(I18n.format("musicdiscs.gui.output_slot")), mouseX, mouseY);
        }
    }

    private void drawPlaceholder(GuiTextField field, String text, int x, int y) {
        if (field.getText().isEmpty()) {
            fontRenderer.drawString(text, x, y, 0x706A5E);
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableTexture2D();
        mc.getTextureManager().bindTexture(TEXTURE);
        drawGuiTexture();
        drawUploadProgress();
    }

    /**
     * Gui.drawTexturedModalRect assumes a 256x256 texture. This screen is
     * 200x240, so the quad needs UVs based on its real dimensions instead.
     */
    private void drawGuiTexture() {
        float u = 1.0F / (float) xSize;
        float v = 1.0F / (float) ySize;
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(guiLeft, guiTop + ySize, zLevel).tex(0.0D, v * ySize).endVertex();
        buffer.pos(guiLeft + xSize, guiTop + ySize, zLevel).tex(u * xSize, v * ySize).endVertex();
        buffer.pos(guiLeft + xSize, guiTop, zLevel).tex(u * xSize, 0.0D).endVertex();
        buffer.pos(guiLeft, guiTop, zLevel).tex(0.0D, 0.0D).endVertex();
        tessellator.draw();
    }

    private void drawUploadProgress() {
        if (!UploadClient.isSending()) {
            return;
        }
        float progress = UploadClient.progress();
        for (int i = 0; i < PROGRESS_SEGMENTS; i++) {
            if (progress * PROGRESS_SEGMENTS <= i) {
                break;
            }
            int x = guiLeft + PROGRESS_LEFT + i * (PROGRESS_WIDTH / PROGRESS_SEGMENTS);
            drawRect(x, guiTop + PROGRESS_TOP, x + 7, guiTop + PROGRESS_TOP + 5, 0xFFC7944E);
            drawRect(x, guiTop + PROGRESS_TOP, x + 7, guiTop + PROGRESS_TOP + 1, 0xFFE4B971);
            drawRect(x, guiTop + PROGRESS_TOP + 4, x + 7, guiTop + PROGRESS_TOP + 5, 0xFF8A5C28);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRenderer.drawStringWithShadow(I18n.format("musicdiscs.gui.lathe_title"), 10, 7, 0xE8C27A);

        fontRenderer.drawString(I18n.format("musicdiscs.gui.file"), 10, 81, 0x9A7A4A);
        String fileName = selectedFile == null ? I18n.format("musicdiscs.gui.no_file") : selectedFile.getName();
        fontRenderer.drawString(fontRenderer.trimStringToWidth(fileName, 128), 10, 92, 0xEAD9B0);

        if (!analyzing && analysis != null) {
            fontRenderer.drawString(formatDuration(analysis.durationMs) + "  \u2022  " + sizeText(analysis.size),
                    10, 103, 0x9FD79F);
        }

        fontRenderer.drawString(fontRenderer.trimStringToWidth(status, 128), 10, 114, statusColor);

        drawCenteredString(fontRenderer, I18n.format("musicdiscs.gui.palette"), 171, 122, 0x9A7A4A);
    }

    private void drawRingPreview() {
        int centerX = guiLeft + PREVIEW_CENTER_X;
        int centerY = guiTop + PREVIEW_CENTER_Y;

        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GlStateManager.disableCull();

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();

        // Vinyl body.
        drawCircle(tessellator, buffer, centerX, centerY, PREVIEW_OUTER, 0x171717, 0x2C2C2C);
        // Dark rim around the label.
        drawCircle(tessellator, buffer, centerX, centerY, 8.8D, 0x151515, 0x151515);
        // Multi-colour label from the album palette.
        buffer.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < 8; i++) {
            double a0 = Math.PI * 2.0D * i / 8.0D;
            double a1 = Math.PI * 2.0D * (i + 1) / 8.0D;
            int color = palette != null && palette.length >= 16
                    ? CoverPalette.colorAt(palette, (i + 0.5D) / 8.0D)
                    : labelColor;
            addColorVertex(buffer, centerX, centerY, color);
            addColorVertex(buffer, centerX + Math.cos(a0) * 8.0D, centerY - Math.sin(a0) * 8.0D, color);
            addColorVertex(buffer, centerX + Math.cos(a1) * 8.0D, centerY - Math.sin(a1) * 8.0D, color);
        }
        tessellator.draw();
        // Centre hole.
        drawCircle(tessellator, buffer, centerX, centerY, 2.6D, 0x050505, 0x050505);

        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.enableDepth();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void drawPaletteStrip() {
        int x = guiLeft + 151;
        int y = guiTop + 131;
        if (palette != null && palette.length > 0) {
            for (int i = 0; i < 8; i++) {
                int color = CoverPalette.colorAt(palette, (i + 0.5D) / 8.0D) & 0xFFFFFF;
                drawRect(x + i * 5, y, x + i * 5 + 4, y + 6, 0xFF000000 | color);
            }
        } else {
            drawRect(x + 18, y + 2, x + 38, y + 4, 0xFF4A3A28);
        }
    }

    private void drawCircle(Tessellator tessellator, BufferBuilder buffer, double centerX, double centerY,
                            double radius, int centreColor, int edgeColor) {
        buffer.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
        addColorVertex(buffer, centerX, centerY, centreColor);
        for (int i = 0; i <= RING_SEGMENTS; i++) {
            double angle = Math.PI * 2.0D * i / RING_SEGMENTS;
            addColorVertex(buffer, centerX + Math.cos(angle) * radius, centerY - Math.sin(angle) * radius, edgeColor);
        }
        tessellator.draw();
    }

    private void addColorVertex(BufferBuilder buffer, double x, double y, int color) {
        buffer.pos(x, y, 0.0D)
                .color((color >>> 16) & 0xFF, (color >>> 8) & 0xFF, color & 0xFF, 255)
                .endVertex();
    }

    private boolean isHoveringPreview(int mouseX, int mouseY) {
        return isHovering(mouseX, mouseY, PREVIEW_LEFT - 2, PREVIEW_TOP - 2,
                PREVIEW_SIZE + 4, PREVIEW_SIZE + 4);
    }

    private boolean isHovering(int mouseX, int mouseY, int x, int y, int width, int height) {
        int left = guiLeft + x;
        int top = guiTop + y;
        return mouseX >= left && mouseX < left + width && mouseY >= top && mouseY < top + height;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        titleField.updateCursorCounter();
        artistField.updateCursorCounter();
        cachedTitle = titleField.getText();
        cachedArtist = artistField.getText();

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
        if (playButton != null) {
            playButton.displayString = I18n.format(AudioEngine.isPreviewing()
                    ? "musicdiscs.gui.stop" : "musicdiscs.gui.play");
        }
        if (cutButton != null) {
            cutButton.enabled = analysis != null && !analyzing && !UploadClient.isSending();
        }
        for (GuiButton button : buttonList) {
            if (button.id == 1) {
                button.enabled = !UploadClient.isSending();
            } else if (button.id == 2) {
                button.enabled = selectedFile != null && analysis != null;
            } else if (button.id == 3) {
                button.enabled = !UploadClient.isSending();
            }
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (titleField.mouseClicked(mouseX, mouseY, mouseButton)) {
            artistField.setFocused(false);
            return;
        }
        if (artistField.mouseClicked(mouseX, mouseY, mouseButton)) {
            titleField.setFocused(false);
            return;
        }
        titleField.setFocused(false);
        artistField.setFocused(false);

        if (isHoveringPreview(mouseX, mouseY)) {
            openCoverBrowser();
            return;
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == 15) {
            boolean titleFocused = titleField.isFocused();
            titleField.setFocused(!titleFocused);
            artistField.setFocused(titleFocused);
            return;
        }
        if (titleField.isFocused() && titleField.textboxKeyTyped(typedChar, keyCode)) {
            return;
        }
        if (artistField.isFocused() && artistField.textboxKeyTyped(typedChar, keyCode)) {
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        switch (button.id) {
            case 1:
                if (UploadClient.isSending()) {
                    return;
                }
                openingBrowser = true;
                mc.displayGuiScreen(new GuiFileBrowser(this, selectedFile != null
                        ? selectedFile.getParentFile() : defaultDirectory(), false));
                break;
            case 2:
                if (AudioEngine.isPreviewing()) {
                    AudioEngine.stopPreview();
                    setStatus("musicdiscs.msg.ready", STATUS_INFO);
                } else if (selectedFile != null && analysis != null) {
                    AudioEngine.playPreview(selectedFile, analysis.format);
                    setStatus("musicdiscs.msg.preview", STATUS_INFO);
                }
                break;
            case 3:
                openCoverBrowser();
                break;
            case 4:
                cutDisc();
                break;
            case 5:
                mc.displayGuiScreen(null);
                break;
            default:
                break;
        }
    }

    private void openCoverBrowser() {
        if (UploadClient.isSending()) {
            return;
        }
        openingBrowser = true;
        mc.displayGuiScreen(new GuiFileBrowser(this, coverDirectory(), true));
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
        if (!container.hasBlankDisc()) {
            setStatus("musicdiscs.msg.no_blank", STATUS_ERROR);
            return;
        }
        if (!container.isOutputEmpty()) {
            setStatus("musicdiscs.msg.output_busy", STATUS_ERROR);
            return;
        }
        String title = titleField.getText().trim();
        if (title.isEmpty()) {
            title = analysis.title.isEmpty() ? "Untitled" : analysis.title;
        }
        AudioEngine.stopPreview();
        UploadClient.start(container.getTile().getPos(), selectedFile, analysis.hash, analysis.format,
                analysis.size, analysis.durationMs, title, artistField.getText().trim(), labelColor,
                palette);
        setStatus("musicdiscs.msg.uploading", STATUS_INFO);
    }

    @Override
    public void onGuiClosed() {
        if (openingBrowser) {
            openingBrowser = false;
            return;
        }
        AudioEngine.stopPreview();
        UploadClient.abort();
        super.onGuiClosed();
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
            if (mc.currentScreen != this) {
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
                    coverName = I18n.format("musicdiscs.msg.cover_tag");
                } else {
                    palette = null;
                    labelColor = DEFAULT_LABEL_COLOR;
                    coverName = "";
                }
            }
            if (titleField.getText().trim().isEmpty() && !info.title.isEmpty()) {
                titleField.setText(info.title);
                cachedTitle = info.title;
            }
            if (artistField.getText().trim().isEmpty() && !info.artist.isEmpty()) {
                artistField.setText(info.artist);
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
            Minecraft.getMinecraft().addScheduledTask(() -> {
                if (mc.currentScreen != this) {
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
        status = I18n.format(key);
        statusColor = color;
    }

    public File getSelectedFile() {
        return selectedFile;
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

    /**
     * Flat Minecraft-style button with a wooden body and a brass primary
     * variant, so the screen keeps the same material language as the blocks.
     */
    private static class LatheButton extends GuiButton {

        private final boolean primary;

        LatheButton(int id, int x, int y, int width, int height, String text, boolean primary) {
            super(id, x, y, width, height, text);
            this.primary = primary;
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
            if (!visible) {
                return;
            }
            hovered = enabled && mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;

            int outline;
            int body;
            int highlight;
            int shadow;
            int textColor;

            if (!enabled) {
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

            drawRect(x, y, x + width, y + height, outline);
            drawRect(x + 1, y + 1, x + width - 1, y + height - 1, body);
            drawRect(x + 1, y + 1, x + width - 1, y + 2, highlight);
            drawRect(x + 1, y + 1, x + 2, y + height - 1, highlight);
            drawRect(x + 1, y + height - 2, x + width - 1, y + height - 1, shadow);
            drawRect(x + width - 2, y + 1, x + width - 1, y + height - 1, shadow);

            int textX = x + (width - mc.fontRenderer.getStringWidth(displayString)) / 2;
            int textY = y + (height - 8) / 2;
            mc.fontRenderer.drawString(displayString, textX, textY, textColor);
        }
    }
}
