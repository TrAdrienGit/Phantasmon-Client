package com.mystaria.phantasmon.client.network;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommunityBackendTest {

	@TempDir
	Path dir;

	@Test
	void offeredOnAcademyHoweverTheAddressIsTyped() {
		Path file = firstLaunch();

		assertTrue(CommunityBackend.shouldOffer("play.cobblemon.academy", file));
		assertTrue(CommunityBackend.shouldOffer(" Play.Cobblemon.Academy.:25565 ", file));
	}

	@Test
	void notOfferedElsewhere() {
		Path file = firstLaunch();

		assertFalse(CommunityBackend.shouldOffer(null, file));
		assertFalse(CommunityBackend.shouldOffer("play.example.org", file));
		assertFalse(CommunityBackend.shouldOffer("play.cobblemon.academy.example.org", file));
		assertFalse(CommunityBackend.shouldOffer("play.cobblemon.academy:25570", file));
	}

	@Test
	void anAddressAlreadyEnteredIsKept() throws IOException {
		assertFalse(CommunityBackend.shouldOffer(CommunityBackend.SERVER, write("{\"backend_url\": \"https://phantasmon.example.org\"}")));
		assertFalse(CommunityBackend.shouldOffer(CommunityBackend.SERVER, write("{\"backend_url\": \"phantasmon.example\"}")));
	}

	@Test
	void refusalIsRememberedAndSetsNoBackend() {
		Path file = firstLaunch();

		assertTrue(BackendUrlFile.saveOfferAnswered(file));

		assertFalse(CommunityBackend.shouldOffer(CommunityBackend.SERVER, file));
		assertNull(BackendUrlFile.load(file));
	}

	@Test
	void acceptedAddressIsUsedAtTheNextLaunchAndNeverAskedAgain() {
		Path file = firstLaunch();

		assertTrue(BackendUrlFile.save(file, CommunityBackend.URL));
		assertTrue(BackendUrlFile.saveOfferAnswered(file));

		assertEquals(CommunityBackend.URL, BackendUrlFile.load(file));
		assertEquals(CommunityBackend.URL, BackendUrlFile.parse(CommunityBackend.URL.toString()));
		assertTrue(BackendUrlFile.offerAnswered(file));
	}

	private Path firstLaunch() {
		Path file = dir.resolve("phantasmon.json");
		assertNull(BackendUrlFile.load(file));
		return file;
	}

	private Path write(String content) throws IOException {
		Path file = dir.resolve("phantasmon.json");
		Files.writeString(file, content);
		return file;
	}
}
