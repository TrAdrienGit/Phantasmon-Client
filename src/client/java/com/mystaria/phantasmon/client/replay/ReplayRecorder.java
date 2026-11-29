package com.mystaria.phantasmon.client.replay;

import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.net.NetworkPacket;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.battles.BattleSide;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.net.messages.client.battle.BattleInitializePacket;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.google.gson.Gson;
import com.mystaria.phantasmon.client.battle.CobblemonPackets;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Records the Ghost battle this client hosts, as a spectator sees it (specifications/replays-cahier-des-charges.md §3):
 * the engine's spectator stream ({@code PokemonBattle.sendSpectatorUpdate}, the same packets Phantasmon's spectators
 * get, public information only), the move animations and forme changes, a mark at each new turn with the whole battle
 * as it stands then (a checkpoint, to go back during playback). Only between two players: a solo mirror or an NPC has
 * nobody to own a copy.
 *
 * <p>One recording at a time (a client hosts one battle at a time). Fed on the battle thread; begun and finished from
 * there or the client thread, hence the lock.
 */
public final class ReplayRecorder {

	private static final Logger LOG = LoggerFactory.getLogger(ReplayRecorder.class);
	private static final Gson GSON = new Gson();
	/** Past this much (before compression), packets are no longer kept: the backend takes 4 MiB compressed. */
	private static final long MAX_RAW_BYTES = 40L * 1024 * 1024;

	private static ReplayRecorder active;

	/** What the lobby said of the battle, for the header and the list. */
	public record Setup(UUID battleUuid, UUID hostUuid, String hostName, UUID guestUuid, String guestName,
			Map<String, Object> format, String ambiance, String field, String intro) {
	}

	private final Setup setup;
	private final UUID engineId;
	private final ReplayFile.Writer writer;
	private final long startedAt = System.currentTimeMillis();
	private final Map<String, Object> teams;
	private int turn;
	private boolean full;

	private ReplayRecorder(Setup setup, UUID engineId, ReplayFile.Writer writer, Map<String, Object> teams) {
		this.setup = setup;
		this.engineId = engineId;
		this.writer = writer;
		this.teams = teams;
	}

	/** Host, battle thread, the engine's battle just started: the recording begins with the battle as it stands. */
	public static synchronized void begin(Setup setup, UUID engineId) {
		active = null;
		PokemonBattle battle = BattleRegistry.getBattle(engineId);
		if (battle == null) {
			return;
		}
		try {
			Map<String, Object> teams = new LinkedHashMap<>();
			teams.put("a", team(battle.getSide1()));
			teams.put("b", team(battle.getSide2()));
			Map<String, Object> header = new LinkedHashMap<>();
			header.put("version", ReplayFile.VERSION);
			header.put("battle_uuid", setup.battleUuid().toString());
			header.put("player_a", Map.of("uuid", setup.hostUuid().toString(), "name", setup.hostName()));
			header.put("player_b", Map.of("uuid", setup.guestUuid().toString(), "name", setup.guestName()));
			header.put("format", setup.format() == null ? Map.of() : setup.format());
			header.put("ambiance", nullToEmpty(setup.ambiance()));
			header.put("field", nullToEmpty(setup.field()));
			header.put("intro", nullToEmpty(setup.intro()));
			header.put("teams", teams);
			header.put("versions", versions());
			header.put("recorded_at", System.currentTimeMillis());
			ReplayRecorder recorder = new ReplayRecorder(setup, engineId, new ReplayFile.Writer(GSON.toJson(header)), teams);
			recorder.turn = battle.getTurn();
			recorder.writer.turn(0, recorder.turn);
			recorder.checkpoint(battle);
			active = recorder;
		} catch (Exception ex) {
			LOG.warn("Battle replay not recorded: cannot begin", ex);
		}
	}

	/** Battle thread: one update of the engine's spectator stream ({@code GhostBattles.onSpectatorUpdate}). */
	public static synchronized void onSpectatorUpdate(PokemonBattle battle, NetworkPacket<?> packet) {
		ReplayRecorder recorder = active;
		if (recorder == null || !battle.getBattleId().equals(recorder.engineId)) {
			return;
		}
		try {
			if (battle.getTurn() != recorder.turn) {
				recorder.turn = battle.getTurn();
				recorder.writer.turn(recorder.now(), recorder.turn);
				recorder.checkpoint(battle);
			}
			if (!recorder.full) {
				CobblemonPackets.Encoded encoded = CobblemonPackets.encode(packet);
				recorder.writer.packet(recorder.now(), encoded.id(), encoded.payload());
				recorder.checkSize();
			}
		} catch (Exception ex) {
			LOG.warn("Battle replay: packet {} not recorded", packet.getId(), ex);
		}
	}

