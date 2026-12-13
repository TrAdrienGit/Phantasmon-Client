package com.mystaria.phantasmon.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.cobblemon.mod.common.client.gui.battle.subscreen.BattleBackButton;
import com.mystaria.phantasmon.client.replay.ReplayPlayer;

import net.minecraft.client.gui.GuiGraphics;

/**
 * No Cobblemon back button during a replay (2026-12-13): on the spectator screen it ended Cobblemon's battle directly,
 * around the end packet Showtime listens to, and the battle's ambiance stayed in the world. The replay's own ✕ quits.
 * {@code render} is Minecraft's {@code Renderable.render} (remapped); {@code isHovered} is Cobblemon's own.
 */
@Mixin(BattleBackButton.class)
public abstract class BattleBackButtonReplayMixin {

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void phantasmon$hideInReplay(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (ReplayPlayer.playing()) {
			ci.cancel();
		}
	}

	@Inject(method = "isHovered", at = @At("HEAD"), cancellable = true, remap = false)
	private void phantasmon$noClickInReplay(double mouseX, double mouseY, CallbackInfoReturnable<Boolean> cir) {
		if (ReplayPlayer.playing()) {
			cir.setReturnValue(false);
		}
	}
}
