package com.mystaria.phantasmon.client.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class ChoiceRollbackTest {

	@Test
	void aRefusedSecondChoiceTakesBackTheFirstOne() {
		List<String> responses = new ArrayList<>();
		assertThrows(IllegalStateException.class, () -> ChoiceRollback.run(responses, () -> {
			responses.add("move Shadow Ball");
			throw new IllegalStateException("Invalid action choice for Krookodile");
		}));
		assertEquals(List.of(), responses);

		// The player chooses again: exactly two responses, one per Pokémon, in order.
		ChoiceRollback.run(responses, () -> {
			responses.add("move Shadow Ball");
			responses.add("move High Horsepower");
		});
		assertEquals(List.of("move Shadow Ball", "move High Horsepower"), responses);
	}

	@Test
	void keepsWhatWasThereBefore() {
		List<String> responses = new ArrayList<>(List.of("pass"));
		assertThrows(IllegalArgumentException.class, () -> ChoiceRollback.run(responses, () -> {
			responses.add("move Protect");
			throw new IllegalArgumentException();
		}));
		assertEquals(List.of("pass"), responses);
	}
}