	/** A packet of Phantasmon's own beside the stream (move animation, forme change), already encoded. */
	public static synchronized void onExtra(String id, byte[] payload) {
		ReplayRecorder recorder = active;
		if (recorder == null || recorder.full) {
			return;
		}
		try {
			recorder.writer.packet(recorder.now(), id, payload);
			recorder.checkSize();
		} catch (Exception ex) {
			LOG.warn("Battle replay: {} not recorded", id, ex);
		}
	}

	/**
	 * The battle {@code battleUuid} is over (the backend said so): the recording ends, and what the backend takes
	 * ({@code POST /replays}) is given back; null if this battle was not being recorded.
	 */
	public static synchronized Map<String, Object> finish(UUID battleUuid) {
		ReplayRecorder recorder = active;
		if (recorder == null || !recorder.setup.battleUuid().equals(battleUuid)) {
			return null;
		}
		active = null;
		try {
			byte[] file = recorder.writer.finish(recorder.now());
			Map<String, Object> upload = new HashMap<>();
			upload.put("battle_uuid", battleUuid.toString());
			Object formatId = recorder.setup.format() == null ? null : recorder.setup.format().get("id");
			upload.put("format", formatId == null ? null : formatId.toString());
			upload.put("scene", scene(recorder.setup.ambiance(), recorder.setup.field()));
			upload.put("teams", recorder.teams);
			upload.put("turns", recorder.turn);
			upload.put("duration_ms", (long) recorder.now());
			upload.put("versions", versions());
			upload.put("data", Base64.getEncoder().encodeToString(file));
			LOG.info("Battle replay of {} recorded: {} turns, {} bytes", battleUuid, recorder.turn, file.length);
			return upload;
		} catch (Exception ex) {
			LOG.warn("Battle replay not recorded: cannot finish", ex);
			return null;
		}
	}

	/** The scene as the list shows it: {@code <ambiance>|<field>}, {@code none} for nothing. */
	static String scene(String ambiance, String field) {
		return (ambiance == null || ambiance.isEmpty() ? "none" : ambiance) + "|" + (field == null || field.isEmpty() ? "none" : field);
	}

	private void checkpoint(PokemonBattle battle) throws java.io.IOException {
		CobblemonPackets.Encoded encoded = CobblemonPackets.encode(new BattleInitializePacket(battle, null));
		writer.checkpoint(now(), encoded.id(), encoded.payload());
	}

	private void checkSize() {
		if (!full && writer.rawSize() > MAX_RAW_BYTES) {
			full = true;
			LOG.warn("Battle replay too long: its end is not recorded");
		}
	}

	private int now() {
		return (int) Math.min(Integer.MAX_VALUE, System.currentTimeMillis() - startedAt);
	}

	/** A side's team for the list: species, form, shiny, level, held item, Tera type. */
	private static List<Map<String, Object>> team(BattleSide side) {
		List<Map<String, Object>> team = new ArrayList<>();
		for (BattleActor actor : side.getActors()) {
			for (BattlePokemon battlePokemon : actor.getPokemonList()) {
				Pokemon pokemon = battlePokemon.getOriginalPokemon();
				Map<String, Object> entry = new LinkedHashMap<>();
				entry.put("species", pokemon.getSpecies().getResourceIdentifier().toString());
				entry.put("form", pokemon.getForm().getName());
				entry.put("shiny", pokemon.getShiny());
				entry.put("level", pokemon.getLevel());
				if (!pokemon.heldItem().isEmpty()) {
					entry.put("item", BuiltInRegistries.ITEM.getKey(pokemon.heldItem().getItem()).toString());
				}
				entry.put("tera", pokemon.getTeraType().getId().toString());
				team.add(entry);
			}
		}
		return team;
	}

	static Map<String, Object> versions() {
		Map<String, Object> versions = new LinkedHashMap<>();
		for (String mod : List.of("cobblemon", "phantasmon", "cobblemon_battle_showtime")) {
			FabricLoader.getInstance().getModContainer(mod)
					.ifPresent(container -> versions.put(mod, container.getMetadata().getVersion().getFriendlyString()));
		}
		return versions;
	}

	private static String nullToEmpty(String value) {
		return value == null ? "" : value;
	}
}
