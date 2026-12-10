package com.mystaria.phantasmon.client.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.cobblemon.mod.common.client.render.models.blockbench.PosableModel;
import com.cobblemon.mod.common.client.render.models.blockbench.PosableState;
import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.BedrockActiveAnimation;
import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.BedrockAnimation;
import com.cobblemon.mod.common.client.render.models.blockbench.repository.RenderContext;
import com.mystaria.phantasmon.client.pokemon.AnimationCycles;

import kotlin.Unit;
import kotlin.jvm.functions.Function2;

/**
 * Ends a one-off model animation after one cycle even when its pack marks it as looping (2026-12-09,
 * {@link AnimationCycles}): Kyurem, whose special and status moves play its looping {@code cry}, kept replaying it
 * for the rest of the battle. A one-off animation that loops is never wanted; poses use another class.
 */
@Mixin(value = BedrockActiveAnimation.class, remap = false)
public abstract class BedrockActiveAnimationLoopMixin {

	@Shadow
	@Final
	private BedrockAnimation animation;

	@Shadow
	private float startedSeconds;

	@Shadow
	private Function2<RenderContext, PosableState, Unit> afterAction;

	@Inject(method = "run", at = @At("HEAD"), cancellable = true)
	private void phantasmon$playOnce(RenderContext context, PosableModel model, PosableState state, float limbSwing,
			float limbSwingAmount, float ageInTicks, float headYaw, float headPitch, float intensity,
			CallbackInfoReturnable<Boolean> cir) {
		if (startedSeconds >= 0 && AnimationCycles.oneCycleOver(animation.getShouldLoop(), animation.getAnimationLength(),
				state.getAnimationSeconds() - startedSeconds)) {
			afterAction.invoke(context, state);
			cir.setReturnValue(false);
		}
	}
}
