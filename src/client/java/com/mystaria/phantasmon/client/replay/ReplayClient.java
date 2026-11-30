package com.mystaria.phantasmon.client.replay;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mystaria.phantasmon.client.auth.AuthSession;
import com.mystaria.phantasmon.client.network.BackendApiException;
import com.mystaria.phantasmon.client.network.BackendConfig;
import com.mystaria.phantasmon.client.network.BackendJsonClient;

import net.fabricmc.loader.api.FabricLoader;

/**
 * The backend's replays (reference/rest-api.md, "Replays de combats"): sending the battles this client recorded, the
 * player's lists, a replay's recording, favourites, titles, sharing.
 *
 * <p>A recorded battle is first written to {@code phantasmon/replays/pending/<battle>.json}, then sent: a failed
 * sending (backend unreachable, game closed) is tried again at the next login and after each hosted battle, so no
 * battle is lost. Downloaded recordings are kept in {@code phantasmon/replays/cache/}.
 */
public final class ReplayClient {

	private static final Logger LOG = LoggerFactory.getLogger(ReplayClient.class);
	// Whole numbers read back as whole numbers (turns, levels): the backend takes no "12.0" for a count.
	private static final Gson GSON = new GsonBuilder().setObjectToNumberStrategy(com.google.gson.ToNumberPolicy.LONG_OR_DOUBLE).create();
	/** A battle still unsent after this long is dropped. */
	private static final Duration PENDING_TTL = Duration.ofDays(7);
	/** Answers that will never change by trying again: the pending battle is dropped. */
	private static final Set<String> FINAL_ERRORS = Set.of("ERROR_REPLAY_DUPLICATE", "ERROR_REPLAY_NOT_ALLOWED",
			"ERROR_REPLAY_BATTLE_NOT_FOUND", "ERROR_REPLAY_INVALID", "ERROR_REPLAY_TOO_LARGE", "ERROR_BATTLE_NOT_HOST");

	private static BackendJsonClient http;
	private static AuthSession auth;
	private static final Set<Path> SENDING = ConcurrentHashMap.newKeySet();

	private ReplayClient() {
	}

	public static void init(BackendJsonClient client, AuthSession session) {
		http = client;
		auth = session;
	}

	static Path folder(String name) {
		return FabricLoader.getInstance().getGameDir().resolve("phantasmon").resolve("replays").resolve(name);
	}

	/**
	 * Whether a replay was recorded with another Cobblemon or Showtime than this client's (major.minor: every build
	 * raises the patch number): it plays all the same, but may look different (spec §5).
	 */
	public static boolean otherVersion(Map<String, Object> recorded) {
		if (recorded == null) {
			return false;
		}
		Map<String, Object> now = ReplayRecorder.versions();
		for (String mod : List.of("cobblemon", "cobblemon_battle_showtime")) {
			Object then = recorded.get(mod);
			Object mine = now.get(mod);
			if (then != null && mine != null && !majorMinor(then.toString()).equals(majorMinor(mine.toString()))) {
				return true;
			}
		}
		return false;
	}

	private static String majorMinor(String version) {
		String[] parts = version.split("[.+-]");
		return parts.length >= 2 ? parts[0] + "." + parts[1] : version;
	}

	// ---- Sending ----

	/** Keeps a recorded battle ({@link ReplayRecorder#finish}) and sends it, with whatever else waits. */
	public static void submit(Map<String, Object> upload) {
		try {
			Path dir = folder("pending");
			Files.createDirectories(dir);
			Path file = dir.resolve(upload.get("battle_uuid") + ".json");
			Path temp = dir.resolve(upload.get("battle_uuid") + ".json.tmp");
			Files.writeString(temp, GSON.toJson(upload));
			Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
					java.nio.file.StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException ex) {
			LOG.warn("Battle replay not kept for sending", ex);
		}
		sendPending();
	}

	/** Sends every recorded battle still waiting (after login, after a hosted battle). */
	public static void sendPending() {
		if (http == null || auth == null || !auth.isAuthenticated()) {
			return;
		}
		Path dir = folder("pending");
		if (!Files.isDirectory(dir)) {
			return;
		}
		List<Path> files;
		try (var listing = Files.list(dir)) {
			files = listing.filter(path -> path.getFileName().toString().endsWith(".json")).toList();
		} catch (IOException ex) {
			LOG.warn("Cannot list the battle replays waiting to be sent", ex);
			return;
		}
		for (Path file : files) {
			send(file);
		}
	}

