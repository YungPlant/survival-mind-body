package dev.advsprint.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.advsprint.AdvancedSprintStamina;
import dev.advsprint.config.ConfigManager;
import dev.advsprint.network.SprintIntentPayload;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/**
 * Owns the "Sprint (stamina)" key mapping. Only reports key changes to the server (never every tick) and, if the
 * player is not running yet, starts the vanilla run so that holding the key works even when it is rebound to a key
 * different from the vanilla sprint key. Walking (W) and running (double tap W) stay 100% vanilla.
 */
public final class SprintKeyHandler {
	public static final String KEY_NAME = "key.advanced_sprint_stamina.sprint";
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(AdvancedSprintStamina.id("controls"));

	private static KeyMapping sprintKey;
	private static boolean lastSent;

	private SprintKeyHandler() {
	}

	public static void register() {
		InputConstants.Key defaultKey;

		try {
			defaultKey = InputConstants.getKey(ConfigManager.get().controls.sprintKey);
		} catch (RuntimeException e) {
			AdvancedSprintStamina.LOGGER.warn("[Advanced Sprint & Stamina] Unknown sprint key '{}', using left control", ConfigManager.get().controls.sprintKey);
			defaultKey = InputConstants.getKey("key.keyboard.left.control");
		}

		sprintKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(KEY_NAME, defaultKey.getType(), defaultKey.getValue(), CATEGORY));
	}

	public static KeyMapping key() {
		return sprintKey;
	}

	public static void tick(Minecraft client) {
		LocalPlayer player = client.player;

		if (player == null) {
			lastSent = false;
			return;
		}

		boolean held = client.gui.screen() == null && sprintKey.isDown();

		if (held != lastSent && ClientPlayNetworking.canSend(SprintIntentPayload.TYPE)) {
			ClientPlayNetworking.send(new SprintIntentPayload(held));
			lastSent = held;
		}

		if (held
				&& ConfigManager.get().controls.sprintKeyStartsRunning
				&& ClientStaminaState.synced()
				&& !player.isSprinting()
				&& player.input.hasForwardImpulse()
				&& !player.isUsingItem()
				&& !player.isShiftKeyDown()
				&& (player.getFoodData().getFoodLevel() > 6 || player.getAbilities().mayfly)) {
			// Same as pressing the vanilla sprint key; vanilla still cancels it if running is not possible.
			player.setSprinting(true);
		}
	}

	public static void reset() {
		lastSent = false;
	}
}
