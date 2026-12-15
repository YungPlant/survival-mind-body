package dev.advsprint.stamina;

/** Named stamina ranges, from full to empty. */
public enum StaminaLevel {
	/** 100-75%. */
	HIGH(0.75F),
	/** 75-50%. */
	NORMAL(0.50F),
	/** 50-25%. */
	LOW(0.25F),
	/** 25-10%. */
	CRITICAL(0.10F),
	/** 10-0%. */
	EXHAUSTED(0.0F);

	private final float lowerBound;

	StaminaLevel(float lowerBound) {
		this.lowerBound = lowerBound;
	}

	/** Inclusive lower bound of this level as a fraction of the maximum. */
	public float lowerBound() {
		return lowerBound;
	}

	public static StaminaLevel fromFraction(float fraction) {
		for (StaminaLevel level : values()) {
			if (fraction >= level.lowerBound) {
				return level;
			}
		}

		return EXHAUSTED;
	}
}
