package org.notnightsky.companion.render;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import org.notnightsky.companion.CompanionClient;
import org.notnightsky.companion.config.Companion;
import org.notnightsky.companion.config.ConfigManager;

import java.util.List;

public class Renderer {
    public static void render(GuiGraphicsExtractor graphics) {
        for (Companion companion : ConfigManager.getInstance().getCompanions()) {
            if (!companion.isVisible()) {
                continue;
            }
            List<Identifier> textures = CompanionClient.getTextures(companion);
            if (textures.isEmpty()) {
                continue;
            }
            int width = companion.getWidth();
            int height = companion.getHeight();
            long frameTime = companion.getFrametime();
            int x = renderX(graphics.guiWidth(), companion);
            int y = renderY(graphics.guiHeight(), companion);
            int color = ARGB.white((int) (companion.getOpacity() * 255.0));
            graphics.blit(RenderPipelines.GUI_TEXTURED, texture(textures, frameIndex(frameTime, textures.size())), x, y, 0.0F, 0.0F, width, height, width, height, color);
        }
    }

    public static int renderX(int guiWidth, Companion companion) {
        return switch (companion.getAnchor()) {
            case TOP_LEFT, BOTTOM_LEFT -> companion.getOffsetX();
            case TOP_RIGHT, BOTTOM_RIGHT -> guiWidth - companion.getWidth() - companion.getOffsetX();
        };
    }

    public static int renderY(int guiHeight, Companion companion) {
        return switch (companion.getAnchor()) {
            case TOP_LEFT, TOP_RIGHT -> companion.getOffsetY();
            case BOTTOM_LEFT, BOTTOM_RIGHT -> guiHeight - companion.getHeight() - companion.getOffsetY();
        };
    }

    private static int frameIndex(long frameTimeMs, int frameCount) {
        return (int) (Util.getMillis() / frameTimeMs % frameCount);
    }

    private static Identifier texture(List<Identifier> textures, int index) {
        return textures.get(Math.floorMod(index, textures.size()));
    }
}
