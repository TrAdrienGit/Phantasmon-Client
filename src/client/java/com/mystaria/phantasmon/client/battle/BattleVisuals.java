package com.mystaria.phantasmon.client.battle;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.cobblemon.mod.common.CobblemonEntities;
import com.cobblemon.mod.common.CobblemonSounds;
import com.cobblemon.mod.common.api.net.NetworkPacket;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.net.messages.client.animation.PlayPosableAnimationPacket;
import com.cobblemon.mod.common.net.messages.client.battle.BattleEndPacket;
import com.cobblemon.mod.common.net.messages.client.battle.BattleFaintPacket;
import com.cobblemon.mod.common.net.messages.client.battle.BattleInitializePacket;
import com.cobblemon.mod.common.net.messages.client.battle.BattleSwitchPokemonPacket;
import com.cobblemon.mod.common.net.messages.client.battle.BattleReplacePokemonPacket;
import com.cobblemon.mod.common.net.messages.client.effect.SpawnSnowstormEntityParticlePacket;
import com.cobblemon.mod.common.pokemon.Pokemon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import com.mystaria.phantasmon.client.ghost.PhantasmonEntities;
import com.mystaria.showtime.api.BattleStage;
import com.mystaria.showtime.battle.BattleCameraDirector;
import com.mystaria.showtime.battle.BattleCinematic;
import com.mystaria.showtime.battle.BattleShowtime;

/**
 * Puts each side's active Pokémon in the world in front of its trainer during a Ghost battle, with Cobblemon's
 * own send-out and recall animations (2026-10-03): the trainer swings, the ball is thrown
 * ({@code POKE_BALL_THROW}), the send-out beam plays, then the cry and the shiny ring; on a switch or a KO the
 * Pokémon is recalled in a beam ({@code POKE_BALL_RECALL}) and the replacement comes out once the recall is
 * over — Cobblemon's own order for a trainer (see {@code SwitchInstruction}/{@code FaintInstruction}).
 *
 * <p>How: Cobblemon's send-out/recall visuals are drawn client-side by its own renderer from synched entity
 * data ({@code BEAM_MODE} 1 = sending out, 3 = recalling; {@code PHASING_TARGET_ID} = the trainer the ball
 * travels from/to; {@code SPAWN_DIRECTION}). On a server, {@code Pokemon.sendOutWithAnimation} sets those
 * and advances them on a timer; here the same values are set on our client-only entities, with Cobblemon's
 * exact durations ({@code SendOutPokemonHandler.THROW_DURATION}/{@code SEND_OUT_DURATION}). The cry and shiny
 * ring are the very packets the server would send, handed to Cobblemon's client handlers.
 *
 * <p>Purely cosmetic and local, driven by the battle packets this client receives: the host and the remote
 * player each build the same scene, with no extra network traffic.
 */
public final class BattleVisuals {
	private static final java.util.concurrent.atomic.AtomicInteger VISUAL_IDS = new java.util.concurrent.atomic.AtomicInteger(-5000000);

	private static final Logger LOG = LoggerFactory.getLogger(BattleVisuals.class);
	/** Cobblemon's {@code SendOutPokemonHandler} timings, in seconds. */
	private static final float THROW_DURATION = 0.5F;
	private static final float SEND_OUT_DURATION = 1.5F;
	private static final int BEAM_NONE = 0;
	private static final int BEAM_SEND_OUT = 1;
	private static final int BEAM_RECALL = 3;
	/** Distance from its trainer, along the line to the opponent (capped to a third of the gap). */
	private static final double SEND_OUT_DISTANCE = 3.0;
	/** When the opponent has no player entity in this world (debug AI), its Pokémon stands this far in front of us. */
	private static final double FACING_DISTANCE = 7.0;
	/**
	 * Doubles: how far each Pokémon of a side stands from the middle, across the line between the trainers, at
	 * least; a big one goes farther (its models overflow its hitbox: Mega Metagross touched its partner, 2026-11-27).
	 */
	private static final double SLOT_OFFSET = 2.0;
	private static final double SLOT_WIDTH_FACTOR = 0.9;
	private static final double SLOT_MARGIN = 1.0;

	private static final ScheduledExecutorService TIMER = Executors.newSingleThreadScheduledExecutor(runnable -> {
		Thread thread = new Thread(runnable, "phantasmon-battle-visuals");
		thread.setDaemon(true);
		return thread;
	});

