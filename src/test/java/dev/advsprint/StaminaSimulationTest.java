package dev.advsprint;

import dev.advsprint.config.StaminaConfig;
import dev.advsprint.stamina.MovementState;
import dev.advsprint.stamina.StaminaLevel;
import dev.advsprint.stamina.StaminaSimulation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StaminaSimulationTest {
	private static StaminaSimulation.Params defaults() {
		StaminaConfig config = new StaminaConfig();
		config.validate();
		return StaminaSimulation.Params.from(config);
	}

	private static void run(StaminaSimulation sim, StaminaSimulation.Params p, int ticks, boolean wants, boolean moving) {
		for (int i = 0; i < ticks; i++) {
			sim.tick(p, wants, moving, true);
		}
	}

	@Test
	void sprintDrainsAtConfiguredRate() {
		StaminaSimulation.Params p = defaults();
		StaminaSimulation sim = new StaminaSimulation(100);
		run(sim, p, 20, true, true); // 1 s at 10/s
		assertEquals(90.0F, sim.stamina(), 0.01F);
		assertTrue(sim.sprinting());
	}

	@Test
	void walkingAndRunningDoNotDrain() {
		StaminaSimulation.Params p = defaults();
		StaminaSimulation sim = new StaminaSimulation(100);
		run(sim, p, 200, false, true);
		assertEquals(100.0F, sim.stamina(), 0.0001F);
		assertFalse(sim.sprinting());
	}

	@Test
	void depletionStopsSprintLocksAndPenalizes() {
		StaminaSimulation.Params p = defaults();
		StaminaSimulation sim = new StaminaSimulation(100);
		run(sim, p, 10 * 20, true, true); // exactly 10 s empties the bar
		assertEquals(0.0F, sim.stamina(), 0.0001F);
		assertFalse(sim.sprinting());
		assertTrue(sim.locked());
		assertTrue(sim.penalized());

		// Still holding the key: no sprint while locked, stamina recovers after the delay.
		run(sim, p, 20, true, true);
		assertFalse(sim.sprinting());
		assertEquals(0.0F, sim.stamina(), 0.0001F, "regen must wait for the delay");
		run(sim, p, 20, true, true);
		assertTrue(sim.stamina() > 0);
		assertTrue(sim.stamina() < p.minToStart());
		assertFalse(sim.sprinting(), "cannot restart below the minimum");

		run(sim, p, 40, false, true);
		assertFalse(sim.penalized(), "penalty lasts 3 s by default");
		run(sim, p, 1, true, true);
		assertTrue(sim.sprinting(), "can sprint again once above the minimum");
		assertFalse(sim.locked());
	}

	@Test
	void regenWaitsForDelayAndIsFasterStandingStill() {
		StaminaSimulation.Params p = defaults();
		StaminaSimulation moving = new StaminaSimulation(100);
		StaminaSimulation still = new StaminaSimulation(100);
		run(moving, p, 40, true, true);
		run(still, p, 40, true, true);
		assertEquals(80.0F, moving.stamina(), 0.01F);

		run(moving, p, 20, false, true);
		run(still, p, 20, false, false);
		assertEquals(80.0F, moving.stamina(), 0.01F, "1 s delay before recovery");
		assertEquals(80.0F, still.stamina(), 0.01F);

		run(moving, p, 20, false, true);
		run(still, p, 20, false, false);
		assertEquals(92.0F, moving.stamina(), 0.01F);
		assertEquals(100.0F, still.stamina(), 0.01F);
	}

	@Test
	void noRegenWhileSprinting() {
		StaminaSimulation.Params p = defaults();
		StaminaSimulation sim = new StaminaSimulation(50);
		float before = sim.stamina();
		run(sim, p, 5, true, false);
		assertTrue(sim.stamina() < before);
	}

	@Test
	void cannotStartBelowMinimum() {
		StaminaSimulation.Params p = defaults();
		StaminaSimulation sim = new StaminaSimulation(10); // below 15 %
		run(sim, p, 1, true, true);
		assertFalse(sim.sprinting());
	}

	@Test
	void exemptPlayersSprintWithoutConsuming() {
		StaminaSimulation.Params p = defaults();
		StaminaSimulation sim = new StaminaSimulation(5);
		sim.tick(p, true, true, false);
		assertTrue(sim.sprinting());
		assertEquals(5.0F, sim.stamina(), 0.0001F);
	}

	@Test
	void levels() {
		assertEquals(StaminaLevel.HIGH, StaminaLevel.fromFraction(1.0F));
		assertEquals(StaminaLevel.HIGH, StaminaLevel.fromFraction(0.75F));
		assertEquals(StaminaLevel.NORMAL, StaminaLevel.fromFraction(0.6F));
		assertEquals(StaminaLevel.LOW, StaminaLevel.fromFraction(0.3F));
		assertEquals(StaminaLevel.CRITICAL, StaminaLevel.fromFraction(0.15F));
		assertEquals(StaminaLevel.EXHAUSTED, StaminaLevel.fromFraction(0.05F));
	}

	@Test
	void speedMultipliers() {
		StaminaConfig.Movement m = new StaminaConfig.Movement();
		assertEquals(1.0, MovementState.WALK.speedMultiplier(m, 0), 1e-9);
		assertEquals(1.0, MovementState.RUN.speedMultiplier(m, 0), 1e-9);
		assertEquals(1.35, MovementState.SPRINT.speedMultiplier(m, 0), 1e-9);
		assertEquals(0.9, MovementState.RUN.speedMultiplier(m, 0.1), 1e-9);
	}

	@Test
	void configValidationClamps() {
		StaminaConfig c = new StaminaConfig();
		c.stamina.maxStamina = -5;
		c.movement.sprintSpeedMultiplier = 0.2;
		c.penalties.exhaustedSpeedReduction = 0.9;
		c.hud = null;
		c.validate();
		assertEquals(1.0, c.stamina.maxStamina);
		assertEquals(1.0, c.movement.sprintSpeedMultiplier);
		assertEquals(0.5, c.penalties.exhaustedSpeedReduction);
		assertNotNull(c.hud);
	}
}
