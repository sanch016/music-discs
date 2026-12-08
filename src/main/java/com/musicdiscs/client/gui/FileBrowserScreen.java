package com.musicdiscs.client.gui;

import com.musicdiscs.util.AudioFileInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class FileBrowserScreen extends Screen {

    private static final int ROWS = 10;
    private static final int ROW_HEIGHT = 18;
    private static final int LIST_TOP = 50;

    private final RecordLatheScreen parent;
    private final List<File> entries = new ArrayList<>();
    private final boolean imagesOnly;
    private File directory;
    private int scroll;

    public FileBrowserScreen(RecordLatheScreen parent, File start, boolean imagesOnly) {
        super(Component.translatable(imagesOnly ? "musicdiscs.gui.choose_cover" : "musicdiscs.gui.choose_file"));
        this.parent = parent;
        this.imagesOnly = imagesOnly;
        this.directory = resolve(start);
    }

    private static File resolve(File start) {
        if (start != null && start.isDirectory()) {
            return start;
        }
        File music = new File(System.getProperty("user.home", "."), "Music");
        if (music.isDirectory()) {
            return music;
        }
        return new File(System.getProperty("user.home", "."));
    }

    @Override
    protected void init() {
        int y = height - 30;
        int x = width / 2 - 160;
        addRenderableWidget(Button.builder(Component.translatable("musicdiscs.gui.up"), button -> up())
                .bounds(x, y, 60, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("musicdiscs.gui.home"), button -> home())
                .bounds(x + 65, y, 60, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("musicdiscs.gui.music"), button -> music())
                .bounds(x + 130, y, 60, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("musicdiscs.gui.cancel"), button -> onClose())
                .bounds(x + 195, y, 60, 20).build());
        refresh();
    }

    private void refresh() {
        entries.clear();
        File[] files = directory.listFiles();
        if (files != null) {
            List<File> directories = new ArrayList<>();
            List<File> audio = new ArrayList<>();
            for (File file : files) {
                if (file.isHidden()) {
                    continue;
                }
                if (file.isDirectory()) {
                    directories.add(file);
                } else if (imagesOnly ? isImage(file) : !AudioFileInfo.formatOf(file).isEmpty()) {
                    audio.add(file);
                }
            }
            directories.sort(Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));
            audio.sort(Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));
            entries.addAll(directories);
            entries.addAll(audio);
        }
        scroll = 0;
    }

    private void up() {
        if (directory.getParentFile() != null) {
            directory = directory.getParentFile();
            refresh();
        }
    }

    private void home() {
        directory = new File(System.getProperty("user.home", "."));
        refresh();
    }

    private void music() {
        File music = new File(System.getProperty("user.home", "."), "Music");
        if (music.isDirectory()) {
            directory = music;
            refresh();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 14, 0xFFFFFF);
        graphics.drawString(font, trim(directory.getAbsolutePath(), width - 40), 20, 30, 0xAAAAAA, false);

        if (entries.isEmpty()) {
            graphics.drawCenteredString(font, Component.translatable(imagesOnly
                            ? "musicdiscs.gui.no_images" : "musicdiscs.gui.no_audio"),
                    width / 2, LIST_TOP + 40, 0x888888);
        }

        for (int row = 0; row < ROWS; row++) {
            int index = scroll + row;
            if (index >= entries.size()) {
                break;
            }
            File file = entries.get(index);
            int y = LIST_TOP + row * ROW_HEIGHT;
            boolean hover = mouseX >= 20 && mouseX <= width - 20 && mouseY >= y - 2 && mouseY < y + 15;
            graphics.fill(20, y - 2, width - 20, y + 15, hover ? 0x60FFFFFF : 0x30000000);
            String name = (file.isDirectory() ? "\u25B8 " : "  ") + file.getName();
            graphics.drawString(font, trim(name, width - 150), 26, y,
                    file.isDirectory() ? 0xFFD37F : 0xFFFFFF, false);
            if (!file.isDirectory()) {
                String size = sizeText(file.length());
                graphics.drawString(font, size, width - 26 - font.width(size), y, 0x888888, false);
            }
        }

        if (mouseX >= 20 && mouseX <= width - 20 && mouseY >= LIST_TOP - 2
                && mouseY < LIST_TOP + ROWS * ROW_HEIGHT) {
            int row = (mouseY - LIST_TOP + 2) / ROW_HEIGHT;
            int index = scroll + row;
            if (index >= 0 && index < entries.size()) {
                graphics.renderTooltip(font, List.of(
                        Component.literal(entries.get(index).getName()),
                        Component.literal(entries.get(index).getAbsolutePath())),
                        java.util.Optional.empty(), mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button != 0) {
            return false;
        }
        if (mouseX < 20 || mouseX > width - 20 || mouseY < LIST_TOP - 2
                || mouseY >= LIST_TOP + ROWS * ROW_HEIGHT) {
            return false;
        }
        int row = (int) ((mouseY - LIST_TOP + 2) / ROW_HEIGHT);
        int index = scroll + row;
        if (index < 0 || index >= entries.size()) {
            return false;
        }
        File file = entries.get(index);
        if (file.isDirectory()) {
            directory = file;
            refresh();
        } else {
            if (imagesOnly) {
                parent.onCoverChosen(file);
            } else {
                parent.onFileChosen(file);
            }
            Minecraft.getInstance().setScreen(parent);
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0.0D) {
            scroll -= (int) Math.signum(scrollY);
            scroll = Math.max(0, Math.min(scroll, Math.max(0, entries.size() - ROWS)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    private String trim(String text, int width) {
        return font.plainSubstrByWidth(text, width);
    }

    private String sizeText(long bytes) {
        if (bytes >= 1024L * 1024L) {
            return String.format("%.1f MB", bytes / 1024.0 / 1024.0);
        }
        return (bytes / 1024L) + " KB";
    }

    private boolean isImage(File file) {
        String name = file.getName().toLowerCase();
        return name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg")
                || name.endsWith(".bmp") || name.endsWith(".gif");
    }
}
