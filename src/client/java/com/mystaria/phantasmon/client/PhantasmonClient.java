package com.mystaria.phantasmon.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;

import com.mystaria.phantasmon.client.auth.AuthService;
import com.mystaria.phantasmon.client.auth.AuthSession;
import com.mystaria.phantasmon.client.auth.SessionRefreshScheduler;
import com.mystaria.phantasmon.client.command.PhantasmonCommands;
import com.mystaria.phantasmon.client.ghost.GhostSession;
import com.mystaria.phantasmon.client.network.BackendConfig;
import com.mystaria.phantasmon.client.network.BackendHealthPinger;
import com.mystaria.phantasmon.client.network.BackendJsonClient;
import com.mystaria.phantasmon.client.network.PingToggle;
import com.mystaria.phantasmon.client.pokemon.PokemonClient;
import com.mystaria.phantasmon.client.pokemon.PcOpener;
import com.mystaria.phantasmon.client.trade.LiveTradeController;

public class PhantasmonClient implements ClientModInitializer {

	private final BackendJsonClient httpClient = new BackendJsonClient();
	private final BackendHealthPinger healthPinger = new BackendHealthPinger(
			() -> BackendConfig.isSet() ? BackendConfig.BASE_URL.resolve("/health") : null);
	private final PingToggle pingToggle = new PingToggle(healthPinger);
	private final AuthSession authSession = new AuthSession();
	private final AuthService authService = new AuthService(httpClient, authSession);
	private final SessionRefreshScheduler refreshScheduler = new SessionRefreshScheduler(authService);
	private final PokemonClient pokemonClient = new PokemonClient(httpClient);
	private final com.mystaria.phantasmon.client.admin.AdminClient adminClient = new com.mystaria.phantasmon.client.admin.AdminClient(httpClient);
	private final PcOpener pcOpener = new PcOpener(pokemonClient, authSession);
	private final GhostSession ghostSession = new GhostSession(authSession);
	private final com.mystaria.phantasmon.client.ghost.GhostPartyHud ghostPartyHud =
			new com.mystaria.phantasmon.client.ghost.GhostPartyHud(pokemonClient, authSession, ghostSession);
	private final LiveTradeController liveTrade = new LiveTradeController(ghostSession, authSession);
	private final com.mystaria.phantasmon.client.battle.LiveBattleController liveBattle =
			new com.mystaria.phantasmon.client.battle.LiveBattleController(ghostSession, authSession);
	private final com.mystaria.phantasmon.client.hub.HubClient hubClient = new com.mystaria.phantasmon.client.hub.HubClient(httpClient);
	private final com.mystaria.phantasmon.client.hub.HubController hub = new com.mystaria.phantasmon.client.hub.HubController(
			hubClient, authSession, ghostSession);

	/** A connection lost for 30 s: what Phantasmon shows goes until it is back. */
	private final com.mystaria.phantasmon.client.network.OutageTimer outage = new com.mystaria.phantasmon.client.network.OutageTimer(600);