	/** Showdown actor id ("p1", "p2") → trainer uuid, from the battle's initialization. */
	private static final Map<String, UUID> trainers = new HashMap<>();
	/** Active Pokémon per trainer in this battle: 1, or 2 in doubles (side by side). */
	private static int slots = 1;
	/** Slot ("p1a"...) → entity currently standing for it. */
	private static final Map<String, PokemonEntity> entities = new HashMap<>();
	/** Entities playing their recall beam, removed once it's over (or right away by {@link #clear}). */
	private static final Set<PokemonEntity> leaving = new HashSet<>();
	/**
	 * Real uuid → disguise of our own Pokémon under Illusion ({@link IllusionVisual}), told right before its send-out.
	 * Kept through {@link #clear} (told before the battle's initialization), dropped when the illusion ends.
	 */
	private static final Map<UUID, IllusionVisual> disguises = new HashMap<>();
	/** Cobblemon's {@code IllusionEffect.revert}: the cry comes this long after the model changes back. */
	private static final float REVEAL_CRY_DELAY = 1.0F;

	/** Bumped by {@link #clear}, so timers scheduled for a previous battle do nothing. */
	private static int generation;

	/** This scene, as Cobblemon Battle Showtime's camera films it. */
	private static final BattleStage STAGE = new BattleStage() {
		@Override
		public Entity pokemonAt(String pnx) {
			return entityAt(pnx);
		}

		@Override
		public Entity activePokemon(boolean local) {
			return activeEntity(local);
		}

		@Override
		public Vec3 trainerPosition(boolean local) {
			return BattleVisuals.trainerPosition(local);
		}

		@Override
		public List<Entity> activePokemons(boolean local) {
			return activeEntities(local);
		}
	};

	private BattleVisuals() {
	}

	/** Called on the client thread for every battle packet delivered to Cobblemon's UI. */
	public static void onPacket(NetworkPacket<?> packet) {
		try {
			if (packet instanceof BattleInitializePacket init) {
				boolean inProgress = joining;
				// A replay going back or ahead: the same battle set back, its camera keeps filming from where it is.
				boolean keepCamera = reloading && BattleCameraDirector.stage() == STAGE;
				reloading = false;
				clear(keepCamera);
				com.mystaria.phantasmon.client.compat.BattleExtrasCompat.phantasmonBattleStarted();
				UUID player = Minecraft.getInstance().player == null ? null : Minecraft.getInstance().player.getUUID();
				viewpoint = null;
				slots = slotsPerActor(init);
				for (var side : new BattleInitializePacket.BattleSideDTO[] { init.getSide1(), init.getSide2() }) {
					for (var actor : side.getActors()) {
						trainers.put(actor.getShowdownId(), actor.getUuid());
						if (actor.getUuid().equals(player) || viewpoint == null && side == init.getSide1()) {
							viewpoint = actor.getUuid();
						}
					}
				}
				// Right after the launch intro, the send-outs are staged for the camera: the opponent's first, then ours.
				boolean staged = !inProgress && stageSendOuts();
				if (!keepCamera) {
					BattleCameraDirector.start(STAGE);
					// Not one of its trainers: a spectator, filmed as the public sees the field (Showtime's Animation camera).
					BattleCameraDirector.setSpectating(player != null && !trainers.containsValue(player));
				}
				UUID self = viewpoint;
				for (var side : new BattleInitializePacket.BattleSideDTO[] { init.getSide1(), init.getSide2() }) {
					for (var actor : side.getActors()) {
						boolean local = actor.getUuid().equals(self);
						float delay = !staged ? 0f : local ? BattleCinematic.LOCAL_SEND_OUT_DELAY : BattleCinematic.OPPONENT_SEND_OUT_DELAY;
						char slot = 'a';
						for (var active : actor.getActivePokemon()) {
							if (active != null) {
								String pnx = actor.getShowdownId() + slot;
								if (inProgress) {
									sendOut(pnx, active, true);
								} else if (delay > 0f) {
									later(delay, () -> sendOut(pnx, active, false));
								} else {
									sendOut(pnx, active, false);
								}
							}
							slot++;
						}
					}
				}
			} else if (packet instanceof BattleReplacePokemonPacket replace) {
				// Illusion broken (Cobblemon's ReplaceInstruction): the real Pokémon takes the disguise's place.
				disguises.remove(replace.getRealPokemon().getUuid());
				reveal(replace.getPnx(), replace.getRealPokemon());
			} else if (quiet && packet instanceof BattleSwitchPokemonPacket switchPacket) {
				remove(switchPacket.getPnx());
				sendOut(switchPacket.getPnx(), switchPacket.getNewPokemon(), true);
			} else if (quiet && packet instanceof BattleFaintPacket faint) {
				remove(faint.getPnx());
			} else if (packet instanceof BattleSwitchPokemonPacket switchPacket) {
				boolean recalled = recall(switchPacket.getPnx());
				String pnx = switchPacket.getPnx();
				var incoming = switchPacket.getNewPokemon();
				if (recalled) {
					later(SEND_OUT_DURATION, () -> {
						sendOut(pnx, incoming, false);
						BattleCameraDirector.onFocus(pnx);
					});
				} else {
					sendOut(pnx, incoming, false);
					BattleCameraDirector.onFocus(pnx);
				}
			} else if (packet instanceof BattleFaintPacket faint) {
				BattleCameraDirector.onFocus(faint.getPnx());
				recall(faint.getPnx());
			} else if (packet instanceof BattleEndPacket) {
				BattleCameraDirector.stop();
				BattleShowtime.clear();
				new HashSet<>(entities.keySet()).forEach(BattleVisuals::recall);
				trainers.clear();
				disguises.clear();
			}
		} catch (Exception ex) {
			// Never let a cosmetic failure break the battle UI.
			LOG.warn("Ghost battle visuals failed for {}", packet.getId(), ex);
		}
	}

