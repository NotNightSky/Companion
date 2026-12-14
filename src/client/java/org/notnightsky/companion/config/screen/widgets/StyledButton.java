package org.notnightsky.companion.config.screen.widgets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.notnightsky.companion.config.screen.ConfigScreen;

public abstract class StyledButton extends AbstractWidget {
    private static final int ICON_SIZE = 16;

    private final Identifier icon;

    protected StyledButton(int x, int y, int width, int height, Component message) {
        this(x, y, width, height, message, null);
    }

    protected StyledButton(int x, int y, int width, int height, Component message, Identifier icon) {
        super(x, y, width, height, message);
        this.icon = icon;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        playButtonClickSound(Minecraft.getInstance().getSoundManager());
        press();
    }

    protected abstract void press();

    protected int textColor(boolean highlighted) {
        return highlighted ? ConfigScreen.COLOR_TEXT_PRIMARY : ConfigScreen.COLOR_TEXT_MUTED;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        boolean enabled = isActive();
        boolean highlighted = enabled && isHoveredOrFocused();
        int background = enabled
            ? (highlighted ? ConfigScreen.COLOR_ACCENT_HOVER : ConfigScreen.COLOR_BUTTON_DEFAULT)
            : ConfigScreen.COLOR_SURFACE_CARD;
        int text = enabled ? textColor(highlighted) : ConfigScreen.COLOR_TEXT_MUTED;
        graphics.fill(getX(), getY(), getRight(), getBottom(), background);
        if (this.icon != null) {
            int size = Math.clamp(getWidth(), 1, Math.min(ICON_SIZE, getHeight()));
            int iconX = getX() + (getWidth() - size) / 2;
            int iconY = getY() + (getHeight() - size) / 2;
            graphics.blit(RenderPipelines.GUI_TEXTURED, this.icon, iconX, iconY, 0.0F, 0.0F, size, size, size, size, enabled ? 0xFFFFFFFF : ConfigScreen.COLOR_TEXT_MUTED);
        } else {
            graphics.centeredText(Minecraft.getInstance().font, getMessage().getString(), getX() + getWidth() / 2, getY() + (getHeight() - Minecraft.getInstance().font.lineHeight + 1) / 2, text);
        }
    }
}
