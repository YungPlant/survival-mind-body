package dev.advsprint;

import dev.advsprint.config.ConfigManager;
import dev.advsprint.network.ModNetworking;
import dev.advsprint.server.StaminaServer;
import dev.advsprint.stamina.StaminaAttachments;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common entrypoint (runs on dedicated servers and on clients, which host the integrated server). */
public final class AdvancedSprintStamina implements ModInitializer {
	public static final String MOD_ID = "advanced_sprint_stamina";
	public static final Logger LOGGER = LoggerFactory.getLogger("Advanced Sprint & Stamina");

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ConfigManager.load();
		StaminaAttachments.init();
		ModNetworking.registerPayloads();
		StaminaServer.init();
		LOGGER.info("[Advanced Sprint & Stamina] Initialized (config: {})", ConfigManager.path());
	}
}
