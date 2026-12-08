package org.notnightsky.companion.config;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.notnightsky.companion.CompanionClient;
import org.notnightsky.companion.render.Anchor;
import org.notnightsky.companion.util.JsonUtils;

import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ConfigManager {
    public static final int SCHEMA = 2;
    public static final long DEFAULT_FRAMETIME = 1000;
    public static final int DEFAULT_WIDTH = 32;
    public static final int DEFAULT_HEIGHT = 16;
    public static final Anchor DEFAULT_ANCHOR = Anchor.BOTTOM_RIGHT;

    private static final int ADD_OFFSET = 16;

    private static ConfigManager instance;

    private final List<Companion> companions = new ArrayList<>();
    private int activeIndex;

    private ConfigManager() {
        companions.add(new Companion());
    }

    public static ConfigManager getInstance() {
        if (instance == null) {
            instance = new ConfigManager();
        }
        return instance;
    }

    public void load() {
        Path file = configFile();
        if (!Files.exists(file)) {
            resetToDefaults();
            save();
            return;
        }
        boolean migrated = false;
        try (FileReader reader = new FileReader(file.toFile())) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            Integer schema = JsonUtils.readInt(json, "schema");
            if (schema != null && schema > SCHEMA) {
                CompanionClient.LOGGER.warn("config.json was written for a newer schema (supported: {}), resetting it.", SCHEMA);
                resetToDefaults();
                save();
                return;
            }

            companions.clear();
            activeIndex = 0;
            if (json.has("companions") && json.get("companions").isJsonArray()) {
                for (JsonElement element : json.getAsJsonArray("companions")) {
                    if (element.isJsonObject()) {
                        companions.add(readCompanion(element.getAsJsonObject()));
                    }
                }
                Integer parsedActive = JsonUtils.readInt(json, "active");
                activeIndex = parsedActive != null ? parsedActive : 0;
                if (companions.isEmpty()) {
                    migrated = true;
                }
            } else {
                companions.add(readCompanion(json));
                migrated = true;
            }
            if (companions.isEmpty()) {
                companions.add(new Companion());
            }
            activeIndex = Math.clamp(activeIndex, 0, companions.size() - 1);
            if (migrated) {
                save();
            }
        } catch (IOException | RuntimeException e) {
            CompanionClient.LOGGER.warn("Failed to read config.json, resetting it.", e);
            resetToDefaults();
            save();
        }
    }

    public void save() {
        if (companions.isEmpty()) {
            companions.add(new Companion());
        }
        activeIndex = Math.clamp(activeIndex, 0, companions.size() - 1);

        JsonObject json = new JsonObject();
        json.addProperty("schema", SCHEMA);
        json.addProperty("active", activeIndex);
        JsonArray companionArray = new JsonArray();
        for (Companion companion : companions) {
            companionArray.add(writeCompanion(companion));
        }
        json.add("companions", companionArray);

        try {
            Files.writeString(configFile(), new GsonBuilder().setPrettyPrinting().create().toJson(json));
        } catch (IOException e) {
            CompanionClient.LOGGER.error("Failed to write config.json.", e);
        }
    }

    private static Companion readCompanion(JsonObject json) {
        Companion companion = new Companion();
        String parsedSelected = JsonUtils.readString(json, "selected");
        companion.setSelected(parsedSelected != null ? parsedSelected : "");
        Long parsedFrametime = JsonUtils.readPositiveLong(json, "frametime");
        companion.setFrametime(parsedFrametime != null ? parsedFrametime : DEFAULT_FRAMETIME);
        Integer parsedWidth = JsonUtils.readPositiveInt(json, "width");
        companion.setWidth(parsedWidth != null ? parsedWidth : DEFAULT_WIDTH);
        Integer parsedHeight = JsonUtils.readPositiveInt(json, "height");
        companion.setHeight(parsedHeight != null ? parsedHeight : DEFAULT_HEIGHT);
        if (json.has("position") && json.get("position").isJsonObject()) {
            JsonObject position = json.getAsJsonObject("position");
            Anchor parsedAnchor = JsonUtils.readAnchor(position, "anchor");
            companion.setAnchor(parsedAnchor != null ? parsedAnchor : DEFAULT_ANCHOR);
            JsonObject offset = position.has("offset") && position.get("offset").isJsonObject()
                ? position.getAsJsonObject("offset")
                : position;
            Integer parsedOffsetX = JsonUtils.readInt(offset, "x");
            companion.setOffsetX(parsedOffsetX != null ? parsedOffsetX : 0);
            Integer parsedOffsetY = JsonUtils.readInt(offset, "y");
            companion.setOffsetY(parsedOffsetY != null ? parsedOffsetY : 0);
        } else {
            companion.setAnchor(DEFAULT_ANCHOR);
            companion.setOffsetX(0);
            companion.setOffsetY(0);
        }
        Boolean parsedVisible = JsonUtils.readBoolean(json, "visible");
        companion.setVisible(parsedVisible == null || parsedVisible);
        Double parsedOpacity = JsonUtils.readDouble(json, "opacity");
        companion.setOpacity(parsedOpacity != null ? parsedOpacity : 1.0);
        return companion;
    }

    private static JsonObject writeCompanion(Companion companion) {
        JsonObject json = new JsonObject();
        json.addProperty("selected", companion.getSelected());
        JsonObject position = new JsonObject();
        position.addProperty("anchor", companion.getAnchor().name().toLowerCase());
        JsonObject offset = new JsonObject();
        offset.addProperty("x", companion.getOffsetX());
        offset.addProperty("y", companion.getOffsetY());
        position.add("offset", offset);
        json.add("position", position);
        json.addProperty("width", companion.getWidth());
        json.addProperty("height", companion.getHeight());
        json.addProperty("frametime", companion.getFrametime());
        json.addProperty("visible", companion.isVisible());
        json.addProperty("opacity", companion.getOpacity());
        return json;
    }

    private void resetToDefaults() {
        companions.clear();
        companions.add(new Companion());
        activeIndex = 0;
    }

    private static Path configFile() {
        return CompanionClient.getConfigPath().resolve("config.json");
    }

    public List<Companion> getCompanions() {
        return companions;
    }

    public int getActiveIndex() {
        return activeIndex;
    }

    public void setActiveIndex(int activeIndex) {
        this.activeIndex = Math.clamp(activeIndex, 0, Math.max(0, companions.size() - 1));
    }

    public Companion getActiveCompanion() {
        if (companions.isEmpty()) {
            companions.add(new Companion());
            activeIndex = 0;
        }
        activeIndex = Math.clamp(activeIndex, 0, companions.size() - 1);
        return companions.get(activeIndex);
    }

    public Companion addCompanion() {
        Companion companion = getActiveCompanion().copy();
        companion.setOffsetX(companion.getOffsetX() + ADD_OFFSET);
        companion.setOffsetY(companion.getOffsetY() + ADD_OFFSET);
        companion.setVisible(true);
        companions.add(companion);
        activeIndex = companions.size() - 1;
        return companion;
    }

    public boolean removeActiveCompanion() {
        if (companions.size() <= 1) {
            return false;
        }
        companions.remove(activeIndex);
        activeIndex = Math.min(activeIndex, companions.size() - 1);
        return true;
    }
}
