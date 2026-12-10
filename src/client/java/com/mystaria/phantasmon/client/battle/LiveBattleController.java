package com.mystaria.phantasmon.client.battle;

import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.cobblemon.mod.common.api.net.NetworkPacket;
import com.cobblemon.mod.common.client.CobblemonClient;
import com.cobblemon.mod.common.net.messages.client.battle.BattleEndPacket;
import com.cobblemon.mod.common.net.messages.client.battle.BattleInitializePacket;
import com.cobblemon.mod.common.net.messages.client.battle.BattleMakeChoicePacket;
import com.cobblemon.mod.common.net.messages.server.battle.BattleSelectActionsPacket;
import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import com.mystaria.phantasmon.client.command.ChatActions;
import com.mystaria.phantasmon.client.auth.AuthSession;
import com.mystaria.phantasmon.client.ghost.GhostSession;
import com.mystaria.showtime.battle.BattleCameraDirector;
import com.mystaria.showtime.battle.BattleCinematic;
import com.mystaria.phantasmon.client.gui.PhantasmonBattleLobbyScreen;
import com.mystaria.phantasmon.client.network.BackendErrorMessages;
import com.mystaria.phantasmon.client.pokemon.PokemonDto;

/**
 * Client side of a live Ghost battle (Phase 9) — invitation, lobby, role, relay, timer, end.
 *
 * <p><b>Lobby</b> (team preview, Showdown style): an accepted invitation opens {@link PhantasmonBattleLobbyScreen}
 * for both players. Each one sees their own team and only the opponent's models and names, switches between
 * their Ghosts and a copy of their Cobblemon party, picks a lead (never shown to the opponent) and gets ready;
 * the battle starts when both are. The lobby timer (150 s) readies whoever is not, with their first Pokémon.
 *
 * <p><b>Host</b> (picked by the backend, alternating between the two players): runs Cobblemon's battle engine
 * locally ({@link GhostBattles#startHostedBattle}); its own actor feeds this client's Cobblemon UI, the guest's
 * actor is encoded and relayed ({@code BattlePacket}); the guest's choices come back ({@code BattleChoice}) and
 * are applied to the engine; it reports the result. <b>Guest</b>: plays the relayed packets into its own
 * Cobblemon UI and sends its choices to the host. Both build the same world scene ({@link BattleVisuals}).
 *
 * <p><b>Turn timer</b> (a design rule): off by default; either player turns it on for both with
 * the chat button, it can't be turned off again; after 90 s without a
 * choice an automatic one is played. The host enforces it for both sides (with a short network grace for the
 * guest); each client shows its own countdown in the action bar.
 */
public final class LiveBattleController implements LiveBattleListener {

	private static final Logger LOG = LoggerFactory.getLogger(LiveBattleController.class);
	private static final Gson GSON = new GsonBuilder().setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();
	private static final long GUEST_GRACE_MILLIS = 3000;

	private final GhostSession ghostSession;
	private final AuthSession session;

	private UUID pendingInviteUuid;
	private String pendingInviteFrom;

	private BattleLobbyState lobby;
	private boolean lobbyScreenRequested;
	/** Opponent's team size, from the lobby preview — the guest gets no other way to know it before the battle. */
	private int lastOpponentTeamSize = 6;

	/**
	 * Battle launch cinematic ({@link BattleCinematic}): the host starts its engine only once the intro is over, and
	 * the guest holds whatever the host relays until then, so both clients see the intro, then the same battle.
	 */
	private long holdRelayedUntil;
	/**
	 * Host: the engine starts with the intro (booting Showdown / building the battle took 0-10 s after it —
	 * 2026-10-05), and what it sends this client's UI waits here until the intro is over, like the guest's relayed
	 * packets. Filled on the battle thread, emptied on the client thread.
	 */
	/** The battle's ambiance, from BattleSessionStarted (Showtime A3). */
	private String battleAmbiance;
	/** Packets for the host's own UI held during the intro, and the visuals (Runnable) that must follow them in order. */
	private final java.util.concurrent.ConcurrentLinkedQueue<Object> hostHeld = new java.util.concurrent.ConcurrentLinkedQueue<>();
	private volatile long holdHostUntil;
	private final List<Map<String, Object>> heldPackets = new ArrayList<>();

	private UUID battleUuid;
	private boolean host;
	private UUID opponentUuid;
	private String opponentName;
	private UUID cobblemonBattleId;
	private boolean timerEnabled;
	private int timerSeconds = 90;
	/** This client's own countdown (both roles), 0 = not waiting on us. */
	private long localDeadline;
	private boolean localAwaitingChoice;
	/** Host only: enforcement deadlines per player uuid. */
	private final Map<UUID, Long> enforcedDeadlines = new HashMap<>();
	private long lastActionBarSecond = -1;

	/** Admin solo battle: the opponent is a mirror of our own team, played by Cobblemon's AI on this client. */
	private boolean solo;
	/** Its AI level ({@code random} for the mirror; an event NPC's own, Phantasmon Events). */
	private String soloAi;
	/** Host: players watching our battle; their catch-up waits here until the engine's battle exists. */
	private final java.util.Set<UUID> spectators = java.util.concurrent.ConcurrentHashMap.newKeySet();
	private final java.util.Set<UUID> pendingCatchUps = java.util.concurrent.ConcurrentHashMap.newKeySet();
	/** Host: players who see our field from afar (server group, Hub), and those whose catch-up waits for the engine. */
	private final java.util.Set<UUID> fieldViewers = java.util.concurrent.ConcurrentHashMap.newKeySet();
	private final java.util.Set<UUID> pendingFieldCatchUps = java.util.concurrent.ConcurrentHashMap.newKeySet();
	/** Spectator: the battle we watch (backend uuid), its two players, and whether its catch-up has arrived. */
	private UUID spectatingUuid;
	private UUID spectatingHost;
	/** The watched battle's ambiance, from BattleSpectateStarted (Showtime A3). */
	private String spectatingAmbiance;
	private String spectatingHostName;
	private String spectatingGuestName;
	private UUID spectatingCobblemonId;
	private boolean spectateInitialized;

	public LiveBattleController(GhostSession ghostSession, AuthSession session) {
		this.ghostSession = ghostSession;
		this.session = session;
		CobblemonPackets.addDeliveryListener(this::onPacketDeliveredToUi);
		GhostBattles.setLocalChoiceListener(this::onLocalChoiceMade);
	}

	/** Team a player brings (CAD Partie 1 §31): their Ghosts, or a copy of their real Cobblemon party. */
	public enum TeamChoice { GHOST, COBBLEMON }

	// ---- Player actions ----

	/** Cobblemon's interaction wheel ("Ghost Battle"): invites the player the wheel is open on. */
	public void invitePlayer(UUID targetUuid) {
		invite(targetUuid, TeamChoice.GHOST);
	}

	private void invite(UUID targetUuid, TeamChoice team) {
		if (!requireReady()) {
			return;
		}
		if (battleUuid != null || lobby != null) {
			chat(Component.translatable("phantasmon.battle.error.already_battling").withStyle(ChatFormatting.RED));
			return;
		}
		Map<String, Object> message = withTeam(team);
		if (message == null) {
			return;
		}
		message.put("target_uuid", targetUuid);
		send("BattleInvite", message);
	}

	public void acceptInvite() {
		acceptInvite(TeamChoice.GHOST);
	}

