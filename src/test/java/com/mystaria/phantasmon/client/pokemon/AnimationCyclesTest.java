package com.mystaria.phantasmon.client.pokemon;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AnimationCyclesTest {

	@Test
	void loopingOneOffEndsAfterOneCycle() {
		assertFalse(AnimationCycles.oneCycleOver(true, 2.5, 2.4f));
		assertTrue(AnimationCycles.oneCycleOver(true, 2.5, 2.6f));
	}

	@Test
	void nonLoopingAndLengthlessAreLeftToCobblemon() {
		assertFalse(AnimationCycles.oneCycleOver(false, 2.5, 10f));
		assertFalse(AnimationCycles.oneCycleOver(true, 0, 10f));
	}
}
