package org.notnightsky.companion.config.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.notnightsky.companion.CompanionClient;
import org.notnightsky.companion.config.Companion;
import org.notnightsky.companion.config.ConfigManager;
import org.notnightsky.companion.config.screen.widgets.ActionButton;
import org.notnightsky.companion.config.screen.widgets.AnchorButton;
import org.notnightsky.companion.config.screen.widgets.CompanionListWidget;
import org.notnightsky.companion.config.screen.widgets.NumberField;
import org.notnightsky.companion.config.screen.widgets.StyledButton;
import org.notnightsky.companion.config.screen.widgets.TextureSwitcher;
import org.notnightsky.companion.config.screen.widgets.ToggleButton;
import org.notnightsky.companion.render.Anchor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.LongConsumer;

public class ConfigScreen extends Screen {
    private final Screen parent;

    public static final int COLOR_PRIMARY_ACCENT = 0xFFFF5544;
    public static final int COLOR_ACCENT_HOVER   = 0xFFFF6D5D;

    public static final int COLOR_BG_BASE        = 0xFF0F1115;
    public static final int COLOR_SURFACE_CARD   = 0xFF21242C;
    public static final int COLOR_BUTTON_DEFAULT = 0xFF323846;

    public static final int COLOR_BORDER_SUBTLE  = 0xFF2D323E;

    public static final int COLOR_TEXT_PRIMARY   = 0xFFF3F4F6;
    public static final int COLOR_TEXT_MUTED     = 0xFF9CA3AF;

    public static final int COLOR_STATUS_ONLINE  = 0xFF22C55E;

    private static final Metrics NORMAL = new Metrics(
        68, 20, 4, 12, 12, 6, 56,
        20, 16, 20, 112, 6, 6
    );
    private static final Metrics COMPACT = new Metrics(
        68, 18, 2, 6, 10, 4, 56,
        18, 8, 10, 100, 4, 4
    );

    private final List<FieldLabel> fieldLabels = new ArrayList<>();
    private boolean pendingRebuild;

    // AI's over-engineered solution but I am too lazy to fix it. This is UI who cares anyway.
    private record Metrics(
        int fieldWidth,
        int fieldHeight,
        int labelGap,
        int fieldGap,
        int columnGap,
        int suggestGap,
        int suggestWidth,
        int switcherHeight,
        int switcherGap,
        int padding,
        int listWidth,
        int listButtonGap,
        int listLabelGap
    ) {
    }

    private record FieldLabel(String text, int x, int y) {
    }

    private record Layout(Metrics metrics, int centerX, int centerY, int width, int height) {
    }

    public ConfigScreen(Screen parent) {
        super(Component.literal("companion"));
        this.parent = parent;
    }

    private int columnWidth(Metrics metrics) {
        return metrics.fieldWidth() + metrics.suggestGap() + metrics.suggestWidth();
    }

    private int gridWidth(Metrics metrics) {
        return 2 * columnWidth(metrics) + metrics.columnGap();
    }

    private int contentWidth(Metrics metrics) {
        return metrics.listWidth() + metrics.columnGap() + gridWidth(metrics);
    }

    private int contentHeight(Metrics metrics) {
        int rowAdvance = this.font.lineHeight + metrics.labelGap() + metrics.fieldHeight() + metrics.fieldGap();
        return metrics.padding()
            + metrics.switcherHeight()
            + metrics.switcherGap()
            + 4 * rowAdvance
            + metrics.fieldHeight()
            + metrics.padding();
    }

    private boolean fits(Metrics metrics, int width, int height) {
        return contentWidth(metrics) + metrics.padding() * 2 <= width
            && contentHeight(metrics) <= height;
    }

    private Layout layout() {
        int margin = Math.clamp(Math.min(this.width, this.height) / 20, 8, 48);
        int fitWidth = this.width - margin * 2;
        int fitHeight = this.height - margin * 2;
        Metrics metrics = fits(NORMAL, fitWidth, fitHeight) ? NORMAL : COMPACT;
        int width = Math.min(fitWidth, contentWidth(metrics) + metrics.padding() * 2);
        int height = Math.min(fitHeight, contentHeight(metrics));
        return new Layout(metrics, this.width / 2, this.height / 2, width, height);
    }

