package com.mystaria.phantasmon.client.api;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import com.mystaria.phantasmon.client.auth.AuthSession;
import com.mystaria.phantasmon.client.ghost.GhostSession;
import com.mystaria.phantasmon.client.hub.HubAnchorDto;
import com.mystaria.phantasmon.client.hub.HubController;
import com.mystaria.phantasmon.client.network.BackendConfig;
import com.mystaria.phantasmon.client.network.BackendJsonClient;

/**
 * What Phantasmon's add-ons (Phantasmon Events) may use of it, like Cobblemon Battle Showtime's {@code api} package (D-37):
 * nothing else of Phantasmon is meant for them. Set once Phantasmon's client is initialized.
 */
public final class PhantasmonApi {

	private static HubController hubs;
	private static GhostSession ghostSession;
	private static BackendJsonClient httpClient;
	private static AuthSession authSession;
	private static com.mystaria.phantasmon.client.battle.LiveBattleController liveBattle;
	private static final List<BiConsumer<String, Map<String, Object>>> EVENTS_LISTENERS = new CopyOnWriteArrayList<>();

	private PhantasmonApi() {
	}

	/** The hubs (D-35) and their mirror hubs (D-38): creating them and posing their zones. */
	public static HubController hubs() {
		return hubs;
	}

	/** Whether the backend lists this player as an admin (TODO-25). */
	public static boolean isAdmin() {
		return com.mystaria.phantasmon.client.admin.AdminSession.isAdmin();
	}

	/** Whether a backend address is set: until then, nothing of Phantasmon or its add-ons may act (2026-12-03). */
	public static boolean isBackendSet() {
		return com.mystaria.phantasmon.client.network.BackendGate.open();
	}

	/** {@link #isBackendSet()}; when not, tells the player in the chat where to enter the address. For a key press. */
	public static boolean requireBackend() {
		return com.mystaria.phantasmon.client.network.BackendGate.check();
	}

	public static boolean isAuthenticated() {
		return authSession != null && authSession.isAuthenticated();
	}

	/** Logged in and the live connection open: what needs another player or the backend right now can work. */
	public static boolean isConnected() {
		return isAuthenticated() && ghostSession != null && ghostSession.isConnected();
	}

	private static final List<Runnable> BACKEND_LEFT = new CopyOnWriteArrayList<>();

	/**
	 * Runs {@code listener} on the client thread when what comes from the backend must go while the player stays in the
	 * world (2026-12-10): logged out ({@link #isAuthenticated()} is then false), or connection lost for 30 s (still true,
	 * it is being retried). Leaving the world is not told here: Fabric's disconnect event is.
	 */
	public static void onBackendLeft(Runnable listener) {
		BACKEND_LEFT.add(listener);
	}

	/** Phantasmon's client: tells the add-ons; one failing does not keep the others from stopping. */
	public static void backendLeft() {
		for (Runnable listener : BACKEND_LEFT) {
			try {
				listener.run();
			} catch (RuntimeException ex) {
				org.slf4j.LoggerFactory.getLogger(PhantasmonApi.class).warn("An add-on failed to stop with the backend session", ex);
			}
		}
	}

	/** The fingerprint Phantasmon gives the current server or single-player world (D-30). */
	public static String serverFingerprint() {
		return GhostSession.serverFingerprint();
	}

	/** The anchors of the current server and dimension, as Phantasmon last listed them (every 30 s). */
	public static List<HubAnchorDto> anchorsHere() {
		return hubs.anchorsHere();
	}

	/** The player's own anchors, every server. */
	public static CompletableFuture<HubAnchorDto[]> myAnchors() {
		return hubs.mine();
	}

	/** A message on Phantasmon's WebSocket; its {@code type} must start with {@code Events}. False if not connected. */
	public static boolean send(String type, Map<String, Object> data) {
		if (!type.startsWith("Events")) {
			throw new IllegalArgumentException("Add-on messages start with Events: " + type);
		}
		return ghostSession != null && ghostSession.send(type, data);
	}

