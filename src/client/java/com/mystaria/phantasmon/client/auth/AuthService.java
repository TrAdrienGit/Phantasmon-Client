package com.mystaria.phantasmon.client.auth;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import com.mojang.authlib.exceptions.AuthenticationException;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import com.mystaria.phantasmon.client.network.AuthChallengeResponseDto;
import com.mystaria.phantasmon.client.network.AuthSessionRequestDto;
import com.mystaria.phantasmon.client.network.AuthSessionResponseDto;
import com.mystaria.phantasmon.client.network.BackendApiException;
import com.mystaria.phantasmon.client.network.BackendConfig;
import com.mystaria.phantasmon.client.network.BackendErrorMessages;
import com.mystaria.phantasmon.client.network.BackendJsonClient;
import com.mystaria.phantasmon.client.network.HealthResponseDto;
import com.mystaria.phantasmon.client.network.RefreshRequestDto;
import com.mystaria.phantasmon.client.network.VersionResponseDto;
import com.mystaria.phantasmon.client.version.UpdateCheck;
import com.mystaria.phantasmon.client.version.VersionCompatibility;

/**
 * Orchestrates the client-side auth flow (CAD Partie 2 §3, Partie 3 §E,
 * client Phase 5): {@code GET /version} first, then — if the client isn't
 * flagged incompatible — the Mojang {@code joinServer} proof followed by
 * {@code POST /auth/session}. The JWT is kept only in the in-memory
 * {@link AuthSession}, never on disk (client hard rule 8).
 */
public final class AuthService {

	private static final String MOD_ID = "phantasmon";

	private final BackendJsonClient httpClient;
	private final AuthSession session;
	private Runnable onAuthenticated = () -> {
	};

	public AuthService(BackendJsonClient httpClient, AuthSession session) {
		this.httpClient = httpClient;
		this.session = session;
	}

	/** Invoked right after a successful login — e.g. to open the Ghost presence WebSocket, which needs the fresh JWT. */
	public void setOnAuthenticated(Runnable onAuthenticated) {
		this.onAuthenticated = onAuthenticated;
	}

	/** Invoked when the session could not be renewed, its tokens already cleared: everything relying on it must stop. */
	public void setOnExpired(Runnable onExpired) {
		this.onExpired = onExpired;
	}

	private Runnable onExpired = () -> {
	};

	public void login() {
		if (session.isAuthenticated()) {
			report("phantasmon.auth.already_connected");
			return;
		}
		if (!BackendConfig.isSet()) {
			report("phantasmon.auth.no_backend", com.mystaria.phantasmon.client.PhantasmonKeybinds.menuKey());
			return;
		}

		Minecraft client = Minecraft.getInstance();
		User user = client.getUser();
		if (user.getType() == User.Type.LEGACY) {
			report("phantasmon.auth.offline_unsupported");
			return;
		}

		report("phantasmon.auth.checking_version");
		httpClient.get(BackendConfig.BASE_URL.resolve("/version"), VersionResponseDto.class)
				.thenComposeAsync(version -> handleVersion(version, user, client))
				.exceptionally(this::reportFailure);
	}

	/**
	 * Auto-login on world/server join (2026-09-26) — a single
	 * {@code GET /health} check, and only if it comes back fully {@code UP}
	 * (backend + database) does it proceed to {@link #login()}. Deliberately
	 * silent otherwise (no chat message): most world joins have nothing to do
	 * with Phantasmon at all (singleplayer, a server without the backend
	 * running, the dev backend simply not started), so a fully-automatic
	 * background check must never nag the player about a backend it was never
	 * expecting to reach — {@link #login()} itself still reports network
	 * errors when the player explicitly runs {@code /phantasmon login}.
	 */
	public void autoLoginIfBackendHealthy() {
		if (session.isAuthenticated() || !BackendConfig.isSet()) {
			return; // no backend set: no connection at all, and no message on every join
		}
		httpClient.get(BackendConfig.BASE_URL.resolve("/health"), HealthResponseDto.class)
				.thenAccept(health -> {
					if (health.isFullyUp()) {
						login();
					}
				})
				.exceptionally(ex -> null);
	}

