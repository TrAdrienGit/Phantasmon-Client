package com.mystaria.phantasmon.client.version;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;

import com.google.gson.JsonParser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;

import com.mystaria.phantasmon.client.network.BackendConfig;
import com.mystaria.phantasmon.client.network.BackendUrlFile;

/**
 * Tells the player, once per game session, that a newer version is out (D-46): on joining a world, GitHub is asked for
 * the latest release of Phantasmon and of the add-ons that registered, and one chat message links to the CurseForge page.
 * GitHub, because CurseForge's API needs a secret key, which a public mod cannot hold. Never without a backend address
 * (the mod then connects nowhere), nor when switched off in Settings. Silent on any failure.
 */
public final class UpdateCheck {

	/** Where players download Phantasmon, with or without Events. */
	public static final String PAGE = "https://www.curseforge.com/minecraft/mc-mods/phantasmon";

	private static final Logger LOG = LoggerFactory.getLogger(UpdateCheck.class);

	private record Watched(String modId, String repository) {
	}

	private static final List<Watched> WATCHED = new CopyOnWriteArrayList<>(
			List.of(new Watched("phantasmon", "TrAdrienGit/Phantasmon-Client")));

	/** This session's answer: "Phantasmon 0.3.0, Phantasmon Events 0.3.0", empty if up to date. Null until asked. */
	private static CompletableFuture<String> newer;
	private static boolean told;

	private UpdateCheck() {
	}

	/** Also watches the releases of {@code repository} ("owner/name" on GitHub) for the installed mod {@code modId}. */
	public static void watch(String modId, String repository) {
		WATCHED.add(new Watched(modId, repository));
	}

	/** Client thread. */
	public static void onJoin() {
		if (told || !allowed()) {
			return;
		}
		if (newer == null) {
			newer = ask();
		}
		newer.thenAccept(names -> Minecraft.getInstance().execute(() -> tell(names)));
	}

	private static boolean allowed() {
		return BackendConfig.isSet() && BackendUrlFile.checksUpdates(BackendConfig.FILE);
	}

	private static CompletableFuture<String> ask() {
		HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
				.followRedirects(HttpClient.Redirect.NORMAL).build();
		List<CompletableFuture<String>> answers = new ArrayList<>();
		for (Watched each : WATCHED) {
			FabricLoader.getInstance().getModContainer(each.modId()).ifPresent(mod -> {
				String installed = mod.getMetadata().getVersion().getFriendlyString();
				HttpRequest request = HttpRequest
						.newBuilder(URI.create("https://api.github.com/repos/" + each.repository() + "/releases/latest"))
						.timeout(Duration.ofSeconds(10))
						.header("User-Agent", each.modId() + "/" + installed + " (update check)").GET().build();
				answers.add(http.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenApply(response -> {
					String latest = response.statusCode() == 200 ? newerRelease(response.body(), installed) : null;
					return latest == null ? "" : mod.getMetadata().getName() + " " + latest;
				}).exceptionally(ex -> {
					LOG.debug("Update check failed for {}", each.modId(), ex);
					return "";
				}));
			});
		}
		return CompletableFuture.allOf(answers.toArray(CompletableFuture[]::new)).thenApply(done -> String.join(", ",
				answers.stream().map(CompletableFuture::join).filter(name -> !name.isEmpty()).toList()));
	}

	/** The version of a GitHub release (its tag, "v0.3.0", without the "v") if newer than {@code installed}, else null. */
	static String newerRelease(String release, String installed) {
		String latest = JsonParser.parseString(release).getAsJsonObject().get("tag_name").getAsString().replaceFirst("^v", "");
		return VersionCompatibility.compare(latest, installed) > 0 ? latest : null;
	}

	private static void tell(String names) {
		var player = Minecraft.getInstance().player;
		if (told || names.isEmpty() || player == null || !allowed()) {
			return; // left the world meanwhile: told on the next join
		}
		told = true;
		LOG.info("Newer version available: {}", names);
		player.displayClientMessage(Component.translatable("phantasmon.update.available", names).append(" ").append(link()), false);
	}

	/** The "download" link to the CurseForge page, for the chat. */
	public static Component link() {
		return Component.translatable("phantasmon.auth.download_link").withStyle(style -> style
				.withColor(ChatFormatting.AQUA).withUnderlined(true)
				.withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, PAGE)));
	}
}
