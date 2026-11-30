package com.mystaria.phantasmon.client.replay;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A flat ground for a replay, on this client only (2026-11-30): wherever the player starts one, the trainers and the
 * Pokémon stand on level ground with nothing in the way. Around the field, every block above the player's feet becomes
 * air and the layer under them a floor; everything is put back as it was when the replay ends.
 *
 * <p>Blocks with a block entity (barrels, chests, signs, banners...) go too, their data kept to be put back with them.
 * Only the block the player stands on stays when they stand on part of one (a slab), or they would sink. Client thread.
 */
final class ReplayGround {

	/** Tell the renderer, but no neighbour shape updates: real blocks around are left as the server made them. */
	private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	/** Around the field's middle: the trainers stand 7.5 blocks to each side, the camera turns around them. */
	private static final int RADIUS = 20;
	/** Cleared above the feet: room for the trainers, the Pokémon and the camera. */
	private static final int HEIGHT = 20;

	private final ClientLevel level;
	/** Position → the block that stood there. */
	private final Map<Long, BlockState> replaced = new HashMap<>();
	/** Position → the block put there (a block the server changed since is not put back). */
	private final Map<Long, BlockState> placed = new HashMap<>();
	/** Position → the data of the block entity that stood there. */
	private final Map<Long, net.minecraft.nbt.CompoundTag> entities = new HashMap<>();

	private ReplayGround(ClientLevel level) {
		this.level = level;
	}

	/** Levels the ground around {@code center}, at the height of the player's feet. */
	static ReplayGround flatten(ClientLevel level, Vec3 center, Vec3 playerFeet) {
		ReplayGround ground = new ReplayGround(level);
		int feet = (int) Math.floor(playerFeet.y + 0.01);
		BlockState floor = floorBlock(level, BlockPos.containing(playerFeet.x, feet - 1, playerFeet.z));
		int cx = (int) Math.floor(center.x);
		int cz = (int) Math.floor(center.z);
		int px = (int) Math.floor(playerFeet.x);
		int pz = (int) Math.floor(playerFeet.z);
		// On a slab or a path block: that block holds the player up.
		boolean onPartBlock = playerFeet.y - feet > 0.01;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = cx - RADIUS; x <= cx + RADIUS; x++) {
			for (int z = cz - RADIUS; z <= cz + RADIUS; z++) {
				int dx = x - cx;
				int dz = z - cz;
				if (dx * dx + dz * dz > RADIUS * RADIUS) {
					continue; // a round arena, not a square cut into the landscape
				}
				pos.set(x, feet - 1, z);
				BlockState under = level.getBlockState(pos);
				if (!under.isCollisionShapeFullBlock(level, pos)) {
					ground.put(pos, floor);
				}
				for (int y = feet; y < feet + HEIGHT; y++) {
					if (onPartBlock && y == feet && x == px && z == pz) {
						continue;
					}
					pos.set(x, y, z);
					if (!level.getBlockState(pos).isAir()) {
						ground.put(pos, Blocks.AIR.defaultBlockState());
					}
				}
			}
		}
		return ground;
	}

	/** The block under the player's feet when it makes a floor, else grass. */
	private static BlockState floorBlock(ClientLevel level, BlockPos under) {
		BlockState state = level.getBlockState(under);
		return state.isCollisionShapeFullBlock(level, under) && !state.hasBlockEntity() ? state : Blocks.GRASS_BLOCK.defaultBlockState();
	}

	private void put(BlockPos pos, BlockState state) {
		if (!level.isLoaded(pos)) {
			return;
		}
		long key = pos.asLong();
		var blockEntity = level.getBlockEntity(pos);
		if (blockEntity != null && !entities.containsKey(key)) {
			entities.put(key, blockEntity.saveWithFullMetadata(level.registryAccess()));
		}
		replaced.putIfAbsent(key, level.getBlockState(pos));
		placed.put(key, state);
		level.setBlock(pos, state, FLAGS);
	}

	/** Everything back as it was, but what the server changed meanwhile. */
	void restore() {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (Map.Entry<Long, BlockState> entry : replaced.entrySet()) {
			pos.set(entry.getKey());
			if (level.isLoaded(pos) && level.getBlockState(pos) == placed.get(entry.getKey())) {
				level.setBlock(pos, entry.getValue(), FLAGS);
				net.minecraft.nbt.CompoundTag data = entities.get(entry.getKey());
				var blockEntity = data == null ? null : level.getBlockEntity(pos);
				if (blockEntity != null) {
					try {
						blockEntity.loadWithComponents(data, level.registryAccess());
					} catch (RuntimeException ex) {
						// Its look comes back when the chunk is sent again.
					}
				}
			}
		}
		replaced.clear();
		placed.clear();
		entities.clear();
	}
}
