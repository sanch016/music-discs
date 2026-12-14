package com.musicdiscs.client.gui;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.data.PortablePlayerData;
import com.musicdiscs.menu.PortablePlayerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

public class PortablePlayerScreen extends AbstractContainerScreen<PortablePlayerMenu> {

    private static final ResourceLocation TEXTURE = MusicDiscs.id("textures/gui/portable_player.png");

    private static final int STORAGE_LEFT = 8;
    private static final int STORAGE_TOP = 32;
    private static final int VISIBLE_ROWS = 2;
    private static final int TOTAL_ROWS = PortablePlayerData.STORAGE_SLOTS / 9;

    private static final int SCROLL_X = 172;
    private static final int SCROLL_Y = 32;
    private static final int SCROLL_WIDTH = 6;
    private static final int SCROLL_HEIGHT = 36;
    private static final int SCROLL_HANDLE = 12;

    private static final int QUEUE_LEFT = 8;
    private static final int QUEUE_TOP = 82;
    private static final int TRANSPORT_Y = 106;
    private static final int SECOND_ROW_Y = 128;

    private Button previousButton;
    private Button playButton;
    private Button nextButton;
    private Button audibleButton;
    private VolumeSlider volumeSlider;
    private int displayScrollRow;
    private boolean draggingScrollbar;

    public PortablePlayerScreen(PortablePlayerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 184;
        this.imageHeight = 242;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 154;
    }

