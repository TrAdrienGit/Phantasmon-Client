package com.mystaria.phantasmon.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.battles.interpreter.instructions.InitializeInstruction;
import com.cobblemon.mod.common.battles.interpreter.instructions.SwitchInstruction;
import com.mystaria.phantasmon.client.battle.GhostBattleActor;

/**
 * Illusion on a lead (2026-12-09). Cobblemon's {@code InitializeInstruction} only places the starting Pokémon, and
 * their Illusion disguise (Showdown's {@code [is]} switch argument), for Pokémon that have a world entity; a Ghost
 * battle's Pokémon have none, so {@code GhostBattleActor} placed them without their disguise and a leading Zoroark
 * showed up as itself. This does the same placement first, with the disguise, for Ghost battles only.
 */
@Mixin(value = InitializeInstruction.class, remap = false)
public abstract class InitializeInstructionIllusionMixin {

	@Inject(method = "invoke", at = @At("HEAD"))
	private void phantasmon$placeGhostLeads(PokemonBattle battle, CallbackInfo ci) {
		boolean ghost = false;
		for (var actor : battle.getActors()) {
			ghost |= actor instanceof GhostBattleActor;
		}
		if (!ghost) {
			return;
		}
		InitializeInstruction self = (InitializeInstruction) (Object) this;
		for (var instruction : self.getInstructionSet().getSubsequentInstructions(self)) {
			if (!(instruction instanceof SwitchInstruction switchInstruction)) {
				continue;
			}
			var message = switchInstruction.getPublicMessage();
			var slot = message.actorAndActivePokemon(0, battle);
			var pokemon = message.battlePokemon(0, battle);
			if (slot == null || pokemon == null || pokemon.getEntity() != null) {
				continue;
			}
			slot.getSecond().setBattlePokemon(pokemon);
			slot.getSecond().setIllusion(message.battlePokemonFromOptional(battle, "is"));
		}
	}
}