	/** Tells the cinematic where both sides' Pokémon will stand; true if it films their send-outs. */
	private static boolean stageSendOuts() {
		ClientLevel level = Minecraft.getInstance().level;
		Player self = Minecraft.getInstance().player;
		if (level == null || self == null) {
			return false;
		}
		Vec3 localSpot = null;
		Vec3 opponentSpot = null;
		for (Map.Entry<String, UUID> entry : trainers.entrySet()) {
			Placement placement = placement(level, self, entry.getKey());
			if (placement == null) {
				continue;
			}
			if (entry.getValue().equals(viewpoint)) {
				localSpot = placement.position();
			} else {
				opponentSpot = placement.position();
			}
		}
		return BattleCinematic.beginSendOuts(localSpot, opponentSpot);
	}

	/** The client-side entity standing at a battle position ({@code p1a}...), if any — for {@link ActionEffectPlayer}. */
	public static PokemonEntity entityAt(String pnx) {
		PokemonEntity entity = entities.get(pnx);
		return entity == null || entity.isRemoved() ? null : entity;
	}

	/** Whether Cobblemon Battle Showtime is filming this scene (a Ghost battle), not a Cobblemon battle of its own. */
	public static boolean filmed() {
		return BattleCameraDirector.stage() == STAGE;
	}

	/** Changes whenever the scene is cleared: lets delayed work notice it belongs to a finished battle. */
	public static int generation() {
		return generation;
	}

	/** The first active Pokémon of the local player's side ({@code local}) or of the opponent's, if any. */
	public static PokemonEntity activeEntity(boolean local) {
		String actor = actorId(local);
		if (actor == null) {
			return null;
		}
		for (Map.Entry<String, PokemonEntity> entry : entities.entrySet()) {
			if (entry.getKey().startsWith(actor) && !entry.getValue().isRemoved()) {
				return entry.getValue();
			}
		}
		return null;
	}

	/** Every active Pokémon of a side, in slot order (two in doubles): Showtime's camera frames them together. */
	public static List<Entity> activeEntities(boolean local) {
		String actor = actorId(local);
		List<Entity> active = new java.util.ArrayList<>();
		if (actor == null) {
			return active;
		}
		new java.util.TreeMap<>(entities).forEach((pnx, entity) -> {
			if (pnx.startsWith(actor) && !entity.isRemoved()) {
				active.add(entity);
			}
		});
		return active;
	}

	/** Where a side's trainer stands, if loaded (the field before any Pokémon is out). */
	public static Vec3 trainerPosition(boolean local) {
		ClientLevel level = Minecraft.getInstance().level;
		String actor = actorId(local);
		Player trainer = level == null || actor == null ? null : trainerEntity(level, actor);
		return trainer == null ? null : trainer.position();
	}

	private static String actorId(boolean local) {
		Player self = Minecraft.getInstance().player;
		if (self == null) {
			return null;
		}
		for (Map.Entry<String, UUID> entry : trainers.entrySet()) {
			if (entry.getValue().equals(viewpoint) == local) {
				return entry.getKey();
			}
		}
		return null;
	}

