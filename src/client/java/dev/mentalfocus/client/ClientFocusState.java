package dev.mentalfocus.client;

import dev.mentalfocus.config.ConfigManager;
import dev.mentalfocus.config.MentalFocusConfig;
import dev.mentalfocus.focus.FocusAttachments;
import dev.mentalfocus.focus.FocusMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/**
 * Client-side view of the local player's focus. Values are smoothed once per tick and interpolated with the
 * partial tick when rendering, so every visual transition is continuous. Holds only primitives: nothing to leak.
 */
public final class ClientFocusState {
	/** Real focus as synced from the server. */
	private static float target = FocusMath.MAX;
	/** Animated value shown by the bar (eases towards target). */
	private static float shown = FocusMath.MAX, prevShown = FocusMath.MAX;
	/** Delayed "trail" behind the bar after a loss (classic damage-trail animation). */
	private static float trail = FocusMath.MAX, prevTrail = FocusMath.MAX;
	private static int trailHold;
	/** Smoothed impairment 0..1 driving every screen effect. */
	private static float impairment, prevImpairment;
	/** Flash timers (1 → 0) for the bar animation. */
	private static float lossFlash, prevLossFlash, gainFlash, prevGainFlash;
	/** Effect clock in ticks; keeps running while the game is not paused. */
	private static long ticks;
	/** Micro-sleep "blink" at extreme exhaustion, 0..1. */
	private static float blink, prevBlink;
	private static int blinkTimer = 200, blinkPhase = -1;
	private static int heartbeatCooldown;
	private static boolean hasPlayer;

	private ClientFocusState() {
	}

	public static void reset() {
		target = shown = prevShown = trail = prevTrail = FocusMath.MAX;
		impairment = prevImpairment = 0f;
		lossFlash = prevLossFlash = gainFlash = prevGainFlash = 0f;
		blink = prevBlink = 0f;
		blinkPhase = -1;
		blinkTimer = 200;
		trailHold = 0;
		hasPlayer = false;
	}

	static void tick(Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null) {
			if (hasPlayer) reset();
			return;
		}
		if (mc.isPaused()) return;
		hasPlayer = true;
		MentalFocusConfig cfg = ConfigManager.get();

		prevShown = shown;
		prevTrail = trail;
		prevImpairment = impairment;
		prevLossFlash = lossFlash;
		prevGainFlash = gainFlash;
		prevBlink = blink;
		ticks++;

		Float synced = player.getAttached(FocusAttachments.FOCUS);
		float newTarget = synced == null ? FocusMath.MAX : synced;
		if (newTarget < target - 0.05f) {
			lossFlash = 1f;
			trailHold = 14;
		} else if (newTarget > target + 0.05f) {
			gainFlash = 1f;
		}
		target = newTarget;

		// Bar animation: quick ease towards the real value, trail lingers then drains.
		shown += (target - shown) * 0.18f;
		if (Math.abs(target - shown) < 0.01f) shown = target;
		if (trail < shown) {
			trail = shown;
		} else if (trailHold > 0) {
			trailHold--;
		} else {
			trail += (shown - trail) * 0.08f;
			if (trail - shown < 0.05f) trail = shown;
		}
		lossFlash = Math.max(0f, lossFlash - 0.06f);
		gainFlash = Math.max(0f, gainFlash - 0.04f);

		// Screen effects follow slowly: about 3-4 seconds to fully settle, so level changes never pop.
		float wanted = (float) FocusMath.impairment(target, cfg.thresholds);
		impairment += (wanted - impairment) * 0.04f;
		if (Math.abs(wanted - impairment) < 0.0005f) impairment = wanted;

		tickBlink(cfg);
		tickHeartbeat(mc, cfg);
	}

	private static void tickBlink(MentalFocusConfig cfg) {
		boolean exhausted = cfg.visuals.enabled && target < cfg.thresholds.exhausted;
		if (blinkPhase >= 0) {
			blinkPhase++;
			// 8 ticks closing, 6 hold, 12 opening.
			if (blinkPhase <= 8) blink = blinkPhase / 8f;
			else if (blinkPhase <= 14) blink = 1f;
			else if (blinkPhase <= 26) blink = 1f - (blinkPhase - 14) / 12f;
			else {
				blink = 0f;
				blinkPhase = -1;
			}
			return;
		}
		if (!exhausted) {
			blinkTimer = Math.max(blinkTimer, 200);
			return;
		}
		if (--blinkTimer <= 0) {
			blinkPhase = 0;
			// Deeper exhaustion = more frequent micro-sleeps (every ~12-30 s).
			float depth = (float) (1.0 - Math.max(0, target) / Math.max(0.01, cfg.thresholds.exhausted));
			blinkTimer = (int) Mth.lerp(depth, 600, 240) + (int) (Math.random() * 120);
		}
	}

	private static void tickHeartbeat(Minecraft mc, MentalFocusConfig cfg) {
		if (heartbeatCooldown > 0) {
			heartbeatCooldown--;
			return;
		}
		if (!cfg.visuals.soundsEnabled || target >= cfg.thresholds.critical) return;
		double depth = FocusMath.rampBelow(target, cfg.thresholds.critical, 0);
		float volume = (float) (0.18 + 0.32 * depth);
		mc.getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(SoundEvents.WARDEN_HEARTBEAT), 1.15f, volume));
		heartbeatCooldown = pulsePeriodTicks();
	}

	/** Heartbeat / vignette pulse period: slower at critical, faster at total exhaustion. */
	public static int pulsePeriodTicks() {
		MentalFocusConfig.Thresholds t = ConfigManager.get().thresholds;
		double depth = FocusMath.rampBelow(target, t.critical, 0);
		return (int) Math.round(Mth.lerp(depth, 30, 20));
	}

	public static float target() {
		return target;
	}

	public static float shown(float partial) {
		return Mth.lerp(partial, prevShown, shown);
	}

	public static float trail(float partial) {
		return Mth.lerp(partial, prevTrail, trail);
	}

	public static float impairment(float partial) {
		return Mth.lerp(partial, prevImpairment, impairment);
	}

	public static float lossFlash(float partial) {
		return Mth.lerp(partial, prevLossFlash, lossFlash);
	}

	public static float gainFlash(float partial) {
		return Mth.lerp(partial, prevGainFlash, gainFlash);
	}

	public static float blink(float partial) {
		return Mth.lerp(partial, prevBlink, blink);
	}

	/** Continuous time in ticks for animations. */
	public static float time(float partial) {
		return ticks + partial;
	}

	/** Heartbeat shaped pulse 0..1 (sharp rise, slow decay), synced to the heartbeat sound period. */
	public static float pulse(float partial) {
		int period = pulsePeriodTicks();
		float phase = ((ticks % period) + partial) / period;
		float beat = (float) Math.exp(-phase * 6.0);
		float second = phase > 0.18f ? (float) Math.exp(-(phase - 0.18f) * 9.0) * 0.55f : 0f;
		return Math.min(1f, beat + second);
	}

	public static boolean active() {
		return hasPlayer;
	}
}
