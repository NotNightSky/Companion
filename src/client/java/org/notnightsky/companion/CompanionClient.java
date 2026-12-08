package org.notnightsky.companion;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import org.notnightsky.companion.config.Companion;
import org.notnightsky.companion.config.ConfigManager;
import org.notnightsky.companion.util.IdentifierArray;
import org.notnightsky.companion.util.Textures;
import org.notnightsky.companion.util.Textures.TextureSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CompanionClient implements ClientModInitializer {
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("companion");
    public static final List<TextureSet> TEXTURE_SETS = new ArrayList<>();
    private static final Map<String, List<Identifier>> TEXTURE_CACHE = new HashMap<>();
    private static final Map<String, Textures.Suggestions> SUGGESTION_CACHE = new HashMap<>();
    public static final Logger LOGGER = LoggerFactory.getLogger("companion");

    public static Path getConfigPath() {
        if (Files.exists(CONFIG_PATH)) {
            return CONFIG_PATH;
        }
        try {
            Files.createDirectories(CONFIG_PATH);
        } catch (IOException e) {
            LOGGER.error("Failed to create or access the mod configuration directory.", e);
        }
        return CONFIG_PATH;
    }

    @Override
    public void onInitializeClient() {
        getConfigPath();
        ConfigManager config = ConfigManager.getInstance();
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            config.load();
            TEXTURE_SETS.addAll(Textures.scan());
            for (Companion companion : config.getCompanions()) {
                loadCompanion(companion);
            }
            config.save();
        });
    }

    public static int indexOf(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return -1;
        }
        for (int i = 0; i < TEXTURE_SETS.size(); i++) {
            if (Textures.relativePath(TEXTURE_SETS.get(i).jsonPath()).equals(relativePath)) {
                return i;
            }
        }
        return -1;
    }

    public static List<Identifier> getTextures(Companion companion) {
        if (companion == null) {
            return List.of();
        }
        return TEXTURE_CACHE.getOrDefault(companion.getSelected(), List.of());
    }

    public static void loadCompanion(Companion companion) {
        if (companion == null) {
            return;
        }
        int index = indexOf(companion.getSelected());
        if (index < 0 && !TEXTURE_SETS.isEmpty()) {
            index = 0;
            companion.setSelected(Textures.relativePath(TEXTURE_SETS.get(index).jsonPath()));
        }
        if (index < 0) {
            companion.setSuggestions(Textures.Suggestions.EMPTY);
            return;
        }

        TextureSet set = TEXTURE_SETS.get(index);
        String path = Textures.relativePath(set.jsonPath());
        companion.setSelected(path);
        TEXTURE_CACHE.computeIfAbsent(path, ignored -> IdentifierArray.toTextureArrayList(set));
        companion.setSuggestions(SUGGESTION_CACHE.computeIfAbsent(path, ignored -> Textures.parseSuggestions(set.json())));
    }

    public static void select(Companion companion, int index) {
        if (companion == null || index < 0 || index >= TEXTURE_SETS.size()) {
            return;
        }
        companion.setSelected(Textures.relativePath(TEXTURE_SETS.get(index).jsonPath()));
        loadCompanion(companion);
        ConfigManager.getInstance().save();
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("companion", path);
    }
}