	/** Wheel "Watch Ghost battle": watch the battle {@code targetUuid} plays in, like Cobblemon's spectate. */
	public void spectatePlayer(UUID targetUuid) {
		if (!requireReady()) {
			return;
		}
		if (battleUuid != null || lobby != null || spectatingUuid != null) {
			chat(Component.translatable("phantasmon.battle.error.already_battling").withStyle(ChatFormatting.RED));
			return;
		}
		send("BattleSpectate", Map.of("target_uuid", targetUuid));
	}

	/** {@code /phantasmon admin battle solo}: a battle against a mirror of our own Ghost team (admins only). */
	public void startSolo() {
		if (!requireReady()) {
			return;
		}
		if (battleUuid != null || lobby != null || spectatingUuid != null) {
			chat(Component.translatable("phantasmon.battle.error.already_battling").withStyle(ChatFormatting.RED));
			return;
		}
		send("BattleSoloStart", Map.of());
	}

	/**
	 * Phantasmon Events: a battle against an event's trainer NPC, with the Ghost team ({@code cobblemonParty} null) or
	 * that Cobblemon party ({@code team: COBBLEMON}, {@code party}). The backend answers with the session, played
	 * here against the NPC's AI.
	 */
	public void startNpc(UUID npcUuid, Map<String, Object> cobblemonParty) {
		if (!requireReady()) {
			return;
		}
		if (battleUuid != null || lobby != null || spectatingUuid != null) {
			chat(Component.translatable("phantasmon.battle.error.already_battling").withStyle(ChatFormatting.RED));
			return;
		}
		Map<String, Object> message = new java.util.HashMap<>();
		if (cobblemonParty != null) {
			message.putAll(cobblemonParty);
		} else {
			message.put("team", "GHOST");
		}
		message.put("npc_uuid", npcUuid.toString());
		send("BattleNpcStart", message);
	}

	public void acceptInvite(TeamChoice team) {
		respond(true, team);
	}

	public void declineInvite() {
		respond(false, TeamChoice.GHOST);
	}

	/**
	 * The team fields of an invite / answer: nothing for Ghosts (the backend reads the active team), else
	 * {@code team: COBBLEMON} and a copy of the party. {@code null} (and a chat message) if the party is empty.
	 */
	private static Map<String, Object> withTeam(TeamChoice team) {
		Map<String, Object> message = new java.util.HashMap<>();
		if (team == TeamChoice.COBBLEMON) {
			List<Map<String, Object>> party = CobblemonPartySnapshot.current();
			if (party.isEmpty()) {
				chat(Component.translatable("phantasmon.battle.error.empty_cobblemon_party").withStyle(ChatFormatting.RED));
				return null;
			}
			message.put("team", "COBBLEMON");
			message.put("party", party);
		}
		return message;
	}

	private void respond(boolean accept, TeamChoice team) {
		if (!requireReady()) {
			return;
		}
		if (pendingInviteUuid == null) {
			chat(Component.translatable("phantasmon.battle.error.no_invite").withStyle(ChatFormatting.RED));
			return;
		}
		Map<String, Object> message = accept ? withTeam(team) : new java.util.HashMap<>();
		if (message == null) {
			return; // empty Cobblemon party: the invitation stays open, the player can still answer with Ghosts
		}
		UUID inviteUuid = pendingInviteUuid;
		pendingInviteUuid = null;
		message.put("invite_uuid", inviteUuid);
		message.put("accept", accept);
		send("BattleInviteResponse", message);
		if (!accept) {
			chat(Component.translatable("phantasmon.battle.invite.you_declined", pendingInviteFrom));
		}
	}

	// ---- Lobby actions (PhantasmonBattleLobbyScreen) ----

	public BattleLobbyState lobby() {
		return lobby;
	}

	/** Click on one of our rail slots: that Pokémon leads. Only we are told (the opponent must not know). */
	/** Singles: picks the lead. Only we are told. */
	public void lobbySelectLead(int index) {
		if (lobby == null || lobby.ownReady() || lobby.ownSlot(index) == null || lobby.ownLead() == index) {
			return;
		}
		send("BattleLobbySetLead", Map.of("lobby_uuid", lobby.lobbyUuid(), "index", index));
	}

	/**
	 * Doubles: picks this Pokémon next (1 and 2 lead, left then right; the next ones wait on the bench) or, picked
	 * already, takes it out. Only we are told.
	 */
	public void lobbyTogglePick(int index) {
		if (lobby == null || lobby.ownReady() || lobby.ownSlot(index) == null) {
			return;
		}
		send("BattleLobbyPick", Map.of("lobby_uuid", lobby.lobbyUuid(), "index", index));
	}

	public void lobbyToggleReady() {
		if (lobby != null) {
			send("BattleLobbySetReady", Map.of("lobby_uuid", lobby.lobbyUuid(), "ready", !lobby.ownReady()));
		}
	}

	/** Ghosts ⇄ copy of the Cobblemon party. Unreadies the opponent (what they saw changed). */
	public void lobbySwitchTeam() {
		if (lobby == null || lobby.ownReady()) {
			return;
		}
		Map<String, Object> message = withTeam(lobby.ownIsCobblemon() ? TeamChoice.GHOST : TeamChoice.COBBLEMON);
		if (message == null) {
			return;
		}
		message.put("lobby_uuid", lobby.lobbyUuid());
		if (!message.containsKey("team")) {
			message.put("team", "GHOST");
		}
		send("BattleLobbySetTeam", message);
	}

	/** Battle format, for both players (TODO-24): the backend unreadies everyone. */
	public void lobbySetFormat(String formatId) {
		if (lobby != null && formatId != null && !formatId.equals(lobby.formatId())) {
			send("BattleLobbySetFormat", Map.of("lobby_uuid", lobby.lobbyUuid(), "format_id", formatId));
		}
	}

	/** Battle ambiance, for both players (Showtime A3); "" = each player's own. */
	public void lobbySetAmbiance(String ambiance) {
		if (lobby != null && ambiance != null && !ambiance.equals(lobby.ambiance())) {
			send("BattleLobbySetAmbiance", Map.of("lobby_uuid", lobby.lobbyUuid(), "ambiance", ambiance));
		}
	}

	/** The intro imposed by the lobby, by name, or null: none (empty, or an older backend's random index). */
	private static String imposedIntro(Object name) {
		return name instanceof String text && !text.isEmpty() ? text : null;
	}

	/** Battle intro, for both players; "" = each player's own. */
	public void lobbySetIntro(String intro) {
		if (lobby != null && intro != null && !intro.equals(lobby.intro())) {
			send("BattleLobbySetIntro", Map.of("lobby_uuid", lobby.lobbyUuid(), "intro", intro));
		}
	}

	/** Battle field (League Reborn), for both players; "" = none. */
	public void lobbySetField(String field) {
		if (lobby != null && field != null && !field.equals(lobby.field())) {
			send("BattleLobbySetField", Map.of("lobby_uuid", lobby.lobbyUuid(), "field", field));
		}
	}

	/** Whether a Ghost battle, its lobby or a spectated battle is going on: no replay then. */
	public boolean busy() {
		return battleUuid != null || lobby != null || spectatingUuid != null;
	}

	/** The ambiance imposed on the Ghost battle being played or watched (from the lobby), or null: each player's own. */
	public String battleAmbiance() {
		String ambiance = battleUuid != null ? battleAmbiance : spectatingUuid != null ? spectatingAmbiance
				: com.mystaria.phantasmon.client.replay.ReplayPlayer.ambiance();
		return ambiance == null || ambiance.isEmpty() ? null : ambiance;
	}

	public void lobbyEnableTimer() {
		if (lobby != null && !lobby.timerOn()) {
			send("BattleLobbyTimerEnable", Map.of("lobby_uuid", lobby.lobbyUuid()));
		}
	}

