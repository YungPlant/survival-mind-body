package dev.mentalfocus.config;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Plain configuration model serialized to {@code config/mentalfocus.json}.
 * <p>
 * All rates are expressed in focus points (0-100) per in-game minute (1200 ticks) unless stated otherwise,
 * which keeps the numbers human-readable. Mechanics values are authoritative on the logical server; visual
 * and HUD values are read on the client.
 */
public final class MentalFocusConfig {
	public int configVersion = 1;

	public Drain drain = new Drain();
	public Recovery recovery = new Recovery();
	public Penalties penalties = new Penalties();
	public Thresholds thresholds = new Thresholds();
	public Visuals visuals = new Visuals();
	public Hud hud = new Hud();

	public static final class Drain {
		/** Global multiplier applied to every drain source. 0 disables focus loss. */
		public double globalMultiplier = 1.0;
		/** In-game days a player can stay awake before sleep deprivation starts draining focus. */
		public double sleepDeprivationGraceDays = 1.0;
		/** Drain per minute once past the grace period. Grows linearly with every extra day awake. */
		public double sleepDeprivationPerMinute = 0.6;
		/** Maximum multiplier the "extra days awake" scaling can reach. */
		public double sleepDeprivationMaxScale = 3.0;
		/** Instant focus loss per heart (2 HP) of damage taken. */
		public double damagePerHeart = 0.45;
		/** Extra instant loss per heart while the player is still "stressed" by recent hits (repeated damage). */
		public double repeatedDamageBonusPerHeart = 0.35;
		/** Seconds a hit keeps the player stressed for the repeated-damage bonus. */
		public int damageStressSeconds = 8;
		/** Drain per minute while hostile mobs are targeting the player nearby. */
		public double dangerPerMinute = 1.2;
		/** Additional drain per minute per extra hostile (beyond the first), capped by dangerMaxMobs. */
		public double dangerPerExtraMobPerMinute = 0.4;
		public int dangerMaxMobs = 5;
		/** Radius in blocks used to search for hostiles targeting the player. */
		public double dangerRadius = 16.0;
		/** Minutes of continuous active exploration (moving without resting) before exploration fatigue starts. */
		public double explorationGraceMinutes = 12.0;
		/** Drain per minute of exploration fatigue past the grace time. */
		public double explorationPerMinute = 0.5;
		/** Minimum blocks per second of horizontal movement counted as "exploring". */
		public double explorationMinSpeed = 1.5;
		/** Drain per minute caused by negative status effects (per effect, scaled by amplifier+1). */
		public Map<String, Double> effectsPerMinute = defaultEffects();
		/** Cap on combined negative effect drain per minute. */
		public double effectsMaxPerMinute = 4.0;

		private static Map<String, Double> defaultEffects() {
			Map<String, Double> map = new LinkedHashMap<>();
			map.put("minecraft:nausea", 2.0);
			map.put("minecraft:darkness", 1.5);
			map.put("minecraft:blindness", 1.5);
			map.put("minecraft:poison", 1.0);
			map.put("minecraft:wither", 1.5);
			map.put("minecraft:hunger", 0.4);
			map.put("minecraft:weakness", 0.5);
			map.put("minecraft:slowness", 0.3);
			map.put("minecraft:mining_fatigue", 0.6);
			map.put("minecraft:bad_omen", 0.3);
			return map;
		}
	}

	public static final class Recovery {
		/** Focus restored when the player wakes up after a full night of sleep. */
		public double fullSleep = 45.0;
		/** Focus restored per minute while lying in a bed (even if the night is not skipped). */
		public double inBedPerMinute = 6.0;
		/** Seconds the player must stay calm (no damage, no danger, barely moving) before resting recovery starts. */
		public int restDelaySeconds = 6;
		/** Recovery per minute while resting (standing still, sitting or sneaking still) with no danger. */
		public double restPerMinute = 2.5;
		/** Additional recovery per minute when the resting spot is a safe zone (sheltered, lit, no hostiles). */
		public double safeZonePerMinute = 1.5;
		/** Minimum block light level for a spot to count as a safe zone. */
		public int safeZoneMinLight = 8;
		/** Additional recovery per minute when resting within 4 blocks of a lit campfire. */
		public double campfirePerMinute = 2.0;
		/** Additional recovery per minute while seated (riding a boat, minecart, horse...). */
		public double seatedPerMinute = 1.0;
		/** Instant recovery when eating any food item, per hunger point restored. */
		public double foodPerNutrition = 0.25;
		/** Focus a player respawns with after dying (it never increases focus beyond what it was, unless lower than this). */
		public double respawnFocus = 70.0;
		/** Minimum in-game ticks between two full-sleep bonuses (prevents bed spamming). */
		public int fullSleepCooldownTicks = 6000;
		/** Global multiplier applied to every recovery source. */
		public double globalMultiplier = 1.0;
	}

