package com.mystaria.phantasmon.client.auth;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.mystaria.phantasmon.client.network.BackendConfig;
import com.mystaria.phantasmon.client.network.BackendJsonClient;

/** The player's own account on the backend (D-45). */
public final class AccountClient {

	private final BackendJsonClient http = new BackendJsonClient();

	/** Deletes the account and its personal data for good; the session is no longer valid afterwards. */
	public CompletableFuture<Map> delete(String token) {
		return http.delete(BackendConfig.BASE_URL.resolve("/account"), token, Map.class);
	}
}