	/**
	 * The trainer whose side the camera films as "ours": this player in their own battle; a spectator, who fights in
	 * none, sees it from the host's side (2026-11-22: with no side of their own, the cinematic camera never started).
	 */
	private static UUID viewpoint;

	/** World left / connection lost: drop everything at once, no animation. */
	public static void clear() {
		reloading = false;
		clear(false);
	}

	private static void clear(boolean keepCamera) {
		generation++;
		viewpoint = null;
		joining = false;
		if (!keepCamera) {
			BattleCameraDirector.stop();
		}
		BattleShowtime.clear();
		ClientLevel level = Minecraft.getInstance().level;
		Set<PokemonEntity> all = new HashSet<>(entities.values());
		all.addAll(leaving);
		entities.clear();
		leaving.clear();
		trainers.clear();
		if (level != null) {
			all.forEach(entity -> level.removeEntity(entity.getId(), Entity.RemovalReason.DISCARDED));
		}
	}

	/**
	 * The next battle start is a battle already under way, joined by a spectator (2026-11-22): its Pokémon are out
	 * already, shown where they stand, not thrown out again.
	 */
	private static boolean joining;

	public static void joinInProgress() {
		joining = true;
	}

	/**
	 * The next battle start sets the same battle back to another moment (a replay going back or ahead, 2026-11-30):
	 * like {@link #joinInProgress()}, and Showtime's camera goes on from where it is instead of starting over from
	 * the player's eyes.
	 */
	private static boolean reloading;

	public static void reloadInPlace() {
		joining = true;
		reloading = true;
	}

	/**
	 * A replay catching up to a moment (going back, or a step ahead): switches and faints happen at once, with no throw,
	 * recall nor camera move. Client thread.
	 */
	private static boolean quiet;

	public static void setQuiet(boolean on) {
		quiet = on;
	}

	private static void remove(String pnx) {
		PokemonEntity entity = entities.remove(pnx);
		ClientLevel level = Minecraft.getInstance().level;
		if (entity != null && level != null) {
			level.removeEntity(entity.getId(), Entity.RemovalReason.DISCARDED);
		}
	}

	private static void sendOut(String pnx, BattleInitializePacket.ActiveBattlePokemonDTO dto, boolean instant) {
		ClientLevel level = Minecraft.getInstance().level;
		Player self = Minecraft.getInstance().player;
		if (level == null || self == null || pnx.length() < 2 || entities.containsKey(pnx)) {
			return;
		}
		Placement placement = placement(level, self, pnx.substring(0, 2));
		if (placement == null) {
			return;
		}
		PokemonEntity entity = sendOutEntity(level, dto, placement.position(), placement.yaw(), placement.trainer(), BattleVisuals::later,
				instant, disguises.get(dto.getUuid()));
		// Doubles: moved aside once its size is known, the bigger the farther.
		Vec3 facing = Vec3.directionFromRotation(0f, placement.yaw());
		Vec3 at = besideOnSlot(placement.position(), facing, pnx, slots, entity.getBbWidth());
		entity.setPos(at.x, at.y, at.z);
		entities.put(pnx, entity);
		BattleShowtime.onSentOut(entity, dto.getUuid());
	}

	/** Runs {@code task} on the client thread after {@code seconds}, unless the caller's scene was cleared meanwhile. */
	interface Later {
		void run(float seconds, Runnable task);
	}

	/**
	 * Adds a client-only battle entity for {@code dto} at {@code at}, facing {@code yaw}, with Cobblemon's send-out
	 * from {@code trainer} (ball throw, beam, then cry and shiny ring); no trainer: the beam alone. Also used by the
	 * battles seen from afar ({@link BattleFieldScenes}).
	 */
	static PokemonEntity sendOutEntity(ClientLevel level, BattleInitializePacket.ActiveBattlePokemonDTO dto, Vec3 at, float yaw,
			Player trainer, Later later) {
		return sendOutEntity(level, dto, at, yaw, trainer, later, false);
	}

	/** {@code instant}: already out (a battle joined under way), standing there with no throw, beam or cry. */
	static PokemonEntity sendOutEntity(ClientLevel level, BattleInitializePacket.ActiveBattlePokemonDTO dto, Vec3 at, float yaw,
			Player trainer, Later later, boolean instant) {
		return sendOutEntity(level, dto, at, yaw, trainer, later, instant, null);
	}

