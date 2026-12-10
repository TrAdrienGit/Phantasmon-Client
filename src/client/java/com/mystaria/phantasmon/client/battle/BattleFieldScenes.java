package com.mystaria.phantasmon.client.battle;

import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.cobblemon.mod.common.api.net.NetworkPacket;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.net.messages.client.battle.BattleFaintPacket;
import com.cobblemon.mod.common.net.messages.client.battle.BattleInitializePacket;
import com.cobblemon.mod.common.net.messages.client.battle.BattleSwitchPokemonPacket;
import com.cobblemon.mod.common.net.messages.client.battle.BattleReplacePokemonPacket;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import com.mystaria.phantasmon.client.hub.HubAvatars;
import com.mystaria.showtime.battle.BattleShowtime;

/**
 * Ghost battles seen from afar (2026-10-07): like in Cobblemon, where a battle's Pokémon are real entities that
 * everyone around sees, the players of either player's server group and — when either player is in the Global Hub —
 * every Hub member see the field without watching: the Pokémon in front of their trainer (or the trainer's Hub
 * avatar), send-outs, recalls, KOs, move animations, Mega / Primal / Z / Tera — no battle screen, camera, chat or music.
 *
 * <p>The backend decides who sees which battle and forwards the host's spectator stream as {@code BattleFieldPacket}
 * (the first one addressed to this client being the field as it stands, a {@code BattleInitializePacket} without ally
 * side); {@code BattleFieldEnded} drops the scene. Several battles can be seen at once, one scene each, independent of
 * this client's own battle ({@link BattleVisuals}). Client thread only.
 */
public final class BattleFieldScenes {

	private static final Logger LOG = LoggerFactory.getLogger(BattleFieldScenes.class);
	/** When a side's trainer isn't loaded here, its Pokémon stands this far in front of the other trainer. */
	private static final double FACING_DISTANCE = 7.0;
	/** Pending send-outs (trainer not loaded yet) are retried this often. */
	private static final int RETRY_TICKS = 20;

	/** Backend battle uuid → its scene. */
	private static final Map<UUID, Scene> scenes = new HashMap<>();
	/** Backend battle uuid → its ambiance ({@code BattleFieldAmbiance}; "" = this player's own). */
	private static final Map<UUID, String> ambiances = new HashMap<>();
	/** The battle whose ambiance plays here, restricted to its field (Showtime's distant mode), or null. */
	private static UUID ambianceOf;

	/**
	 * {@code BattleFieldAmbiance}: the ambiance of a battle seen from afar. Showtime plays it around its field only —
	 * what changes the whole world only while this player stands in the field (2026-11-02). One at a time.
	 */
	public static void onAmbiance(UUID battleUuid, String ambiance) {
		if (battleUuid == null) {
			return;
		}
		ambiances.put(battleUuid, ambiance == null ? "" : ambiance);
		if (scenes.containsKey(battleUuid)) {
			startAmbiance(battleUuid);
		}
	}

	private static void startAmbiance(UUID battleUuid) {
		if (ambianceOf != null || !ambiances.containsKey(battleUuid)) {
			return;
		}
		ambianceOf = battleUuid;
		com.mystaria.showtime.ambiance.BattleAmbiance.startDistant(ambiances.get(battleUuid), () -> {
			Scene scene = scenes.get(battleUuid);
			java.util.List<net.minecraft.world.phys.Vec3> spots = new java.util.ArrayList<>();
			if (scene != null) {
				// Where each slot's Pokémon came out, kept after a faint or a recall (2026-12-08): the field stays put
				// while a slot is empty and while the Pokémon move about it (Showtime's Animation camera).
				spots.addAll(scene.homes.values());
			}
			return spots;
		});
	}

	private static void stopAmbiance(UUID battleUuid) {
		ambiances.remove(battleUuid);
		if (battleUuid.equals(ambianceOf)) {
			ambianceOf = null;
			com.mystaria.showtime.ambiance.BattleAmbiance.endDistant();
			// Another battle seen from afar takes over.
			for (UUID other : scenes.keySet()) {
				if (ambiances.containsKey(other)) {
					startAmbiance(other);
					break;
				}
			}
		}
	}
	private static int ticks;

	/**
	 * Another mod following the battles seen from afar (2026-11-22, Phantasmon Events: the League Reborn field in play,
	 * so the field's ambiance shows to those around and not only to the players and spectators). Client thread.
	 */
	public interface Watcher {
		/** The field as it stands (a battle starts being seen, or starts again). */
		default void started(UUID battleUuid, BattleInitializePacket init) {
		}

		/** One of its packets after that. */
		default void packet(UUID battleUuid, NetworkPacket<?> packet) {
		}

		/** No longer seen (over, out of sight, watched, world left). */
		default void ended(UUID battleUuid) {
		}
	}

