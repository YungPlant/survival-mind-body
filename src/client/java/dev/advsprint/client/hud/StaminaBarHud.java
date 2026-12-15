package dev.advsprint.client.hud;

import dev.advsprint.AdvancedSprintStamina;
import dev.advsprint.client.ClientStaminaState;
import dev.advsprint.config.ConfigManager;
import dev.advsprint.config.StaminaConfig;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudStatusBarHeightRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import java.util.Locale;

/**
 * Minimal horizontal stamina bar drawn with plain fills (no textures, nothing of vanilla or other mods replaced).
 *
 * <p>Animations: the fill eases towards the server value, a pale "trail" shows recently spent stamina and drains a
 * moment later, colours blend progressively green → yellow → orange → red, a soft light sweeps across the bar while
 * the sprint is active (with a short flash when it starts), and the bar pulses gently when stamina is almost gone.
 */
public final class StaminaBarHud implements HudElement {
	public static final Identifier ID = AdvancedSprintStamina.id("stamina_bar");
	/** Left edge of the hotbar relative to the screen centre: where vanilla draws the hearts. */
	private static final int HOTBAR_LEFT_OFFSET = 91;
	private static final float TRAIL_HOLD_SECONDS = 0.45F;

	private float displayed = 1.0F;
	private float trail = 1.0F;
	private float trailHold;
	private long lastFrameNanos;

	private String colorsSource;
	private int[] gradient;
	private int background;
	private int border;
	private int accent;

	/** Height reserved in Fabric's left status-bar stack; 0 when not drawn there. */
	public int statusBarHeight() {
		StaminaConfig.Hud hud = ConfigManager.get().hud;

		if (!isStatusBarMode(hud) || !shouldRender(hud)) {
			return 0;
		}

		return hud.separation + hud.height + 1;
	}

	private static boolean isStatusBarMode(StaminaConfig.Hud hud) {
		return "STATUS_BAR".equalsIgnoreCase(hud.position);
	}

	private boolean shouldRender(StaminaConfig.Hud hud) {
		LocalPlayer player = Minecraft.getInstance().player;

		if (!hud.visible || player == null || !ClientStaminaState.synced() || ClientStaminaState.exempt() || player.isSpectator()) {
			return false;
		}

		return !(hud.hideWhenFull && ClientStaminaState.fraction() >= 1.0F && displayed >= 0.999F && !ClientStaminaState.sprinting());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		StaminaConfig.Hud hud = ConfigManager.get().hud;
		float dt = frameDelta();

		if (!shouldRender(hud)) {
			// Keep the animation in sync so the bar does not "replay" a change when it reappears.
			displayed = trail = ClientStaminaState.fraction();
			return;
		}

		animate(hud, dt);
		refreshColors(hud.colors);

		int width = hud.width;
		int height = hud.height;
		int x;
		int y;

		if (isStatusBarMode(hud)) {
			x = graphics.guiWidth() / 2 - HOTBAR_LEFT_OFFSET + hud.offsetX;
			y = graphics.guiHeight() - HudStatusBarHeightRegistry.getHeight(ID) + hud.separation + hud.offsetY;
		} else {
			int[] pos = anchoredPosition(hud.position, graphics.guiWidth(), graphics.guiHeight(), width, height);
			x = pos[0] + hud.offsetX;
			y = pos[1] + hud.offsetY;
		}

		draw(graphics, x, y, width, height);

		if (hud.showPercentage) {
			String text = Math.round(ClientStaminaState.fraction() * 100) + "%";
			graphics.text(Minecraft.getInstance().font, text, x + width + 3, y + (height - 8) / 2, 0xFFFFFFFF, true);
		}
	}

	private float frameDelta() {
		long now = System.nanoTime();
		float dt = lastFrameNanos == 0 ? 0.0F : (now - lastFrameNanos) / 1.0E9F;
		lastFrameNanos = now;
		return Math.clamp(dt, 0.0F, 0.1F);
	}

