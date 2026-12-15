package dev.mentalfocus.focus;

import com.mojang.serialization.Codec;
import dev.mentalfocus.MentalFocus;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;

/**
 * Data attachments stored on players. Fabric persists them in the player NBT (so focus survives
 * leaving and re-joining a world) and syncs {@link #FOCUS} to the owning client only.
 */
public final class FocusAttachments {
	/** Current focus, 0-100. Persistent, synced to the owning player. Not copied on death (see FocusEvents). */
	public static final AttachmentType<Float> FOCUS = AttachmentRegistry.<Float>create(MentalFocus.id("focus"), builder -> builder
			.initializer(() -> FocusMath.MAX)
			.persistent(Codec.FLOAT)
			.syncWith(ByteBufCodecs.FLOAT, AttachmentSyncPredicate.targetOnly()));

	/** Game time of the last full-sleep bonus, used as an anti-bed-spam cooldown. */
	public static final AttachmentType<Long> LAST_FULL_SLEEP = AttachmentRegistry.<Long>create(MentalFocus.id("last_full_sleep"), builder -> builder
			.initializer(() -> Long.MIN_VALUE / 2)
			.persistent(Codec.LONG)
			.copyOnDeath());

	private FocusAttachments() {
	}

	/** Forces class loading so the attachment types are registered during mod init. */
	public static void init() {
		MentalFocus.LOGGER.debug("[Mental Focus] Registered attachments {} and {}", FOCUS.identifier(), LAST_FULL_SLEEP.identifier());
	}
}
