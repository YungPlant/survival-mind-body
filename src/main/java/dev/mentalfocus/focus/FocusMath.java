package dev.mentalfocus.focus;

import dev.mentalfocus.config.MentalFocusConfig;

/**
 * Pure math used by both sides. Kept free of Minecraft classes so it can be unit tested.
 */
public final class FocusMath {
	public static final float MAX = 100.0f;
	public static final double TICKS_PER_DAY = 24000.0;
	public static final double SECONDS_PER_MINUTE = 60.0;

	private FocusMath() {
	}

	public static float clamp(double focus) {
		if (Double.isNaN(focus)) return MAX;
		return (float) Math.max(0.0, Math.min(MAX, focus));
	}

	/**
	 * Continuous "impairment" in [0,1]: 0 at or above the moderate threshold, 1 at 0% focus.
	 * Piecewise linear across the configured thresholds so every level blends smoothly into the next.
	 * Anchor values: moderate = 0, low = 0.3, critical = 0.6, exhausted = 0.82, zero = 1.
	 */
	public static double impairment(double focus, MentalFocusConfig.Thresholds t) {
		if (focus >= t.moderate) return 0.0;
		if (focus >= t.low) return lerp(0.0, 0.30, (t.moderate - focus) / (t.moderate - t.low));
		if (focus >= t.critical) return lerp(0.30, 0.60, (t.low - focus) / (t.low - t.critical));
		if (focus >= t.exhausted) return lerp(0.60, 0.82, (t.critical - focus) / (t.critical - t.exhausted));
		if (t.exhausted <= 0) return 0.82;
		return lerp(0.82, 1.0, (t.exhausted - Math.max(0, focus)) / t.exhausted);
	}

	/** Smoothly ramps from 0 to 1 as focus goes from {@code start} down to {@code end}. */
	public static double rampBelow(double focus, double start, double end) {
		if (focus >= start) return 0.0;
		if (focus <= end) return 1.0;
		double x = (start - focus) / (start - end);
		return x * x * (3 - 2 * x);
	}

	/** Sleep deprivation drain per second given ticks since the player last slept. */
	public static double sleepDeprivationPerSecond(long ticksAwake, MentalFocusConfig.Drain d) {
		double daysAwake = ticksAwake / TICKS_PER_DAY;
		double over = daysAwake - d.sleepDeprivationGraceDays;
		if (over <= 0) return 0.0;
		double scale = Math.min(d.sleepDeprivationMaxScale, 1.0 + over);
		return d.sleepDeprivationPerMinute * scale / SECONDS_PER_MINUTE;
	}

	/** Danger drain per second for a number of hostiles currently targeting the player. */
	public static double dangerPerSecond(int hostiles, MentalFocusConfig.Drain d) {
		if (hostiles <= 0) return 0.0;
		int extra = Math.min(hostiles, d.dangerMaxMobs) - 1;
		return (d.dangerPerMinute + extra * d.dangerPerExtraMobPerMinute) / SECONDS_PER_MINUTE;
	}

	/** Exploration fatigue drain per second given seconds of continuous exploration. */
	public static double explorationPerSecond(int exploringSeconds, MentalFocusConfig.Drain d) {
		double minutes = exploringSeconds / SECONDS_PER_MINUTE;
		if (minutes <= d.explorationGraceMinutes) return 0.0;
		// Ease in over two minutes so fatigue does not start abruptly.
		double ease = Math.min(1.0, (minutes - d.explorationGraceMinutes) / 2.0);
		return d.explorationPerMinute * ease / SECONDS_PER_MINUTE;
	}

	/** Instant loss for a damage event. */
	public static double damageLoss(float damage, boolean stressed, MentalFocusConfig.Drain d) {
		if (damage <= 0) return 0.0;
		double hearts = damage / 2.0;
		double perHeart = d.damagePerHeart + (stressed ? d.repeatedDamageBonusPerHeart : 0.0);
		return Math.min(25.0, hearts * perHeart) * d.globalMultiplier;
	}

	/** Recovery per second while resting. */
	public static double restPerSecond(boolean safeZone, boolean campfire, boolean seated, MentalFocusConfig.Recovery r) {
		double perMinute = r.restPerMinute;
		if (safeZone) perMinute += r.safeZonePerMinute;
		if (campfire) perMinute += r.campfirePerMinute;
		if (seated) perMinute += r.seatedPerMinute;
		return perMinute * r.globalMultiplier / SECONDS_PER_MINUTE;
	}

	public static double lerp(double a, double b, double t) {
		return a + (b - a) * Math.max(0.0, Math.min(1.0, t));
	}
}