	private void animate(StaminaConfig.Hud hud, float dt) {
		float target = ClientStaminaState.fraction();
		float speed = (float) hud.animationSpeed;

		// Exponential easing: frame-rate independent, never overshoots.
		displayed += (target - displayed) * (1.0F - (float) Math.exp(-speed * dt));

		if (Math.abs(target - displayed) < 0.0005F) {
			displayed = target;
		}

		if (displayed >= trail) {
			trail = displayed;
			trailHold = TRAIL_HOLD_SECONDS;
		} else if (trailHold > 0) {
			trailHold -= dt;
		} else {
			trail += (displayed - trail) * (1.0F - (float) Math.exp(-speed * 0.4F * dt));
		}
	}

	private void draw(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
		float seconds = (System.nanoTime() % 3_600_000_000_000L) / 1.0E9F;
		float fraction = displayed;
		boolean sprinting = ClientStaminaState.sprinting();
		boolean locked = ClientStaminaState.locked();
		boolean nearlyEmpty = ClientStaminaState.fraction() < 0.10F || locked;

		int innerX = x + 1;
		int innerY = y + 1;
		int innerW = width - 2;
		int innerH = height - 2;
		int fillW = Math.round(innerW * fraction);
		int trailW = Math.round(innerW * Math.max(trail, fraction));

		int fillColor = colorFor(fraction);

		if (locked) {
			// Exhausted: slightly washed out until the sprint becomes available again.
			fillColor = mix(fillColor, 0xFF8A8A8A, 0.35F);
		}

		float pulse = nearlyEmpty ? 0.5F + 0.5F * Mth.sin(seconds * (float) Math.PI * 2.0F * 1.25F) : 0.0F;

		if (nearlyEmpty) {
			fillColor = withAlpha(fillColor, 0.65F + 0.35F * pulse);
		}

		// Border: tinted by the sprint accent (flash on activation) or by red when nearly empty.
		int borderColor = border;

		if (sprinting) {
			float flash = Math.max(0.0F, 1.0F - ClientStaminaState.secondsSinceSprintChange() / 0.35F);
			borderColor = mix(border, accent, 0.6F + 0.4F * flash);
		} else if (nearlyEmpty) {
			borderColor = mix(border, gradient[3], 0.25F + 0.45F * pulse);
		}

		graphics.fill(x, y, x + width, y + height, borderColor);
		graphics.fill(innerX, innerY, innerX + innerW, innerY + innerH, background);

		if (trailW > fillW) {
			graphics.fill(innerX + fillW, innerY, innerX + trailW, innerY + innerH, withAlpha(mix(fillColor, 0xFFFFFFFF, 0.55F), 0.55F));
		}

		if (fillW > 0) {
			graphics.fill(innerX, innerY, innerX + fillW, innerY + innerH, fillColor);

			if (innerH >= 3) {
				graphics.fill(innerX, innerY, innerX + fillW, innerY + 1, withAlpha(mix(fillColor, 0xFFFFFFFF, 0.35F), alpha(fillColor)));
				graphics.fill(innerX, innerY + innerH - 1, innerX + fillW, innerY + innerH, withAlpha(mix(fillColor, 0xFF000000, 0.25F), alpha(fillColor)));
			}

			if (sprinting) {
				// Soft light sweeping along the filled part while the sprint is active.
				int band = Math.max(3, innerW / 12);
				float period = 0.9F;
				float phase = (seconds % period) / period;
				int bandX = innerX - band + Math.round((fillW + band) * phase);
				int from = Math.max(innerX, bandX);
				int to = Math.min(innerX + fillW, bandX + band);

				if (to > from) {
					graphics.fill(from, innerY, to, innerY + innerH, 0x55FFFFFF);
				}
			}
		}

		// Subtle notches at 25 / 50 / 75 % marking the stamina levels.
		for (int i = 1; i <= 3; i++) {
			int notchX = innerX + Math.round(innerW * i / 4.0F);
			graphics.fill(notchX, innerY, notchX + 1, innerY + innerH, 0x38000000);
		}
	}