    @Override
    protected void init() {
        super.init();
        this.previousButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("musicdiscs.gui.portable.previous"),
                        button -> clickButton(2))
                .bounds(this.leftPos + 8, this.topPos + TRANSPORT_Y, 50, 20)
                .build());
        this.playButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("musicdiscs.gui.portable.play"),
                        button -> clickButton(0))
                .bounds(this.leftPos + 62, this.topPos + TRANSPORT_Y, 60, 20)
                .build());
        this.nextButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("musicdiscs.gui.portable.next"),
                        button -> clickButton(3))
                .bounds(this.leftPos + 126, this.topPos + TRANSPORT_Y, 50, 20)
                .build());
        this.audibleButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("musicdiscs.gui.portable.private"),
                        button -> clickButton(1))
                .bounds(this.leftPos + 8, this.topPos + SECOND_ROW_Y, 80, 20)
                .build());
        this.volumeSlider = this.addRenderableWidget(new VolumeSlider(
                this.leftPos + 92, this.topPos + SECOND_ROW_Y, 84, 20,
                this.menu.getVolume() / 100.0D));
        this.displayScrollRow = this.menu.getScrollRow();
        this.updateButtons();
    }

    private void clickButton(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        this.displayScrollRow = this.menu.getScrollRow();
        this.updateButtons();
    }

    private void updateButtons() {
        if (playButton != null) {
            playButton.setMessage(Component.translatable(this.menu.isPlaying()
                    ? "musicdiscs.gui.portable.pause"
                    : "musicdiscs.gui.portable.play"));
            playButton.active = this.menu.getQueued() > 0;
        }
        if (previousButton != null) {
            previousButton.active = this.menu.getQueued() > 0;
        }
        if (nextButton != null) {
            nextButton.active = this.menu.getQueued() > 0;
        }
        if (audibleButton != null) {
            audibleButton.setMessage(Component.translatable(this.menu.isAudible()
                    ? "musicdiscs.gui.portable.public"
                    : "musicdiscs.gui.portable.private"));
        }
        if (volumeSlider != null && !volumeSlider.isFocused()) {
            volumeSlider.setFromServer(this.menu.getVolume() / 100.0D);
        }
    }

    private int visibleRows() {
        return Math.max(1, TOTAL_ROWS - VISIBLE_ROWS);
    }

    private void setScroll(int row) {
        int clamped = Mth.clamp(row, 0, visibleRows());
        if (clamped != displayScrollRow) {
            displayScrollRow = clamped;
            clickButton(100 + clamped);
        }
    }

    private void setScrollFromMouse(double mouseY) {
        double relative = (mouseY - (this.topPos + SCROLL_Y) - SCROLL_HANDLE / 2.0)
                / (double) (SCROLL_HEIGHT - SCROLL_HANDLE);
        int row = (int) Math.round(Mth.clamp(relative, 0.0D, 1.0D) * visibleRows());
        setScroll(row);
    }

    private boolean overStorage(double mouseX, double mouseY) {
        return mouseX >= this.leftPos + STORAGE_LEFT
                && mouseX < this.leftPos + STORAGE_LEFT + 9 * 18
                && mouseY >= this.topPos + STORAGE_TOP
                && mouseY < this.topPos + STORAGE_TOP + VISIBLE_ROWS * 18;
    }

    private boolean overScrollbar(double mouseX, double mouseY) {
        return mouseX >= this.leftPos + SCROLL_X
                && mouseX < this.leftPos + SCROLL_X + SCROLL_WIDTH
                && mouseY >= this.topPos + SCROLL_Y
                && mouseY < this.topPos + SCROLL_Y + SCROLL_HEIGHT;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (overStorage(mouseX, mouseY)) {
            setScroll(displayScrollRow - (int) Math.signum(scrollY));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (overScrollbar(mouseX, mouseY)) {
            draggingScrollbar = true;
            setScrollFromMouse(mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingScrollbar) {
            setScrollFromMouse(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingScrollbar = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0,
                this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);

        int current = this.menu.getCurrentSlot();
        if (current >= 0 && current < PortablePlayerData.QUEUE_SLOTS) {
            int x = this.leftPos + QUEUE_LEFT + current * 18;
            int y = this.topPos + QUEUE_TOP;
            int color = 0xFFE8C27A;
            graphics.fill(x - 1, y - 1, x + 19, y, color);
            graphics.fill(x - 1, y + 18, x + 19, y + 19, color);
            graphics.fill(x - 1, y - 1, x, y + 19, color);
            graphics.fill(x + 18, y - 1, x + 19, y + 19, color);
        }

        int trackX = this.leftPos + SCROLL_X;
        int trackY = this.topPos + SCROLL_Y;
        graphics.fill(trackX, trackY, trackX + SCROLL_WIDTH, trackY + SCROLL_HEIGHT, 0xFF2B1E13);
        int handleY = trackY + (int) Math.round((displayScrollRow / (double) visibleRows())
                * (SCROLL_HEIGHT - SCROLL_HANDLE));
        graphics.fill(trackX + 1, handleY, trackX + SCROLL_WIDTH - 1,
                handleY + SCROLL_HANDLE, 0xFFC7944E);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 8, 6, 0xE8C27A, true);
        graphics.drawString(this.font, Component.translatable("musicdiscs.gui.portable.storage"),
                8, 20, 0x9A7A4A, false);
        graphics.drawString(this.font, Component.translatable("musicdiscs.gui.portable.queue"),
                8, 70, 0x9A7A4A, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, 154, 0x9A7A4A, false);
        for (int i = 0; i < PortablePlayerData.QUEUE_SLOTS; i++) {
            graphics.drawString(this.font, String.valueOf(i + 1),
                    QUEUE_LEFT + i * 18 + 1, QUEUE_TOP + 1, 0xEAD9B0, true);
        }
    }

    private class VolumeSlider extends AbstractSliderButton {

        private int lastSent = -1;

        VolumeSlider(int x, int y, int width, int height, double value) {
            super(x, y, width, height, Component.empty(), value);
            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Component.translatable("musicdiscs.gui.portable.volume",
                    (int) Math.round(this.value * 100.0D)));
        }

        void setFromServer(double value) {
            double clamped = Mth.clamp(value, 0.0D, 1.0D);
            if (this.value != clamped) {
                this.value = clamped;
                this.lastSent = (int) Math.round(clamped * 100.0D);
                this.updateMessage();
            }
        }

        @Override
        protected void applyValue() {
            int volume = (int) Math.round(this.value * 100.0D);
            if (volume != lastSent) {
                lastSent = volume;
                clickButton(200 + volume);
            }
        }
    }
}
