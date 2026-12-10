package com.mystaria.phantasmon.client.network;

import java.util.Locale;

/** Minecraft server addresses. No Minecraft dependency, so it is unit-tested. */
public final class ServerAddress {

	private static final String DEFAULT_PORT = ":25565";

	private ServerAddress() {
	}

	/**
	 * The server's address as every player of it writes it: {@code Play.Example.com.:25565} and {@code play.example.com}
	 * are the same server (2026-10-29: a player typing the address another way must meet the others).
	 */
	public static String normalized(String address) {
		String normalized = address.strip().toLowerCase(Locale.ROOT);
		if (normalized.endsWith(DEFAULT_PORT)) {
			normalized = normalized.substring(0, normalized.length() - DEFAULT_PORT.length());
		}
		while (normalized.endsWith(".")) {
			normalized = normalized.substring(0, normalized.length() - 1);
		}
		return normalized;
	}
}
