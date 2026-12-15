package dev.mentalfocus.client.effects;

import dev.mentalfocus.client.ClientFocusState;
import dev.mentalfocus.config.ConfigManager;
import dev.mentalfocus.config.MentalFocusConfig;
import dev.mentalfocus.focus.FocusMath;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/**
 * Derived effect strengths shared by the overlay and the camera mixins. Everything is a smooth function of the
 * smoothed impairment so the five focus levels blend into each other.
 */
public final class FocusEffects {
	private FocusEffects() {
	}

	public static boolean enabled() {
		Minecraft mc = Minecraft.getInstance();
		return ConfigManager.get().visuals.enabled && ClientFocusState.active() && mc.player != null
				&& mc.gameMode != null && mc.gameMode.canHurtPlayer();
	}

	/** Camera sway angles in degrees: {roll, pitch, yaw}. */
	public static float[] sway(float partial) {
		MentalFocusConfig.Visuals v = ConfigManager.get().visuals;
		if (!enabled() || !v.distortionEnabled) return null;
		float i = ClientFocusState.impairment(partial);
		float strength = (float) (FocusMath.rampBelow(-i, -0.30, -1.0) * v.distortionIntensity);
		if (strength <= 0.0005f) return null;
		float t = ClientFocusState.time(partial) / 20f;
		// Sum of incommensurate sines: smooth, never repeating, no randomness per frame.
		float roll = (Mth.sin(t * 0.61f) * 0.65f + Mth.sin(t * 0.23f + 1.3f) * 0.35f) * 2.2f * strength;
		float pitch = (Mth.sin(t * 0.47f + 0.4f) * 0.6f + Mth.sin(t * 0.17f + 2.1f) * 0.4f) * 0.9f * strength;
		float yaw = (Mth.sin(t * 0.37f + 2.7f) * 0.7f + Mth.sin(t * 0.13f) * 0.3f) * 0.8f * strength;
		// Micro-sleeps make the head "drop" slightly.
		float blink = ClientFocusState.blink(partial);
		pitch += blink * 2.5f * (float) v.distortionIntensity;
		return new float[]{roll, pitch, yaw};
	}

	/** Multiplier for the field of view: slow "breathing" tunnel effect. */
	public static float fovMultiplier(float partial) {
		MentalFocusConfig.Visuals v = ConfigManager.get().visuals;
		if (!enabled() || !v.distortionEnabled) return 1f;
		float i = ClientFocusState.impairment(partial);
		float strength = (float) (FocusMath.rampBelow(-i, -0.30, -1.0) * v.distortionIntensity);
		if (strength <= 0.0005f) return 1f;
		float t = ClientFocusState.time(partial) / 20f;
		float breathe = Mth.sin(t * 0.9f) * 0.5f + Mth.sin(t * 0.31f + 1.0f) * 0.5f;
		// Slight narrowing (tunnel vision) plus breathing.
		return 1f - 0.035f * strength + breathe * 0.022f * strength;
	}

	/** Blur radius for vanilla's blur post effect (0 = off). Only used while no screen is open. */
	public static int blurRadius() {
		MentalFocusConfig cfg = ConfigManager.get();
		if (!enabled() || !cfg.visuals.blurEnabled || !cfg.visuals.shaderBlurEnabled) return 0;
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui.screen() != null || mc.gui.hud.isHidden()) return 0;
		float target = ClientFocusState.target();
		float i = ClientFocusState.impairment(0f);
		// Real blur starts at "critical" and gets stronger at "exhausted"; the smoothed impairment gates it so
		// it only appears once the vignette has already deepened (no sudden pop).
		if (target < cfg.thresholds.exhausted && i > 0.80f) return 2;
		if (target < cfg.thresholds.critical && i > 0.58f) return 1;
		return 0;
	}
}
