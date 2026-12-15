package dev.mentalfocus;

import dev.mentalfocus.command.FocusCommand;
import dev.mentalfocus.config.ConfigManager;
import dev.mentalfocus.focus.FocusAttachments;
import dev.mentalfocus.server.FocusEvents;
import dev.mentalfocus.server.FocusTicker;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MentalFocus implements ModInitializer {
	public static final String MOD_ID = "mentalfocus";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ConfigManager.load(FabricLoader.getInstance().getConfigDir());
		FocusAttachments.init();
		FocusEvents.register();
		FocusTicker.register();
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> FocusCommand.register(dispatcher));
		LOGGER.info("[Mental Focus] Initialized");
	}
}
