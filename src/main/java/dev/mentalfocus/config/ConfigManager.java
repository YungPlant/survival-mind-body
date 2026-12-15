package dev.mentalfocus.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Loads and saves {@link MentalFocusConfig} as pretty JSON. */
public final class ConfigManager {
	private static final Logger LOGGER = LoggerFactory.getLogger("mentalfocus");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private static volatile MentalFocusConfig config = new MentalFocusConfig();
	private static Path path;

	private ConfigManager() {
	}

	public static MentalFocusConfig get() {
		return config;
	}

	public static synchronized void load(Path configDir) {
		path = configDir.resolve("mentalfocus.json");
		MentalFocusConfig loaded = null;
		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
				loaded = GSON.fromJson(reader, MentalFocusConfig.class);
			} catch (IOException | JsonParseException e) {
				LOGGER.error("[Mental Focus] Could not read {}, using defaults: {}", path, e.getMessage());
			}
		}
		if (loaded == null) loaded = new MentalFocusConfig();
		loaded.sanitize();
		config = loaded;
		save();
	}

	public static synchronized void reload() {
		if (path != null) load(path.getParent());
	}

	public static synchronized void save() {
		if (path == null) return;
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				GSON.toJson(config, writer);
			}
		} catch (IOException e) {
			LOGGER.error("[Mental Focus] Could not save {}: {}", path, e.getMessage());
		}
	}

	/** Parses a config from JSON text (used by tests). */
	public static MentalFocusConfig parse(String json) {
		MentalFocusConfig c = GSON.fromJson(json, MentalFocusConfig.class);
		if (c == null) c = new MentalFocusConfig();
		c.sanitize();
		return c;
	}

	public static String toJson(MentalFocusConfig c) {
		return GSON.toJson(c);
	}
}
