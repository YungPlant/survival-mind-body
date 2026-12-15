package dev.mentalfocus.client.hud;

import dev.mentalfocus.MentalFocus;
import dev.mentalfocus.client.ClientFocusState;
import dev.mentalfocus.config.ConfigManager;
import dev.mentalfocus.config.MentalFocusConfig;
import dev.mentalfocus.focus.FocusLevel;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudStatusBarHeightRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

import java.util.Locale;

/**
 * Minimal horizontal focus bar drawn in the style of vanilla's status bars: dark frame, flat pixel fill with a
 * light top edge, threshold notches, a red "trail" when focus drops and a glint sweep when it recovers.
 */
public final class FocusBarHud implements HudElement {
	public static final Identifier ID = MentalFocus.id("focus_bar");
	private static final int BAR_HEIGHT = 7;
	/** Vertical space reserved in the left status-bar stack (bar + 2px gap). */
	private static final int STACK_HEIGHT = BAR_HEIGHT + 2;
	private static final int MARGIN = 6;

	public enum Anchor {
		ABOVE_HOTBAR, TOP_LEFT, TOP_CENTER, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT;

		static Anchor parse(String s) {
			try {
				return valueOf(s.trim().toUpperCase(Locale.ROOT));
			} catch (RuntimeException e) {
				return ABOVE_HOTBAR;
			}
		}
	}

	private boolean visible() {
		Minecraft mc = Minecraft.getInstance();
		MentalFocusConfig.Hud hud = ConfigManager.get().hud;
		if (!hud.showBar || mc.player == null || mc.gameMode == null || !mc.gameMode.canHurtPlayer()) return false;
		if (hud.hideWhenFull) {
			float partial = 1f;
			return ClientFocusState.shown(partial) < 99.95f || ClientFocusState.trail(partial) < 99.95f
					|| ClientFocusState.gainFlash(partial) > 0.01f;
		}
		return true;
	}

	/** Height contributed to the left status-bar stack; 0 when the bar is elsewhere or hidden. */
	public int statusBarHeight() {
		Anchor anchor = Anchor.parse(ConfigManager.get().hud.position);
		return anchor == Anchor.ABOVE_HOTBAR && visible() ? STACK_HEIGHT : 0;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		if (!visible()) return;
		Minecraft mc = Minecraft.getInstance();
		Font font = mc.font;
		MentalFocusConfig cfg = ConfigManager.get();
		MentalFocusConfig.Hud hud = cfg.hud;
		float partial = graphics.deltaTracker().getGameTimeDeltaPartialTick(false);

		Anchor anchor = Anchor.parse(hud.position);
		int width = anchor == Anchor.ABOVE_HOTBAR ? 81 : hud.width;
		String label = String.format(Locale.ROOT, "%d%%", Math.round(ClientFocusState.target()));
		int labelWidth = hud.showPercentage ? font.width(label) : 0;
		int gw = graphics.guiWidth(), gh = graphics.guiHeight();

		int x, y;
		boolean labelLeft;
		switch (anchor) {
			case TOP_LEFT -> { x = MARGIN; y = MARGIN; labelLeft = false; }
			case TOP_CENTER -> { x = (gw - width) / 2; y = MARGIN; labelLeft = false; }
			case TOP_RIGHT -> { x = gw - MARGIN - width; y = MARGIN; labelLeft = true; }
			case BOTTOM_LEFT -> { x = MARGIN; y = gh - MARGIN - BAR_HEIGHT; labelLeft = false; }
			case BOTTOM_RIGHT -> { x = gw - MARGIN - width; y = gh - MARGIN - BAR_HEIGHT; labelLeft = true; }
			default -> {
				x = gw / 2 - 91;
				y = gh - HudStatusBarHeightRegistry.getHeight(ID);
				labelLeft = true;
			}
		}
		x += hud.offsetX;
		y += hud.offsetY;

		drawBar(graphics, cfg, x, y, width, partial);

		if (hud.showPercentage) {
			float shown = ClientFocusState.shown(partial);
			int color = colorFor(shown, cfg.thresholds);
			float flash = ClientFocusState.lossFlash(partial);
			if (flash > 0) color = ARGB.srgbLerp(flash * 0.7f, color, 0xFFFF4040);
			int tx = labelLeft ? x - 3 - labelWidth : x + width + 3;
			int ty = y + (BAR_HEIGHT - 8) / 2;
			graphics.text(font, label, tx, ty, color, true);
		}
	}

