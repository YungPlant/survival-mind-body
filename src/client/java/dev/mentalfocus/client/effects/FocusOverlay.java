package dev.mentalfocus.client.effects;

import dev.mentalfocus.MentalFocus;
import dev.mentalfocus.client.ClientFocusState;
import dev.mentalfocus.config.ConfigManager;
import dev.mentalfocus.config.MentalFocusConfig;
import dev.mentalfocus.focus.FocusMath;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * Full-screen atmospheric overlay: vignette, edge haze, darkening, heartbeat pulse and micro-sleep blinks.
 * The center of the screen is never covered: the textures are transparent in the middle and every alpha is capped.
 */
public final class FocusOverlay implements HudElement {
	private static final Identifier VIGNETTE = MentalFocus.id("textures/gui/vignette.png");
	private static final Identifier HAZE = MentalFocus.id("textures/gui/haze.png");
	private static final int TEX = 256;

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		if (!FocusEffects.enabled()) return;
		MentalFocusConfig.Visuals v = ConfigManager.get().visuals;
		float partial = graphics.deltaTracker().getGameTimeDeltaPartialTick(false);
		float i = ClientFocusState.impairment(partial);
		float blink = ClientFocusState.blink(partial);
		if (i <= 0.001f && blink <= 0.001f) return;

		if (FocusEffects.blurRadius() > 0) {
			// Vanilla's GUI blur pass (same one menus use). It blurs everything rendered before the HUD, i.e. the world.
			graphics.blurBeforeThisStratum();
		}

		int w = graphics.guiWidth();
		int h = graphics.guiHeight();
		float intensity = (float) v.vignetteIntensity;

		float pulse = 0f;
		if (v.pulseEnabled && i > 0.55f) {
			pulse = ClientFocusState.pulse(partial) * Math.clamp((i - 0.55f) / 0.25f, 0f, 1f);
		}

		// 1. Edge haze ("loss of sharpness") from low focus onward.
		if (v.blurEnabled) {
			float haze = (float) FocusMath.rampBelow(-i, -0.25, -0.85) * 0.5f;
			if (haze > 0.003f) {
				float t = ClientFocusState.time(partial) / 20f;
				// Slowly drifting, slightly zoomed haze so it feels alive, never static.
				graphics.pose().pushMatrix();
				float zoom = 1.08f + Mth.sin(t * 0.21f) * 0.03f;
				graphics.pose().translate(w / 2f + Mth.sin(t * 0.17f) * 6f, h / 2f + Mth.cos(t * 0.13f) * 4f);
				graphics.pose().scale(zoom, zoom);
				graphics.pose().translate(-w / 2f, -h / 2f);
				graphics.blit(GuiPipeline.TEXTURED, HAZE, 0, 0, 0f, 0f, w, h, TEX, TEX, TEX, TEX, ARGB.colorFromFloat(haze, 0.80f, 0.82f, 0.88f));
				graphics.pose().popMatrix();
			}
		}

		// 2. Global dimming (perception dulls) — capped low so the game stays readable.
		float dim = (float) FocusMath.rampBelow(-i, -0.45, -1.0) * 0.16f + pulse * 0.05f;
		dim = Math.min(0.22f, dim * Math.max(0.5f, intensity));
		if (dim > 0.003f) graphics.fill(0, 0, w, h, ARGB.colorFromFloat(dim, 0.02f, 0.02f, 0.04f));

		// 3. Vignette: soft at 75-50, deeper below, intensified by the pulse.
		float vig = Math.min(1f, i * 1.35f) * intensity * (1f + pulse * 0.30f);
		if (vig > 0.003f) {
			float a = Math.min(0.95f, vig);
			graphics.blit(GuiPipeline.TEXTURED, VIGNETTE, 0, 0, 0f, 0f, w, h, TEX, TEX, TEX, TEX, ARGB.colorFromFloat(a, 0f, 0f, 0f));
		}
		// Tunnel: a second, tighter vignette at critical/exhausted levels.
		float tunnel = (float) FocusMath.rampBelow(-i, -0.60, -1.0) * intensity * (0.75f + pulse * 0.25f);
		if (tunnel > 0.003f) {
			float a = Math.min(0.85f, tunnel * 0.85f);
			// Sample only the inner part of the texture, stretched over the whole screen: the dark ring moves
			// inwards while the quad still covers every pixel (no hard edges).
			int crop = Math.round(Mth.lerp(Math.min(1f, tunnel), 0f, 40f));
			int src = TEX - crop * 2;
			graphics.blit(GuiPipeline.TEXTURED, VIGNETTE, 0, 0, crop, crop, w, h, src, src, TEX, TEX, ARGB.colorFromFloat(a, 0.03f, 0f, 0.01f));
		}

		// 4. Micro-sleep blink: eyelids closing from top and bottom, never fully closed.
		if (blink > 0.001f) {
			float b = blink * blink * (3 - 2 * blink);
			int lid = (int) (h * 0.36f * b);
			int black = ARGB.colorFromFloat(0.92f, 0f, 0f, 0f);
			graphics.fillGradient(0, 0, w, lid, black, black);
			graphics.fillGradient(0, lid, w, lid + 24, black, 0);
			graphics.fillGradient(0, h - lid - 24, w, h - lid, 0, black);
			graphics.fillGradient(0, h - lid, w, h, black, black);
			graphics.fill(0, 0, w, h, ARGB.colorFromFloat(0.25f * b, 0f, 0f, 0f));
		}
	}
}
