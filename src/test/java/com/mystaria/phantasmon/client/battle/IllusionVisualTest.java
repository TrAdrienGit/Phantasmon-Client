package com.mystaria.phantasmon.client.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class IllusionVisualTest {

	@Test
	void roundTripsThroughTheRelay() {
		IllusionVisual visual = new IllusionVisual("p1a", "0f8fad5b-d9cb-469f-a165-70867728950e",
				"species=cobblemon:lucario gender=male shiny=true", List.of("shiny", "male"));
		IllusionVisual read = IllusionVisual.fromBytes(visual.toBytes());
		assertEquals(visual, read);
		assertTrue(read.disguised());
	}

	@Test
	void noneClearsTheDisguise() {
		IllusionVisual read = IllusionVisual.fromBytes(IllusionVisual.none("p2a", "0f8fad5b-d9cb-469f-a165-70867728950e").toBytes());
		assertFalse(read.disguised());
		assertEquals(List.of(), read.aspects());
	}

	@Test
	void guestAcceptsIt() {
		assertTrue(RelayedPacketPolicy.guestAccepts(IllusionVisual.PACKET_ID));
	}
}