	/** QUITTER confirmed: cancels the lobby for both players. */
	public void lobbyLeave() {
		if (lobby != null) {
			UUID lobbyUuid = lobby.lobbyUuid();
			lobby = null;
			send("BattleLobbyLeave", Map.of("lobby_uuid", lobbyUuid));
		}
	}

	/** Lobby screen removed by anything else than the battle starting or the lobby ending: same as leaving. */
	public void onLobbyScreenRemoved() {
		lobbyLeave();
	}

	public String localPlayerName() {
		return localName();
	}

	/** Whether the turn timer is on in the current battle (battle screen button). */
	public boolean timerOn() {
		return timerEnabled;
	}

	/** Seconds left for this player's choice, or -1 while not waiting on them (battle screen button). */
	public long timerSecondsLeft() {
		if (!timerEnabled || localDeadline <= 0) {
			return -1;
		}
		return Math.max(0, (localDeadline - System.currentTimeMillis() + 999) / 1000);
	}

	/** The chat [Timer] button: in the lobby, its timer; in battle, the 90 s turn timer for both players. */
	public void enableTimer() {
		if (lobby != null) {
			lobbyEnableTimer();
			return;
		}
		if (battleUuid == null) {
			chat(Component.translatable("phantasmon.battle.error.not_battling").withStyle(ChatFormatting.RED));
			return;
		}
		if (timerEnabled) {
			chat(Component.translatable("phantasmon.battle.timer.already_on").withStyle(ChatFormatting.GRAY));
			return;
		}
		send("BattleTimerEnable", Map.of("battle_uuid", battleUuid));
	}

	/** Called every client tick: countdown display and (host) timer enforcement. */
	public void tick() {
		if (spectatingUuid != null && spectateInitialized && CobblemonClient.INSTANCE.getBattle() == null) {
			// Cobblemon's back button (spectator screen) ended its battle locally: tell the backend we stopped watching.
			send("BattleSpectateLeave", Map.of("battle_uuid", spectatingUuid));
			endSpectatingLocally();
		}
		if (lobbyScreenRequested) {
			// Opened from the tick, outside of any command dispatch (same chat-close race as the trade screen).
			lobbyScreenRequested = false;
			if (lobby != null) {
				Minecraft.getInstance().setScreen(new PhantasmonBattleLobbyScreen(this));
			}
		}
		long nowMillis = System.currentTimeMillis();
		if (!hostHeld.isEmpty() && nowMillis >= holdHostUntil) {
			Object held;
			while ((held = hostHeld.poll()) != null) {
				if (held instanceof NetworkPacket<?> packet) {
					CobblemonPackets.dispatchLocally(packet);
				} else if (held instanceof Runnable visual) {
					Minecraft.getInstance().execute(visual); // after the packets before it (same queue)
				}
			}
		}
		if (!heldPackets.isEmpty() && nowMillis >= holdRelayedUntil) {
			List<Map<String, Object>> held = new ArrayList<>(heldPackets);
			heldPackets.clear();
			held.forEach(this::playRelayedPacket);
		}
		if (battleUuid == null || !timerEnabled) {
			return;
		}
		long now = System.currentTimeMillis();
		if (localDeadline > 0) {
			long remaining = Math.max(0, (localDeadline - now + 999) / 1000);
			if (remaining != lastActionBarSecond && Minecraft.getInstance().player != null) {
				lastActionBarSecond = remaining;
				Minecraft.getInstance().player.displayClientMessage(
						Component.translatable("phantasmon.battle.timer.countdown", remaining)
								.withStyle(remaining <= 10 ? ChatFormatting.RED : ChatFormatting.AQUA), true);
			}
		}
		if (host && cobblemonBattleId != null) {
			for (Map.Entry<UUID, Long> entry : new ArrayList<>(enforcedDeadlines.entrySet())) {
				if (now >= entry.getValue()) {
					enforcedDeadlines.remove(entry.getKey());
					GhostBattles.forceAutomaticChoice(cobblemonBattleId, entry.getKey());
					if (entry.getKey().equals(localUuid())) {
						clearLocalCountdown();
					}
				}
			}
		}
	}

	// ---- Server events ----

	@Override
	public void onLiveBattleMessage(String type, Map<String, Object> data) {
		switch (type) {
			case "BattleInviteReceived" -> onInviteReceived(data);
			case "BattleInviteSent" -> chat(Component.translatable("phantasmon.battle.invite.sent", string(data.get("to_name"))));
			case "BattleInviteDeclined" -> chat(Component.translatable("phantasmon.battle.invite.declined", string(data.get("by_name")))
					.withStyle(ChatFormatting.GOLD));
			case "BattleLobbyUpdated" -> onLobbyUpdated(data);
			case "BattleLobbyCancelled" -> onLobbyCancelled(data);
			case "BattleSessionStarted" -> onSessionStarted(data);
			case "BattlePacket" -> onRelayedPacket(data);
			case "BattleChoice" -> onRelayedChoice(data);
			case "BattleTimerEnabled" -> onTimerEnabled(data);
			case "BattleEnded" -> onEnded(data);
			case "BattleSessionError" -> onSessionError(string(data.get("error_code")));
			case "BattleSpectatorJoined" -> onSpectatorJoined(data);
			case "BattleSpectatorLeft" -> onSpectatorLeft(data);
			case "BattleSpectateStarted" -> onSpectateStarted(data);
			case "BattleSpectatorPacket" -> onSpectatorPacket(data);
			case "BattleSpectateEnded" -> onSpectateEnded(data);
			case "BattleFieldViewerJoined" -> onFieldViewerJoined(data);
			case "BattleFieldViewerLeft" -> onFieldViewerLeft(data);
			case "BattleFieldPacket" -> BattleFieldScenes.onPacket(uuid(data.get("battle_uuid")), string(data.get("id")),
					string(data.get("payload")));
			case "BattleFieldAmbiance" -> BattleFieldScenes.onAmbiance(uuid(data.get("battle_uuid")), string(data.get("ambiance")));
			case "BattleFieldEnded" -> BattleFieldScenes.onEnded(uuid(data.get("battle_uuid")), string(data.get("reason")));
			default -> {
			}
		}
	}

	@Override
	public void onConnectionLost() {
		pendingInviteUuid = null;
		if (lobby != null) {
			lobby = null;
			closeLobbyScreen();
			com.mystaria.showtime.audio.BattleMusic.stop();
			chat(Component.translatable("phantasmon.battle.lobby.connection_lost").withStyle(ChatFormatting.RED));
		}
		if (battleUuid != null) {
			endLocally();
			chat(Component.translatable("phantasmon.battle.connection_lost").withStyle(ChatFormatting.RED));
		}
		if (spectatingUuid != null) {
			endSpectatingLocally();
		}
		BattleFieldScenes.clear();
	}

	// ---- Field viewers (battle seen from afar, BattleFieldScenes) ----

	/** Host: someone now sees our field; they get it as it stands, then the spectator stream. */
	private void onFieldViewerJoined(Map<String, Object> data) {
		UUID viewer = uuid(data.get("viewer_uuid"));
		if (!host || battleUuid == null || viewer == null || !battleUuid.equals(uuid(data.get("battle_uuid")))) {
			return;
		}
		fieldViewers.add(viewer);
		if (cobblemonBattleId == null) {
			pendingFieldCatchUps.add(viewer); // the engine's battle doesn't exist yet (intro): sent once it does
		} else {
			sendFieldCatchUp(viewer);
		}
	}

	private void onFieldViewerLeft(Map<String, Object> data) {
		UUID viewer = uuid(data.get("viewer_uuid"));
		if (viewer != null) {
			fieldViewers.remove(viewer);
			pendingFieldCatchUps.remove(viewer);
		}
	}