	private static int[] anchoredPosition(String anchor, int screenW, int screenH, int width, int height) {
		String key = anchor.toUpperCase(Locale.ROOT);
		int margin = 4;

		return switch (key) {
			case "TOP_LEFT" -> new int[] {margin, margin};
			case "TOP_CENTER" -> new int[] {(screenW - width) / 2, margin};
			case "TOP_RIGHT" -> new int[] {screenW - width - margin, margin};
			case "BOTTOM_LEFT" -> new int[] {margin, screenH - height - margin};
			case "BOTTOM_CENTER" -> new int[] {(screenW - width) / 2, screenH - height - margin};
			case "BOTTOM_RIGHT" -> new int[] {screenW - width - margin, screenH - height - margin};
			// ABOVE_HOTBAR and unknown values: centred, above the vanilla status bars.
			default -> new int[] {(screenW - width) / 2, screenH - 59 - height};
		};
	}

	// ---- Colours ----

	private void refreshColors(StaminaConfig.Colors colors) {
		String source = colors.high + colors.medium + colors.low + colors.critical + colors.background + colors.border + colors.sprintAccent;

		if (source.equals(colorsSource)) {
			return;
		}

		colorsSource = source;
		gradient = new int[] {
				parse(colors.high, 0xFF4ADE6B),
				parse(colors.medium, 0xFFF2D543),
				parse(colors.low, 0xFFF59B3A),
				parse(colors.critical, 0xFFE5484D)
		};
		background = parse(colors.background, 0xB0101418);
		border = parse(colors.border, 0xFF2A2F36);
		accent = parse(colors.sprintAccent, 0xFFF4FBFF);
	}

	/** Progressive colour: green ≥ 75 %, then blends to yellow (50 %), orange (25 %) and red (≤ 10 %). */
	int colorFor(float fraction) {
		if (fraction >= 0.75F) return gradient[0];
		if (fraction >= 0.50F) return mix(gradient[1], gradient[0], (fraction - 0.50F) / 0.25F);
		if (fraction >= 0.25F) return mix(gradient[2], gradient[1], (fraction - 0.25F) / 0.25F);
		if (fraction >= 0.10F) return mix(gradient[3], gradient[2], (fraction - 0.10F) / 0.15F);
		return gradient[3];
	}

	static int parse(String value, int fallback) {
		if (value == null) return fallback;
		String hex = value.trim();
		if (hex.startsWith("#")) hex = hex.substring(1);

		try {
			if (hex.length() == 6) return 0xFF000000 | Integer.parseUnsignedInt(hex, 16);
			if (hex.length() == 8) return Integer.parseUnsignedInt(hex, 16);
		} catch (NumberFormatException ignored) {
			// fall through to the default colour
		}

		return fallback;
	}

	static int mix(int from, int to, float t) {
		t = Math.clamp(t, 0.0F, 1.0F);
		int a = Math.round(Mth.lerp(t, (from >>> 24) & 0xFF, (to >>> 24) & 0xFF));
		int r = Math.round(Mth.lerp(t, (from >>> 16) & 0xFF, (to >>> 16) & 0xFF));
		int g = Math.round(Mth.lerp(t, (from >>> 8) & 0xFF, (to >>> 8) & 0xFF));
		int b = Math.round(Mth.lerp(t, from & 0xFF, to & 0xFF));
		return a << 24 | r << 16 | g << 8 | b;
	}

	private static float alpha(int color) {
		return ((color >>> 24) & 0xFF) / 255.0F;
	}

	private static int withAlpha(int color, float alpha) {
		return Math.round(Math.clamp(alpha, 0.0F, 1.0F) * 255) << 24 | (color & 0xFFFFFF);
	}
}