	/** {@code disguise}: our own Pokémon under Illusion, drawn as the Pokémon it looks like (null: as itself). */
	private static PokemonEntity sendOutEntity(ClientLevel level, BattleInitializePacket.ActiveBattlePokemonDTO dto, Vec3 at,
			float yaw, Player trainer, Later later, boolean instant, IllusionVisual disguise) {
		// Not PokemonProperties.create(): it initialises a default moveset through Cobblemon's moveset builders,
		// a server datapack registry that is empty on a client connected to a remote/LAN server (crashed the
		// guest's send-outs). apply() only sets the visual properties, like the Ghost entities do.
		Pokemon pokemon = new Pokemon();
		Set<String> aspects = dto.getAspects();
		if (disguise != null && disguise.disguised()) {
			com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse(disguise.properties()).apply(pokemon);
			Integer battleLevel = dto.getProperties().getLevel();
			if (battleLevel != null) {
				pokemon.setLevel(battleLevel);
			}
			aspects = new HashSet<>(disguise.aspects());
		} else {
			dto.getProperties().apply(pokemon);
		}
		// The shiny model is chosen from the Pokémon's shiny flag, not only from the aspect (sent-out
		// shinies were drawn normal).
		pokemon.setShiny(aspects.contains("shiny"));
		pokemon.setForcedAspects(new HashSet<>(aspects));
		pokemon.updateAspects();
		PokemonEntity entity = new PokemonEntity(level, pokemon, CobblemonEntities.POKEMON);
		entity.setId(VISUAL_IDS.getAndDecrement()); // client-only: far from the server's ids, which it could remove
		// The renderer reads the entity's synched ASPECTS, normally filled by Cobblemon's server delegate; a
		// client-only entity has none, so special forms rendered as the base model (TODO-12). Same as the Ghosts.
		entity.getEntityData().set(PokemonEntity.Companion.getASPECTS(), new HashSet<>(aspects));
		// The look's size (TODO-37), carried by an aspect; its filter and aura are read from the aspects when drawn.
		com.mystaria.phantasmon.client.pokemon.LookAuras.applyScale(entity, com.mystaria.phantasmon.client.pokemon.PokemonLook.fromAspects(aspects));
		// Same for the label's level (default 1).
		entity.getEntityData().set(PokemonEntity.Companion.getLABEL_LEVEL(), pokemon.getLevel());
		entity.setNoAi(true);
		entity.setInvulnerable(true);
		entity.setPos(at.x, at.y, at.z);
		entity.setYRot(yaw);
		entity.setYBodyRot(yaw);
		entity.setYHeadRot(yaw);
		// Its previous position too: else, until its first tick, it is drawn (and filmed) from the world's origin, and
		// Showtime's camera flew there and back when a replay set the battle back (2026-11-30).
		entity.setOldPosAndRot();
		entity.getEntityData().set(PokemonEntity.getSPAWN_DIRECTION(), yaw);

		if (instant) {
			entity.setBeamMode(BEAM_NONE);
			level.addEntity(entity);
			PhantasmonEntities.register(entity);
			return entity;
		}
		if (trainer != null) {
			trainer.swing(InteractionHand.MAIN_HAND);
			entity.setPhasingTargetId(trainer.getId());
			playSound(level, trainer.position(), CobblemonSounds.POKE_BALL_THROW);
		}
		entity.setBeamMode(BEAM_SEND_OUT);
		level.addEntity(entity);
		PhantasmonEntities.register(entity);

		boolean shiny = aspects.contains("shiny");
		later.run(THROW_DURATION, () -> entity.setPhasingTargetId(-1));
		later.run(SEND_OUT_DURATION, () -> {
			if (entity.getBeamMode() == BEAM_RECALL || entity.isRemoved()) {
				return; // a recall already took over, same rule as Cobblemon's send-out
			}
			entity.setPhasingTargetId(-1);
			entity.setBeamMode(BEAM_NONE);
			CobblemonPackets.dispatchLocally(new PlayPosableAnimationPacket(entity.getId(), Set.of("cry"), List.of()));
			if (shiny) {
				CobblemonPackets.dispatchLocally(new SpawnSnowstormEntityParticlePacket(
						ResourceLocation.fromNamespaceAndPath("cobblemon", "shiny_ring"), entity.getId(),
						List.of("shiny_particles", "middle"), null, List.of()));
			}
		});
		return entity;
	}