	private static void send(Path file) {
		if (!SENDING.add(file)) {
			return;
		}
		Map<String, Object> upload;
		try {
			if (Files.getLastModifiedTime(file).toInstant().isBefore(Instant.now().minus(PENDING_TTL))) {
				LOG.info("Battle replay {} dropped: unsent for a week", file.getFileName());
				Files.deleteIfExists(file);
				SENDING.remove(file);
				return;
			}
			upload = GSON.fromJson(Files.readString(file), new TypeToken<Map<String, Object>>() { }.getType());
		} catch (Exception ex) {
			LOG.warn("Battle replay {} unreadable: dropped", file.getFileName(), ex);
			delete(file);
			SENDING.remove(file);
			return;
		}
		http.postLarge(BackendConfig.BASE_URL.resolve("/replays"), upload, auth.accessToken(), Map.class)
				.whenComplete((answer, failure) -> {
					SENDING.remove(file);
					if (failure == null) {
						LOG.info("Battle replay {} sent", file.getFileName());
						delete(file);
						return;
					}
					String code = errorCode(failure);
					if (code != null && FINAL_ERRORS.contains(code)) {
						LOG.warn("Battle replay {} refused ({}): dropped", file.getFileName(), code);
						delete(file);
					} else {
						LOG.info("Battle replay {} not sent yet ({}): tried again later", file.getFileName(),
								code != null ? code : failure.toString());
					}
				});
	}

	// ---- Lists and recordings ----

	/** The player's list, {@code OWN} or {@code SHARED}, newest first. */
	public static CompletableFuture<ReplayList> list(String kind) {
		return http.get(BackendConfig.BASE_URL.resolve("/replays?kind=" + kind), auth.accessToken(), ReplayList.class);
	}

	/** A replay's recording: from the cache when there, else downloaded and cached. */
	public static CompletableFuture<byte[]> recording(UUID replayUuid) {
		Path cached = folder("cache").resolve(replayUuid + ".phr");
		if (Files.isRegularFile(cached)) {
			try {
				return CompletableFuture.completedFuture(Files.readAllBytes(cached));
			} catch (IOException ex) {
				LOG.warn("Cached replay {} unreadable: downloaded again", replayUuid, ex);
			}
		}
		return http.getBytes(BackendConfig.BASE_URL.resolve("/replays/" + replayUuid + "/data"), auth.accessToken())
				.thenApply(bytes -> {
					try {
						Files.createDirectories(cached.getParent());
						Files.write(cached, bytes);
					} catch (IOException ex) {
						LOG.warn("Replay {} not cached", replayUuid, ex);
					}
					return bytes;
				});
	}

	/** Favourite, title or seen flag of an entry; a null field is left as it is. */
	public static CompletableFuture<ReplayEntry> update(UUID entryUuid, Boolean favourite, String title, Boolean seen) {
		Map<String, Object> body = new java.util.HashMap<>();
		if (favourite != null) {
			body.put("favourite", favourite);
		}
		if (title != null) {
			body.put("title", title);
		}
		if (seen != null) {
			body.put("seen", seen);
		}
		return http.patch(BackendConfig.BASE_URL.resolve("/replay-entries/" + entryUuid), body, auth.accessToken(),
				ReplayEntry.class);
	}

	/** Out of the player's list (deleted for good once nobody has it). */
	public static CompletableFuture<Void> delete(UUID entryUuid) {
		return http.delete(BackendConfig.BASE_URL.resolve("/replay-entries/" + entryUuid), auth.accessToken());
	}

	/** Shares the entry's replay with the player named {@code playerName}; answers the name as the backend knows it. */
	public static CompletableFuture<String> share(UUID entryUuid, String playerName) {
		return http.post(BackendConfig.BASE_URL.resolve("/replay-entries/" + entryUuid + "/share"),
				Map.of("player_name", playerName), auth.accessToken(), ShareResult.class).thenApply(result -> result.recipientName);
	}

	/** The backend's error code of a failed call, or null for a network failure. */
	public static String errorCode(Throwable failure) {
		Throwable cause = failure instanceof java.util.concurrent.CompletionException ? failure.getCause() : failure;
		return cause instanceof BackendApiException api ? api.errorCode() : null;
	}

	private static void delete(Path file) {
		try {
			Files.deleteIfExists(file);
		} catch (IOException ex) {
			LOG.warn("Cannot delete {}", file, ex);
		}
	}

	// ---- What the backend answers (snake_case, read by BackendJsonClient's Gson) ----

	public static final class ReplayList {
		public String kind;
		public int limit;
		public int favouriteLimit;
		public List<ReplayEntry> entries;
	}

	public static final class ReplayEntry {
		public UUID entryUuid;
		public UUID replayUuid;
		public String kind;
		public boolean favourite;
		public String title;
		public boolean seen;
		public String addedAt;
		public String sharedByName;
		public UUID playerAUuid;
		public String playerAName;
		public UUID playerBUuid;
		public String playerBName;
		public UUID winnerUuid;
		public String resultReason;
		public boolean interrupted;
		public String format;
		public String scene;
		public Map<String, Object> teams;
		public int turns;
		public long durationMs;
		public String playedAt;
		public Map<String, Object> versions;
		public int sizeBytes;
	}

	public static final class ShareResult {
		public String recipientName;
	}
}