	private static final java.util.List<Watcher> WATCHERS = new java.util.concurrent.CopyOnWriteArrayList<>();

	public static void addWatcher(Watcher watcher) {
		WATCHERS.add(watcher);
	}

	/** The battle seen from afar whose ambiance plays here, or null. */
	public static UUID ambianceBattle() {
		return ambianceOf;
	}

	private static void tell(java.util.function.Consumer<Watcher> call) {
		for (Watcher watcher : WATCHERS) {
			try {
				call.accept(watcher);
			} catch (Exception ex) {
				LOG.warn("Battle field watcher failed", ex);
			}
		}
	}

	private BattleFieldScenes() {
	}

	/** {@code BattleFieldPacket}: one packet of a battle's public stream. */
	public static void onPacket(UUID battleUuid, String id, String payloadBase64) {
		if (battleUuid == null || id == null || payloadBase64 == null) {
			return;
		}
		if (!RelayedPacketPolicy.guestAccepts(id)) {
			LOG.warn("Dropped a non-battle packet relayed to a field viewer: {}", id);
			return;
		}
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			return;
		}
		try {
			byte[] payload = Base64.getDecoder().decode(payloadBase64);
			Scene scene = scenes.get(battleUuid);
			if (FormeChangeVisual.PACKET_ID.equals(id)) {
				if (scene != null) {
					scene.transform(FormeChangeVisual.fromBytes(payload));
				}
				return;
			}
			if (ActionEffectEvent.PACKET_ID.equals(id)) {
				if (scene != null) {
					ActionEffectPlayer.play(ActionEffectEvent.fromBytes(payload), null, scene);
				}
				return;
			}
			NetworkPacket<?> packet = CobblemonPackets.decode(new CobblemonPackets.Encoded(id, payload));
			if (packet instanceof BattleInitializePacket init) {
				if (scene != null) {
					scene.discard();
				}
				scene = new Scene(level);
				scenes.put(battleUuid, scene);
				scene.initialize(init);
				// Its Pokémon move about the field as in the player's own battles (Showtime's Animation camera).
				com.mystaria.showtime.api.ShowtimeHooks.stageDistantBattle(scene);
				tell(watcher -> watcher.started(battleUuid, init));
				startAmbiance(battleUuid);
			} else if (scene != null) {
				// Anything before the field as it stands is dropped: it carries the whole battle.
				scene.onPacket(packet);
				tell(watcher -> watcher.packet(battleUuid, packet));
			}
		} catch (Exception ex) {
			// Never let a cosmetic failure break anything else.
			LOG.warn("Battle field packet {} failed", id, ex);
		}
	}

	/**
	 * {@code BattleFieldEnded}: over, or this client no longer sees it — every Pokémon goes back in. When we start
	 * watching it ({@code SPECTATING}), the spectator scene takes over at once: no recall beams beside it.
	 */
	public static void onEnded(UUID battleUuid, String reason) {
		Scene scene = scenes.remove(battleUuid);
		if (battleUuid != null) {
			stopAmbiance(battleUuid);
			tell(watcher -> watcher.ended(battleUuid));
		}
		if (scene == null) {
			return;
		}
		if ("SPECTATING".equals(reason)) {
			scene.discard();
		} else {
			scene.end();
		}
	}

	/** World left / connection lost: everything goes at once. */
	public static void clear() {
		for (UUID battleUuid : scenes.keySet()) {
			tell(watcher -> watcher.ended(battleUuid));
		}
		scenes.values().forEach(Scene::discard);
		scenes.clear();
		ambiances.clear();
		if (ambianceOf != null) {
			ambianceOf = null;
			com.mystaria.showtime.ambiance.BattleAmbiance.endDistant();
		}
	}

	/** Whether this entity belongs to a battle seen from afar (its Tera glow survives the local scene's clear). */
	public static boolean owns(int entityId) {
		for (Scene scene : scenes.values()) {
			for (PokemonEntity entity : scene.entities.values()) {
				if (entity.getId() == entityId) {
					return true;
				}
			}
		}
		return false;
	}

	/** Every client tick: scenes of another world are dropped, pending send-outs retried. */
	public static void tick() {
		if (scenes.isEmpty()) {
			return;
		}
		ClientLevel level = Minecraft.getInstance().level;
		scenes.values().removeIf(scene -> {
			if (scene.level != level) {
				scene.generation++;
				com.mystaria.showtime.api.ShowtimeHooks.endDistantBattle(scene);
				return true;
			}
			return false;
		});
		if (++ticks % RETRY_TICKS == 0) {
			scenes.values().forEach(Scene::retryPending);
		}
	}

	private static final class Scene implements ActionEffectPlayer.Scene, com.mystaria.showtime.api.BattleStage {

		final ClientLevel level;
		/** Showdown actor id ("p1", "p2") → trainer uuid. */
		final Map<String, UUID> trainers = new HashMap<>();
		/** Slot ("p1a"...) → entity standing for it. */
		final Map<String, PokemonEntity> entities = new HashMap<>();
		/** Slot ("p1a"...) → where its last Pokémon came out; kept when the slot empties. */
		final Map<String, Vec3> homes = new LinkedHashMap<>();
		/** Slots whose trainer (and the other one) aren't loaded here yet: sent out once one is. */
		final Map<String, BattleInitializePacket.ActiveBattlePokemonDTO> pending = new LinkedHashMap<>();
		final Set<PokemonEntity> leaving = new HashSet<>();
		/** Battle Pokémon uuid → Tera type, so it glows again when sent back out. */
		final Map<String, String> tera = new HashMap<>();
		/** Active Pokémon per trainer: 2 in doubles, side by side. */
		int slots = 1;
		int generation;

		Scene(ClientLevel level) {
			this.level = level;
		}

		@Override
		public PokemonEntity entityAt(String pnx) {
			PokemonEntity entity = entities.get(pnx);
			return entity == null || entity.isRemoved() ? null : entity;
		}

		@Override
		public int generation() {
			return generation;
		}

		// Showtime's view of the field (BattleStage): side "p1" stands for the local side, "p2" for the other.

		@Override
		public Entity pokemonAt(String pnx) {
			return entityAt(pnx);
		}

		@Override
		public Entity activePokemon(boolean local) {
			java.util.List<Entity> active = activePokemons(local);
			return active.isEmpty() ? null : active.get(0);
		}

		@Override
		public java.util.List<Entity> activePokemons(boolean local) {
			String actor = local ? "p1" : "p2";
			java.util.List<Entity> active = new java.util.ArrayList<>();
			for (char slot = 'a'; slot < 'a' + slots; slot++) {
				PokemonEntity entity = entityAt(actor + slot);
				if (entity != null) {
					active.add(entity);
				}
			}
			return active;
		}

		@Override
		public Vec3 trainerPosition(boolean local) {
			Player trainer = trainer(local ? "p1" : "p2");
			return trainer == null ? null : trainer.position();
		}

		void initialize(BattleInitializePacket init) {
			slots = BattleVisuals.slotsPerActor(init);
			for (var side : new BattleInitializePacket.BattleSideDTO[] { init.getSide1(), init.getSide2() }) {
				for (var actor : side.getActors()) {
					trainers.put(actor.getShowdownId(), actor.getUuid());
				}
			}
			for (var side : new BattleInitializePacket.BattleSideDTO[] { init.getSide1(), init.getSide2() }) {
				for (var actor : side.getActors()) {
					char slot = 'a';
					for (var active : actor.getActivePokemon()) {
						if (active != null) {
							sendOut(actor.getShowdownId() + slot, active);
						}
						slot++;
					}
				}
			}
		}

		void onPacket(NetworkPacket<?> packet) {
			if (packet instanceof BattleSwitchPokemonPacket switchPacket) {
				String pnx = switchPacket.getPnx();
				var incoming = switchPacket.getNewPokemon();
				if (recall(pnx)) {
					later(BattleVisuals.recallSeconds(), () -> sendOut(pnx, incoming));
				} else {
					sendOut(pnx, incoming);
				}
			} else if (packet instanceof BattleFaintPacket faint) {
				recall(faint.getPnx());
			} else if (packet instanceof BattleReplacePokemonPacket replace) {
				reveal(replace.getPnx(), replace.getRealPokemon());
			}
		}

		/** Illusion broken: the real Pokémon takes the disguise's place where it stands (no beam), then cries. */
		private void reveal(String pnx, BattleInitializePacket.ActiveBattlePokemonDTO real) {
			PokemonEntity old = entityAt(pnx);
			if (old == null || Minecraft.getInstance().level != level) {
				if (pending.containsKey(pnx)) {
					pending.put(pnx, real);
				}
				return;
			}
			PokemonEntity entity = BattleVisuals.sendOutEntity(level, real, old.position(), old.getYRot(), null, this::later, true);
			entities.put(pnx, entity);
			level.removeEntity(old.getId(), Entity.RemovalReason.DISCARDED);
			BattleShowtime.glow(entity, tera.get(real.getUuid().toString()));
			later(1.0f, () -> {
				if (!entity.isRemoved()) {
					CobblemonPackets.dispatchLocally(new com.cobblemon.mod.common.net.messages.client.animation.PlayPosableAnimationPacket(
							entity.getId(), Set.of("cry"), java.util.List.of()));
				}
			});
		}

		void transform(FormeChangeVisual change) {
			if (change.aspect() != null && change.aspect().startsWith(FormeChangeVisual.TERA_PREFIX)) {
				tera.put(change.uuid(), change.teraType());
			}
			BattleShowtime.playInWorld(change.transformation(), entityAt(change.pnx()));
		}

		void retryPending() {
			for (Map.Entry<String, BattleInitializePacket.ActiveBattlePokemonDTO> entry : Map.copyOf(pending).entrySet()) {
				sendOut(entry.getKey(), entry.getValue());
			}
		}

		private void sendOut(String pnx, BattleInitializePacket.ActiveBattlePokemonDTO dto) {
			if (pnx.length() < 2 || entities.containsKey(pnx) || Minecraft.getInstance().level != level) {
				return;
			}
			String actor = pnx.substring(0, 2);
			Player trainer = trainer(actor);
			Player other = null;
			for (String id : trainers.keySet()) {
				if (!id.equals(actor)) {
					other = trainer(id);
				}
			}
			Vec3 at;
			Vec3 facing;
			if (trainer != null && other != null) {
				Vec3 toOpponent = BattleVisuals.horizontal(other.position().subtract(trainer.position()));
				facing = toOpponent.lengthSqr() < 1.0E-4 ? forward(trainer) : toOpponent.normalize();
				at = trainer.position().add(facing.scale(BattleVisuals.sendOutDistance(toOpponent.length())));
			} else if (trainer != null) {
				// The opponent plays elsewhere (another server, not in the Hub here) or is the admin's mirror.
				facing = forward(trainer);
				at = trainer.position().add(facing.scale(BattleVisuals.sendOutDistance(Double.MAX_VALUE)));
			} else if (other != null) {
				facing = forward(other).scale(-1);
				at = other.position().add(forward(other).scale(FACING_DISTANCE));
			} else {
				pending.put(pnx, dto);
				return;
			}
			pending.remove(pnx);
			PokemonEntity entity = BattleVisuals.sendOutEntity(level, dto, at, BattleVisuals.yawOf(facing), trainer, this::later);
			Vec3 beside = BattleVisuals.besideOnSlot(at, facing, pnx, slots, entity.getBbWidth());
			entity.setPos(beside.x, beside.y, beside.z);
			entities.put(pnx, entity);
			homes.put(pnx, beside);
			BattleShowtime.glow(entity, tera.get(dto.getUuid().toString()));
		}

		/** Recall beam, then removal; whether there was something to recall. */
		private boolean recall(String pnx) {
			pending.remove(pnx);
			PokemonEntity entity = entities.remove(pnx);
			if (entity == null) {
				return false;
			}
			if (entity.isRemoved() || Minecraft.getInstance().level != level) {
				return true;
			}
			BattleVisuals.recallEntity(level, entity, pnx.length() < 2 ? null : trainer(pnx.substring(0, 2)));
			leaving.add(entity);
			int scheduledFor = generation;
			BattleVisuals.schedule(BattleVisuals.recallSeconds(), () -> {
				if (leaving.remove(entity) && scheduledFor == generation) {
					level.removeEntity(entity.getId(), Entity.RemovalReason.DISCARDED);
				}
			});
			return true;
		}

		/** The battle is over for this client: recall beams, then the scene is gone. */
		void end() {
			pending.clear();
			Set.copyOf(entities.keySet()).forEach(this::recall);
			// Anything a recall could not reach in time is removed with the scene.
			int scheduledFor = generation;
			BattleVisuals.schedule(BattleVisuals.recallSeconds() + 0.5f, () -> {
				if (scheduledFor == generation) {
					discard();
				}
			});
		}

		/** Everything removed at once, no animation; timers of this scene do nothing any more. */
		void discard() {
			generation++;
			com.mystaria.showtime.api.ShowtimeHooks.endDistantBattle(this);
			Set<PokemonEntity> all = new HashSet<>(entities.values());
			all.addAll(leaving);
			entities.clear();
			leaving.clear();
			pending.clear();
			if (Minecraft.getInstance().level == level) {
				all.forEach(entity -> level.removeEntity(entity.getId(), Entity.RemovalReason.DISCARDED));
			}
		}

		private void later(float seconds, Runnable task) {
			int scheduledFor = generation;
			BattleVisuals.schedule(seconds, () -> {
				if (scheduledFor == generation && Minecraft.getInstance().level == level) {
					try {
						task.run();
					} catch (Exception ex) {
						LOG.warn("Battle field visual step failed", ex);
					}
				}
			});
		}

		private Player trainer(String actorId) {
			UUID uuid = trainers.get(actorId);
			// A player of another server stands here as their Hub avatar, if this client is in the Hub.
			return HubAvatars.playerOrAvatar(level, uuid);
		}

		private static Vec3 forward(Player player) {
			Vec3 look = BattleVisuals.horizontal(player.getLookAngle());
			return look.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : look.normalize();
		}
	}
}
