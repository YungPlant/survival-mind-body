package dev.advsprint.client;

import dev.advsprint.network.StaminaSyncPayload;

/** Last stamina state received from the server, plus the smoothed values used by the HUD. */
public final class ClientStaminaState {
	private static boolean synced;
	private static float stamina = 100;
	private static float max = 100;
	private static boolean sprinting;
	private static boolean locked;
	private static boolean penalized;
	private static boolean exempt;
	private static long lastSprintChangeNanos;

	private ClientStaminaState() {
	}

	public static void accept(StaminaSyncPayload payload) {
		boolean wasSprinting = sprinting;
		synced = true;
		stamina = payload.stamina();
		max = Math.max(1.0F, payload.maxStamina());
		sprinting = payload.has(StaminaSyncPayload.FLAG_SPRINTING);
		locked = payload.has(StaminaSyncPayload.FLAG_LOCKED);
		penalized = payload.has(StaminaSyncPayload.FLAG_PENALIZED);
		exempt = payload.has(StaminaSyncPayload.FLAG_EXEMPT);

		if (wasSprinting != sprinting) {
			lastSprintChangeNanos = System.nanoTime();
		}
	}

	public static void reset() {
		synced = false;
		stamina = 100;
		max = 100;
		sprinting = false;
		locked = false;
		penalized = false;
		exempt = false;
	}

	/** True once the server has sent at least one update (i.e. the mod is installed on the server). */
	public static boolean synced() {
		return synced;
	}

	public static float fraction() {
		return Math.clamp(stamina / max, 0.0F, 1.0F);
	}

	public static boolean sprinting() {
		return sprinting;
	}

	public static boolean locked() {
		return locked;
	}

	public static boolean penalized() {
		return penalized;
	}

	public static boolean exempt() {
		return exempt;
	}

	/** Seconds since the sprint started or stopped (drives the activation flash). */
	public static float secondsSinceSprintChange() {
		return (System.nanoTime() - lastSprintChangeNanos) / 1.0E9F;
	}
}