	private void sendFieldCatchUp(UUID viewer) {
		UUID currentBattle = battleUuid;
		UUID engineBattle = cobblemonBattleId;
		if (currentBattle == null || engineBattle == null) {
			return;
		}
		GhostBattles.fieldCatchUp(engineBattle, packets -> {
			for (NetworkPacket<?> packet : packets) {
				sendToSpectators(currentBattle, packet, viewer);
			}
		});
	}

	/** Host: whether anyone watches or sees the field — the spectator stream is only sent then. */
	private boolean hasAudience() {
		return !spectators.isEmpty() || !fieldViewers.isEmpty();
	}

	// ---- Spectators ----

	/** Both players: someone watches. Host: send them the battle so far, then stream to them. */
	private void onSpectatorJoined(Map<String, Object> data) {
		UUID spectator = uuid(data.get("spectator_uuid"));
		if (battleUuid == null || spectator == null || !battleUuid.equals(uuid(data.get("battle_uuid")))) {
			return;
		}
		chat(Component.translatable("phantasmon.battle.spectator.joined", string(data.get("spectator_name"))).withStyle(ChatFormatting.GRAY));
		if (!host) {
			return;
		}
		spectators.add(spectator);
		if (cobblemonBattleId == null) {
			pendingCatchUps.add(spectator); // the engine's battle doesn't exist yet (intro): sent once it does
		} else {
			sendCatchUp(spectator);
		}
	}

	private void onSpectatorLeft(Map<String, Object> data) {
		UUID spectator = uuid(data.get("spectator_uuid"));
		if (spectator != null) {
			spectators.remove(spectator);
			pendingCatchUps.remove(spectator);
		}
	}

	/** Host: the spectator's catch-up, addressed to them alone. */
	private void sendCatchUp(UUID spectator) {
		UUID currentBattle = battleUuid;
		UUID engineBattle = cobblemonBattleId;
		if (currentBattle == null || engineBattle == null) {
			return;
		}
		GhostBattles.spectatorCatchUp(engineBattle, packets -> {
			for (NetworkPacket<?> packet : packets) {
				sendToSpectators(currentBattle, packet, spectator);
			}
		});
	}

	/** Host, battle thread: one update of the engine's spectator stream, for every spectator and field viewer (none: not sent). */
	private void relayToSpectators(NetworkPacket<?> packet) {
		UUID currentBattle = battleUuid;
		if (currentBattle != null && hasAudience()) {
			sendToSpectators(currentBattle, packet, null);
		}
	}

	private void sendToSpectators(UUID currentBattle, NetworkPacket<?> packet, UUID onlySpectator) {
		try {
			CobblemonPackets.Encoded encoded = CobblemonPackets.encode(packet);
			sendSpectatorPayload(currentBattle, encoded.id(), encoded.payload(), onlySpectator);
		} catch (Exception ex) {
			LOG.error("Cannot relay battle packet {} to the spectators", packet.getId(), ex);
		}
	}

	private void sendSpectatorPayload(UUID currentBattle, String id, byte[] payload, UUID onlySpectator) {
		Map<String, Object> message = new HashMap<>();
		message.put("battle_uuid", currentBattle);
		message.put("id", id);
		message.put("payload", Base64.getEncoder().encodeToString(payload));
		if (onlySpectator != null) {
			message.put("spectator_uuid", onlySpectator);
		}
		send("BattleSpectatorPacket", message);
	}

	/** Spectator: the backend accepted; the host's catch-up and stream follow. */
	private void onSpectateStarted(Map<String, Object> data) {
		com.mystaria.phantasmon.client.replay.ReplayPlayer.stop();
		spectatingUuid = uuid(data.get("battle_uuid"));
		spectatingHost = uuid(data.get("host_uuid"));
		spectatingAmbiance = string(data.get("ambiance"));
		spectatingHostName = string(data.get("host_name"));
		spectatingGuestName = string(data.get("guest_name"));
		spectateInitialized = false;
		spectatingCobblemonId = null;
		chat(Component.translatable("phantasmon.battle.spectate.started", spectatingHostName, spectatingGuestName)
				.withStyle(ChatFormatting.AQUA));
	}

	/**
	 * Spectator: one packet of the host's spectator stream, played into Cobblemon's UI (which opens in spectator mode
	 * from the catch-up's {@code BattleInitializePacket}). Anything before the catch-up is dropped — the catch-up
	 * carries the whole battle as it stands. Same packet policy as a guest (SEC-2).
	 */
	private void onSpectatorPacket(Map<String, Object> data) {
		if (spectatingUuid == null || !spectatingUuid.equals(uuid(data.get("battle_uuid")))) {
			return;
		}
		String id = string(data.get("id"));
		if (!RelayedPacketPolicy.guestAccepts(id)) {
			LOG.warn("Dropped a non-battle packet relayed to a spectator: {}", id);
			return;
		}
		try {
			byte[] payload = Base64.getDecoder().decode(string(data.get("payload")));
			if (FormeChangeVisual.PACKET_ID.equals(id)) {
				if (spectateInitialized) {
					BattleVisuals.transform(FormeChangeVisual.fromBytes(payload));
				}
				return;
			}
			if (ActionEffectEvent.PACKET_ID.equals(id)) {
				if (spectateInitialized) {
					ActionEffectPlayer.play(ActionEffectEvent.fromBytes(payload), null);
				}
				return;
			}
			NetworkPacket<?> packet = CobblemonPackets.decode(new CobblemonPackets.Encoded(id, payload));
			if (packet instanceof BattleInitializePacket init) {
				spectateInitialized = true;
				BattleVisuals.joinInProgress(); // the catch-up: the battle as it stands, its Pokémon already out
				spectatingCobblemonId = init.getBattleId();
				com.mystaria.showtime.audio.BattleMusic.play(com.mystaria.showtime.audio.BattleMusic.Track.BATTLE);
			} else if (!spectateInitialized) {
				return;
			}
			CobblemonPackets.dispatchLocally(packet);
		} catch (Exception ex) {
			LOG.error("Cannot play spectated battle packet {}", id, ex);
		}
	}

	/** Spectator: the battle is over (or we left). */
	private void onSpectateEnded(Map<String, Object> data) {
		if (spectatingUuid == null || !spectatingUuid.equals(uuid(data.get("battle_uuid")))) {
			return;
		}
		String reason = string(data.get("reason"));
		UUID winner = uuid(data.get("winner_uuid"));
		String winnerName = winner == null ? null : winner.equals(spectatingHost) ? spectatingHostName : spectatingGuestName;
		endSpectatingLocally();
		if ("LEFT".equals(reason)) {
			return;
		}
		chat((winner == null ? Component.translatable("phantasmon.battle.spectate.ended.draw")
				: Component.translatable("phantasmon.battle.spectate.ended.won", winnerName)).withStyle(ChatFormatting.GOLD));
	}

	private void endSpectatingLocally() {
		UUID id = spectatingCobblemonId;
		var clientBattle = CobblemonClient.INSTANCE.getBattle();
		// Also when Cobblemon's back button already dropped its battle (no end packet then): the show ends with it, or
		// its ambiance stayed on as if the battle went on (2026-11-22).
		if (id != null && (clientBattle == null || id.equals(clientBattle.getBattleId()))) {
			CobblemonPackets.dispatchLocally(new BattleEndPacket());
		}
		BattleVisuals.clear();
		com.mystaria.showtime.audio.BattleMusic.stop();
		spectatingUuid = null;
		spectatingHost = null;
		spectatingCobblemonId = null;
		spectateInitialized = false;
	}

