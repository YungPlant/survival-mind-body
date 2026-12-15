package dev.advsprint.stamina;

import dev.advsprint.config.StaminaConfig;

/** The three movement speeds of the mod. */
public enum MovementState {
	/** Default movement (W pressed once). */
	WALK,
	/** Vanilla running, started with a double tap on W (or the vanilla sprint key). Free. */
	RUN,
	/** Extra sprint while the stamina sprint key is held. Consumes stamina. */
	SPRINT;

	/**
	 * Final speed multiplier, relative to what vanilla already gives for this state (vanilla running already adds
	 * +30% through its own attribute modifier, which this mod keeps untouched).
	 */
	public double speedMultiplier(StaminaConfig.Movement movement, double penaltyReduction) {
		double multiplier = switch (this) {
			case WALK -> movement.walkSpeedMultiplier;
			case RUN -> movement.runSpeedMultiplier;
			case SPRINT -> movement.runSpeedMultiplier * movement.sprintSpeedMultiplier;
		};

		return multiplier * (1.0 - penaltyReduction);
	}
}
