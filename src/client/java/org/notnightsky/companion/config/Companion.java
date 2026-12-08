package org.notnightsky.companion.config;

import org.notnightsky.companion.render.Anchor;
import org.notnightsky.companion.util.Textures;

public class Companion {
    private String selected = "";
    private long frametime = ConfigManager.DEFAULT_FRAMETIME;
    private int width = ConfigManager.DEFAULT_WIDTH;
    private int height = ConfigManager.DEFAULT_HEIGHT;
    private Anchor anchor = ConfigManager.DEFAULT_ANCHOR;
    private int offsetX;
    private int offsetY;
    private boolean visible = true;
    private double opacity = 1.0;
    private Textures.Suggestions suggestions = Textures.Suggestions.EMPTY;

    public Companion copy() {
        Companion copy = new Companion();
        copy.selected = selected;
        copy.frametime = frametime;
        copy.width = width;
        copy.height = height;
        copy.anchor = anchor;
        copy.offsetX = offsetX;
        copy.offsetY = offsetY;
        copy.visible = visible;
        copy.opacity = opacity;
        copy.suggestions = suggestions;
        return copy;
    }

    public String getSelected() {
        return selected;
    }

    public void setSelected(String selected) {
        this.selected = selected == null ? "" : selected;
    }

    public long getFrametime() {
        return frametime;
    }

    public void setFrametime(long frametime) {
        this.frametime = Math.max(1, frametime);
    }

    public int getWidth() {
        return width;
    }

    public void setWidth(int width) {
        this.width = Math.max(1, width);
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int height) {
        this.height = Math.max(1, height);
    }

    public Anchor getAnchor() {
        return anchor;
    }

    public void setAnchor(Anchor anchor) {
        this.anchor = anchor == null ? ConfigManager.DEFAULT_ANCHOR : anchor;
    }

    public int getOffsetX() {
        return offsetX;
    }

    public void setOffsetX(int offsetX) {
        this.offsetX = offsetX;
    }

    public int getOffsetY() {
        return offsetY;
    }

    public void setOffsetY(int offsetY) {
        this.offsetY = offsetY;
    }

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public double getOpacity() {
        return opacity;
    }

    public void setOpacity(double opacity) {
        this.opacity = Math.clamp(opacity, 0.0, 1.0);
    }

    public Textures.Suggestions getSuggestions() {
        return suggestions;
    }

    public void setSuggestions(Textures.Suggestions suggestions) {
        this.suggestions = suggestions == null ? Textures.Suggestions.EMPTY : suggestions;
    }
}
