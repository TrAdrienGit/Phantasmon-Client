package com.mystaria.phantasmon.client.replay;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.cobblemon.mod.common.api.net.NetworkPacket;
import com.cobblemon.mod.common.client.CobblemonClient;
import com.cobblemon.mod.common.net.messages.client.battle.BattleEndPacket;
import com.cobblemon.mod.common.net.messages.client.battle.BattleInitializePacket;
import com.cobblemon.mod.common.net.messages.client.battle.BattleSwitchPokemonPacket;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mystaria.phantasmon.client.battle.ActionEffectEvent;
import com.mystaria.phantasmon.client.battle.ActionEffectPlayer;
import com.mystaria.phantasmon.client.battle.BattleVisuals;
import com.mystaria.phantasmon.client.battle.CobblemonPackets;
import com.mystaria.phantasmon.client.battle.FormeChangeVisual;
import com.mystaria.phantasmon.client.battle.RelayedPacketPolicy;
import com.mystaria.phantasmon.client.hub.HubAvatarEntity;
import com.mystaria.phantasmon.client.hub.HubAvatars;
import com.mystaria.phantasmon.client.gui.menu.MenuUi;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Plays a recorded battle on the spot (specifications/replays-cahier-des-charges.md §6, R3 and R4): two stand-in
 * trainers appear in front of the player with both players' skins, and the recording goes through the very path a
 * spectator's stream takes — Cobblemon's UI in spectator mode, {@link BattleVisuals} for the Pokémon, Showtime's camera,
 * music and ambiance — under a bar at the bottom of the screen: previous / pause / next (an action; held, a turn),
 * speed ×1 ×2 ×5, the turns (clicked: that turn), quit. Nothing is sent to the Minecraft server nor the backend.
 *
 * <p>Both players are seen under stand-in ids (their uuid hashed): the player watching their own battle stays a
 * spectator for Cobblemon, and their stand-in is never confused with them.
 *
 * <p>Pacing at ×1: the recording's own times, a second more before each action (a move, a switch, a gimmick, a faint:
 * 2026-11-30, the battle went by too fast), the players' thinking brought down (before each turn, and before a
 * replacement after a faint). ×2 and ×5 speed up the clock, Phantasmon's effect timers and Showtime's effects.
 *
 * <p>Going back reloads the turn's checkpoint (the battle as it stood, its Pokémon already out), then plays the frames
 * up to the wanted action without their animations. Client thread only.
 */
public final class ReplayPlayer {

	private static final Logger LOG = LoggerFactory.getLogger(ReplayPlayer.class);
	/** The longest the players seem to think: before a turn, and after a faint before the replacement. */
	private static final long THINK_MS = 1500;
	private static final long FAINT_SWITCH_MS = 2000;
	/** Added before each action, so the battle can be followed. */
	private static final long ACTION_PAUSE_MS = 1000;
	/** Any other wait (an animation) is kept, up to this. */
	private static final long LONGEST_WAIT_MS = 15000;
	/** "Previous" this soon after an action began goes to the one before it, else back to its start. */
	private static final long RESTART_WINDOW_MS = 1500;
	/** Held this long, previous / next jump a whole turn. */
	private static final long LONG_PRESS_MS = 450;
	private static final int[] SPEEDS = { 1, 2, 5 };
	/** Between the two stand-ins, and from the player to the middle of the field. */
	private static final double TRAINER_GAP = 15;
	private static final double FIELD_DISTANCE = 7;
	private static final AtomicInteger STAND_IN_IDS = new AtomicInteger(-7_000_000);
	private static final byte[] TURN_MESSAGE = "cobblemon.battle.turn".getBytes(StandardCharsets.UTF_8);

	private static ReplayPlayer active;
	/** Whether a battle, a lobby or a spectated battle keeps a replay from starting (set by the client). */
	private static BooleanSupplier busy = () -> false;

	/** One frame, when it plays (ms from the replay's start), and whether an action (or a turn) starts with it. */
	private record Step(ReplayFile.Frame frame, long at, boolean mark) {
	}

	private enum Button { PREVIOUS, PAUSE, NEXT, SPEED_1, SPEED_2, SPEED_5, QUIT, BAR }

	private final ClientLevel level;
	private final String ambiance;
	private final String nameA;
	private final String nameB;
	/** Each side's team as recorded (species, form, "shiny", level): Battle Extras' two columns. */
	private final List<String[]> teamA;
	private final List<String[]> teamB;
	/** The players' uuids (the header's): which side of the battle is whose, who lost. */
	private final String uuidA;
	private final String uuidB;
	/**
	 * Battle Extras' left column holds side 2 (the local player's name is on it: they watch their own battle), so the
	 * K.O. on side 2 are the left column's.
	 */
	private boolean leftIsSide2;
	private final List<Step> steps;
	private final int totalTurns;
	private final long length;
	private final Map<UUID, UUID> standInIds = new HashMap<>();
	private final List<HubAvatarEntity> standIns = new ArrayList<>();
	private final List<Vec3> standInSpots = new ArrayList<>();
	private final List<Float> standInYaws = new ArrayList<>();
	/** Who stands in each slot ("p1a"): a switch to the Pokémon already there is not played twice. */
	private final Map<String, UUID> slots = new HashMap<>();
	/** Play time, in ms of the timeline (it runs {@link #speed} times faster than the wall clock). */
	private long clock;
	private long lastReal;
	private boolean paused;
	private int speed = 1;
	private int next;
	private int turn;
	private UUID cobblemonId;
	/** Played to its end: it stays on its last moment (going back is still possible), ▶ plays it again from the start. */
	private boolean ended;
	private Button pressed;
	/** The flat ground the replay stands on (put back when it ends). */
	private ReplayGround ground;
	/** Who won (the backend's entry), null for a draw or an interrupted battle: the music of the end. */
	private UUID winner;
	/** The victory (or defeat) music played at the end; going back plays the battle music again. */
	private boolean outcomePlayed;
	private long pressedAt;

	private ReplayPlayer(ClientLevel level, JsonObject header, List<Step> steps) {
		this.level = level;
		this.ambiance = text(header, "ambiance");
		this.nameA = name(header, "player_a");
		this.nameB = name(header, "player_b");
		this.teamA = team(header, "a");
		this.teamB = team(header, "b");
		this.uuidA = header.has("player_a") && header.get("player_a").isJsonObject() ? text(header.getAsJsonObject("player_a"), "uuid") : "";
		this.uuidB = header.has("player_b") && header.get("player_b").isJsonObject() ? text(header.getAsJsonObject("player_b"), "uuid") : "";
		this.steps = steps;
		int maxTurn = 0;
		for (Step step : steps) {
			if (step.frame().kind() == ReplayFile.TURN) {
				maxTurn = Math.max(maxTurn, step.frame().turn());
			}
		}
		this.totalTurns = maxTurn;
		this.length = steps.isEmpty() ? 0 : steps.get(steps.size() - 1).at();
	}