	/**
	 * Renews the access token when it's close to expiring. Best-effort and
	 * silent on success; the caller (a periodic hook, once WebSocket/presence
	 * work lands) doesn't need to react either way.
	 */
	public void refreshIfNeeded() {
		if (!session.isAuthenticated() || !session.needsRefresh()) {
			return;
		}
		String renewed = session.refreshToken();
		httpClient.post(BackendConfig.BASE_URL.resolve("/auth/refresh"),
				new RefreshRequestDto(renewed), AuthSessionResponseDto.class)
				.thenAccept(response -> {
					// Logged out (or in elsewhere) meanwhile: this answer must not bring the old session back.
					if (renewed != null && renewed.equals(session.refreshToken())) {
						session.update(session.playerUuid(), session.username(), response);
					}
				})
				.exceptionally(ex -> {
					if (renewed == null || !renewed.equals(session.refreshToken())) {
						return null;
					}
					session.clear();
					report("phantasmon.auth.session_expired");
					onExpired.run();
					return null;
				});
	}

	private CompletableFuture<Void> handleVersion(VersionResponseDto version, User user, Minecraft client) {
		VersionCompatibility.Status status = VersionCompatibility.evaluate(
				modVersion(), version.minSupportedVersion(), version.currentVersion());

		if (status == VersionCompatibility.Status.INCOMPATIBLE) {
			reportVersionIncompatible(version.minSupportedVersion());
			return CompletableFuture.completedFuture(null);
		}
		// Merely outdated: UpdateCheck tells the player, once per game session (D-46).

		// The serverId must be a one-time challenge from our backend: a join proof made for any other server
		// (which that server could replay to us) is refused (SEC-1).
		return httpClient.postNoBody(BackendConfig.BASE_URL.resolve("/auth/challenge"), null, AuthChallengeResponseDto.class)
				.thenApplyAsync(challenge -> joinMojangServer(user, client, challenge.challenge()))
				.thenCompose(serverId -> httpClient.post(BackendConfig.BASE_URL.resolve("/auth/session"),
						new AuthSessionRequestDto(user.getProfileId(), user.getName(), serverId),
						AuthSessionResponseDto.class))
				.thenAccept(response -> {
					if (!BackendConfig.isSet()) {
						return; // the address was cleared meanwhile (Settings): stay out
					}
					session.update(user.getProfileId(), user.getName(), response);
					report("phantasmon.auth.success");
					onAuthenticated.run();
				});
	}

	private static String joinMojangServer(User user, Minecraft client, String serverId) {
		try {
			client.getMinecraftSessionService().joinServer(user.getProfileId(), user.getAccessToken(), serverId);
		} catch (AuthenticationException ex) {
			throw new MojangJoinFailedException(ex);
		}
		return serverId;
	}

	private Void reportFailure(Throwable throwable) {
		Throwable cause = throwable instanceof CompletionException ? throwable.getCause() : throwable;
		if (cause instanceof MojangJoinFailedException) {
			report("phantasmon.auth.mojang_failed");
		} else if (cause instanceof BackendApiException apiException) {
			report(BackendErrorMessages.translationKey(apiException.errorCode()));
		} else {
			report("phantasmon.auth.network_error");
		}
		return null;
	}

	private static String modVersion() {
		return FabricLoader.getInstance().getModContainer(MOD_ID)
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString())
				.orElse("0.0.0");
	}

	private static void reportVersionIncompatible(String minSupportedVersion) {
		MutableComponent message = Component.translatable("phantasmon.auth.version_incompatible", minSupportedVersion);
		reportComponent(message.append(" ").append(UpdateCheck.link()));
	}

	private static void report(String translationKey, Object... args) {
		reportComponent(Component.translatable(translationKey, args));
	}

	private static void reportComponent(Component component) {
		Minecraft.getInstance().execute(() -> {
			Minecraft client = Minecraft.getInstance();
			if (client.player != null) {
				client.player.displayClientMessage(component, false);
			}
		});
	}
}