	private void onInviteReceived(Map<String, Object> data) {
		UUID inviteUuid = uuid(data.get("invite_uuid"));
		if (inviteUuid == null) {
			return;
		}
		pendingInviteUuid = inviteUuid;
		pendingInviteFrom = string(data.get("from_name"));
		// The team is picked in the lobby: a plain accept / decline here.
		chat(Component.translatable("phantasmon.battle.invite.received", pendingInviteFrom)
				.append(" ")
				.append(ChatActions.button("phantasmon.trade.live.invite.accept_button", "battle.join", ChatFormatting.GREEN))
				.append(" ")
				.append(ChatActions.button("phantasmon.trade.live.invite.decline_button", "battle.decline", ChatFormatting.RED)));
	}

	private void onLobbyUpdated(Map<String, Object> data) {
		UUID lobbyUuid = uuid(data.get("lobby_uuid"));
		if (lobbyUuid == null) {
			return;
		}
		if (lobby == null || !lobby.lobbyUuid().equals(lobbyUuid)) {
			// An invitation accepted: a replay playing stops (specifications/replays-cahier-des-charges.md §6).
			com.mystaria.phantasmon.client.replay.ReplayPlayer.stop();
			lobby = new BattleLobbyState(lobbyUuid);
			pendingInviteUuid = null;
			lobbyScreenRequested = true;
			// Either player may host: boot Showdown now, in the background, not when the battle starts.
			BattleThread.get().submit(() -> {
				BattleThread.get().ensureShowdown();
				ShowdownExtensions.apply();
			});
			com.mystaria.showtime.audio.BattleMusic.play(com.mystaria.showtime.audio.BattleMusic.Track.LOBBY);
		}
		lobby.apply(data);
		lastOpponentTeamSize = lobby.opponentTeamSize();
		requestRandomTeam();
	}

	/** The lobby and format a random team was last generated for ("lobby/format"), so each is generated once. */
	private String randomTeamFor;

	/**
	 * Random formats (2026-11-27): this player's team is generated here by Showdown as soon as the format is picked,
	 * then sent to the backend, which shows it in the lobby (the player picks their lead) and keeps it secret from the
	 * opponent. A new random format, or coming back to one, generates a new team.
	 */
	private void requestRandomTeam() {
		BattleLobbyState state = lobby;
		if (state == null || !state.randomTeam()) {
			randomTeamFor = null;
			return;
		}
		String key = state.lobbyUuid() + "/" + state.formatId();
		if (state.ownTeamSize() > 0 || key.equals(randomTeamFor)) {
			return;
		}
		randomTeamFor = key;
		UUID lobbyUuid = state.lobbyUuid();
		String formatId = state.formatId();
		BattleThread.get().submit(() -> {
			BattleThread.get().ensureShowdown();
			List<PokemonDto> team = RandomTeams.generate(formatId);
			List<Map<String, Object>> members = new java.util.ArrayList<>();
			for (PokemonDto pokemon : team) {
				Map<String, Object> member = new HashMap<>();
				member.put("uuid", pokemon.uuid().toString());
				member.put("species", pokemon.species());
				member.put("form", pokemon.form());
				member.put("level", pokemon.level());
				member.put("nature", pokemon.nature());
				member.put("ability", pokemon.ability());
				member.put("is_shiny", pokemon.isShiny());
				member.put("cobblemon_data_version", pokemon.cobblemonDataVersion());
				member.put("data", pokemon.data());
				members.add(member);
			}
			Minecraft.getInstance().execute(() -> {
				if (members.isEmpty()) {
					randomTeamFor = null; // tried again on the next lobby update
					return;
				}
				send("BattleLobbyRandomTeam", Map.of("lobby_uuid", lobbyUuid, "format_id", formatId, "team", members));
			});
		});
	}

	private void onLobbyCancelled(Map<String, Object> data) {
		UUID lobbyUuid = uuid(data.get("lobby_uuid"));
		boolean ours = lobby != null && lobby.lobbyUuid().equals(lobbyUuid);
		lobby = null;
		closeLobbyScreen();
		com.mystaria.showtime.audio.BattleMusic.stop();
		String reason = string(data.get("reason"));
		String byName = data.get("by_name") == null ? null : data.get("by_name").toString();
		if ("LEFT".equals(reason)) {
			if (ours && byName != null && !byName.equals(localName())) {
				chat(Component.translatable("phantasmon.battle.lobby.partner_left", byName).withStyle(ChatFormatting.GOLD));
			} else {
				chat(Component.translatable("phantasmon.battle.lobby.you_left"));
			}
		} else if ("PARTNER_DISCONNECTED".equals(reason)) {
			chat(Component.translatable("phantasmon.battle.lobby.partner_disconnected").withStyle(ChatFormatting.GOLD));
		} else if ("BACKEND_LOST".equals(reason)) {
			chat(Component.translatable("phantasmon.battle.lobby.backend_lost").withStyle(ChatFormatting.GOLD));
		} else if ("ADMIN_STOPPED".equals(reason)) {
			chat(Component.translatable("phantasmon.battle.lobby.admin_stopped").withStyle(ChatFormatting.GOLD));
		} else if ("TEAM_NOT_ALLOWED".equals(reason)) {
			chat(Component.translatable("phantasmon.battle.lobby.team_not_allowed").withStyle(ChatFormatting.RED));
		} else {
			chat(Component.translatable("phantasmon.battle.error.empty_team").withStyle(ChatFormatting.RED));
		}
	}

	private static void closeLobbyScreen() {
		Minecraft client = Minecraft.getInstance();
		if (client.screen instanceof PhantasmonBattleLobbyScreen
				|| client.screen instanceof com.mystaria.phantasmon.client.gui.PhantasmonFormatPickerScreen) {
			client.setScreen(null);
		}
	}