	@Override
	public void onInitializeClient() {
		authService.setOnAuthenticated(() -> {
			ghostSession.start();
			// Admin (TODO-25): the backend says whether this player may use /phantasmon admin.
			com.mystaria.phantasmon.client.admin.AdminSession.refresh(adminClient, authSession);
			// Reserved intros and ambiances won (TODO-37), shown by Showtime only to their owners.
			com.mystaria.phantasmon.client.pokemon.RewardContent.refresh();
			// Battle replays recorded while the backend was out of reach.
			com.mystaria.phantasmon.client.replay.ReplayClient.sendPending();
		});
		authService.setOnExpired(() -> net.minecraft.client.Minecraft.getInstance().execute(this::endSession));
		com.mystaria.phantasmon.client.admin.AdminSession.bind(adminClient, authSession);
		ghostSession.setLiveTradeListener(liveTrade);
		ghostSession.setLiveBattleListener(liveBattle);
		ghostSession.setHubListener(hub);
		com.mystaria.phantasmon.client.api.PhantasmonApi.init(hub, ghostSession, httpClient, authSession);
		com.mystaria.phantasmon.client.replay.ReplayClient.init(httpClient, authSession);
		com.mystaria.phantasmon.client.api.PhantasmonApi.bindLiveBattle(liveBattle);
		com.mystaria.phantasmon.client.voice.HubVoice.bind(ghostSession);

		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			pingToggle.onJoin();
			refreshScheduler.start();
			authService.autoLoginIfBackendHealthy();
			com.mystaria.phantasmon.client.gui.menu.CommunityOfferScreen.onJoin(client);
			client.execute(com.mystaria.phantasmon.client.version.UpdateCheck::onJoin);
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			pingToggle.onDisconnect();
			com.mystaria.phantasmon.client.gui.menu.CommunityOfferScreen.onDisconnect();
			refreshScheduler.stop();
			com.mystaria.phantasmon.client.battle.BattleVisuals.clear();
			com.mystaria.phantasmon.client.battle.BattleFieldScenes.clear();
			com.mystaria.showtime.audio.BattleMusic.stop();
			leaveBackend();
		});
		// Another backend address saved in Settings (2026-11-25): used at once, no restart. The old backend's session
		// ends; in a world, the login on the new one starts (and says how it went in the chat).
		BackendConfig.setOnChange(() -> {
			endSession();
			if (BackendConfig.isSet() && net.minecraft.client.Minecraft.getInstance().player != null) {
				authService.login();
			}
		});
		// Hub builds (D-34): a chunk the server (re)sends has lost its client-only blocks — built again.
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents.CHUNK_LOAD.register((level, chunk) ->
				com.mystaria.phantasmon.client.hub.HubBuilds.onChunkLoad(level, chunk.getPos()));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			ghostSession.onClientTick();
			if (outage.tick(authSession.isAuthenticated(), ghostSession.isConnected())) {
				stopShowing(); // the connection is still being retried: everything comes back with it
			}
			com.mystaria.phantasmon.client.gui.menu.CommunityOfferScreen.tick(client);
			pcOpener.tick();
			com.mystaria.phantasmon.client.battle.TrainerProfiles.tick();
			liveTrade.tick();
			liveBattle.tick();
			com.mystaria.phantasmon.client.replay.ReplayPlayer.tick();
			hub.tick();
			com.mystaria.phantasmon.client.hub.HubPlacement.tick();
			com.mystaria.phantasmon.client.voice.HubVoice.tick();
			com.mystaria.phantasmon.client.battle.BattleFieldScenes.tick();
			ghostPartyHud.tick();
			com.mystaria.phantasmon.client.compat.BattleExtrasCompat.tick();
			PhantasmonKeybinds.tick(pcOpener, this::openHubManager);
		});

		WorldRenderEvents.AFTER_ENTITIES.register(hub::renderWorld);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(context ->
				com.mystaria.phantasmon.client.hub.HubDebugBorders.render(context, hub::anchorsHere));
		WorldRenderEvents.AFTER_TRANSLUCENT.register(com.mystaria.phantasmon.client.hub.HubPlacement::render);
		HudRenderCallback.EVENT.register((graphics, tickCounter) -> ghostPartyHud.render(graphics));
		HudRenderCallback.EVENT.register((graphics, tickCounter) -> com.mystaria.phantasmon.client.replay.ReplayPlayer.renderHud(graphics));
		com.mystaria.phantasmon.client.replay.ReplayPlayer.bindBusy(liveBattle::busy);
		// The replay's bar takes its clicks and keys over Cobblemon's battle screen (where a replay is watched).
		net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (!(screen instanceof com.cobblemon.mod.common.client.gui.battle.BattleGUI)) {
				return;
			}
			net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterRender(screen).register((s, graphics, mx, my, tickDelta) ->
					com.mystaria.phantasmon.client.replay.ReplayPlayer.renderOverScreen(s, graphics, mx, my));
			net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseClick(screen).register((s, mx, my, button) ->
					!com.mystaria.phantasmon.client.replay.ReplayPlayer.mouseClicked(s, mx, my, button));
			net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseRelease(screen).register((s, mx, my, button) ->
					!com.mystaria.phantasmon.client.replay.ReplayPlayer.mouseReleased(mx, my, button));
			net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents.allowKeyPress(screen).register((s, key, scancode, modifiers) ->
					!com.mystaria.phantasmon.client.replay.ReplayPlayer.keyPressed(key, modifiers));
		});

		// A PC block opens Cobblemon's PC, with a button to the Phantasmon PC (2026-12-06).
		com.mystaria.phantasmon.client.gui.PcSwap.register(pokemonClient, authSession);
		com.mystaria.phantasmon.client.battle.ShowtimeBridge.register(liveBattle);
		com.mystaria.phantasmon.client.battle.GhostVirtualItems.register();
		com.mystaria.phantasmon.client.battle.NewMegas.register();
		com.mystaria.phantasmon.client.wheel.GhostWheelOptions.bind(liveTrade, liveBattle);
		PhantasmonKeybinds.register();
		// Looks (TODO-37): the glowing shell drawn over Phantasmon's Pokémon in the world.
		net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback.EVENT.register(
				(entityType, renderer, helper, context) -> {
					if (renderer instanceof com.cobblemon.mod.common.client.render.pokemon.PokemonRenderer pokemonRenderer) {
						helper.register(new com.mystaria.phantasmon.client.pokemon.LookShellLayer(pokemonRenderer));
					}
				});
		// Look filters (TODO-37): the recoloured copies are made again from the new textures after F3+T.
		net.fabricmc.fabric.api.resource.ResourceManagerHelper.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES)
				.registerReloadListener(new net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener() {
					@Override
					public net.minecraft.resources.ResourceLocation getFabricId() {
						return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("phantasmon", "look_textures");
					}

					@Override
					public void onResourceManagerReload(net.minecraft.server.packs.resources.ResourceManager manager) {
						com.mystaria.phantasmon.client.pokemon.LookTextures.clear();
					}
				});
		com.mystaria.phantasmon.client.gui.menu.PhantasmonMenuScreen.bindHubs(new com.mystaria.phantasmon.client.gui.menu.PhantasmonMenuScreen.HubAccess(hubClient, authSession, hub));
		com.mystaria.phantasmon.client.hub.HubPlacement.register();
		com.mystaria.phantasmon.client.admin.AdminCommands.register(adminClient, authSession, pcOpener, pingToggle, liveBattle);
		com.mystaria.phantasmon.client.hub.HubCommands.register(hub);
		PhantasmonCommands.register(authService, ghostSession, liveTrade, liveBattle);
	}

	/**
	 * The session on the backend ends while the player may stay in the world (address erased or changed, account deleted,
	 * session expired; 2026-12-10): everything Phantasmon and its add-ons show or run stops at once. Client thread.
	 */
	private void endSession() {
		ghostSession.stop(); // also ends a running trade, lobby, battle or spectated battle
		authSession.clear();
		com.mystaria.phantasmon.client.replay.ReplayPlayer.stop();
		com.mystaria.phantasmon.client.hub.HubPlacement.cancel();
		com.mystaria.phantasmon.client.admin.AdminSession.clear();
		com.mystaria.phantasmon.client.pokemon.RewardContent.clear();
		com.mystaria.phantasmon.client.battle.TrainerProfiles.clear();
		stopShowing();
		net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
		if (mc.screen instanceof com.mystaria.phantasmon.client.gui.PhantasmonCanvasScreen) {
			mc.setScreen(null); // the PC and the like; the menu stays, it shows how the disconnection went
		}
		// The commands follow the address. The server's tree is kept: the player is still on that server.
		com.mystaria.phantasmon.client.admin.CommandTreeRefresher.refresh();
	}

	/** What stands in the world or on the HUD goes: hubs, their avatars, the Ghost team, the add-ons' own. */
	private void stopShowing() {
		hub.endSession();
		ghostPartyHud.endSession();
		com.mystaria.phantasmon.client.api.PhantasmonApi.backendLeft();
	}

	/** World left: the session on the backend ends with it, and what was shown went with the world. */
	private void leaveBackend() {
		ghostSession.stop();
		hub.reset();
		com.mystaria.phantasmon.client.hub.HubPlacement.cancel();
		com.mystaria.phantasmon.client.admin.AdminSession.clear();
		com.mystaria.phantasmon.client.pokemon.RewardContent.clear();
		com.mystaria.phantasmon.client.admin.CommandTreeRefresher.clear();
		authSession.clear();
	}

	/** Key H: the Phantasmon menu on its Hubs page (an admin's manager or a player's); not logged in: a message. */
	private void openHubManager() {
		net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
		if (mc.player == null || mc.screen != null) {
			return;
		}
		// Not connected (2026-11-18): the menu opens anyway, on its Settings (the backend address), the pages that need
		// the backend left out — the only way in without Mod Menu when the address is wrong or the backend is down.
		// H again while placing an anchor: placing stops, the manager opens.
		com.mystaria.phantasmon.client.hub.HubPlacement.cancel();
		mc.setScreen(new com.mystaria.phantasmon.client.gui.menu.PhantasmonMenuScreen(null, com.mystaria.phantasmon.client.gui.menu.PhantasmonMenuScreen.Category.HUBS));
	}
}