	public static final class Penalties {
		/** Enables gameplay penalties (attribute modifiers) when focus is very low. */
		public boolean enabled = true;
		/** Focus percentage under which penalties apply. */
		public double threshold = 10.0;
		/** Relative block break speed reduction (0.2 = -20%). */
		public double miningSpeed = 0.20;
		/** Relative movement speed reduction. */
		public double movementSpeed = 0.06;
		/** Relative attack speed reduction. */
		public double attackSpeed = 0.10;
	}

	public static final class Thresholds {
		/** Below this the vignette starts (moderately low focus). */
		public double moderate = 75.0;
		/** Below this the vignette deepens and distortion/blur begins (low focus). */
		public double low = 50.0;
		/** Below this the state is critical. */
		public double critical = 25.0;
		/** Below this the player is mentally exhausted. */
		public double exhausted = 10.0;
	}

	public static final class Visuals {
		public boolean enabled = true;
		/** Multiplier for the vignette strength (0 - 2). */
		public double vignetteIntensity = 1.0;
		/** Edge haze / pseudo-blur and desaturation overlay. */
		public boolean blurEnabled = true;
		/** Uses Minecraft's post-processing blur when focus is critical (heavier; can be disabled). */
		public boolean shaderBlurEnabled = true;
		/** Subtle camera sway and FOV breathing at low focus. */
		public boolean distortionEnabled = true;
		/** Multiplier for camera sway / FOV distortion strength (0 - 2). */
		public double distortionIntensity = 1.0;
		/** Slow heartbeat pulse of the vignette when critical. */
		public boolean pulseEnabled = true;
		/** Ambient heartbeat / tinnitus-like sounds at critical focus. */
		public boolean soundsEnabled = true;
	}

	public static final class Hud {
		public boolean showBar = true;
		/** Anchor: ABOVE_HOTBAR, TOP_LEFT, TOP_CENTER, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT. */
		public String position = "ABOVE_HOTBAR";
		public int offsetX = 0;
		public int offsetY = 0;
		/** Bar width in GUI pixels. */
		public int width = 81;
		public boolean showPercentage = true;
		/** Hide the bar while focus is full and stable. */
		public boolean hideWhenFull = false;
	}

	/** Clamps values to sane ranges so a broken file never breaks the game. */
	public void sanitize() {
		if (drain == null) drain = new Drain();
		if (recovery == null) recovery = new Recovery();
		if (penalties == null) penalties = new Penalties();
		if (thresholds == null) thresholds = new Thresholds();
		if (visuals == null) visuals = new Visuals();
		if (hud == null) hud = new Hud();
		if (drain.effectsPerMinute == null) drain.effectsPerMinute = Drain.defaultEffects();

		drain.globalMultiplier = clamp(drain.globalMultiplier, 0, 10);
		drain.sleepDeprivationGraceDays = clamp(drain.sleepDeprivationGraceDays, 0, 100);
		drain.sleepDeprivationMaxScale = clamp(drain.sleepDeprivationMaxScale, 1, 20);
		drain.damageStressSeconds = (int) clamp(drain.damageStressSeconds, 0, 120);
		drain.dangerMaxMobs = (int) clamp(drain.dangerMaxMobs, 1, 50);
		drain.dangerRadius = clamp(drain.dangerRadius, 1, 64);
		drain.explorationGraceMinutes = clamp(drain.explorationGraceMinutes, 0, 1000);
		drain.explorationMinSpeed = clamp(drain.explorationMinSpeed, 0, 50);
		recovery.globalMultiplier = clamp(recovery.globalMultiplier, 0, 10);
		recovery.restDelaySeconds = (int) clamp(recovery.restDelaySeconds, 0, 600);
		recovery.safeZoneMinLight = (int) clamp(recovery.safeZoneMinLight, 0, 15);
		recovery.respawnFocus = clamp(recovery.respawnFocus, 0, 100);
		recovery.fullSleepCooldownTicks = (int) clamp(recovery.fullSleepCooldownTicks, 0, 240000);
		penalties.threshold = clamp(penalties.threshold, 0, 100);
		penalties.miningSpeed = clamp(penalties.miningSpeed, 0, 0.9);
		penalties.movementSpeed = clamp(penalties.movementSpeed, 0, 0.9);
		penalties.attackSpeed = clamp(penalties.attackSpeed, 0, 0.9);
		visuals.vignetteIntensity = clamp(visuals.vignetteIntensity, 0, 2);
		visuals.distortionIntensity = clamp(visuals.distortionIntensity, 0, 2);
		hud.width = (int) clamp(hud.width, 20, 400);
		if (hud.position == null) hud.position = "ABOVE_HOTBAR";

		// Thresholds must be strictly descending.
		thresholds.moderate = clamp(thresholds.moderate, 1, 100);
		thresholds.low = clamp(thresholds.low, 0.75, thresholds.moderate - 0.25);
		thresholds.critical = clamp(thresholds.critical, 0.5, thresholds.low - 0.25);
		thresholds.exhausted = clamp(thresholds.exhausted, 0, thresholds.critical - 0.25);
	}

	private static double clamp(double v, double min, double max) {
		if (Double.isNaN(v)) return min;
		return Math.max(min, Math.min(max, v));
	}
}
