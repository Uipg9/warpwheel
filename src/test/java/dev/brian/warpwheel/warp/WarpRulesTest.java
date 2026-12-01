package dev.brian.warpwheel.warp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.brian.warpwheel.warp.WarpConfig.CostType;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class WarpRulesTest {
	@Test
	void prettyIdTurnsPathIntoTitleCase() {
		assertEquals("Plains", WarpRules.prettyId("minecraft:plains"));
		assertEquals("Dark Forest", WarpRules.prettyId("minecraft:dark_forest"));
		assertEquals("Cherry Grove", WarpRules.prettyId("cherry_grove"));
		assertEquals("", WarpRules.prettyId(""));
	}

	@Test
	void dimensionLabelsUseFriendlyVanillaNames() {
		assertEquals("Overworld", WarpRules.dimensionLabel("minecraft:overworld"));
		assertEquals("Nether", WarpRules.dimensionLabel("minecraft:the_nether"));
		assertEquals("End", WarpRules.dimensionLabel("minecraft:the_end"));
		assertEquals("Aether Realm", WarpRules.dimensionLabel("othermod:aether_realm"));
	}

	@Test
	void freeConfigNeverBlocks() {
		assertEquals(Optional.empty(), WarpRules.costProblem(WarpConfig.DEFAULT, false, 0, 0));
		assertEquals(Optional.empty(), WarpRules.costProblem(new WarpConfig(CostType.XP_LEVELS, 0, 0), false, 0, 0));
	}

	@Test
	void xpCostNeedsEnoughLevels() {
		WarpConfig cfg = new WarpConfig(CostType.XP_LEVELS, 3, 0);
		assertEquals(Optional.of(WarpRules.NEED_XP), WarpRules.costProblem(cfg, false, 2, 99));
		assertEquals(Optional.empty(), WarpRules.costProblem(cfg, false, 3, 0));
	}

	@Test
	void pearlCostNeedsEnoughPearls() {
		WarpConfig cfg = new WarpConfig(CostType.ENDER_PEARLS, 2, 0);
		assertEquals(Optional.of(WarpRules.NEED_PEARLS), WarpRules.costProblem(cfg, false, 99, 1));
		assertEquals(Optional.empty(), WarpRules.costProblem(cfg, false, 0, 2));
	}

	@Test
	void creativePlayersNeverPay() {
		WarpConfig cfg = new WarpConfig(CostType.ENDER_PEARLS, 5, 0);
		assertEquals(Optional.empty(), WarpRules.costProblem(cfg, true, 0, 0));
	}

	@Test
	void cooldownSecondsLeftRoundsUp() {
		// 10 s cooldown = 200 ticks. Last warp at tick 1000.
		assertEquals(0, WarpRules.cooldownSecondsLeft(0, 1000, 1001));
		assertEquals(10, WarpRules.cooldownSecondsLeft(10, 1000, 1000));
		assertEquals(10, WarpRules.cooldownSecondsLeft(10, 1000, 1001));
		assertEquals(1, WarpRules.cooldownSecondsLeft(10, 1000, 1199));
		assertEquals(0, WarpRules.cooldownSecondsLeft(10, 1000, 1200));
		assertEquals(0, WarpRules.cooldownSecondsLeft(10, Long.MIN_VALUE, 5));
	}

	@Test
	void distanceIsOnlyShownInSameDimension() {
		Warp w = new Warp("Home", "minecraft:overworld", 3, 64, 4, 0, 0);
		assertEquals(Optional.of(5), WarpRules.distance(w, "minecraft:overworld", 0, 64, 0));
		assertTrue(WarpRules.distance(w, "minecraft:the_nether", 0, 64, 0).isEmpty());
	}

	@Test
	void addRefusedWhenDeadOrInVoid() {
		assertEquals(Optional.empty(), WarpRules.addProblem(false, 64.0, -64));
		assertEquals(Optional.empty(), WarpRules.addProblem(false, -64.0, -64));
		assertEquals(Optional.of(WarpRules.CANT_NOW), WarpRules.addProblem(true, 64.0, -64));
		assertEquals(Optional.of(WarpRules.CANT_NOW), WarpRules.addProblem(false, -64.5, -64));
		assertEquals(Optional.of(WarpRules.CANT_NOW), WarpRules.addProblem(false, -200.0, -64));
	}
}