	/**
	 * Illusion broken: the Pokémon at {@code pnx} turns into {@code real} where it stands, then cries (and its shiny
	 * ring), as Cobblemon's {@code IllusionEffect.revert} does.
	 */
	private static void reveal(String pnx, BattleInitializePacket.ActiveBattlePokemonDTO real) {
		PokemonEntity old = entities.get(pnx);
		if (old == null || old.isRemoved()) {
			return; // not out yet: its send-out will draw it as itself
		}
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			return;
		}
		float yaw = old.getYRot();
		PokemonEntity entity = sendOutEntity(level, real, old.position(), yaw, null, BattleVisuals::later, true);
		entities.put(pnx, entity);
		level.removeEntity(old.getId(), Entity.RemovalReason.DISCARDED);
		BattleShowtime.onSentOut(entity, real.getUuid());
		if (quiet) {
			return;
		}
		boolean shiny = real.getAspects().contains("shiny");
		later(REVEAL_CRY_DELAY, () -> {
			if (entity.isRemoved()) {
				return;
			}
			CobblemonPackets.dispatchLocally(new PlayPosableAnimationPacket(entity.getId(), Set.of("cry"), List.of()));
			if (shiny) {
				CobblemonPackets.dispatchLocally(new SpawnSnowstormEntityParticlePacket(
						ResourceLocation.fromNamespaceAndPath("cobblemon", "shiny_ring"), entity.getId(),
						List.of("shiny_particles", "middle"), null, List.of()));
			}
		});
	}

	/** Our own Pokémon's disguise under Illusion, told by the host right before the packet that sends it out. */
	public static void illusion(IllusionVisual visual) {
		try {
			UUID uuid = UUID.fromString(visual.uuid());
			if (visual.disguised()) {
				disguises.put(uuid, visual);
			} else {
				disguises.remove(uuid);
			}
		} catch (RuntimeException ex) {
			LOG.warn("Ignored a malformed Illusion visual", ex);
		}
	}

	/** Starts Cobblemon's recall beam toward {@code trainer} (null: in place); the caller removes the entity after {@link #recallSeconds}. */
	static void recallEntity(ClientLevel level, PokemonEntity entity, Player trainer) {
		playSound(level, entity.position(), CobblemonSounds.POKE_BALL_RECALL);
		entity.setPhasingTargetId(trainer != null ? trainer.getId() : -1);
		entity.setBeamMode(BEAM_RECALL);
		entity.noPhysics = true;
		entity.setNoGravity(true);
	}

	/** How long a recall beam lasts, which is also the wait before the replacement comes out. */
	static float recallSeconds() {
		return SEND_OUT_DURATION;
	}

	/** Cobblemon's distance from trainer to Pokémon, along the line to the opponent (capped to a third of the gap). */
	static double sendOutDistance(double gap) {
		return Math.min(SEND_OUT_DISTANCE, gap / 3.0);
	}

	/** Shared timer for the battles seen from afar: {@code task} on the client thread after {@code seconds}. */
	static void schedule(float seconds, Runnable task) {
		TIMER.schedule(() -> Minecraft.getInstance().execute(task), (long) (seconds * 1000), TimeUnit.MILLISECONDS);
	}

	// ---- Mega Evolution / Primal Reversion / Z-Move / Terastallization ----

	/** A battle gimmick announced (here, or relayed by the host): played as a set piece ({@link BattleShowtime}). */
	public static void transform(FormeChangeVisual change) {
		BattleShowtime.play(change.transformation());
	}

	/** Recall beam back to the trainer, then removal. Returns whether there was something to recall. */
	private static boolean recall(String pnx) {
		PokemonEntity entity = entities.remove(pnx);
		ClientLevel level = Minecraft.getInstance().level;
		if (entity == null || level == null) {
			return false;
		}
		recallEntity(level, entity, trainerEntity(level, pnx.substring(0, 2)));
		leaving.add(entity);
		later(SEND_OUT_DURATION, () -> {
			if (leaving.remove(entity)) {
				level.removeEntity(entity.getId(), Entity.RemovalReason.DISCARDED);
			}
		});
		return true;
	}

	/** Runs {@code task} on the client thread after {@code seconds} (shorter in a faster replay), unless the scene was cleared meanwhile. */
	private static void later(float seconds, Runnable task) {
		seconds /= com.mystaria.phantasmon.client.replay.ReplayPlayer.speed();
		int scheduledFor = generation;
		TIMER.schedule(() -> Minecraft.getInstance().execute(() -> {
			if (scheduledFor == generation) {
				try {
					task.run();
				} catch (Exception ex) {
					LOG.warn("Ghost battle visual step failed", ex);
				}
			}
		}), (long) (seconds * 1000), TimeUnit.MILLISECONDS);
	}

	private static void playSound(ClientLevel level, Vec3 position, SoundEvent sound) {
		level.playLocalSound(position.x, position.y, position.z, sound, SoundSource.NEUTRAL, 0.6F, 1F, false);
	}

	private record Placement(Vec3 position, float yaw, Player trainer) {
	}

	/** Active Pokémon per trainer in this battle (1 in singles, 2 in doubles). */
	static int slotsPerActor(BattleInitializePacket init) {
		try {
			return Math.max(1, init.getBattleFormat().getBattleType().getSlotsPerActor());
		} catch (RuntimeException ex) {
			return 1;
		}
	}

	/** Active Pokémon per trainer in the battle shown here (1 in singles, 2 in doubles): for Showtime's framing. */
	public static int slots() {
		return slots;
	}

	/**
	 * Where the Pokémon of slot {@code pnx} ("p1a", "p1b"...) stands when its trainer has {@code slots} of them out:
	 * {@code center} moved across the line to the opponent ({@code facing}), slot a on its trainer's left, as in
	 * Showdown, farther the wider the Pokémon ({@code width}, its hitbox). One slot: {@code center}.
	 */
	static Vec3 besideOnSlot(Vec3 center, Vec3 facing, String pnx, int slots, double width) {
		if (slots <= 1 || pnx.length() < 3) {
			return center;
		}
		int index = Math.max(0, Math.min(slots - 1, pnx.charAt(2) - 'a'));
		Vec3 flat = horizontal(facing);
		if (flat.lengthSqr() < 1.0E-4) {
			return center;
		}
		flat = flat.normalize();
		// Minecraft: facing south (+z), the left hand points east (+x).
		Vec3 left = new Vec3(flat.z, 0, -flat.x);
		double step = Math.max(SLOT_OFFSET, width * SLOT_WIDTH_FACTOR + SLOT_MARGIN) * 2;
		double offset = ((slots - 1) / 2.0 - index) * step;
		return center.add(left.scale(offset));
	}

	/** In front of the trainer, toward the opponent's trainer; falls back to the local player's facing. */
	private static Placement placement(ClientLevel level, Player self, String actorId) {
		Player trainer = trainerEntity(level, actorId);
		Player opponent = null;
		for (Map.Entry<String, UUID> entry : trainers.entrySet()) {
			if (!entry.getKey().equals(actorId)) {
				opponent = trainerEntity(level, entry.getKey());
			}
		}
		if (trainer != null && opponent != null) {
			Vec3 from = trainer.position();
			Vec3 toOpponent = horizontal(opponent.position().subtract(from));
			double distance = sendOutDistance(toOpponent.length());
			Vec3 direction = toOpponent.lengthSqr() < 1.0E-4 ? horizontal(trainer.getLookAngle()) : toOpponent.normalize();
			return new Placement(from.add(direction.scale(distance)), yawOf(direction), trainer);
		}
		Vec3 look = horizontal(self.getLookAngle());
		Vec3 forward = look.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : look.normalize();
		if (trainer != null) {
			return new Placement(trainer.position().add(forward.scale(SEND_OUT_DISTANCE)), yawOf(forward), trainer);
		}
		// No trainer entity for this side (debug AI): stand in front of the local player, facing them.
		return new Placement(self.position().add(forward.scale(FACING_DISTANCE)), yawOf(forward.scale(-1)), null);
	}

	private static Player trainerEntity(ClientLevel level, String actorId) {
		UUID uuid = trainers.get(actorId);
		// A partner met in the Global Hub plays on another server: their avatar stands in for them.
		return uuid == null ? null : com.mystaria.phantasmon.client.hub.HubAvatars.playerOrAvatar(level, uuid);
	}

	static Vec3 horizontal(Vec3 vector) {
		return new Vec3(vector.x, 0, vector.z);
	}

	/** Minecraft yaw facing {@code direction}. */
	static float yawOf(Vec3 direction) {
		return (float) (Math.toDegrees(Math.atan2(-direction.x, direction.z)));
	}
}
