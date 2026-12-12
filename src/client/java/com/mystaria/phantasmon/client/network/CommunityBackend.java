package com.mystaria.phantasmon.client.network;

import java.net.URI;
import java.nio.file.Path;

/**
 * The backend offered to the players of the Cobblemon Academy server (D-44): one who has no backend address is asked
 * once, on that server, whether to use it. Nothing is sent to it before they accept. The only place where this address
 * is written. No Minecraft dependency, so it is unit-tested.
 */
public final class CommunityBackend {

	/** The server saved by the Cobblemon Academy modpack. */
	static final String SERVER = "play.cobblemon.academy";
	/** The production backend (since 2026-12-12; before, the dev server's Tailscale Funnel address). */
	public static final URI URL = URI.create("https://phantasmon.duckdns.org");

	private CommunityBackend() {
	}

	/**
	 * Whether to ask a player who joined {@code serverAddress} (null: single player): on Academy, with no address in the
	 * file (even an invalid one is theirs to correct) and the question never answered.
	 */
	public static boolean shouldOffer(String serverAddress, Path file) {
		return serverAddress != null && SERVER.equals(ServerAddress.normalized(serverAddress))
				&& BackendUrlFile.saved(file).isBlank() && !BackendUrlFile.offerAnswered(file);
	}
}