	/** Receives every {@code Events*} message from the backend, on the client thread. */
	public static void onEventsMessage(BiConsumer<String, Map<String, Object>> listener) {
		EVENTS_LISTENERS.add(listener);
	}

	/** {@code GET} on the backend with the player's token ({@code path} like {@code /events/...}). */
	public static <T> CompletableFuture<T> get(String path, Class<T> type) {
		if (!ready()) {
			return notReady();
		}
		return httpClient.get(BackendConfig.BASE_URL.resolve(path), authSession.accessToken(), type);
	}

	/** {@code POST} on the backend with the player's token; {@code body} null: none. */
	public static <T> CompletableFuture<T> post(String path, Object body, Class<T> type) {
		if (!ready()) {
			return notReady();
		}
		return body == null ? httpClient.postNoBody(BackendConfig.BASE_URL.resolve(path), authSession.accessToken(), type)
				: httpClient.post(BackendConfig.BASE_URL.resolve(path), body, authSession.accessToken(), type);
	}

	/** {@code DELETE} on the backend with the player's token. */
	public static <T> CompletableFuture<T> delete(String path, Class<T> type) {
		if (!ready()) {
			return notReady();
		}
		return httpClient.delete(BackendConfig.BASE_URL.resolve(path), authSession.accessToken(), type);
	}

	/** Whether a request can leave: Phantasmon started and a backend address set. */
	private static boolean ready() {
		return httpClient != null && authSession != null && BackendConfig.isSet();
	}

	/** A failed request instead of a crash when no backend address is set (Tournaments page, 2026-12-03). */
	private static <T> CompletableFuture<T> notReady() {
		return CompletableFuture.failedFuture(new IllegalStateException("No backend address set"));
	}

	/**
	 * The player's Cobblemon party as an invitation sends it ({@code team: COBBLEMON}, {@code party}), or null if empty:
	 * the backend can check it against a format.
	 */
	public static Map<String, Object> cobblemonParty() {
		List<Map<String, Object>> party = com.mystaria.phantasmon.client.battle.CobblemonPartySnapshot.current();
		return party.isEmpty() ? null : Map.of("team", "COBBLEMON", "party", party);
	}

	/** The backend's error code of a failed call ({@code ERROR_...}), or null for a network failure. */
	public static String errorCode(Throwable failure) {
		Throwable cause = failure instanceof java.util.concurrent.CompletionException ? failure.getCause() : failure;
		return cause instanceof com.mystaria.phantasmon.client.network.BackendApiException api ? api.errorCode() : null;
	}

	public static void init(HubController hubController, GhostSession session, BackendJsonClient client, AuthSession auth) {
		hubs = hubController;
		ghostSession = session;
		httpClient = client;
		authSession = auth;
	}

	private static final List<java.util.function.Predicate<net.minecraft.world.entity.Entity>> WHEEL_TARGETS = new CopyOnWriteArrayList<>();

	/**
	 * Cobblemon's send key (R) on an entity of another mod (Phantasmon Events' trainer NPCs): aimed at an entity
	 * {@code accepts} takes, {@code open} opens its own wheel for it (see
	 * {@link com.mystaria.phantasmon.client.wheel.GhostWheelOptions#openCustom}), and Cobblemon then does nothing.
	 */
	public static void registerWheelTarget(java.util.function.Predicate<net.minecraft.world.entity.Entity> accepts,
			java.util.function.Consumer<net.minecraft.world.entity.Entity> open) {
		WHEEL_TARGETS.add(accepts);
		WHEEL_OPENERS.add(open);
	}

	private static final List<java.util.function.Consumer<net.minecraft.world.entity.Entity>> WHEEL_OPENERS = new CopyOnWriteArrayList<>();

