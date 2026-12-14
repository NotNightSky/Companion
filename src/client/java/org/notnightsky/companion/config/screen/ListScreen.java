package org.notnightsky.companion.config.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.notnightsky.companion.config.Companion;
import org.notnightsky.companion.config.ConfigManager;
import org.notnightsky.companion.config.screen.widgets.StyledButton;
import org.notnightsky.companion.config.screen.widgets.TextureSetListWidget;

public class ListScreen extends Screen {
    private static final int MAX_WIDTH = 360;
    private static final int MAX_HEIGHT = 320;
    private static final int PADDING = 16;
    private static final int LABEL_GAP = 6;
    private static final int BUTTON_WIDTH = 120;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_GAP = 8;

    private final Screen parent;
    private final Companion companion;

    public ListScreen(Screen parent, Companion companion) {
        super(Component.literal("companions"));
        this.parent = parent;
        this.companion = companion;
    }

    private record Layout(int x, int y, int width, int height) {
    }

    private Layout layout() {
        int margin = Math.clamp(Math.min(this.width, this.height) / 20, 8, 48);
        int panelWidth = Math.min(this.width - margin * 2, MAX_WIDTH);
        int panelHeight = Math.min(this.height - margin * 2, MAX_HEIGHT);
        return new Layout(this.width / 2 - panelWidth / 2, this.height / 2 - panelHeight / 2, panelWidth, panelHeight);
    }

    @Override
    protected void init() {
        Layout layout = layout();
        int listX = layout.x() + PADDING;
        int listY = layout.y() + PADDING + this.font.lineHeight + LABEL_GAP;
        int listWidth = layout.width() - PADDING * 2;
        int listHeight = Math.max(BUTTON_HEIGHT,
            layout.height() - PADDING * 2 - this.font.lineHeight - LABEL_GAP - BUTTON_HEIGHT - BUTTON_GAP);
        addRenderableWidget(new TextureSetListWidget(listX, listY, listWidth, listHeight, this.companion));
        addRenderableWidget(new StyledButton(this.width / 2 - BUTTON_WIDTH / 2, layout.y() + layout.height() - PADDING - BUTTON_HEIGHT, BUTTON_WIDTH, BUTTON_HEIGHT, Component.literal("Done")) {
            @Override
            protected void press() {
                onClose();
            }
        });
    }

    @Override
    public void onClose() {
        ConfigManager.getInstance().save();
        this.minecraft.gui.setScreen(this.parent);
        if (this.parent instanceof ConfigScreen configScreen) {
            configScreen.refresh();
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        Layout layout = layout();
        graphics.fill(layout.x(), layout.y(), layout.x() + layout.width(), layout.y() + layout.height(), ConfigScreen.COLOR_BG_BASE);
        graphics.centeredText(this.font, "Available companions", this.width / 2, layout.y() + PADDING, ConfigScreen.COLOR_TEXT_MUTED);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }
}
