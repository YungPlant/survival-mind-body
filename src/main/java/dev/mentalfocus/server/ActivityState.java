package dev.mentalfocus.server;

/** Transient, per-player server-side bookkeeping. Never persisted; rebuilt naturally after a re-join. */
final class ActivityState {
	double lastX = Double.NaN;
	double lastZ = Double.NaN;
	/** Seconds of continuous active exploration. */
	int exploringSeconds;
	/** Seconds the player has been calm (not hurt, not in danger, not moving much). */
	int calmSeconds;
	/** Server tick of the last damage taken, for the repeated-damage bonus and rest delay. */
	long lastDamageTick = Long.MIN_VALUE / 2;
	/** Last observed food level, to detect eating. -1 = unknown. */
	int lastFoodLevel = -1;
	/** Cached campfire proximity, refreshed every few seconds while resting. */
	boolean nearCampfire;
	int campfireCheckCountdown;
	/** Whether exhaustion penalties are currently applied. */
	boolean penalized;
	/** Fractional focus accumulated between writes, so tiny per-second rates are never lost to rounding. */
	double pending;
}
