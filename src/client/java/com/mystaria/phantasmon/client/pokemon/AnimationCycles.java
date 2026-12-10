package com.mystaria.phantasmon.client.pokemon;

/**
 * A one-off ("stateful") model animation plays its Blockbench animation once (2026-12-09). Some resource packs mark
 * such an animation as looping (CCC's Kyurem: its {@code cry}, played for its special and status moves): Cobblemon then
 * never ends it, the model keeps replaying it, and every special move stacks one more on top. See
 * {@code BedrockActiveAnimationLoopMixin}.
 */
public final class AnimationCycles {

	private AnimationCycles() {
	}

	/** Whether a one-off animation started {@code elapsed} seconds ago is over after its single cycle. */
	public static boolean oneCycleOver(boolean loops, double length, float elapsed) {
		return loops && length > 0 && elapsed > length;
	}
}