	private void onSessionStarted(Map<String, Object> data) {
		com.mystaria.phantasmon.client.replay.ReplayPlayer.stop();
		battleUuid = uuid(data.get("battle_uuid"));
		battleAmbiance = data.get("ambiance") == null ? null : data.get("ambiance").toString();
		host = "HOST".equals(data.get("role"));
		solo = Boolean.TRUE.equals(data.get("solo"));
		soloAi = (data.get("ai") == null ? "random" : data.get("ai").toString())
				+ (Boolean.TRUE.equals(data.get("ai_debug")) ? ":debug" : "");
		spectators.clear();
		pendingCatchUps.clear();
		fieldViewers.clear();
		pendingFieldCatchUps.clear();
		opponentUuid = uuid(data.get("opponent_uuid"));
		opponentName = string(data.get("opponent_name"));
		pendingInviteUuid = null;
		if (lobby != null && opponentUuid != null && randomFormat(data.get("format")) == null) {
			// Cobblemon Battle Extras shows the opponent's whole team from the start: both saw it in the lobby.
			java.util.List<String[]> team = new java.util.ArrayList<>();
			for (int i = 0; i < lobby.opponentTeamSize(); i++) {
				com.mystaria.phantasmon.client.pokemon.PokemonDto mon = lobby.opponentSlot(i);
				if (mon != null) {
					team.add(new String[] { mon.species(), mon.form() == null ? "" : mon.form(), mon.isShiny() ? "shiny" : "" });
				}
			}
			com.mystaria.phantasmon.client.compat.BattleExtrasCompat.opponentTeam(opponentUuid, team);
		}
		com.mystaria.phantasmon.client.compat.BattleExtrasCompat.ownTeam(team(data.get("own_team")));
		lobby = null;
		closeLobbyScreen();
		timerEnabled = false;
		cobblemonBattleId = null;
		enforcedDeadlines.clear();
		clearLocalCountdown();
		chat(Component.translatable("phantasmon.battle.started_teams", opponentName,
						teamLabel(data.get("own_team_source")), teamLabel(data.get("opponent_team_source")))
				.append(" ")
				.append(ChatActions.button("phantasmon.battle.timer.button", "battle.timer", ChatFormatting.AQUA)));
		List<PokemonDto> opponentTeam = host ? team(data.get("opponent_team")) : List.of();
		// TODO-26: the backend draws the intro, the same for both players (an older backend sends none: X/Y).
		// Showtime plays the intro's music, then the battle music when the intro ends.
		// The lobby's intro when one was picked there (or imposed by an event), the same for both; otherwise Phantasmon
		// stays out of it and each player sees one of their own choices from Showtime's menu (2026-11-11).
		// A reserved intro imposed by the lobby plays even for an opponent who never won it; one this client doesn't
		// have (an add-on's intro, the add-on missing) falls back to one of the player's own, then to X/Y.
		String imposed = imposedIntro(data.get("intro"));
		// A random format's teams are generated by the host when the battle starts: six each, unseen until then.
		boolean random = randomFormat(data.get("format")) != null;
		int theirs = random ? 6 : host ? opponentTeam.size() : lastOpponentTeamSize;
		int mine = random ? 6 : team(data.get("own_team")).size();
		// Whoever picked it in the lobby is its star: a gym leader's intro shows the gym leader on both screens.
		UUID star = null;
		if (data.get("intro_by") instanceof String by && !by.isEmpty()) {
			try {
				star = UUID.fromString(by);
			} catch (IllegalArgumentException ignored) {
				// none
			}
		}
		if ((imposed == null || !BattleCinematic.startIntro(opponentUuid, opponentName, theirs, mine, imposed, star, null))
				&& !BattleCinematic.startIntro(opponentUuid, opponentName, theirs, mine, String.valueOf(BattleCinematic.pickIntroName()), (Runnable) null)) {
			BattleCinematic.startIntro(opponentUuid, opponentName, theirs, mine, BattleCinematic.Intro.XY, null);
		}
		heldPackets.clear();
		if (!host) {
			// The host's engine will send us the battle through BattlePacket, once its intro is over too.
			holdRelayedUntil = BattleCinematic.introEndsAt();
			return;
		}
		UUID self = localUuid();
		String selfName = localName();
		List<PokemonDto> ownTeam = team(data.get("own_team"));
		UUID currentBattle = battleUuid;
		hostHeld.clear();
		holdHostUntil = BattleCinematic.introEndsAt();
		// Admin solo battle: the guest is a mirror played by Cobblemon's AI here, nothing is relayed to anyone.
		java.util.function.Consumer<NetworkPacket<?>> guestSink = solo ? packet -> { } : this::relayToGuest;
		// Two players (no solo mirror, no NPC): the battle is recorded for both (replays).
		com.mystaria.phantasmon.client.replay.ReplayRecorder.Setup replay = solo ? null
				: new com.mystaria.phantasmon.client.replay.ReplayRecorder.Setup(currentBattle, self, selfName, opponentUuid,
						opponentName, data.get("format") instanceof Map<?, ?> format ? stringKeys(format) : null,
						Objects.toString(data.get("ambiance"), ""), Objects.toString(data.get("field"), ""),
						Objects.toString(data.get("intro"), ""));
		GhostBattles.startHostedBattle(self, selfName, ownTeam, opponentUuid, opponentName, opponentTeam,
				battleRules(data.get("format")), adjustLevel(data.get("format")), doubles(data.get("format")),
				pickedTeamSize(data.get("format")), randomFormat(data.get("format")), this::deliverToHostUi, guestSink, solo ? soloAi : null, new GhostBattles.HostCallbacks() {
					@Override
					public void started(UUID id) {
						if (replay != null) {
							com.mystaria.phantasmon.client.replay.ReplayRecorder.begin(replay, id);
						}
						Minecraft.getInstance().execute(() -> {
							if (currentBattle.equals(battleUuid)) {
								cobblemonBattleId = id;
								for (UUID spectator : List.copyOf(pendingCatchUps)) {
									pendingCatchUps.remove(spectator);
									sendCatchUp(spectator);
								}
								for (UUID viewer : List.copyOf(pendingFieldCatchUps)) {
									pendingFieldCatchUps.remove(viewer);
									sendFieldCatchUp(viewer);
								}
							}
						});
					}

					@Override
					public void spectator(NetworkPacket<?> packet) {
						relayToSpectators(packet);
					}

					@Override
					public void finished(UUID winnerUuid) {
						Map<String, Object> result = new HashMap<>();
						result.put("battle_uuid", currentBattle);
						result.put("winner_uuid", winnerUuid);
						send("BattleResult", result);
					}

					@Override
					public void effect(ActionEffectEvent event) {
						com.mystaria.phantasmon.client.replay.ReplayRecorder.onExtra(ActionEffectEvent.PACKET_ID, event.toBytes());
						if (!solo) {
							relayEffectToGuest(currentBattle, event);
						}
						if (hasAudience()) {
							sendSpectatorPayload(currentBattle, ActionEffectEvent.PACKET_ID, event.toBytes(), null);
						}
					}

					@Override
					public void formeChange(FormeChangeVisual change) {
						// Played here and on the guest's client, same relay as the move animations (keeps the order).
						// Here after the packets held during the intro: a Terastallization from the start (2026-11-24)
						// came before the battle's start, which then wiped its Tera glow.
						Runnable visual = () -> BattleVisuals.transform(change);
						com.mystaria.phantasmon.client.replay.ReplayRecorder.onExtra(FormeChangeVisual.PACKET_ID, change.toBytes());
						if (System.currentTimeMillis() < holdHostUntil || !hostHeld.isEmpty()) {
							hostHeld.add(visual);
						} else {
							Minecraft.getInstance().execute(visual);
						}
						if (!solo) {
							send("BattlePacket", Map.of("battle_uuid", currentBattle, "id", FormeChangeVisual.PACKET_ID,
									"payload", Base64.getEncoder().encodeToString(change.toBytes())));
						}
						if (hasAudience()) {
							sendSpectatorPayload(currentBattle, FormeChangeVisual.PACKET_ID, change.toBytes(), null);
						}
					}

					@Override
					public void illusion(boolean toHost, IllusionVisual visual) {
						// Same queue as the packets: the disguise is known before the send-out that follows it.
						if (toHost) {
							Runnable apply = () -> BattleVisuals.illusion(visual);
							if (System.currentTimeMillis() < holdHostUntil || !hostHeld.isEmpty()) {
								hostHeld.add(apply);
							} else {
								Minecraft.getInstance().execute(apply);
							}
						} else if (!solo) {
							send("BattlePacket", Map.of("battle_uuid", currentBattle, "id", IllusionVisual.PACKET_ID,
									"payload", Base64.getEncoder().encodeToString(visual.toBytes())));
						}
					}

					@Override
					public void failed() {
						Map<String, Object> result = new HashMap<>();
						result.put("battle_uuid", currentBattle);
						result.put("winner_uuid", null);
						send("BattleResult", result);
						chat(Component.translatable("phantasmon.battle.error.engine").withStyle(ChatFormatting.RED));
					}
				});
	}

	/** Host: one Cobblemon packet addressed to the guest's actor, sent through the backend. Called on the battle thread. */
	/** Host, battle thread: a packet for this client's own Cobblemon UI — held until the intro is over. */
	private void deliverToHostUi(NetworkPacket<?> packet) {
		if (System.currentTimeMillis() < holdHostUntil || !hostHeld.isEmpty()) {
			hostHeld.add(packet);
			return;
		}
		CobblemonPackets.dispatchLocally(packet);
	}

