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

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Plays a recorded battle on the spot (specifications/replays-cahier-des-charges.md §6, R3): two stand-in trainers
 * appear in front of the player with both players' skins, and the recording goes through the very path a spectator's
 * stream takes — Cobblemon's UI in spectator mode, {@link BattleVisuals} for the Pokémon, Showtime's camera, music and
 * ambiance — with the turn bar at the bottom of the screen. Nothing is sent to the Minecraft server nor the backend.
 *
 * <p>Both players are seen under stand-in ids (their uuid hashed): the player watching their own battle stays a
 * spectator for Cobblemon, and their stand-in is never confused with them.
 *
 * <p>Pacing: the recording's own times, a second more before each action (a move, a switch, a gimmick, a faint: Gwen
 * 2026-11-30, the battle went by too fast), and the players' thinking brought down (before each turn, and before a
 * replacement after a faint). Client thread only.
 */
public final class ReplayPlayer {

	private static final Logger LOG = LoggerFactory.getLogger(ReplayPlayer.class);
	/** The longest the players seem to think: before a turn, and after a faint before the replacement. */
	private static final long THINK_MS = 1500;
	/** Added before each action, so the battle can be followed. */
	private static final long ACTION_PAUSE_MS = 1000;
	private static final long FAINT_SWITCH_MS = 2000;
	/** Any other wait (an animation) is kept, up to this. */
	private static final long LONGEST_WAIT_MS = 15000;
	/** After the last frame, before the scene is cleared. */
	private static final long END_LINGER_MS = 4000;
	/** Between the two stand-ins, and from the player to the middle of the field. */
	private static final double TRAINER_GAP = 10;
	private static final double FIELD_DISTANCE = 7;
	private static final AtomicInteger STAND_IN_IDS = new AtomicInteger(-7_000_000);

	private static ReplayPlayer active;
	/** Whether a battle, a lobby or a spectated battle keeps a replay from starting (set by the client). */
	private static BooleanSupplier busy = () -> false;

	/** One frame and when it plays, in ms from the replay's start. */
	private record Step(ReplayFile.Frame frame, long at) {
	}

	private final ClientLevel level;
	private final String ambiance;
	private final String nameA;
	private final String nameB;
	private final List<Step> steps;
	private final List<Long> turnMarks = new ArrayList<>();
	private final int totalTurns;
	private final long length;
	private final Map<UUID, UUID> standInIds = new HashMap<>();
	private final List<HubAvatarEntity> standIns = new ArrayList<>();
	private final List<Vec3> standInSpots = new ArrayList<>();
	private final List<Float> standInYaws = new ArrayList<>();
	/** Who stands in each slot ("p1a"): a switch to the Pokémon already there is not played twice. */
	private final Map<String, UUID> slots = new HashMap<>();
	private long startedAt;
	private int next;
	private int turn;
	private UUID cobblemonId;
	private boolean ended;
	private long endedAt;