	/**
	 * The player aims at an entity a registered mod accepts, within the wheel's reach (the hub avatars' 20 blocks):
	 * that mod opens its wheel; true if one did.
	 */
	public static boolean openAimedWheel(net.minecraft.client.player.LocalPlayer player) {
		for (int i = 0; i < WHEEL_TARGETS.size(); i++) {
			java.util.function.Predicate<net.minecraft.world.entity.Entity> accepts = WHEEL_TARGETS.get(i);
			net.minecraft.world.entity.Entity aimed = com.mystaria.phantasmon.client.hub.HubAvatars.aimed(player, accepts);
			if (aimed != null) {
				WHEEL_OPENERS.get(i).accept(aimed);
				return true;
			}
		}
		return false;
	}

	public static void bindLiveBattle(com.mystaria.phantasmon.client.battle.LiveBattleController controller) {
		liveBattle = controller;
	}

	/**
	 * A battle against an event's trainer NPC ({@code npcUuid}), with the Ghost team or the Cobblemon party; the
	 * NPC's AI plays it on this client. False if there is no party when asked for one.
	 */
	public static boolean startNpcBattle(java.util.UUID npcUuid, boolean cobblemonTeam) {
		if (liveBattle == null) {
			return false;
		}
		Map<String, Object> party = cobblemonTeam ? cobblemonParty() : null;
		if (cobblemonTeam && party == null) {
			return false;
		}
		liveBattle.startNpc(npcUuid, party);
		return true;
	}

	/**
	 * Adds an AI level for NPC battles (TODO-35, D-41): {@code factory} makes a fresh AI for one battle, its argument
	 * the NPC's chat debug ({@code ai_debug}). Cobblemon's levels ({@code random}, {@code easy}, {@code normal},
	 * {@code hard}, {@code veryhard}) are Phantasmon's own and cannot be replaced.
	 */
	public static void registerBattleAi(String level, java.util.function.Function<Boolean, PhantasmonBattleAI> factory) {
		com.mystaria.phantasmon.client.battle.GhostBattles.registerAi(level, factory);
	}

	private static final List<HubManagerTab> HUB_MANAGER_TABS = new CopyOnWriteArrayList<>();

	/** Adds a tab to the admins' hub manager, after Phantasmon's own "Hubs" tab (Phantasmon Events: its event hubs). */
	public static void registerHubManagerTab(HubManagerTab tab) {
		HUB_MANAGER_TABS.add(tab);
	}

	/** The add-ons' hub manager tabs, in registration order. */
	public static List<HubManagerTab> hubManagerTabs() {
		return List.copyOf(HUB_MANAGER_TABS);
	}

	/**
	 * A page an add-on adds to the Phantasmon menu (Phantasmon Events: Tournaments): its sidebar {@code id} and
	 * {@code title}, whether it shows now ({@code visible}, asked each time the menu opens), and the page itself, made
	 * once per menu with the menu's {@link MenuHost}. Draw it with {@link com.mystaria.phantasmon.client.gui.menu.MenuUi}.
	 * {@code icon} (2026-12-13, may be null): the tab's 16×16 texture, drawn white with grey shading like Phantasmon's
	 * own ({@code phantasmon:textures/gui/menu/}); the menu tints it.
	 */
	public record MenuPageEntry(String id, Component title, java.util.function.BooleanSupplier visible,
			java.util.function.Function<MenuHost, com.mystaria.phantasmon.client.gui.menu.MenuPage> factory,
			net.minecraft.resources.ResourceLocation icon) {

		/** An entry without an icon (the form before 2026-12-13). */
		public MenuPageEntry(String id, Component title, java.util.function.BooleanSupplier visible,
				java.util.function.Function<MenuHost, com.mystaria.phantasmon.client.gui.menu.MenuPage> factory) {
			this(id, title, visible, factory, null);
		}
	}