    @Override
    protected void init() {
        Layout layout = layout();
        Metrics metrics = layout.metrics();
        ConfigManager config = ConfigManager.getInstance();
        Companion companion = config.getActiveCompanion();
        fieldLabels.clear();

        int contentX = layout.centerX() - contentWidth(metrics) / 2;
        int rightPaneX = contentX + metrics.listWidth() + metrics.columnGap();
        int startY = layout.centerY() - layout.height() / 2 + metrics.padding();
        int rowAdvance = this.font.lineHeight + metrics.labelGap() + metrics.fieldHeight() + metrics.fieldGap();
        int fieldsY = startY + metrics.switcherHeight() + metrics.switcherGap();
        int fieldsBottom = fieldsY + 4 * rowAdvance + metrics.fieldHeight();
        int listY = startY + this.font.lineHeight + metrics.listLabelGap();
        int listHeight = Math.max(metrics.fieldHeight(), fieldsBottom - metrics.fieldHeight() - metrics.listButtonGap() - listY);

        int listButtonSize = metrics.switcherHeight();
        int listButtonGap = metrics.listButtonGap();
        int switcherWidth = Math.min(240, gridWidth(metrics) - listButtonSize - listButtonGap);
        int switcherX = rightPaneX + (gridWidth(metrics) - switcherWidth - listButtonGap - listButtonSize) / 2;
        addRenderableWidget(new TextureSwitcher(
            switcherX,
            startY,
            switcherWidth,
            metrics.switcherHeight(),
            companion,
            this::requestRebuild
        ));
        addRenderableWidget(new StyledButton(
            switcherX + switcherWidth + listButtonGap,
            startY,
            listButtonSize,
            listButtonSize,
            Component.literal("Lists"),
            CompanionClient.id("textures/icons/lists.png")
        ) {
            @Override
            protected void press() {
                Minecraft.getInstance().gui.setScreen(new ListScreen(ConfigScreen.this, companion));
            }
        });

        fieldLabels.add(new FieldLabel("Companions", contentX + metrics.listWidth() / 2, startY));
        addRenderableWidget(new CompanionListWidget(contentX, listY, metrics.listWidth(), listHeight, this::requestRebuild));

        int rightX = rightPaneX + columnWidth(metrics) + metrics.columnGap();
        int y = fieldsY;
        addNumberField(metrics, rightPaneX, y, "Width", companion.getWidth(), 1, 2048, value -> {
            companion.setWidth((int) value);
            config.save();
        }, companion.getSuggestions().width());
        y = addNumberField(metrics, rightX, y, "Height", companion.getHeight(), 1, 2048, value -> {
            companion.setHeight((int) value);
            config.save();
        }, companion.getSuggestions().height());
        addNumberField(metrics, rightPaneX, y, "Frametime", companion.getFrametime(), 1, 10000, value -> {
            companion.setFrametime(value);
            config.save();
        }, companion.getSuggestions().frametime());
        y = addAnchorButton(metrics, rightX, y, companion.getAnchor(), anchor -> {
            companion.setAnchor(anchor);
            config.save();
        });
        addNumberField(metrics, rightPaneX, y, "Offset X", companion.getOffsetX(), -4096, 4096, value -> {
            companion.setOffsetX((int) value);
            config.save();
        }, null);
        y = addNumberField(metrics, rightX, y, "Offset Y", companion.getOffsetY(), -4096, 4096, value -> {
            companion.setOffsetY((int) value);
            config.save();
        }, null);
        addToggleButton(metrics, rightPaneX, y, companion.isVisible(), visible -> {
            companion.setVisible(visible);
            config.save();
        });
        y = addNumberField(metrics, rightX, y, "Opacity", Math.round(companion.getOpacity() * 100), 0, 100, value -> {
            companion.setOpacity(value / 100.0);
            config.save();
        }, null);
        addRenderableWidget(new StyledButton(rightPaneX, y, gridWidth(metrics), metrics.fieldHeight(), Component.literal("Move…")) {
            @Override
            protected void press() {
                Minecraft.getInstance().gui.setScreen(new MoveScreen(ConfigScreen.this, companion));
            }
        });

        int buttonWidth = (metrics.listWidth() - metrics.listButtonGap()) / 2;
        int buttonsY = fieldsBottom - metrics.fieldHeight();
        addRenderableWidget(new StyledButton(contentX, buttonsY, buttonWidth, metrics.fieldHeight(), Component.literal("Add")) {
            @Override
            protected void press() {
                ConfigManager config = ConfigManager.getInstance();
                Companion added = config.addCompanion();
                CompanionClient.loadCompanion(added);
                config.save();
                requestRebuild();
            }
        });
        StyledButton remove = new StyledButton(contentX + buttonWidth + metrics.listButtonGap(), buttonsY, buttonWidth, metrics.fieldHeight(), Component.literal("Remove")) {
            @Override
            protected void press() {
                ConfigManager config = ConfigManager.getInstance();
                if (config.removeActiveCompanion()) {
                    config.save();
                    requestRebuild();
                }
            }
        };
        remove.active = config.getCompanions().size() > 1;
        addRenderableWidget(remove);
    }