	// =====================================================================
	// API
	// =====================================================================

	public static void bindBusy(BooleanSupplier check) {
		busy = check;
	}

	public static boolean playing() {
		return active != null;
	}

	/** The battle's ambiance (Showtime's override while a replay plays), or null. */
	public static String ambiance() {
		ReplayPlayer player = active;
		return player == null || player.ambiance.isEmpty() ? null : player.ambiance;
	}

	/** How fast the effects play: the replay's speed, 1 outside replays (Showtime's effect speed, the effect timers). */
	public static float speed() {
		ReplayPlayer player = active;
		return player == null || player.paused ? 1f : player.speed;
	}

	/**
	 * Why a replay cannot start now (a lang key), or null: not in a battle, a lobby, nor watching one, and no replay
	 * already playing.
	 */
	public static String refusal() {
		if (Minecraft.getInstance().level == null || Minecraft.getInstance().player == null) {
			return "phantasmon.replay.error.no_world";
		}
		if (busy.getAsBoolean() || CobblemonClient.INSTANCE.getBattle() != null) {
			return "phantasmon.replay.error.busy";
		}
		return null;
	}

	/** Downloads (or reads from the cache) and checks the recording, off the client thread. */
	public static CompletableFuture<ReplayFile.Contents> load(UUID replayUuid) {
		return ReplayClient.recording(replayUuid).thenApply(bytes -> {
			try {
				return ReplayFile.read(bytes);
			} catch (java.io.IOException ex) {
				throw new java.util.concurrent.CompletionException(ex);
			}
		});
	}

	/** Client thread: plays {@code contents} now (any replay playing is stopped first). False if it cannot be played. */
	public static boolean start(ReplayFile.Contents contents) {
		return start(contents, null);
	}