	/**
	 * Where an add-on's page sits in the menu's sidebar (2026-12-06): Replays, Hubs, the {@code MAIN} pages, Music,
	 * the {@code TOOLS} pages (an admin's or a game master's), Rewards, Admins, Settings.
	 */
	public enum MenuSlot { MAIN, TOOLS }

	private static final List<MenuPageEntry> MENU_PAGES = new CopyOnWriteArrayList<>();
	private static final List<MenuPageEntry> TOOL_PAGES = new CopyOnWriteArrayList<>();

	/** Adds a page to the Phantasmon menu, after Hubs (the {@code MAIN} slot). */
	public static void registerMenuPage(MenuPageEntry page) {
		registerMenuPage(page, MenuSlot.MAIN);
	}

	/** Adds a page to the Phantasmon menu, in the given slot. */
	public static void registerMenuPage(MenuPageEntry page, MenuSlot slot) {
		(slot == MenuSlot.TOOLS ? TOOL_PAGES : MENU_PAGES).add(page);
	}

	/** Every add-on page, the {@code MAIN} slot first. */
	public static List<MenuPageEntry> menuPages() {
		List<MenuPageEntry> all = new java.util.ArrayList<>(MENU_PAGES);
		all.addAll(TOOL_PAGES);
		return List.copyOf(all);
	}

	/** The add-on pages of one slot, in registration order. */
	public static List<MenuPageEntry> menuPages(MenuSlot slot) {
		return List.copyOf(slot == MenuSlot.TOOLS ? TOOL_PAGES : MENU_PAGES);
	}

	/**
	 * A switch an add-on adds to the Phantasmon menu's Settings page (Phantasmon Events: sending the mirror hubs'
	 * blocks): its {@code label}, a {@code hint} under it (or null), whether it is {@code on} now, and what a click does
	 * ({@code toggle}: the add-on keeps and saves its own value).
	 */
	public record SettingToggle(Component label, Component hint, java.util.function.BooleanSupplier on, Runnable toggle) {
	}

	private static final List<SettingToggle> SETTING_TOGGLES = new CopyOnWriteArrayList<>();

	/** Adds a switch to the Settings page, under "Add-ons", in registration order. */
	public static void registerSettingToggle(SettingToggle toggle) {
		SETTING_TOGGLES.add(toggle);
	}

	public static List<SettingToggle> settingToggles() {
		return List.copyOf(SETTING_TOGGLES);
	}

	/**
	 * Has the update check (D-46) also watch an add-on: {@code repository} is its "owner/name" on GitHub, whose releases
	 * are tagged "v" + version. The message links to Phantasmon's CurseForge page.
	 */
	public static void registerUpdateCheck(String modId, String repository) {
		com.mystaria.phantasmon.client.version.UpdateCheck.watch(modId, repository);
	}

	/** Opens the Phantasmon menu on an add-on's page ({@link #registerMenuPage}), or its first page if hidden. */
	public static void openMenu(String pageId) {
		Minecraft mc = Minecraft.getInstance();
		mc.setScreen(com.mystaria.phantasmon.client.gui.menu.PhantasmonMenuScreen.onPage(mc.screen, pageId));
	}

	/**
	 * A player's face, hat layer included, {@code size} pixels square at {@code (x, y)}: their skin from this server,
	 * else from Mojang (fetched once, kept for the session), Steve or Alex meanwhile.
	 */
	public static void drawPlayerHead(net.minecraft.client.gui.GuiGraphics g, java.util.UUID player, int x, int y, int size) {
		net.minecraft.client.gui.components.PlayerFaceRenderer.draw(g, com.mystaria.phantasmon.client.hub.HubAvatars.skinOf(player), x, y, size);
	}

	/** Phantasmon's WebSocket received an {@code Events*} message (client thread). */
	public static void dispatchEvents(String type, Map<String, Object> data) {
		EVENTS_LISTENERS.forEach(listener -> listener.accept(type, data));
	}
}