	private void relayToGuest(NetworkPacket<?> packet) {
		UUID currentBattle = battleUuid;
		if (currentBattle == null) {
			return;
		}
		if (packet instanceof BattleMakeChoicePacket && timerEnabled) {
			// The guest only sees the request once its intro is over: its time counts from then.
			long from = Math.max(System.currentTimeMillis(), BattleCinematic.introEndsAt());
			Minecraft.getInstance().execute(() -> enforcedDeadlines.put(opponentUuid,
					from + timerSeconds * 1000L + GUEST_GRACE_MILLIS));
		}
		try {
			CobblemonPackets.Encoded encoded = CobblemonPackets.encode(packet);
			send("BattlePacket", Map.of("battle_uuid", currentBattle, "id", encoded.id(),
					"payload", Base64.getEncoder().encodeToString(encoded.payload())));
		} catch (Exception ex) {
			LOG.error("Cannot relay battle packet {} to the guest", packet.getId(), ex);
		}
	}

	/** Host: a move animation for the guest's client, riding the same relay as the Cobblemon packets (keeps the order). */
	private void relayEffectToGuest(UUID currentBattle, ActionEffectEvent event) {
		send("BattlePacket", Map.of("battle_uuid", currentBattle, "id", ActionEffectEvent.PACKET_ID,
				"payload", Base64.getEncoder().encodeToString(event.toBytes())));
	}

	/** Guest: a packet from the host's engine, played into this client's Cobblemon UI. */
	private void onRelayedPacket(Map<String, Object> data) {
		if (host || battleUuid == null || !battleUuid.equals(uuid(data.get("battle_uuid")))) {
			return;
		}
		if (System.currentTimeMillis() < holdRelayedUntil || !heldPackets.isEmpty()) {
			heldPackets.add(data); // our intro is still playing: played in order right after it
			return;
		}
		playRelayedPacket(data);
	}

	private void playRelayedPacket(Map<String, Object> data) {
		if (host || battleUuid == null || !battleUuid.equals(uuid(data.get("battle_uuid")))) {
			return;
		}
		String id = string(data.get("id"));
		if (!RelayedPacketPolicy.guestAccepts(id)) {
			LOG.warn("Dropped a non-battle packet relayed by the host: {}", id);
			return;
		}
		try {
			if (FormeChangeVisual.PACKET_ID.equals(id)) {
				BattleVisuals.transform(FormeChangeVisual.fromBytes(Base64.getDecoder().decode(string(data.get("payload")))));
				return;
			}
			if (ActionEffectEvent.PACKET_ID.equals(id)) {
				ActionEffectPlayer.play(ActionEffectEvent.fromBytes(Base64.getDecoder().decode(string(data.get("payload")))), null);
				return;
			}
			if (IllusionVisual.PACKET_ID.equals(id)) {
				BattleVisuals.illusion(IllusionVisual.fromBytes(Base64.getDecoder().decode(string(data.get("payload")))));
				return;
			}
			NetworkPacket<?> packet = CobblemonPackets.decode(new CobblemonPackets.Encoded(string(data.get("id")),
					Base64.getDecoder().decode(string(data.get("payload")))));
			if (packet instanceof BattleInitializePacket init) {
				cobblemonBattleId = init.getBattleId();
				GhostBattles.route(cobblemonBattleId, this::sendChoiceToHost);
			}
			CobblemonPackets.dispatchLocally(packet);
		} catch (Exception ex) {
			LOG.error("Cannot play relayed battle packet {}", data.get("id"), ex);
		}
	}

	/** Guest: our choice in Cobblemon's UI, for the host's engine. */
	private void sendChoiceToHost(BattleSelectActionsPacket choice) {
		if (battleUuid == null) {
			return;
		}
		CobblemonPackets.Encoded encoded = CobblemonPackets.encode(choice);
		send("BattleChoice", Map.of("battle_uuid", battleUuid, "id", encoded.id(),
				"payload", Base64.getEncoder().encodeToString(encoded.payload())));
	}

	/** Host: the guest's choice, applied to the engine as the guest. */
	private void onRelayedChoice(Map<String, Object> data) {
		if (!host || battleUuid == null || !battleUuid.equals(uuid(data.get("battle_uuid")))) {
			return;
		}
		try {
			NetworkPacket<?> packet = CobblemonPackets.decode(new CobblemonPackets.Encoded(string(data.get("id")),
					Base64.getDecoder().decode(string(data.get("payload")))));
			if (packet instanceof BattleSelectActionsPacket choice) {
				enforcedDeadlines.remove(opponentUuid);
				GhostBattles.applyChoice(choice, opponentUuid);
			}
		} catch (Exception ex) {
			LOG.error("Cannot apply the guest's battle choice", ex);
		}
	}

	private void onTimerEnabled(Map<String, Object> data) {
		if (battleUuid == null || !battleUuid.equals(uuid(data.get("battle_uuid")))) {
			return;
		}
		timerEnabled = true;
		Object seconds = data.get("seconds");
		timerSeconds = seconds instanceof Number number ? number.intValue() : 90;
		chat(Component.translatable("phantasmon.battle.timer.enabled", string(data.get("by_name")), timerSeconds)
				.withStyle(ChatFormatting.AQUA));
		long deadline = System.currentTimeMillis() + timerSeconds * 1000L;
		if (localAwaitingChoice) {
			localDeadline = deadline;
		}
		if (host && cobblemonBattleId != null) {
			UUID id = cobblemonBattleId;
			for (UUID player : new UUID[] { localUuid(), opponentUuid }) {
				long grace = player.equals(opponentUuid) ? GUEST_GRACE_MILLIS : 0;
				GhostBattles.whenMustChoose(id, player, mustChoose -> {
					if (mustChoose) {
						Minecraft.getInstance().execute(() -> enforcedDeadlines.put(player, deadline + grace));
					}
				});
			}
		}
	}

	private void onEnded(Map<String, Object> data) {
		if (battleUuid == null || !battleUuid.equals(uuid(data.get("battle_uuid")))) {
			return;
		}
		String reason = string(data.get("reason"));
		UUID winner = uuid(data.get("winner_uuid"));
		if (host) {
			// The backend has closed the battle: its replay can be sent (recorded only between two players).
			Map<String, Object> replay = com.mystaria.phantasmon.client.replay.ReplayRecorder.finish(battleUuid);
			if (replay != null) {
				com.mystaria.phantasmon.client.replay.ReplayClient.submit(replay);
			}
		}
		endLocally();
		// Victory / defeat jingle from the music resource pack, if it has one (else the music just fades out).
		if (winner != null && !"PARTNER_DISCONNECTED".equals(reason)) {
			com.mystaria.showtime.audio.BattleMusic.play(winner.equals(localUuid())
					? com.mystaria.showtime.audio.BattleMusic.Track.VICTORY
					: com.mystaria.showtime.audio.BattleMusic.Track.DEFEAT);
		}
		Component message;
		if ("PARTNER_DISCONNECTED".equals(reason)) {
			message = Component.translatable("phantasmon.battle.ended.disconnected").withStyle(ChatFormatting.GOLD);
		} else if ("ADMIN_STOPPED".equals(reason)) {
			message = Component.translatable("phantasmon.battle.ended.admin_stopped").withStyle(ChatFormatting.GOLD);
		} else if ("BACKEND_LOST".equals(reason)) {
			// The backend is stopping (CAD Partie 1 §44): draw, no winner.
			message = Component.translatable("phantasmon.battle.ended.backend_lost").withStyle(ChatFormatting.GOLD);
		} else if (winner == null) {
			message = Component.translatable("phantasmon.battle.ended.draw").withStyle(ChatFormatting.GOLD);
		} else if (winner.equals(localUuid())) {
			message = Component.translatable("FORFEIT".equals(reason) ? "phantasmon.battle.ended.won_forfeit" : "phantasmon.battle.ended.won")
					.withStyle(ChatFormatting.GREEN);
		} else {
			message = Component.translatable("phantasmon.battle.ended.lost").withStyle(ChatFormatting.RED);
		}
		chat(message);
	}