	/** The same, knowing who won ({@code winner}, null for none): the end plays the victory or the defeat music. */
	public static boolean start(ReplayFile.Contents contents, UUID winner) {
		stop();
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null || Minecraft.getInstance().player == null) {
			return false;
		}
		try {
			JsonObject header = JsonParser.parseString(contents.header()).getAsJsonObject();
			List<Step> steps = timeline(contents.frames());
			if (steps.isEmpty()) {
				return false;
			}
			ReplayPlayer player = new ReplayPlayer(level, header, steps);
			player.winner = winner;
			active = player;
			player.begin(header);
			return true;
		} catch (Exception ex) {
			LOG.warn("Replay cannot be played", ex);
			stop();
			return false;
		}
	}

	/** Stops the replay playing, if any (no line in the chat: the battle screen closing says it, 2026-11-30). */
	public static void stop() {
		ReplayPlayer player = active;
		if (player == null) {
			return;
		}
		active = null;
		player.clear();
	}

	/** Every client tick. */
	public static void tick() {
		ReplayPlayer player = active;
		if (player == null) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != player.level || mc.player == null) {
			// World left: its entities went with it.
			active = null;
			player.clearQuietly();
			return;
		}
		try {
			player.advance();
		} catch (Exception ex) {
			LOG.warn("Replay stopped: playback failed", ex);
			stop();
		}
	}

	// =====================================================================
	// Timeline
	// =====================================================================

	/**
	 * The frames to play and when, from the first checkpoint with Pokémon out (the battle as it stands once the leads
	 * are sent: the recording's start holds only the intro), the players' thinking shortened.
	 */
	private static List<Step> timeline(List<ReplayFile.Frame> frames) {
		int start = -1;
		for (int i = 0; i < frames.size(); i++) {
			ReplayFile.Frame frame = frames.get(i);
			if (frame.kind() == ReplayFile.CHECKPOINT) {
				if (start < 0) {
					start = i;
				}
				if (hasActive(frame)) {
					start = i;
					break;
				}
			}
		}
		List<Step> steps = new ArrayList<>();
		if (start < 0) {
			return steps;
		}
		// The turn starting with this checkpoint is played from its mark.
		if (start > 0 && frames.get(start - 1).kind() == ReplayFile.TURN) {
			start--;
		}
		// Each action starts at its announcement (the message just before it): a pause there, and a mark to step to.
		boolean[] actionStart = new boolean[frames.size()];
		for (int i = start + 1; i < frames.size(); i++) {
			if (!isAction(frames.get(i))) {
				continue;
			}
			int first = i;
			while (first - 1 > start && isMessage(frames.get(first - 1)) && frames.get(first).t() - frames.get(first - 1).t() <= 100) {
				first--;
			}
			actionStart[first] = true;
		}
		long at = 0;
		String lastAction = null;
		for (int i = start; i < frames.size(); i++) {
			ReplayFile.Frame frame = frames.get(i);
			if (i > start) {
				long gap = Math.max(0, frame.t() - frames.get(i - 1).t());
				if (frame.kind() == ReplayFile.TURN) {
					gap = Math.min(gap, THINK_MS);
				} else if (frame.kind() == ReplayFile.PACKET && "cobblemon:battle_switch_pokemon".equals(frame.id())
						&& "cobblemon:battle_faint".equals(lastAction)) {
					gap = Math.min(gap, FAINT_SWITCH_MS);
				}
				at += Math.min(gap, LONGEST_WAIT_MS);
			}
			if (actionStart[i]) {
				at += ACTION_PAUSE_MS;
			}
			if (frame.kind() == ReplayFile.PACKET && !isMessage(frame)) {
				lastAction = frame.id();
			} else if (frame.kind() == ReplayFile.TURN) {
				lastAction = null;
			}
			steps.add(new Step(frame, at, actionStart[i] || frame.kind() == ReplayFile.TURN));
			if (frame.kind() == ReplayFile.CHECKPOINT && steps.size() <= 2) {
				// The messages from before it (the first "Turn 1"): Cobblemon counts its turns from them.
				for (int j = 0; j < start; j++) {
					if (isMessage(frames.get(j))) {
						steps.add(new Step(frames.get(j), at, false));
					}
				}
			}
		}
		return steps;
	}

	private static boolean isMessage(ReplayFile.Frame frame) {
		return frame.kind() == ReplayFile.PACKET && "cobblemon:battle_message".equals(frame.id());
	}

	private static boolean isTurnMessage(ReplayFile.Frame frame) {
		return isMessage(frame) && contains(frame.payload(), TURN_MESSAGE);
	}

	private static boolean isAction(ReplayFile.Frame frame) {
		if (frame.kind() != ReplayFile.PACKET) {
			return false;
		}
		return switch (frame.id()) {
			case ActionEffectEvent.PACKET_ID, FormeChangeVisual.PACKET_ID, "cobblemon:battle_switch_pokemon", "cobblemon:battle_faint" -> true;
			default -> false;
		};
	}

	private static boolean hasActive(ReplayFile.Frame checkpoint) {
		try {
			NetworkPacket<?> packet = CobblemonPackets.decode(new CobblemonPackets.Encoded(checkpoint.id(), checkpoint.payload()));
			if (packet instanceof BattleInitializePacket init) {
				for (var side : new BattleInitializePacket.BattleSideDTO[] { init.getSide1(), init.getSide2() }) {
					for (var actor : side.getActors()) {
						for (var pokemon : actor.getActivePokemon()) {
							if (pokemon != null) {
								return true;
							}
						}
					}
				}
			}
		} catch (Exception ex) {
			LOG.debug("Replay checkpoint unreadable", ex);
		}
		return false;
	}

	// =====================================================================
	// Playback
	// =====================================================================

	private void begin(JsonObject header) {
		placeStandIns(header);
		lastReal = System.currentTimeMillis();
		com.mystaria.showtime.audio.BattleMusic.play(com.mystaria.showtime.audio.BattleMusic.Track.BATTLE);
	}

	private void advance() {
		long real = System.currentTimeMillis();
		if (!paused) {
			clock += (real - lastReal) * speed;
		}
		lastReal = real;
		while (next < steps.size() && steps.get(next).at() <= clock) {
			play(steps.get(next++).frame(), false);
		}
		for (int i = 0; i < standIns.size(); i++) {
			// Standing still where they were put (nothing else moves them).
			HubAvatarEntity standIn = standIns.get(i);
			Vec3 spot = standInSpots.get(i);
			standIn.setPos(spot.x, spot.y, spot.z);
			standIn.setYRot(standInYaws.get(i));
			standIn.setYBodyRot(standInYaws.get(i));
			standIn.setYHeadRot(standInYaws.get(i));
		}
		if (cobblemonId != null && CobblemonClient.INSTANCE.getBattle() == null) {
			// Cobblemon's back button (spectator screen) left the battle: the replay stops.
			stop();
			return;
		}
		if (next >= steps.size()) {
			// The end does not close the replay (2026-11-30): it waits there, to be watched again or quit.
			ended = true;
			clock = Math.min(clock, length);
			if (!outcomePlayed && winner != null) {
				// Showtime's victory music, as at the end of the battle; the defeat's for the player who lost it.
				outcomePlayed = true;
				UUID me = Minecraft.getInstance().player.getUUID();
				boolean lost = !winner.equals(me) && (me.toString().equals(uuidB) || me.toString().equals(uuidA));
				com.mystaria.showtime.audio.BattleMusic.play(lost ? com.mystaria.showtime.audio.BattleMusic.Track.DEFEAT
						: com.mystaria.showtime.audio.BattleMusic.Track.VICTORY);
			}
		}
	}

	/** Pause / play; at the end, play again from the start. */
	private void togglePause() {
		if (ended) {
			paused = false;
			seek(0);
		} else {
			paused = !paused;
		}
	}

	/** One frame; {@code quiet}: caught up to while seeking, without its animations. */
	private void play(ReplayFile.Frame frame, boolean quiet) {
		switch (frame.kind()) {
			case ReplayFile.TURN -> turn = frame.turn();
			case ReplayFile.CHECKPOINT -> {
				if (cobblemonId == null) {
					playPacket(frame.id(), frame.payload(), false);
				}
			}
			case ReplayFile.PACKET -> playPacket(frame.id(), frame.payload(), quiet);
			default -> {
			}
		}
	}

	private void playPacket(String id, byte[] payload, boolean quiet) {
		// A shared file is someone else's: only battle packets, as from a host (SEC-2).
		if (!RelayedPacketPolicy.guestAccepts(id)) {
			LOG.warn("Replay: dropped a non-battle packet {}", id);
			return;
		}
		if (FormeChangeVisual.PACKET_ID.equals(id)) {
			if (cobblemonId != null && !quiet) {
				BattleVisuals.transform(FormeChangeVisual.fromBytes(payload));
			}
			return;
		}
		if (ActionEffectEvent.PACKET_ID.equals(id)) {
			if (cobblemonId != null && !quiet) {
				ActionEffectPlayer.play(ActionEffectEvent.fromBytes(payload), null);
			}
			return;
		}
		NetworkPacket<?> packet = CobblemonPackets.decode(new CobblemonPackets.Encoded(id, payload));
		if (packet instanceof BattleInitializePacket init) {
			if (cobblemonId != null) {
				return;
			}
			initialize(init);
		} else if (cobblemonId == null) {
			return;
		} else if (packet instanceof BattleEndPacket) {
			// Not played: Cobblemon would drop the battle, and the replay must stay open on its last moment.
			return;
		} else if (packet instanceof BattleSwitchPokemonPacket switchPacket) {
			UUID incoming = switchPacket.getNewPokemon().getUuid();
			if (incoming.equals(slots.get(switchPacket.getPnx()))) {
				return; // already out (the leads, in the checkpoint the replay starts from)
			}
			slots.put(switchPacket.getPnx(), incoming);
		}
		CobblemonPackets.dispatchLocally(packet);
	}

	/** A checkpoint: both players under their stand-ins' ids, who stands in each slot noted. */
	private void initialize(BattleInitializePacket init) {
		if (cobblemonId == null && !init.getSide1().getActors().isEmpty() && !init.getSide2().getActors().isEmpty()) {
			shareTeams(init);
		}
		standInSides(init);
		cobblemonId = init.getBattleId();
		slots.clear();
		for (var side : new BattleInitializePacket.BattleSideDTO[] { init.getSide1(), init.getSide2() }) {
			for (var actor : side.getActors()) {
				char slot = 'a';
				for (var pokemon : actor.getActivePokemon()) {
					if (pokemon != null) {
						slots.put(actor.getShowdownId() + slot, pokemon.getUuid());
					}
					slot++;
				}
			}
		}
	}

	/**
	 * Battle Extras' columns: both teams from the start, as in a Phantasmon battle (2026-11-30). Each team goes to its
	 * side (the recording's player A is not always side 1), and the left column is the side Battle Extras takes for the
	 * local player's: the one with their name, else side 1.
	 */
	private void shareTeams(BattleInitializePacket init) {
		var actor1 = init.getSide1().getActors().get(0);
		var actor2 = init.getSide2().getActors().get(0);
		List<String[]> side1Team = actor1.getUuid().toString().equals(uuidB) ? teamB : teamA;
		List<String[]> side2Team = side1Team == teamA ? teamB : teamA;
		String me = Minecraft.getInstance().getUser().getName();
		leftIsSide2 = actor2.getDisplayName().getString().equalsIgnoreCase(me) && !actor1.getDisplayName().getString().equalsIgnoreCase(me);
		UUID right = standInIds.computeIfAbsent((leftIsSide2 ? actor1 : actor2).getUuid(), ReplayPlayer::standInId);
		com.mystaria.phantasmon.client.compat.BattleExtrasCompat.replayTeams(right, leftIsSide2 ? side2Team : side1Team,
				leftIsSide2 ? side1Team : side2Team);
	}

	// =====================================================================
	// Seeking
	// =====================================================================

	/**
	 * Plays on from step {@code target}: behind (or past a checkpoint ahead), the battle is set back as it stood at the
	 * last checkpoint before it, then the frames between are caught up to without their animations.
	 */
	private void seek(int target) {
		target = Math.max(0, Math.min(target, steps.size() - 1));
		int checkpoint = -1;
		for (int i = 0; i <= target; i++) {
			if (steps.get(i).frame().kind() == ReplayFile.CHECKPOINT) {
				checkpoint = i;
			}
		}
		if (checkpoint < 0) {
			// Back to the very start (its "Turn 1", just before the first checkpoint): from that checkpoint.
			for (int i = 0; i < steps.size() && checkpoint < 0; i++) {
				if (steps.get(i).frame().kind() == ReplayFile.CHECKPOINT) {
					checkpoint = i;
				}
			}
			if (checkpoint >= 0) {
				target = checkpoint + 1;
			}
		}
		int from = next;
		if (checkpoint >= 0 && (target < next || checkpoint >= next)) {
			ReplayFile.Frame frame = steps.get(checkpoint).frame();
			NetworkPacket<?> packet = CobblemonPackets.decode(new CobblemonPackets.Encoded(frame.id(), frame.payload()));
			if (packet instanceof BattleInitializePacket init) {
				initialize(init);
				// The battle as it stood: its Pokémon placed where they stand, not thrown out again.
				BattleVisuals.reloadInPlace();
				CobblemonPackets.dispatchLocally(init);
				// Cobblemon counts its turns from the "Turn N" messages: those before are told again.
				for (int i = 0; i < checkpoint; i++) {
					if (isTurnMessage(steps.get(i).frame())) {
						CobblemonPackets.dispatchLocally(
								CobblemonPackets.decode(new CobblemonPackets.Encoded(steps.get(i).frame().id(), steps.get(i).frame().payload())));
					}
				}
				from = checkpoint + 1;
			}
		}
		Minecraft mc = Minecraft.getInstance();
		mc.execute(() -> BattleVisuals.setQuiet(true));
		for (int i = from; i < target; i++) {
			play(steps.get(i).frame(), true);
		}
		mc.execute(() -> BattleVisuals.setQuiet(false));
		shareFaints(target);
		turn = 0;
		for (int i = 0; i <= target; i++) {
			if (steps.get(i).frame().kind() == ReplayFile.TURN) {
				turn = steps.get(i).frame().turn();
			}
		}
		next = target;
		clock = steps.get(target).at();
		ended = false;
		if (outcomePlayed) {
			outcomePlayed = false;
			com.mystaria.showtime.audio.BattleMusic.play(com.mystaria.showtime.audio.BattleMusic.Track.BATTLE);
		}
		// Battle Extras' turn counter: back to 1 with the reloaded battle, else (2026-11-30).
		int shownTurn = Math.max(1, turn);
		mc.execute(() -> com.mystaria.phantasmon.client.compat.BattleExtrasCompat.replayTurn(shownTurn));
	}

	/** The mark (an action or a turn) playing now: the last one reached. */
	private int currentMark(boolean turnsOnly) {
		int current = -1;
		for (int i = 0; i < next && i < steps.size(); i++) {
			if (isMark(i, turnsOnly)) {
				current = i;
			}
		}
		return current;
	}

	private boolean isMark(int index, boolean turnsOnly) {
		Step step = steps.get(index);
		return turnsOnly ? step.frame().kind() == ReplayFile.TURN : step.mark();
	}

	private void previous(boolean turns) {
		int current = currentMark(turns);
		int target = current;
		if (current < 0 || clock - steps.get(current).at() < RESTART_WINDOW_MS) {
			target = -1;
			for (int i = current - 1; i >= 0; i--) {
				if (isMark(i, turns)) {
					target = i;
					break;
				}
			}
			if (target < 0) {
				target = 0;
			}
		}
		seek(target);
	}

	private void nextMark(boolean turns) {
		for (int i = next; i < steps.size(); i++) {
			if (isMark(i, turns) && steps.get(i).at() > clock) {
				seek(i);
				return;
			}
		}
	}

	/** The bar clicked at {@code fraction} of its length: the turn starting there. */
	private void seekFraction(double fraction) {
		long at = (long) (fraction * length);
		int target = 0;
		for (int i = 0; i < steps.size(); i++) {
			if (steps.get(i).frame().kind() == ReplayFile.TURN && steps.get(i).at() <= at) {
				target = i;
			}
		}
		seek(target);
	}

	// =====================================================================
	// Stand-ins
	// =====================================================================

	/** Both players seen under their stand-ins' ids: whoever watches is a spectator for Cobblemon. */
	private void standInSides(BattleInitializePacket init) {
		init.setSide1(new BattleInitializePacket.BattleSideDTO(standInActors(init.getSide1())));
		init.setSide2(new BattleInitializePacket.BattleSideDTO(standInActors(init.getSide2())));
	}

	private List<BattleInitializePacket.BattleActorDTO> standInActors(BattleInitializePacket.BattleSideDTO side) {
		List<BattleInitializePacket.BattleActorDTO> actors = new ArrayList<>();
		for (var actor : side.getActors()) {
			UUID id = standInIds.computeIfAbsent(actor.getUuid(), ReplayPlayer::standInId);
			actors.add(new BattleInitializePacket.BattleActorDTO(id, actor.getDisplayName(), actor.getShowdownId(),
					actor.getActivePokemon(), actor.getType()));
		}
		return actors;
	}

	static UUID standInId(UUID player) {
		return UUID.nameUUIDFromBytes(("phantasmon-replay:" + player).getBytes(StandardCharsets.UTF_8));
	}

	/**
	 * The two stand-ins, face to face across the player's view: the host (side 1) on the left. Their entity uuid is the
	 * stand-in id, so the battle's visuals and Showtime's camera find them as its trainers.
	 */
	private void placeStandIns(JsonObject header) {
		Minecraft mc = Minecraft.getInstance();
		Vec3 eye = mc.player.position();
		Vec3 look = new Vec3(mc.player.getLookAngle().x, 0, mc.player.getLookAngle().z);
		Vec3 forward = look.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : look.normalize();
		// Facing south (+z), the left hand points east (+x).
		Vec3 left = new Vec3(forward.z, 0, -forward.x);
		Vec3 center = eye.add(forward.scale(FIELD_DISTANCE));
		// Level ground first, wherever the player stands: the trainers and the Pokémon are placed on it.
		ground = ReplayGround.flatten(level, center, eye);
		String[] sides = { "player_a", "player_b" };
		for (int i = 0; i < 2; i++) {
			JsonObject who = header.has(sides[i]) && header.get(sides[i]).isJsonObject() ? header.getAsJsonObject(sides[i]) : null;
			if (who == null || !who.has("uuid")) {
				continue;
			}
			UUID player = UUID.fromString(who.get("uuid").getAsString());
			String name = who.has("name") ? who.get("name").getAsString() : "?";
			Vec3 spot = center.add(left.scale(i == 0 ? TRAINER_GAP / 2 : -TRAINER_GAP / 2));
			spot = new Vec3(spot.x, groundY(spot, eye.y), spot.z);
			Vec3 toOther = center.subtract(spot);
			float yaw = (float) Math.toDegrees(Math.atan2(-toOther.x, toOther.z));
			UUID id = standInIds.computeIfAbsent(player, ReplayPlayer::standInId);
			HubAvatarEntity standIn = new HubAvatarEntity(level, new GameProfile(player, name), () -> HubAvatars.skinOf(player));
			standIn.setUUID(id);
			standIn.setId(STAND_IN_IDS.getAndDecrement());
			standIn.moveTo(spot.x, spot.y, spot.z, yaw, 0f);
			standIn.setYHeadRot(yaw);
			standIn.setYBodyRot(yaw);
			level.addEntity(standIn);
			standIns.add(standIn);
			standInSpots.add(spot);
			standInYaws.add(yaw);
		}
	}

	/** The ground under {@code spot}, looked for a few blocks above and below the player's feet. */
	private double groundY(Vec3 spot, double feet) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int top = (int) Math.floor(feet) + 3;
		for (int y = top; y > top - 12; y--) {
			pos.set(Math.floor(spot.x), y - 1, Math.floor(spot.z));
			boolean solidBelow = !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
			pos.set(Math.floor(spot.x), y, Math.floor(spot.z));
			boolean freeHere = level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
			if (solidBelow && freeHere) {
				return y;
			}
		}
		return feet;
	}

	private void clear() {
		var battle = CobblemonClient.INSTANCE.getBattle();
		// Also when Cobblemon already dropped the battle (2026-12-13): the end packet is what tells Showtime to take the
		// battle's ambiance down and give the hidden blocks back; without it they stayed until the next replay.
		if (cobblemonId != null && (battle == null || cobblemonId.equals(battle.getBattleId()))) {
			CobblemonPackets.dispatchLocally(new BattleEndPacket());
		}
		// Cobblemon drops its battle at the end but leaves its screen open, empty (the recording's own end, 2026-11-30).
		Minecraft mc = Minecraft.getInstance();
		if (mc.screen instanceof com.cobblemon.mod.common.client.gui.battle.BattleGUI) {
			mc.setScreen(null);
		}
		clearQuietly();
		for (HubAvatarEntity standIn : standIns) {
			if (!standIn.isRemoved()) {
				level.removeEntity(standIn.getId(), Entity.RemovalReason.DISCARDED);
			}
		}
		if (ground != null) {
			ground.restore();
			ground = null;
		}
	}

	private void clearQuietly() {
		BattleVisuals.setQuiet(false);
		BattleVisuals.clear();
		com.mystaria.showtime.audio.BattleMusic.stop();
	}

	// =====================================================================
	// The bar
	// =====================================================================

	/**
	 * Where the bar and its buttons are, in fine pixels ({@link FinePaint}): screen pixels, as the PC screen draws, so
	 * its edges and its text are as fine as the PC's (2026-11-30).
	 */
	private record Layout(int x, int y, int width, int height, int barX, int barY, int barW, int buttonsY) {

		static final int HEADER_H = 40;
		static final int PAD = 14;
		static final int BAR_H = 10;
		static final int BUTTON_H = 30;
		static final int ARROW_W = 40;
		static final int PAUSE_W = 48;
		static final int SPEED_W = 42;
		static final int GAP = 6;

		static Layout of(int guiWidth, int guiHeight) {
			double perGui = FinePaint.perGui();
			int screenW = (int) (guiWidth * perGui);
			// Narrow enough to stay clear of Battle Extras' log (bottom right) and the back button (bottom left).
			int width = Math.max(560, Math.min(720, (int) (screenW * 0.36f)));
			int height = HEADER_H + PAD + BAR_H + 14 + BUTTON_H + PAD;
			int x = (screenW - width) / 2;
			// 10 screen pixels lower than at first (2026-11-30): a little more room for the battle.
			int y = (int) ((guiHeight - 38) * perGui) + 10 - height;
			int barY = y + HEADER_H + PAD;
			return new Layout(x, y, width, height, x + PAD, barY, width - 2 * PAD, barY + BAR_H + 14);
		}

		/** x and width of a button. */
		int[] button(Button button) {
			int quitX = x + width - PAD - BUTTON_H;
			// The speeds side by side, their black rims merged into one line between them.
			int speedsX = quitX - 16 - 3 * SPEED_W - 2;
			return switch (button) {
				case PREVIOUS -> new int[] { x + PAD, ARROW_W };
				case PAUSE -> new int[] { x + PAD + ARROW_W + GAP, PAUSE_W };
				case NEXT -> new int[] { x + PAD + ARROW_W + PAUSE_W + 2 * GAP, ARROW_W };
				case SPEED_1 -> new int[] { speedsX, SPEED_W };
				case SPEED_2 -> new int[] { speedsX + SPEED_W + 1, SPEED_W };
				case SPEED_5 -> new int[] { speedsX + 2 * (SPEED_W + 1), SPEED_W };
				case QUIT -> new int[] { quitX, BUTTON_H };
				case BAR -> new int[] { barX, barW };
			};
		}

		/** The button under a mouse given in GUI pixels. */
		Button at(double guiX, double guiY) {
			double perGui = FinePaint.perGui();
			double mx = guiX * perGui;
			double my = guiY * perGui;
			if (mx >= barX - 4 && mx < barX + barW + 4 && my >= barY - 7 && my < barY + BAR_H + 7) {
				return Button.BAR;
			}
			if (my < buttonsY || my >= buttonsY + BUTTON_H) {
				return null;
			}
			for (Button button : Button.values()) {
				int[] b = button(button);
				if (button != Button.BAR && mx >= b[0] && mx < b[0] + b[1]) {
					return button;
				}
			}
			return null;
		}

		/** Where a mouse given in GUI pixels falls along the progress bar, 0 to 1. */
		double fraction(double guiX) {
			return (guiX * FinePaint.perGui() - barX) / Math.max(1, barW);
		}
	}

	/** The bar on the HUD, when no screen is open (Cobblemon's battle screen hidden with R): seen, not clicked. */
	public static void renderHud(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		if (active != null && mc.screen == null && !mc.options.hideGui) {
			draw(g, g.guiWidth(), g.guiHeight(), -1, -1);
		}
	}

	/**
	 * The bar over Cobblemon's battle screen, clickable: drawn after it, so it stays on screen while Showtime hides the
	 * interface for a set piece (a Mega Evolution, a Terastallization: 2026-11-30).
	 */
	public static void renderOverScreen(Screen screen, GuiGraphics g, int mouseX, int mouseY) {
		if (active != null) {
			g.pose().pushPose();
			g.pose().translate(0, 0, 400);
			draw(g, screen.width, screen.height, mouseX, mouseY);
			g.pose().popPose();
		}
	}

	/** The bar hides after this long without the mouse moving or a key pressed. */
	private static final long BAR_IDLE_MS = 3000;
	private static double lastMouseX = -1;
	private static double lastMouseY = -1;
	private static long lastActivity = System.currentTimeMillis();
	private static long lastFrame;
	/** 0: the bar shown, 1: hidden below the screen. Render thread only. */
	private static float hidden;

	/**
	 * In the PC screen's look (2026-11-30): a header plate with the spaced uppercase title and the turn, a panel with
	 * the progress and the keys, thin edges, centred labels, the red close key.
	 */
	private static void draw(GuiGraphics g, int guiWidth, int guiHeight, double mx, double my) {
		ReplayPlayer player = active;
		Layout layout = Layout.of(guiWidth, guiHeight);
		Button hovered = layout.at(mx, my);
		// Out of the way after a few seconds without the mouse moving, back at the least movement (spec §6): it slides
		// down and out, and stays while paused, at the end, or under the mouse.
		Minecraft mc = Minecraft.getInstance();
		long nowMs = System.currentTimeMillis();
		double rawX = mc.mouseHandler.xpos();
		double rawY = mc.mouseHandler.ypos();
		if (rawX != lastMouseX || rawY != lastMouseY) {
			lastMouseX = rawX;
			lastMouseY = rawY;
			lastActivity = nowMs;
		}
		boolean keep = player.paused || player.ended || hovered != null || player.pressed != null || nowMs - lastActivity < BAR_IDLE_MS;
		float fade = Math.min(1f, (nowMs - lastFrame) / 250f);
		lastFrame = nowMs;
		hidden = keep ? Math.max(0f, hidden - fade) : Math.min(1f, hidden + fade);
		if (hidden >= 1f) {
			return;
		}
		MenuUi.Palette c = MenuUi.p();
		FinePaint.begin(g);
		float eased = hidden * hidden * (3f - 2f * hidden);
		g.pose().translate(0, Math.round(eased * (layout.height() + 60)), 0);
		int x = layout.x();
		int y = layout.y();
		int w = layout.width();
		int h = layout.height();

		// The panel, half transparent under its header plate (the battle shows through, 2026-11-30), then the plate.
		FinePaint.border(g, x, y, w, h, c.black());
		g.fillGradient(x, y, x + w, y + h, half(c.panel()), half(c.dark()));
		FinePaint.dots(g, x, y + Layout.HEADER_H, w, h - Layout.HEADER_H);
		FinePaint.raised(g, x, y, w, h);
		int plateH = Layout.HEADER_H;
		g.fillGradient(x, y, x + w, y + plateH, c.edge(), c.raised());
		g.fill(x, y, x + w, y + 1, c.light());
		g.fill(x, y + plateH - 4, x + w, y + plateH - 2, c.black());
		g.fillGradient(x, y + plateH - 2, x + w, y + plateH, c.accent(), c.accentDim());

		int textY = y + (plateH - 4 - 14) / 2;
		String turn = upper(Component.translatable("phantasmon.replay.player.turn", Math.max(1, player.turn),
				Math.max(1, player.totalTurns)).getString());
		int turnW = FinePaint.width(turn, 2, true, 2);
		int turnX = x + w - 16 - turnW;
		FinePaint.text(g, turn, turnX, textY, 2, c.accent(), true, 2);
		String title = upper("Replay · " + player.nameA + " vs " + player.nameB);
		title = FinePaint.fit(title, turnX - 30 - (x + 16), 2, true, 2);
		int titleEnd = FinePaint.text(g, title, x + 16, textY, 2, c.white(), true, 2);
		// The PC plate's hatching, in the free room between the title and the turn.
		for (int hx = turnX - 18; hx - 20 > titleEnd + 12; hx -= 14) {
			for (int step = 0; step < 18; step++) {
				g.fill(hx - step, y + 9 + step, hx - step + 2, y + 10 + step, FinePaint.SHADE);
			}
		}

		// The progress: sunken, filled up to now, a fine mark per turn, the play head standing out.
		int barX = layout.barX();
		int barW = layout.barW();
		int barY = layout.barY();
		int barH = Layout.BAR_H;
		FinePaint.border(g, barX, barY, barW, barH, c.black());
		g.fill(barX, barY, barX + barW, barY + barH, hovered == Button.BAR ? c.panel() : c.dark());
		long now = Math.min(player.length, player.clock);
		int filled = player.length <= 0 ? barW : (int) (barW * now / player.length);
		g.fillGradient(barX, barY, barX + filled, barY + barH, hovered == Button.BAR ? c.accentHot() : c.accent(), c.accentDim());
		FinePaint.sunken(g, barX, barY, barW, barH);
		for (Step step : player.steps) {
			if (step.frame().kind() == ReplayFile.TURN) {
				int markX = barX + (player.length <= 0 ? 0 : (int) (barW * step.at() / player.length));
				// Bright, with a shade beside it, to stand out on the filled part too (2026-11-30: too faint).
				g.fill(markX, barY, markX + 1, barY + barH, 0xD0FFFFFF);
				g.fill(markX + 1, barY, markX + 2, barY + barH, 0x70000000);
			}
		}
		int headX = Math.min(barX + barW - 2, barX + filled - 1);
		g.fill(headX - 1, barY - 5, headX + 3, barY + barH + 5, c.black());
		g.fill(headX, barY - 4, headX + 2, barY + barH + 4, c.white());

		// The keys: drawn icons (a pause of two bars, not a Roman numeral), centred; play / pause is the main key.
		boolean stopped = player.paused || player.ended;
		int by = layout.buttonsY();
		int bh = Layout.BUTTON_H;
		arrowKey(g, layout, Button.PREVIOUS, hovered);
		int[] pause = layout.button(Button.PAUSE);
		FinePaint.key(g, pause[0], by, pause[1], bh, hovered == Button.PAUSE ? c.accentHot() : c.accent(), c.accentDim());
		int pcx = pause[0] + pause[1] / 2;
		int pcy = by + bh / 2;
		if (stopped) {
			FinePaint.triangle(g, pcx - 3, pcy, 6, true, c.white());
		} else {
			g.fill(pcx - 6, pcy - 6, pcx - 2, pcy + 7, c.white());
			g.fill(pcx + 2, pcy - 6, pcx + 6, pcy + 7, c.white());
		}
		arrowKey(g, layout, Button.NEXT, hovered);

		// The time, between the keys and the speeds.
		String elapsed = clockText(now);
		String total = " / " + clockText(player.length);
		int timeW = FinePaint.width(elapsed, 2, false, 0) + FinePaint.width(total, 2, false, 0);
		int[] next = layout.button(Button.NEXT);
		int[] first = layout.button(Button.SPEED_1);
		int timeX = (next[0] + next[1] + first[0]) / 2 - timeW / 2;
		int timeEnd = FinePaint.text(g, elapsed, timeX, by + (bh - 14) / 2, 2, c.white(), false, 0);
		FinePaint.text(g, total, timeEnd, by + (bh - 14) / 2, 2, c.muted(), false, 0);

		speedKey(g, layout, Button.SPEED_1, "×1", hovered, player.speed == 1);
		speedKey(g, layout, Button.SPEED_2, "×2", hovered, player.speed == 2);
		speedKey(g, layout, Button.SPEED_5, "×5", hovered, player.speed == 5);

		int[] quit = layout.button(Button.QUIT);
		FinePaint.key(g, quit[0], by, quit[1], bh, hovered == Button.QUIT ? c.danger() : FastColor.ARGB32.lerp(0.5f, c.danger(), c.dangerDim()),
				c.dangerDim());
		FinePaint.cross(g, quit[0] + quit[1] / 2, by + bh / 2, 10, c.white());

		// What the key under the mouse does, in a small plate above the bar.
		if (hovered != null && hovered != Button.BAR) {
			String hint = Component.translatable("phantasmon.replay.player.hint." + hovered.name().toLowerCase(java.util.Locale.ROOT)).getString();
			int[] b = layout.button(hovered);
			int hintW = FinePaint.width(hint, 2, false, 0) + 24;
			int screenW = (int) (guiWidth * FinePaint.perGui());
			int hintX = Math.max(8, Math.min(screenW - hintW - 8, b[0] + b[1] / 2 - hintW / 2));
			int hintY = y - 12 - 28;
			FinePaint.border(g, hintX, hintY, hintW, 28, c.black());
			g.fill(hintX, hintY, hintX + hintW, hintY + 28, c.dark());
			g.fill(hintX, hintY, hintX + 3, hintY + 28, c.accent());
			FinePaint.raised(g, hintX, hintY, hintW, 28);
			FinePaint.text(g, hint, hintX + 14, hintY + 7, 2, c.white(), false, 0);
		}
		FinePaint.end(g);
	}

	/** A standard key with a double arrow: previous (left) or next (right). */
	private static void arrowKey(GuiGraphics g, Layout layout, Button which, Button hovered) {
		MenuUi.Palette c = MenuUi.p();
		int[] b = layout.button(which);
		int y = layout.buttonsY();
		int h = Layout.BUTTON_H;
		boolean hot = which == hovered;
		FinePaint.key(g, b[0], y, b[1], h, hot ? c.light() : c.edge(), hot ? c.edge() : c.raised());
		int cx = b[0] + b[1] / 2;
		int cy = y + h / 2;
		boolean right = which == Button.NEXT;
		FinePaint.triangle(g, right ? cx - 7 : cx - 7, cy, 5, right, c.white());
		FinePaint.triangle(g, right ? cx + 1 : cx + 1, cy, 5, right, c.white());
	}

	/** One of the joined speed keys: the chosen one in the accent, the PC's selected look. */
	private static void speedKey(GuiGraphics g, Layout layout, Button which, String label, Button hovered, boolean selected) {
		MenuUi.Palette c = MenuUi.p();
		int[] b = layout.button(which);
		int y = layout.buttonsY();
		int h = Layout.BUTTON_H;
		boolean hot = which == hovered;
		if (selected) {
			FinePaint.key(g, b[0], y, b[1], h, c.accentDim(), FastColor.ARGB32.lerp(0.5f, c.accentDim(), c.dark()));
			g.fill(b[0], y + h - 2, b[0] + b[1], y + h, c.accent());
		} else {
			FinePaint.key(g, b[0], y, b[1], h, hot ? c.light() : c.edge(), hot ? c.edge() : c.raised());
		}
		FinePaint.centered(g, label, b[0] + b[1] / 2, y + (h - 14) / 2, 2, selected || hot ? c.white() : c.muted(), true, 1);
	}

	/** {@code color} at 50% opacity. */
	private static int half(int color) {
		return (color & 0x00FFFFFF) | 0x80000000;
	}

	/** Replay time as m:ss. */
	private static String clockText(long millis) {
		long seconds = Math.max(0, millis) / 1000;
		return (seconds / 60) + ":" + String.format(java.util.Locale.ROOT, "%02d", seconds % 60);
	}

	private static String upper(String text) {
		return text.toUpperCase(java.util.Locale.ROOT);
	}

	// ---- Input (over any screen, Cobblemon's battle screen first) ----

	/** A click over a screen: true when it was the bar's. */
	public static boolean mouseClicked(Screen screen, double mx, double my, int button) {
		ReplayPlayer player = active;
		if (player == null || button != 0) {
			return false;
		}
		Layout layout = Layout.of(screen.width, screen.height);
		Button hit = hidden > 0.5f ? null : layout.at(mx, my);
		if (hit == null) {
			return false;
		}
		click();
		switch (hit) {
			case PREVIOUS, NEXT -> {
				// Released soon: an action; held: a turn (on release).
				player.pressed = hit;
				player.pressedAt = System.currentTimeMillis();
			}
			case PAUSE -> player.togglePause();
			case SPEED_1 -> player.speed = 1;
			case SPEED_2 -> player.speed = 2;
			case SPEED_5 -> player.speed = 5;
			case QUIT -> stop();
			case BAR -> player.seekFraction(layout.fraction(mx));
		}
		return true;
	}

	/** A release over a screen: true when it ends a press on previous / next. */
	public static boolean mouseReleased(double mx, double my, int button) {
		ReplayPlayer player = active;
		if (player == null || button != 0 || player.pressed == null) {
			return false;
		}
		Button which = player.pressed;
		boolean turns = System.currentTimeMillis() - player.pressedAt >= LONG_PRESS_MS;
		player.pressed = null;
		if (which == Button.PREVIOUS) {
			player.previous(turns);
		} else {
			player.nextMark(turns);
		}
		return true;
	}

	/** A key over a screen: space pauses, ← → step an action (with Shift, a turn), ↑ ↓ change the speed. */
	public static boolean keyPressed(int key, int modifiers) {
		ReplayPlayer player = active;
		if (player == null) {
			return false;
		}
		boolean shift = (modifiers & org.lwjgl.glfw.GLFW.GLFW_MOD_SHIFT) != 0;
		lastActivity = System.currentTimeMillis();
		switch (key) {
			case org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE -> player.togglePause();
			case org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE -> stop();
			case org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT -> player.previous(shift);
			case org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT -> player.nextMark(shift);
			case org.lwjgl.glfw.GLFW.GLFW_KEY_UP -> player.speed = SPEEDS[Math.min(SPEEDS.length - 1, speedIndex(player.speed) + 1)];
			case org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN -> player.speed = SPEEDS[Math.max(0, speedIndex(player.speed) - 1)];
			default -> {
				return false;
			}
		}
		return true;
	}

	private static int speedIndex(int speed) {
		for (int i = 0; i < SPEEDS.length; i++) {
			if (SPEEDS[i] == speed) {
				return i;
			}
		}
		return 0;
	}

	private static void click() {
		com.mystaria.phantasmon.client.audio.PhantasmonSounds.play(com.mystaria.phantasmon.client.audio.PhantasmonSounds.Sfx.PRESSING_A);
	}

	// =====================================================================

	/**
	 * The Pokémon K.O. before step {@code upTo}, per side, for Battle Extras' red portraits: followed through the
	 * frames (who stands in each slot, who faints there), since a checkpoint's battle only shows those still standing.
	 */
	private void shareFaints(int upTo) {
		Map<String, String> speciesAt = new HashMap<>();
		java.util.Set<String> hostFainted = new java.util.HashSet<>();
		java.util.Set<String> guestFainted = new java.util.HashSet<>();
		for (int i = 0; i < upTo && i < steps.size(); i++) {
			ReplayFile.Frame frame = steps.get(i).frame();
			String id = frame.id();
			boolean checkpoint = frame.kind() == ReplayFile.CHECKPOINT;
			if (!checkpoint && (frame.kind() != ReplayFile.PACKET
					|| !"cobblemon:battle_switch_pokemon".equals(id) && !"cobblemon:battle_faint".equals(id))) {
				continue;
			}
			try {
				NetworkPacket<?> packet = CobblemonPackets.decode(new CobblemonPackets.Encoded(id, frame.payload()));
				if (packet instanceof BattleInitializePacket init) {
					for (var side : new BattleInitializePacket.BattleSideDTO[] { init.getSide1(), init.getSide2() }) {
						for (var actor : side.getActors()) {
							char slot = 'a';
							for (var pokemon : actor.getActivePokemon()) {
								if (pokemon != null) {
									speciesAt.put(actor.getShowdownId() + slot, pokemon.getProperties().getSpecies());
								}
								slot++;
							}
						}
					}
				} else if (packet instanceof BattleSwitchPokemonPacket switchPacket) {
					speciesAt.put(switchPacket.getPnx(), switchPacket.getNewPokemon().getProperties().getSpecies());
				} else if (packet instanceof com.cobblemon.mod.common.net.messages.client.battle.BattleFaintPacket faint) {
					String species = speciesAt.get(faint.getPnx());
					if (species != null) {
						(faint.getPnx().startsWith("p1") != leftIsSide2 ? hostFainted : guestFainted).add(species);
					}
				}
			} catch (RuntimeException ex) {
				LOG.debug("Replay frame unreadable for the K.O. list", ex);
			}
		}
		com.mystaria.phantasmon.client.compat.BattleExtrasCompat.replayFainted(hostFainted, guestFainted);
	}

	/** A side's team from the header ({@code teams.a} / {@code teams.b}): species (no namespace), form, "shiny", level. */
	private static List<String[]> team(JsonObject header, String side) {
		List<String[]> team = new ArrayList<>();
		try {
			for (var element : header.getAsJsonObject("teams").getAsJsonArray(side)) {
				JsonObject mon = element.getAsJsonObject();
				String species = text(mon, "species");
				team.add(new String[] { species.substring(species.indexOf(':') + 1), text(mon, "form").equalsIgnoreCase("normal") ? "" : text(mon, "form"),
						mon.has("shiny") && mon.get("shiny").getAsBoolean() ? "shiny" : "", text(mon, "level") });
			}
		} catch (RuntimeException ex) {
			LOG.debug("Replay header without team {}", side, ex);
		}
		return team;
	}

	private static boolean contains(byte[] haystack, byte[] needle) {
		outer:
		for (int i = 0; i + needle.length <= haystack.length; i++) {
			for (int j = 0; j < needle.length; j++) {
				if (haystack[i + j] != needle[j]) {
					continue outer;
				}
			}
			return true;
		}
		return false;
	}

	private static String text(JsonObject header, String key) {
		return header.has(key) && header.get(key).isJsonPrimitive() ? header.get(key).getAsString() : "";
	}

	private static String name(JsonObject header, String side) {
		if (header.has(side) && header.get(side).isJsonObject() && header.getAsJsonObject(side).has("name")) {
			return header.getAsJsonObject(side).get("name").getAsString();
		}
		return "?";
	}
}
