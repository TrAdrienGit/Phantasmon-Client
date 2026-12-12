package com.mystaria.phantasmon.client.network;

/**
 * Tells when a lost connection has lasted long enough for what Phantasmon shows in the world to go (2026-12-10). A short
 * drop changes nothing: the connection comes back by itself within seconds, and a hub's floor must not vanish under the
 * players meanwhile. Client thread.
 */
public final class OutageTimer {

	private final int limitTicks;
	private int ticks;

	public OutageTimer(int limitTicks) {
		this.limitTicks = limitTicks;
	}

	/** Every client tick; true once per outage, when it reaches the limit. Logged out: not an outage. */
	public boolean tick(boolean authenticated, boolean connected) {
		if (!authenticated || connected) {
			ticks = 0;
			return false;
		}
		if (ticks >= limitTicks) {
			return false; // already told
		}
		return ++ticks == limitTicks;
	}
}