	private ReplayPlayer(ClientLevel level, JsonObject header, List<Step> steps) {
		this.level = level;
		this.ambiance = text(header, "ambiance");
		this.nameA = name(header, "player_a");
		this.nameB = name(header, "player_b");
		this.steps = steps;
		int maxTurn = 0;
		for (Step step : steps) {
			if (step.frame().kind() == ReplayFile.TURN) {
				turnMarks.add(step.at());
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
		stop(false);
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
			active = player;
			player.begin(header);
			return true;
		} catch (Exception ex) {
			LOG.warn("Replay cannot be played", ex);
			stop(false);
			return false;
		}
	}

	/** Stops the replay playing, if any; {@code announce}: a line in the chat. */
	public static void stop(boolean announce) {
		ReplayPlayer player = active;
		if (player == null) {
			return;
		}
		active = null;
		player.clear();
		if (announce && Minecraft.getInstance().player != null) {
			Minecraft.getInstance().player.displayClientMessage(
					Component.translatable("phantasmon.replay.player.stopped").withStyle(ChatFormatting.GRAY), false);
		}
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
			stop(false);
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
		// A pause before each action, at the start of its announcement (the message just before it).
		boolean[] pauseBefore = new boolean[frames.size()];
		for (int i = start + 1; i < frames.size(); i++) {
			if (!isAction(frames.get(i))) {
				continue;
			}
			int first = i;
			while (first - 1 > start && isMessage(frames.get(first - 1)) && frames.get(first).t() - frames.get(first - 1).t() <= 100) {
				first--;
			}
			pauseBefore[first] = true;
		}
		long at = 0;
		String lastAction = null;
		for (int i = start; i < frames.size(); i++) {
			ReplayFile.Frame frame = frames.get(i);
			if (pauseBefore[i]) {
				at += ACTION_PAUSE_MS;
			}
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
			if (frame.kind() == ReplayFile.PACKET && !"cobblemon:battle_message".equals(frame.id())) {
				lastAction = frame.id();
			} else if (frame.kind() == ReplayFile.TURN) {
				lastAction = null;
			}
			// Later checkpoints are for going back (R4): played through, they would start the battle again.
			if (frame.kind() != ReplayFile.CHECKPOINT || i == start || i == start + 1) {
				steps.add(new Step(frame, at));
			}
			if (frame.kind() == ReplayFile.CHECKPOINT && (i == start || i == start + 1)) {
				// The messages from before it (the first "Turn 1"): Cobblemon counts its turns from them.
				for (int j = 0; j < start; j++) {
					if (isMessage(frames.get(j))) {
						steps.add(new Step(frames.get(j), at));
					}
				}
			}
		}
		return steps;
	}

	private static boolean isMessage(ReplayFile.Frame frame) {
		return frame.kind() == ReplayFile.PACKET && "cobblemon:battle_message".equals(frame.id());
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
		Minecraft mc = Minecraft.getInstance();
		placeStandIns(header);
		startedAt = System.currentTimeMillis();
		com.mystaria.showtime.audio.BattleMusic.play(com.mystaria.showtime.audio.BattleMusic.Track.BATTLE);
		mc.player.displayClientMessage(Component.translatable("phantasmon.replay.player.started", nameA, nameB)
				.withStyle(ChatFormatting.AQUA), false);
	}

	private void advance() {
		long now = System.currentTimeMillis() - startedAt;
		while (next < steps.size() && steps.get(next).at() <= now) {
			play(steps.get(next++).frame());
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
		if (cobblemonId != null && !ended && CobblemonClient.INSTANCE.getBattle() == null) {
			// Cobblemon's back button (spectator screen) left the battle: the replay stops.
			stop(true);
			return;
		}
		if (next >= steps.size()) {
			if (!ended) {
				ended = true;
				endedAt = now;
			} else if (now - endedAt > END_LINGER_MS) {
				stop(false);
			}
		}
	}

	private void play(ReplayFile.Frame frame) {
		switch (frame.kind()) {
			case ReplayFile.TURN -> turn = frame.turn();
			case ReplayFile.CHECKPOINT -> {
				if (cobblemonId == null) {
					playPacket(frame.id(), frame.payload());
				}
			}
			case ReplayFile.PACKET -> playPacket(frame.id(), frame.payload());
			default -> {
			}
		}
	}

	private void playPacket(String id, byte[] payload) {
		// A shared file is someone else's: only battle packets, as from a host (SEC-2).
		if (!RelayedPacketPolicy.guestAccepts(id)) {
			LOG.warn("Replay: dropped a non-battle packet {}", id);
			return;
		}
		if (FormeChangeVisual.PACKET_ID.equals(id)) {
			if (cobblemonId != null) {
				BattleVisuals.transform(FormeChangeVisual.fromBytes(payload));
			}
			return;
		}
		if (ActionEffectEvent.PACKET_ID.equals(id)) {
			if (cobblemonId != null) {
				ActionEffectPlayer.play(ActionEffectEvent.fromBytes(payload), null);
			}
			return;
		}
		NetworkPacket<?> packet = CobblemonPackets.decode(new CobblemonPackets.Encoded(id, payload));
		if (packet instanceof BattleInitializePacket init) {
			if (cobblemonId != null) {
				return;
			}
			standInSides(init);
			cobblemonId = init.getBattleId();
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
		} else if (cobblemonId == null) {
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
		if (cobblemonId != null && battle != null && cobblemonId.equals(battle.getBattleId())) {
			CobblemonPackets.dispatchLocally(new BattleEndPacket());
		}
		clearQuietly();
		for (HubAvatarEntity standIn : standIns) {
			if (!standIn.isRemoved()) {
				level.removeEntity(standIn.getId(), Entity.RemovalReason.DISCARDED);
			}
		}
	}

	private void clearQuietly() {
		BattleVisuals.clear();
		com.mystaria.showtime.audio.BattleMusic.stop();
	}

	// =====================================================================
	// Turn bar
	// =====================================================================

	/** The replay's bar, at the bottom of the screen: who plays, the turn, and how far along. */
	public static void renderHud(GuiGraphics g) {
		ReplayPlayer player = active;
		Minecraft mc = Minecraft.getInstance();
		if (player == null || mc.options.hideGui) {
			return;
		}
		// Narrow enough to stay clear of Battle Extras' log (bottom right) and the back button (bottom left).
		int width = Math.max(150, Math.min(250, (int) (g.guiWidth() * 0.38f)));
		int x = (g.guiWidth() - width) / 2;
		int y = g.guiHeight() - 64;
		int height = 26;
		var p = com.mystaria.phantasmon.client.gui.menu.MenuUi.p();
		g.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF000000);
		g.fill(x, y, x + width, y + height, 0xE0000000 | (p.dark() & 0xFFFFFF));
		g.fill(x, y, x + width, y + 1, p.accent());
		var font = mc.font;
		String turnText = Component.translatable("phantasmon.replay.player.turn", Math.max(1, player.turn), Math.max(1, player.totalTurns))
				.getString();
		g.drawString(font, turnText, x + width - 6 - font.width(turnText), y + 4, p.accent(), true);
		String title = font.plainSubstrByWidth("▶ " + player.nameA + " vs " + player.nameB, width - 18 - font.width(turnText));
		g.drawString(font, title, x + 6, y + 4, 0xFFFFFFFF, true);
		// The bar: one mark per turn, filled up to now.
		int barX = x + 6;
		int barW = width - 12;
		int barY = y + 17;
		long now = Math.min(player.length, System.currentTimeMillis() - player.startedAt);
		int filled = player.length <= 0 ? barW : (int) (barW * now / player.length);
		g.fill(barX, barY, barX + barW, barY + 4, 0xFF303030);
		g.fill(barX, barY, barX + filled, barY + 4, p.accent());
		for (long mark : player.turnMarks) {
			int mx = barX + (player.length <= 0 ? 0 : (int) (barW * mark / player.length));
			g.fill(mx, barY - 1, mx + 1, barY + 5, 0xC0FFFFFF);
		}
	}

	// =====================================================================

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
