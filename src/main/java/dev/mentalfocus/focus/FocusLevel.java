package dev.mentalfocus.focus;

import dev.mentalfocus.config.MentalFocusConfig;

/** Discrete focus states, derived from configurable thresholds. */
public enum FocusLevel {
	NORMAL(0xFF5FD068),
	MODERATE(0xFFE3D04A),
	LOW(0xFFEB9A3A),
	CRITICAL(0xFFE0513C),
	EXHAUSTED(0xFFB8202A);

	private final int color;

	FocusLevel(int color) {
		this.color = color;
	}

	public int color() {
		return color;
	}

	public static FocusLevel of(double focus, MentalFocusConfig.Thresholds t) {
		if (focus < t.exhausted) return EXHAUSTED;
		if (focus < t.critical) return CRITICAL;
		if (focus < t.low) return LOW;
		if (focus < t.moderate) return MODERATE;
		return NORMAL;
	}
}
