package com.musicdiscs.client.gui;

import com.musicdiscs.util.AudioFileInfo;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Mouse;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@SideOnly(Side.CLIENT)
public class GuiFileBrowser extends GuiScreen {

    private static final int ROWS = 10;
    private static final int ROW_HEIGHT = 18;
    private static final int LIST_TOP = 50;

    private final GuiRecordLathe parent;
    private final List<File> entries = new ArrayList<>();
    private final boolean imagesOnly;
    private File directory;
    private int scroll;

    public GuiFileBrowser(GuiRecordLathe parent, File start) {
        this(parent, start, false);
    }

    public GuiFileBrowser(GuiRecordLathe parent, File start, boolean imagesOnly) {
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
    public void initGui() {
        buttonList.clear();
        int y = height - 30;
        int x = width / 2 - 160;
        buttonList.add(new GuiButton(1, x, y, 60, 20, I18n.format("musicdiscs.gui.up")));
        buttonList.add(new GuiButton(2, x + 65, y, 60, 20, I18n.format("musicdiscs.gui.home")));
        buttonList.add(new GuiButton(3, x + 130, y, 60, 20, I18n.format("musicdiscs.gui.music")));
        buttonList.add(new GuiButton(4, x + 195, y, 60, 20, I18n.format("musicdiscs.gui.cancel")));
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

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRenderer, I18n.format(imagesOnly
                        ? "musicdiscs.gui.choose_cover" : "musicdiscs.gui.choose_file"),
                width / 2, 14, 0xFFFFFF);
        fontRenderer.drawString(trim(directory.getAbsolutePath(), width - 40), 20, 30, 0xAAAAAA);

        if (entries.isEmpty()) {
            drawCenteredString(fontRenderer, I18n.format(imagesOnly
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
            drawRect(20, y - 2, width - 20, y + 15, hover ? 0x60FFFFFF : 0x30000000);
            String name = (file.isDirectory() ? "\u25B8 " : "  ") + file.getName();
            fontRenderer.drawString(trim(name, width - 150), 26, y, file.isDirectory() ? 0xFFD37F : 0xFFFFFF);
            if (!file.isDirectory()) {
                String size = sizeText(file.length());
                fontRenderer.drawString(size, width - 26 - fontRenderer.getStringWidth(size), y, 0x888888);
            }
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
        if (mouseX >= 20 && mouseX <= width - 20 && mouseY >= LIST_TOP - 2 && mouseY < LIST_TOP + ROWS * ROW_HEIGHT) {
            int row = (mouseY - LIST_TOP + 2) / ROW_HEIGHT;
            int index = scroll + row;
            if (index >= 0 && index < entries.size()) {
                List<String> tooltip = new ArrayList<>();
                tooltip.add(entries.get(index).getName());
                tooltip.add(entries.get(index).getAbsolutePath());
                drawHoveringText(tooltip, mouseX, mouseY);
            }
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        switch (button.id) {
            case 1:
                if (directory.getParentFile() != null) {
                    directory = directory.getParentFile();
                    refresh();
                }
                break;
            case 2:
                directory = new File(System.getProperty("user.home", "."));
                refresh();
                break;
            case 3:
                File music = new File(System.getProperty("user.home", "."), "Music");
                if (music.isDirectory()) {
                    directory = music;
                    refresh();
                }
                break;
            case 4:
                mc.displayGuiScreen(parent);
                break;
            default:
                break;
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton != 0) {
            return;
        }
        if (mouseX < 20 || mouseX > width - 20 || mouseY < LIST_TOP - 2 || mouseY >= LIST_TOP + ROWS * ROW_HEIGHT) {
            return;
        }
        int row = (mouseY - LIST_TOP + 2) / ROW_HEIGHT;
        int index = scroll + row;
        if (index < 0 || index >= entries.size()) {
            return;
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
            mc.displayGuiScreen(parent);
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            scroll -= Integer.signum(wheel);
            scroll = Math.max(0, Math.min(scroll, Math.max(0, entries.size() - ROWS)));
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == 1) {
            mc.displayGuiScreen(parent);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    private String trim(String text, int width) {
        return fontRenderer.trimStringToWidth(text, width);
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