    private int addNumberField(Metrics metrics, int x, int y, String label, long initial, long min, long max, LongConsumer apply, Number suggested) {
        fieldLabels.add(new FieldLabel(label, x + metrics.fieldWidth() / 2, y));
        int fieldY = y + this.font.lineHeight + metrics.labelGap();
        NumberField field = addRenderableWidget(new NumberField(x, fieldY, metrics.fieldWidth(), metrics.fieldHeight(), String.valueOf(initial), min, max, apply));
        if (suggested != null) {
            addRenderableWidget(new ActionButton(x + metrics.fieldWidth() + metrics.suggestGap(), fieldY, metrics.suggestWidth(), metrics.fieldHeight(), () -> {
                apply.accept(suggested.longValue());
                field.set(suggested.longValue());
            }));
        }
        return fieldY + metrics.fieldHeight() + metrics.fieldGap();
    }

    private int addAnchorButton(Metrics metrics, int x, int y, Anchor initial, Consumer<Anchor> onSelect) {
        fieldLabels.add(new FieldLabel("Anchor", x + metrics.fieldWidth() / 2, y));
        addRenderableWidget(new AnchorButton(x, y + this.font.lineHeight + metrics.labelGap(), metrics.fieldWidth(), metrics.fieldHeight(), initial, onSelect));
        return y + this.font.lineHeight + metrics.labelGap() + metrics.fieldHeight() + metrics.fieldGap();
    }

    private int addToggleButton(Metrics metrics, int x, int y, boolean initial, Consumer<Boolean> onSelect) {
        fieldLabels.add(new FieldLabel("Visible", x + metrics.fieldWidth() / 2, y));
        addRenderableWidget(new ToggleButton(x, y + this.font.lineHeight + metrics.labelGap(), metrics.fieldWidth(), metrics.fieldHeight(), initial, onSelect));
        return y + this.font.lineHeight + metrics.labelGap() + metrics.fieldHeight() + metrics.fieldGap();
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
        ConfigManager.getInstance().save();
    }

    private void requestRebuild() {
        this.pendingRebuild = true;
    }

    void refresh() {
        rebuildWidgets();
    }

    @Override
    public void tick() {
        if (this.pendingRebuild) {
            this.pendingRebuild = false;
            rebuildWidgets();
        }
    }

    @Override
    public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
        Layout layout = layout();
        graphics.fill(
            layout.centerX() - layout.width() / 2,
            layout.centerY() - layout.height() / 2,
            layout.centerX() + layout.width() / 2,
            layout.centerY() + layout.height() / 2, COLOR_BG_BASE);
        for (FieldLabel label : fieldLabels) {
            graphics.centeredText(font, label.text(), label.x(), label.y(), COLOR_TEXT_MUTED);
        }
        super.extractRenderState(graphics, mouseX, mouseY, a);
    }
}
