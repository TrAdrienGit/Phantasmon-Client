package com.mystaria.phantasmon.client.network;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OutageTimerTest {

	private final OutageTimer timer = new OutageTimer(3);

	@Test
	void tellsOncePerOutage() {
		assertFalse(timer.tick(true, false));
		assertFalse(timer.tick(true, false));
		assertTrue(timer.tick(true, false));
		assertFalse(timer.tick(true, false));
		assertFalse(timer.tick(true, true));
		assertFalse(timer.tick(true, false));
		assertFalse(timer.tick(true, false));
		assertTrue(timer.tick(true, false));
	}

	@Test
	void aShortDropIsNotAnOutage() {
		for (int i = 0; i < 5; i++) {
			assertFalse(timer.tick(true, false));
			assertFalse(timer.tick(true, false));
			assertFalse(timer.tick(true, true));
		}
	}

	@Test
	void loggedOutIsNotAnOutage() {
		for (int i = 0; i < 10; i++) {
			assertFalse(timer.tick(false, false));
		}
	}
}
