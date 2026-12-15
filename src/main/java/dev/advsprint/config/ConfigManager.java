package dev.advsprint.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import dev.advsprint.AdvancedSprintStamina;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Loads and saves {@link StaminaConfig} as pretty-printed JSON. */
public final class ConfigManager {
	public static final String FILE_NAME = "advanced-sprint-stamina.json";
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static StaminaConfig config = new StaminaConfig();

	private ConfigManager() {
	}

	public static StaminaConfig get() {
		return config;
	}

	public static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
	}

	/** Loads the config file, creating it with defaults when missing. Always rewrites it so new options appear. */
	public static void load() {
		Path path = path();
		StaminaConfig loaded = null;

		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
				loaded = GSON.fromJson(reader, StaminaConfig.class);
			} catch (IOException | JsonParseException e) {
				AdvancedSprintStamina.LOGGER.error("[Advanced Sprint & Stamina] Could not read {}, using defaults", path, e);
			}
		}

		config = loaded != null ? loaded : new StaminaConfig();
		config.validate();
		save();
	}

	public static void save() {
		Path path = path();

		try {
			Files.createDirectories(path.getParent());

			try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				GSON.toJson(config, writer);
			}
		} catch (IOException e) {
			AdvancedSprintStamina.LOGGER.error("[Advanced Sprint & Stamina] Could not write {}", path, e);
		}
	}
}
