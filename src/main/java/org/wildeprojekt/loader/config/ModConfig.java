package org.wildeprojekt.loader.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Slf4j
public class ModConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private List<ResourcePackConfig> resourcePacks = new ArrayList<>();

    public static ModConfig load() throws IOException {

        Path path = configPath();
        Files.createDirectories(path.getParent());

        if (Files.notExists(path))
            copyDefaultConfig(path);

        try {

            ModConfig loaded = readConfig(path);
            return mergeWithDefaults(loaded);

        } catch (JsonSyntaxException exception) {

            LOGGER.warn("Projekt Loader config is corrupt; backing it up and recreating it.", exception);
            Files.move(path, path.resolveSibling("resourcepacks.json.bak"), StandardCopyOption.REPLACE_EXISTING);
            copyDefaultConfig(path);

            return mergeWithDefaults(readConfig(path));
        }
    }

    public static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("wildeprojekt/resourcepacks.json");
    }

    private static void copyDefaultConfig(Path path) throws IOException {

        try (InputStream stream = ModConfig.class.getResourceAsStream("/resourcepacks.json")) {
            if (stream != null) {
                Files.copy(stream, path, StandardCopyOption.REPLACE_EXISTING);
                return;
            }
        }

        LOGGER.warn("Bundled Projekt Loader default config is missing; writing code fallback defaults.");
        Files.writeString(path, GSON.toJson(new ModConfig()), StandardCharsets.UTF_8);
    }

    private static ModConfig readConfig(Path path) throws IOException {

        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {

            ModConfig config = GSON.fromJson(reader, ModConfig.class);
            return config == null ? new ModConfig() : config;
        }
    }

    private static ModConfig mergeWithDefaults(ModConfig loaded) {
        ModConfig defaults = defaultConfig();
        ModConfig merged = loaded == null ? defaults : loaded;

        if (merged.getResourcePacks() == null || merged.getResourcePacks().isEmpty()) {
            merged.setResourcePacks(copyResourcePackList(defaults.getResourcePacks()));
            return merged;
        }

        ResourcePackConfig fieldDefaults = fieldDefaults(defaults);

        for (ResourcePackConfig resourcePack : merged.getResourcePacks()) {
            if (resourcePack == null)
                continue;

            if (resourcePack.getRepository() == null)
                resourcePack.setRepository(fieldDefaults.getRepository());

            if (resourcePack.getAssetName() == null)
                resourcePack.setAssetName(fieldDefaults.getAssetName());

            if (resourcePack.getTargetFileName() == null)
                resourcePack.setTargetFileName(fieldDefaults.getTargetFileName());

            if (resourcePack.getLastActivatedFileName() == null)
                resourcePack.setLastActivatedFileName(fieldDefaults.getLastActivatedFileName());
        }

        return merged;
    }

    private static ResourcePackConfig fieldDefaults(ModConfig defaults) {

        if (defaults.getResourcePacks() != null && !defaults.getResourcePacks().isEmpty()
                && defaults.getResourcePacks().get(0) != null)
            return defaults.getResourcePacks().get(0);

        return new ResourcePackConfig();
    }

    private static List<ResourcePackConfig> copyResourcePackList(List<ResourcePackConfig> source) {

        List<ResourcePackConfig> copy = new ArrayList<>();
        if (source == null)
            return copy;

        for (ResourcePackConfig entry : source) {
            if (entry == null)
                continue;
            copy.add(GSON.fromJson(GSON.toJson(entry), ResourcePackConfig.class));
        }

        return copy;
    }

    private static ModConfig defaultConfig() {

        try (InputStream stream = ModConfig.class.getResourceAsStream("/resourcepacks.json")) {

            if (stream != null) {
                ModConfig config = GSON.fromJson(new String(stream.readAllBytes(), StandardCharsets.UTF_8), ModConfig.class);
                return config == null ? new ModConfig() : config;
            }

        } catch (IOException | JsonSyntaxException exception) {
            LOGGER.warn("Could not load bundled Projekt Loader default config.", exception);
        }

        return new ModConfig();
    }

    public void save() throws IOException {

        Path path = configPath();
        Files.createDirectories(path.getParent());
        Path tempPath = Files.createTempFile(path.getParent(), "resourcepacks", ".json.tmp");

        try (Writer writer = Files.newBufferedWriter(tempPath, StandardCharsets.UTF_8)) {
            GSON.toJson(this, writer);
        }

        Files.move(tempPath, path, StandardCopyOption.REPLACE_EXISTING);
    }

    @Getter
    @Setter
    public static class ResourcePackConfig {

        /* Whether the resource pack updater should run at prelaunch for this pack. */
        private boolean enabled = true;

        /* GitHub repository in owner/repo format. */
        private String repository = "";

        /* Release asset name to download from the latest GitHub release. */
        private String assetName = "Wildeprojekt_Overlay.zip";

        /* Local resource pack filename to write under the game resourcepacks directory. */
        private String targetFileName = "Wildeprojekt_Overlay.zip";

        /* Whether the updater should add the downloaded pack to Minecraft options. */
        private boolean autoEnable = true;

        /* Whether the updater should force-load the pack through Minecraft's incompatible pack whitelist. */
        @SerializedName("force_load_incompatible")
        private boolean forceLoadIncompatible = true;

        /* Published timestamp of the last successfully downloaded release. */
        private String lastPublishedAt;

        /* Resource pack filename last auto-enabled in Minecraft options. */
        private String lastActivatedFileName;

        /* Internal activation migration version last applied to this config. */
        private int activationVersion;
    }
}
