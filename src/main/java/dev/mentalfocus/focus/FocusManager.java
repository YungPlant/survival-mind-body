package dev.mentalfocus.focus;

import net.minecraft.world.entity.player.Player;

/** Read/write access to a player's focus. Writes must happen on the logical server. */
public final class FocusManager {
	/** Changes smaller than this are accumulated but not written (avoids a sync packet for every rounding change). */
	private static final float SYNC_EPSILON = 0.01f;

	private FocusManager() {
	}

	public static float get(Player player) {
		Float value = player.getAttached(FocusAttachments.FOCUS);
		return value == null ? FocusMath.MAX : value;
	}

	public static void set(Player player, double value) {
		float clamped = FocusMath.clamp(value);
		Float current = player.getAttached(FocusAttachments.FOCUS);
		if (current == null || Math.abs(current - clamped) >= SYNC_EPSILON || (clamped != current && (clamped == 0f || clamped == FocusMath.MAX))) {
			player.setAttached(FocusAttachments.FOCUS, clamped);
		}
	}

	public static void add(Player player, double delta) {
		if (delta == 0.0) return;
		set(player, get(player) + delta);
	}

	/** Ensures the attachment exists so it is saved and synced even before it ever changes. */
	public static void ensure(Player player) {
		player.getAttachedOrCreate(FocusAttachments.FOCUS);
	}
}
