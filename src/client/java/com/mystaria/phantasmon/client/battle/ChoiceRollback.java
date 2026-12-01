package com.mystaria.phantasmon.client.battle;

import java.util.List;

/**
 * Cobblemon's {@code BattleActor.setActionResponses} checks a double battle's choices one Pokémon at a time and adds
 * each valid one to the actor's {@code responses} before checking the next. When a later one is refused it throws,
 * but the earlier ones stay: the next choice then piles up behind them, and the engine sends the first Pokémon's
 * move for the second one ("Can't move: Your Krookodile doesn't have a move 0", 2026-12-01). This puts the list back
 * as it was before the refused choice.
 */
public final class ChoiceRollback {

	private ChoiceRollback() {
	}

	/** Runs {@code choice}; if it throws, removes what it added to {@code responses}, then rethrows. */
	public static <T> void run(List<T> responses, Runnable choice) {
		int before = responses.size();
		try {
			choice.run();
		} catch (RuntimeException ex) {
			while (responses.size() > before) {
				responses.remove(responses.size() - 1);
			}
			throw ex;
		}
	}
}