	private static void drawBar(GuiGraphicsExtractor g, MentalFocusConfig cfg, int x, int y, int width, float partial) {
		float shown = Math.clamp(ClientFocusState.shown(partial), 0f, 100f);
		float trail = Math.clamp(ClientFocusState.trail(partial), 0f, 100f);
		float loss = ClientFocusState.lossFlash(partial);
		float gain = ClientFocusState.gainFlash(partial);
		int innerX = x + 1, innerY = y + 1, innerW = width - 2, innerH = BAR_HEIGHT - 2;

		// Frame: vanilla-like near-black border, slightly lifted when critical pulses.
		int frame = 0xFF101010;
		if (ClientFocusState.target() < cfg.thresholds.critical) {
			float p = ClientFocusState.pulse(partial);
			frame = ARGB.srgbLerp(p * 0.55f, frame, 0xFF6A1010);
		}
		g.fill(x, y, x + width, y + BAR_HEIGHT, frame);
		g.fill(innerX, innerY, innerX + innerW, innerY + innerH, 0xFF2B2B33);
		g.fill(innerX, innerY + innerH - 1, innerX + innerW, innerY + innerH, 0xFF22222A);

		int fillW = Math.round(innerW * shown / 100f);
		int trailW = Math.round(innerW * trail / 100f);

		// Loss trail.
		if (trailW > fillW) {
			int trailColor = ARGB.srgbLerp(loss, 0xFF8A2A22, 0xFFFFE0D0);
			g.fill(innerX + fillW, innerY, innerX + trailW, innerY + innerH, trailColor);
		}

		if (fillW > 0) {
			int base = colorFor(shown, cfg.thresholds);
			int top = ARGB.srgbLerp(0.35f, base, 0xFFFFFFFF);
			int bottom = ARGB.srgbLerp(0.35f, base, 0xFF000000);
			g.fill(innerX, innerY, innerX + fillW, innerY + innerH, base);
			g.fill(innerX, innerY, innerX + fillW, innerY + 1, top);
			g.fill(innerX, innerY + innerH - 1, innerX + fillW, innerY + innerH, bottom);

			// Recovery glint sweeping across the filled part.
			if (gain > 0.01f) {
				float pos = 1f - gain;
				int gx = innerX + Math.round((fillW + 8) * pos) - 8;
				int a = (int) (Mth.sin(gain * (float) Math.PI) * 170);
				for (int k = 0; k < 6; k++) {
					int px = gx + k;
					if (px < innerX || px >= innerX + fillW) continue;
					int alpha = (int) (a * (1f - Math.abs(k - 2.5f) / 3.5f));
					g.fill(px, innerY, px + 1, innerY + innerH, ARGB.color(alpha, 255, 255, 255));
				}
			}
		}

		// Threshold notches (subtle), like the segment dividers of vanilla bars.
		MentalFocusConfig.Thresholds t = cfg.thresholds;
		notch(g, innerX, innerY, innerW, innerH, t.moderate);
		notch(g, innerX, innerY, innerW, innerH, t.low);
		notch(g, innerX, innerY, innerW, innerH, t.critical);
		notch(g, innerX, innerY, innerW, innerH, t.exhausted);
	}

	private static void notch(GuiGraphicsExtractor g, int x, int y, int w, int h, double value) {
		if (value <= 0 || value >= 100) return;
		int nx = x + (int) Math.round(w * value / 100.0);
		g.fill(nx, y + 1, nx + 1, y + h - 1, 0x55000000);
	}

	/** Smooth green → yellow → orange → red ramp following the configured thresholds. */
	static int colorFor(float focus, MentalFocusConfig.Thresholds t) {
		int green = FocusLevel.NORMAL.color(), yellow = FocusLevel.MODERATE.color(), orange = FocusLevel.LOW.color();
		int red = FocusLevel.CRITICAL.color(), deep = FocusLevel.EXHAUSTED.color();
		if (focus >= t.moderate) return green;
		float band = 3f; // blend width in percent around each threshold
		if (focus >= t.low) return blend(focus, (float) t.moderate, band, green, yellow);
		if (focus >= t.critical) return blend(focus, (float) t.low, band, yellow, orange);
		if (focus >= t.exhausted) return blend(focus, (float) t.critical, band, orange, red);
		return blend(focus, (float) t.exhausted, band, red, deep);
	}

	private static int blend(float focus, float threshold, float band, int above, int below) {
		float k = Math.clamp((threshold - focus) / band, 0f, 1f);
		return ARGB.srgbLerp(0.5f + 0.5f * k, above, below);
	}
}
