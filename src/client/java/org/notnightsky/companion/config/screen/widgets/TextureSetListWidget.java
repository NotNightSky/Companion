package org.notnightsky.companion.config.screen.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.notnightsky.companion.CompanionClient;
import org.notnightsky.companion.config.Companion;
import org.notnightsky.companion.config.screen.ConfigScreen;
import org.notnightsky.companion.util.Textures;

import java.util.List;

public class TextureSetListWidget extends AbstractWidget {
    private static final int ROW_HEIGHT = 20;
    private static final int ROW_GAP = 2;
    private static final int ROW_TOTAL = ROW_HEIGHT + ROW_GAP;
    private static final int SCROLLBAR_WIDTH = 2;

    private final Font font = Minecraft.getInstance().font;
    private final Companion companion;
    private int scrollOffset;

    public TextureSetListWidget(int x, int y, int width, int height, Companion companion) {
        super(x, y, width, height, Component.literal("companion list"));
        this.companion = companion;
        keepSelectionVisible();
    }

    private List<Textures.TextureSet> sets() {
        return CompanionClient.TEXTURE_SETS;
    }

    private int activeIndex() {
        return CompanionClient.indexOf(this.companion.getSelected());
    }

    private int viewportHeight() {
        return Math.max(1, getHeight() - 2);
    }

    private int contentHeight() {
        int rows = sets().size();
        return rows == 0 ? 0 : rows * ROW_HEIGHT + (rows - 1) * ROW_GAP;
    }

    private int maxScroll() {
        return Math.max(0, contentHeight() - viewportHeight());
    }

    private void keepSelectionVisible() {
        int rows = sets().size();
        if (rows == 0) {
            this.scrollOffset = 0;
            return;
        }
        int active = Math.clamp(activeIndex(), 0, rows - 1);
        int top = active * ROW_TOTAL;
        int bottom = top + ROW_HEIGHT;
        if (top < this.scrollOffset) {
            this.scrollOffset = top;
        } else if (bottom > this.scrollOffset + viewportHeight()) {
            this.scrollOffset = bottom - viewportHeight();
        }
        this.scrollOffset = Math.clamp(this.scrollOffset, 0, maxScroll());
    }

    private int rowAt(double mouseY) {
        int top = getY() + 1;
        int bottom = getBottom() - 1;
        if (mouseY < top || mouseY >= bottom) {
            return -1;
        }
        double local = mouseY - top + this.scrollOffset;
        int row = (int) (local / ROW_TOTAL);
        if (row < 0 || row >= sets().size()) {
            return -1;
        }
        double rowTop = top + row * ROW_TOTAL - this.scrollOffset;
        if (mouseY < rowTop || mouseY >= rowTop + ROW_HEIGHT) {
            return -1;
        }
        return row;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int x = getX();
        int y = getY();
        int right = getRight();
        int bottom = getBottom();
        graphics.fill(x, y, right, bottom, ConfigScreen.COLOR_SURFACE_CARD);
        graphics.outline(x, y, getWidth(), getHeight(), ConfigScreen.COLOR_BORDER_SUBTLE);

        List<Textures.TextureSet> sets = sets();
        if (sets.isEmpty()) {
            graphics.centeredText(this.font, "No companions available", x + getWidth() / 2, y + (getHeight() - this.font.lineHeight + 1) / 2, ConfigScreen.COLOR_TEXT_MUTED);
            return;
        }

        int clipLeft = x + 1;
        int clipTop = y + 1;
        int clipRight = right - 1;
        int clipBottom = bottom - 1;
        int hoveredRow = isMouseOver(mouseX, mouseY) ? rowAt(mouseY) : -1;
        int active = activeIndex();
        boolean scrollbar = maxScroll() > 0;
        int rowRight = clipRight - (scrollbar ? SCROLLBAR_WIDTH + 2 : 0);

        graphics.enableScissor(clipLeft, clipTop, clipRight, clipBottom);
        for (int i = 0; i < sets.size(); i++) {
            int rowY = clipTop + i * ROW_TOTAL - this.scrollOffset;
            if (rowY + ROW_HEIGHT <= clipTop || rowY >= clipBottom) {
                continue;
            }
            boolean selected = i == active;
            boolean hovered = i == hoveredRow;
            int fill = selected
                ? ConfigScreen.COLOR_BUTTON_DEFAULT
                : hovered ? ConfigScreen.COLOR_BORDER_SUBTLE : ConfigScreen.COLOR_SURFACE_CARD;
            graphics.fill(clipLeft, rowY, rowRight, rowY + ROW_HEIGHT, fill);
            if (selected) {
                graphics.fill(clipLeft, rowY, clipLeft + 2, rowY + ROW_HEIGHT, ConfigScreen.COLOR_PRIMARY_ACCENT);
            }
            int color = selected || hovered ? ConfigScreen.COLOR_TEXT_PRIMARY : ConfigScreen.COLOR_TEXT_MUTED;
            graphics.text(this.font, Textures.displayName(sets.get(i)), x + 7, rowY + (ROW_HEIGHT - this.font.lineHeight + 1) / 2, color);
        }
        graphics.disableScissor();

        if (scrollbar) {
            int trackTop = y + 1;
            int trackBottom = bottom - 1;
            int trackHeight = trackBottom - trackTop;
            int thumbHeight = Math.max(8, trackHeight * viewportHeight() / contentHeight());
            int travel = trackHeight - thumbHeight;
            int thumbTop = trackTop + (int) Math.round((double) this.scrollOffset / maxScroll() * travel);
            graphics.fill(right - SCROLLBAR_WIDTH - 1, trackTop, right - 1, trackBottom, ConfigScreen.COLOR_BORDER_SUBTLE);
            graphics.fill(right - SCROLLBAR_WIDTH - 1, thumbTop, right - 1, thumbTop + thumbHeight, ConfigScreen.COLOR_TEXT_MUTED);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (!isActive() || !isMouseOver(event.x(), event.y()) || event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }
        int row = rowAt(event.y());
        if (row < 0) {
            return false;
        }
        if (row != activeIndex()) {
            CompanionClient.select(this.companion, row);
        }
        playButtonClickSound(Minecraft.getInstance().getSoundManager());
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!isActive() || !isMouseOver(mouseX, mouseY) || scrollY == 0.0) {
            return false;
        }
        int delta = (int) Math.round(scrollY * ROW_TOTAL);
        this.scrollOffset = Math.clamp(this.scrollOffset - delta, 0, maxScroll());
        return true;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
