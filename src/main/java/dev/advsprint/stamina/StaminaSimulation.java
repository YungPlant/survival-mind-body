package dev.advsprint.stamina;

import dev.advsprint.config.StaminaConfig;

/**
 * Pure, side-independent stamina rules for one player, advanced once per server tick. Keeping this free of
 * Minecraft classes makes it unit-testable and keeps the authoritative logic in a single place.
 */
public final class StaminaSimulation {
	public static final int TICKS_PER_SECOND = 20;

	private float stamina;
	private boolean sprinting;
	private boolean locked;
	private int regenDelayTicks;
	private int penaltyTicks;

	public StaminaSimulation(float stamina) {
		this.stamina = stamina;
	}

	/** Tick-based parameters derived from the config. */
	public record Params(float max, float drainPerTick, float regenPerTick, float standingMultiplier, int regenDelayTicks,
			float minToStart, boolean penaltyEnabled, int penaltyTicks) {
		public static Params from(StaminaConfig config) {
			StaminaConfig.Stamina s = config.stamina;
			float max = (float) s.maxStamina;
			return new Params(
					max,
					(float) (s.drainPerSecond / TICKS_PER_SECOND),
					(float) (s.regenPerSecond / TICKS_PER_SECOND),
					(float) s.regenStandingMultiplier,
					(int) Math.round(s.regenDelaySeconds * TICKS_PER_SECOND),
					(float) (max * s.minPercentToStartSprint / 100.0),
					config.penalties.enabled && config.penalties.exhaustedSpeedReduction > 0,
					(int) Math.round(config.penalties.exhaustedDurationSeconds * TICKS_PER_SECOND));
		}
	}

	/**
	 * Advances the simulation by one tick.
	 *
	 * @param params     current rules
	 * @param wantsSprint the player holds the sprint key, is running and actually moving
	 * @param moving     the player moved horizontally this tick
	 * @param consumes   whether sprinting consumes stamina (false for exempt players, e.g. creative)
	 */
	public void tick(Params params, boolean wantsSprint, boolean moving, boolean consumes) {
		stamina = Math.min(stamina, params.max());

		if (locked && stamina >= params.minToStart()) {
			locked = false;
		}

		boolean canSprint = !locked && (sprinting ? stamina > 0 : stamina >= params.minToStart());

		if (!consumes) {
			canSprint = true;
		}

		sprinting = wantsSprint && canSprint;

		if (sprinting && consumes) {
			stamina -= params.drainPerTick();
			regenDelayTicks = params.regenDelayTicks();

			if (stamina <= 0) {
				stamina = 0;
				sprinting = false;
				locked = true;

				if (params.penaltyEnabled()) {
					penaltyTicks = params.penaltyTicks();
				}
			}
		} else if (!sprinting) {
			if (regenDelayTicks > 0) {
				regenDelayTicks--;
			} else if (stamina < params.max()) {
				float rate = params.regenPerTick() * (moving ? 1.0F : params.standingMultiplier());
				stamina = Math.min(params.max(), stamina + rate);
			}
		}

		if (penaltyTicks > 0) {
			penaltyTicks--;
		}
	}

	/** Clears temporary state (on respawn or dimension change) while keeping the stamina value. */
	public void resetTransient() {
		sprinting = false;
		penaltyTicks = 0;
		regenDelayTicks = 0;
	}

	public float stamina() {
		return stamina;
	}

	public void setStamina(float stamina) {
		this.stamina = Math.max(0, stamina);
	}

	public boolean sprinting() {
		return sprinting;
	}

	/** True after stamina hit zero, until it has recovered enough to start sprinting again. */
	public boolean locked() {
		return locked;
	}

	public boolean penalized() {
		return penaltyTicks > 0;
	}

	public int penaltyTicks() {
		return penaltyTicks;
	}
}
