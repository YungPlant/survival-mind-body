package dev.advsprint.stamina;

import com.mojang.serialization.Codec;
import dev.advsprint.AdvancedSprintStamina;
import dev.advsprint.config.ConfigManager;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

/**
 * Player data stored with Fabric's Data Attachment API. Persisted in the player NBT so stamina survives leaving and
 * re-joining a world. Not copied on death: a respawned player starts with full stamina.
 * Synchronisation to the client uses this mod's own throttled packet (see StaminaSyncPayload).
 */
public final class StaminaAttachments {
	public static final AttachmentType<Float> STAMINA = AttachmentRegistry.<Float>create(AdvancedSprintStamina.id("stamina"), builder -> builder
			.initializer(() -> (float) ConfigManager.get().stamina.maxStamina)
			.persistent(Codec.FLOAT));

	private StaminaAttachments() {
	}

	public static void init() {
		AdvancedSprintStamina.LOGGER.debug("[Advanced Sprint & Stamina] Registered attachment {}", STAMINA.identifier());
	}
}
