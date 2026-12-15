package dev.mentalfocus;

import dev.mentalfocus.config.ConfigManager;
import dev.mentalfocus.config.MentalFocusConfig;
import dev.mentalfocus.focus.FocusLevel;
import dev.mentalfocus.focus.FocusMath;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FocusMathTest {
	private final MentalFocusConfig cfg = new MentalFocusConfig();

	@Test
	void levelsFollowThresholds() {
		assertEquals(FocusLevel.NORMAL, FocusLevel.of(100, cfg.thresholds));
		assertEquals(FocusLevel.NORMAL, FocusLevel.of(75, cfg.thresholds));
		assertEquals(FocusLevel.MODERATE, FocusLevel.of(74.9, cfg.thresholds));
		assertEquals(FocusLevel.LOW, FocusLevel.of(49, cfg.thresholds));
		assertEquals(FocusLevel.CRITICAL, FocusLevel.of(24, cfg.thresholds));
		assertEquals(FocusLevel.EXHAUSTED, FocusLevel.of(9.99, cfg.thresholds));
		assertEquals(FocusLevel.EXHAUSTED, FocusLevel.of(0, cfg.thresholds));
	}

	@Test
	void impairmentIsContinuousAndMonotonic() {
		double prev = -1;
		for (double f = 100; f >= 0; f -= 0.05) {
			double v = FocusMath.impairment(f, cfg.thresholds);
			assertTrue(v >= prev - 1e-9, "impairment must not decrease as focus drops (focus=" + f + ")");
			assertTrue(v - Math.max(prev, 0) < 0.01, "no abrupt jumps (focus=" + f + ")");
			prev = v;
		}
		assertEquals(0.0, FocusMath.impairment(80, cfg.thresholds));
		assertEquals(1.0, FocusMath.impairment(0, cfg.thresholds), 1e-9);
		assertTrue(FocusMath.impairment(0, cfg.thresholds) <= 1.0);
	}

	@Test
	void sleepDeprivationRespectsGrace() {
		assertEquals(0.0, FocusMath.sleepDeprivationPerSecond(12000, cfg.drain));
		assertEquals(0.0, FocusMath.sleepDeprivationPerSecond(24000, cfg.drain));
		double day2 = FocusMath.sleepDeprivationPerSecond(36000, cfg.drain);
		double day4 = FocusMath.sleepDeprivationPerSecond(96000, cfg.drain);
		double day40 = FocusMath.sleepDeprivationPerSecond(960000, cfg.drain);
		assertTrue(day2 > 0);
		assertTrue(day4 > day2);
		assertEquals(cfg.drain.sleepDeprivationPerMinute * cfg.drain.sleepDeprivationMaxScale / 60.0, day40, 1e-9);
	}

	@Test
	void dangerScalesWithMobsAndIsCapped() {
		assertEquals(0.0, FocusMath.dangerPerSecond(0, cfg.drain));
		assertTrue(FocusMath.dangerPerSecond(3, cfg.drain) > FocusMath.dangerPerSecond(1, cfg.drain));
		assertEquals(FocusMath.dangerPerSecond(5, cfg.drain), FocusMath.dangerPerSecond(50, cfg.drain), 1e-12);
	}

	@Test
	void explorationHasGraceAndEase() {
		assertEquals(0.0, FocusMath.explorationPerSecond(60 * 11, cfg.drain));
		double early = FocusMath.explorationPerSecond(60 * 12 + 30, cfg.drain);
		double late = FocusMath.explorationPerSecond(60 * 30, cfg.drain);
		assertTrue(early > 0 && early < late);
		assertEquals(cfg.drain.explorationPerMinute / 60.0, late, 1e-12);
	}

	@Test
	void repeatedDamageHurtsMore() {
		double single = FocusMath.damageLoss(4f, false, cfg.drain);
		double repeated = FocusMath.damageLoss(4f, true, cfg.drain);
		assertTrue(repeated > single);
		assertEquals(0.0, FocusMath.damageLoss(0f, true, cfg.drain));
		assertTrue(FocusMath.damageLoss(1000f, true, cfg.drain) <= 25.0 * cfg.drain.globalMultiplier);
	}

	@Test
	void balancedDefaults() {
		// A normal day (awake < 1 day, a few hits, a short fight) must not drop focus dramatically.
		double loss = 0;
		loss += FocusMath.damageLoss(6f, false, cfg.drain) + FocusMath.damageLoss(6f, true, cfg.drain);
		loss += FocusMath.dangerPerSecond(2, cfg.drain) * 60; // one minute of combat
		assertTrue(loss < 10, "a typical skirmish should cost less than 10% focus, was " + loss);
		// A full sleep must recover a large chunk.
		assertTrue(cfg.recovery.fullSleep >= 30);
		// Rest in a safe spot with a campfire recovers ~6%/min.
		assertEquals((2.5 + 1.5 + 2.0) / 60.0, FocusMath.restPerSecond(true, true, false, cfg.recovery), 1e-12);
	}

	@Test
	void configSanitizesBrokenValues() {
		MentalFocusConfig c = ConfigManager.parse("{\"thresholds\":{\"moderate\":40,\"low\":60,\"critical\":90,\"exhausted\":95},"
				+ "\"visuals\":{\"vignetteIntensity\":99},\"hud\":{\"position\":null}}");
		assertTrue(c.thresholds.moderate > c.thresholds.low);
		assertTrue(c.thresholds.low > c.thresholds.critical);
		assertTrue(c.thresholds.critical > c.thresholds.exhausted);
		assertEquals(2.0, c.visuals.vignetteIntensity);
		assertEquals("ABOVE_HOTBAR", c.hud.position);
		assertNotNull(c.drain.effectsPerMinute);
	}

	@Test
	void configRoundTrips() {
		MentalFocusConfig c = new MentalFocusConfig();
		c.hud.position = "TOP_RIGHT";
		c.drain.globalMultiplier = 0.5;
		MentalFocusConfig back = ConfigManager.parse(ConfigManager.toJson(c));
		assertEquals("TOP_RIGHT", back.hud.position);
		assertEquals(0.5, back.drain.globalMultiplier);
		assertEquals(c.drain.effectsPerMinute, back.drain.effectsPerMinute);
	}

	@Test
	void clampHandlesEdgeCases() {
		assertEquals(100f, FocusMath.clamp(Double.NaN));
		assertEquals(0f, FocusMath.clamp(-5));
		assertEquals(100f, FocusMath.clamp(500));
	}
}