	private void onSessionError(String errorCode) {
		// Commands already check "not in a battle" locally, so from the backend this only means the engine's last
		// packets (or the guest's last choice) crossed the end of the battle — nothing for the player to read.
		if ("ERROR_BATTLE_NOT_IN_BATTLE".equals(errorCode)) {
			LOG.debug("Battle message arrived after the battle ended");
			return;
		}
		if (lobby != null && Minecraft.getInstance().screen instanceof PhantasmonBattleLobbyScreen) {
			lobby.setLastErrorCode(errorCode); // shown in the lobby's footer, like the trade screen
			return;
		}
		chat(Component.translatable(BackendErrorMessages.translationKey(errorCode)).withStyle(ChatFormatting.RED));
	}

	/** Stops whatever is still running for the current battle on this client and forgets it. */
	private void endLocally() {
		UUID id = cobblemonBattleId;
		if (id != null) {
			GhostBattles.unroute(id);
			if (host) {
				GhostBattles.stop(id);
			}
			var clientBattle = CobblemonClient.INSTANCE.getBattle();
			if (clientBattle != null && id.equals(clientBattle.getBattleId())) {
				CobblemonPackets.dispatchLocally(new BattleEndPacket());
			}
		}
		BattleVisuals.clear();
		BattleCinematic.stop();
		com.mystaria.showtime.audio.BattleMusic.stop();
		hostHeld.clear();
		holdHostUntil = 0;
		heldPackets.clear();
		holdRelayedUntil = 0;
		battleUuid = null;
		battleAmbiance = null;
		cobblemonBattleId = null;
		opponentUuid = null;
		timerEnabled = false;
		solo = false;
		spectators.clear();
		pendingCatchUps.clear();
		fieldViewers.clear();
		pendingFieldCatchUps.clear();
		enforcedDeadlines.clear();
		clearLocalCountdown();
	}

	/** Every battle packet reaching this client's Cobblemon UI (both roles): tracks when we must choose. */
	private void onPacketDeliveredToUi(NetworkPacket<?> packet) {
		if (battleUuid == null) {
			return;
		}
		if (packet instanceof BattleMakeChoicePacket) {
			BattleCameraDirector.onChoosing();
			localAwaitingChoice = true;
			if (timerEnabled) {
				localDeadline = System.currentTimeMillis() + timerSeconds * 1000L;
				if (host) {
					enforcedDeadlines.put(localUuid(), localDeadline);
				}
			}
		}
	}

	/** Host or guest: the local player made a choice (called from the choice routes). */
	void onLocalChoiceMade() {
		clearLocalCountdown();
		if (host) {
			enforcedDeadlines.remove(localUuid());
		}
	}

	private void clearLocalCountdown() {
		localAwaitingChoice = false;
		localDeadline = 0;
		lastActionBarSecond = -1;
	}

	// ---- Helpers ----

	private boolean requireReady() {
		if (!session.isAuthenticated()) {
			chat(Component.translatable("phantasmon.error.not_authenticated").withStyle(ChatFormatting.RED));
			return false;
		}
		if (!ghostSession.isConnected()) {
			chat(Component.translatable("phantasmon.ghost.not_connected").withStyle(ChatFormatting.RED));
			return false;
		}
		return true;
	}

	private void send(String type, Map<String, Object> data) {
		if (!ghostSession.send(type, data)) {
			chat(Component.translatable("phantasmon.ghost.not_connected").withStyle(ChatFormatting.RED));
		}
	}

	private UUID localUuid() {
		Player player = Minecraft.getInstance().player;
		return player != null ? player.getUUID() : session.playerUuid();
	}

	private String localName() {
		String name = session.username();
		if (name == null && Minecraft.getInstance().player != null) {
			name = Minecraft.getInstance().player.getGameProfile().getName();
		}
		return name == null ? "?" : name;
	}

	private static List<PokemonDto> team(Object raw) {
		List<PokemonDto> team = new ArrayList<>();
		if (raw instanceof List<?> list) {
			for (Object entry : list) {
				PokemonDto pokemon = GSON.fromJson(GSON.toJsonTree(entry), PokemonDto.class);
				if (pokemon != null) {
					team.add(pokemon);
				}
			}
		}
		team.sort((a, b) -> Integer.compare(a.teamSlot() == null ? 99 : a.teamSlot(), b.teamSlot() == null ? 99 : b.teamSlot()));
		return team;
	}

	/** Rules Showdown's engine applies itself for the picked format (Sleep Clause Mod...), from BattleSessionStarted. */
	private static List<String> battleRules(Object format) {
		List<String> rules = new ArrayList<>();
		if (format instanceof Map<?, ?> map && map.get("battle_rules") instanceof List<?> list) {
			list.forEach(rule -> rules.add(String.valueOf(rule)));
		}
		return rules;
	}

	/** Whether the picked format is a doubles one (two Pokémon per side). */
	private static boolean doubles(Object format) {
		return format instanceof Map<?, ?> map && "doubles".equals(map.get("game_type"));
	}

	/** Pokémon each side brings into the battle (VGC: 4 of 6), 0 = the whole team. */
	private static int pickedTeamSize(Object format) {
		return format instanceof Map<?, ?> map && map.get("picked_team_size") instanceof Number size ? size.intValue() : 0;
	}

	/** A random format's Showdown id: the host generates both teams (2026-11-27); null for the players' own teams. */
	private static String randomFormat(Object format) {
		return format instanceof Map<?, ?> map && map.get("random_team") instanceof String id && !id.isEmpty() ? id : null;
	}

	/** Level every Pokémon fights at in the picked format (100, 5 in Little Cup), 0 = its own. */
	private static int adjustLevel(Object format) {
		return format instanceof Map<?, ?> map && map.get("adjust_level") instanceof Number level ? level.intValue() : 0;
	}

	private static Component teamLabel(Object source) {
		return Component.translatable("COBBLEMON".equals(source) ? "phantasmon.battle.team.cobblemon" : "phantasmon.battle.team.ghost");
	}


	private static void chat(Component message) {
		Minecraft.getInstance().execute(() -> {
			var player = Minecraft.getInstance().player;
			if (player != null) {
				player.displayClientMessage(message, false);
			}
		});
	}

	/** A JSON object of the backend with its keys as strings (the format, for the replay's header). */
	private static Map<String, Object> stringKeys(Map<?, ?> map) {
		Map<String, Object> copy = new java.util.LinkedHashMap<>();
		// The WebSocket's JSON reads every number as a double: whole ones back to whole (12, not 12.0).
		map.forEach((key, value) -> copy.put(String.valueOf(key), value instanceof Double d && d == Math.rint(d) ? (Object) d.longValue() : value));
		return copy;
	}

	private static String string(Object value) {
		return value == null ? "?" : value.toString();
	}

	private static UUID uuid(Object raw) {
		try {
			return raw == null ? null : UUID.fromString(raw.toString());
		} catch (IllegalArgumentException ex) {
			return null;
		}
	}
}
