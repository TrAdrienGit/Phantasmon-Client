package com.mystaria.phantasmon.client.replay;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

/** The replay file reads back exactly what was recorded, and a file cut short still plays up to its cut. */
class ReplayFileTest {

	@Test
	void readsBackEveryFrame() throws IOException {
		ReplayFile.Writer writer = new ReplayFile.Writer("{\"version\":1}");
		writer.turn(0, 1);
		writer.checkpoint(0, "cobblemon:battle_initialize", new byte[] { 1, 2, 3 });
		writer.packet(40, "cobblemon:battle_message", new byte[] { 4, 5 });
		writer.packet(90, "phantasmon:action_effect", new byte[0]);
		writer.turn(1200, 2);
		byte[] file = writer.finish(1500);

		ReplayFile.Contents contents = ReplayFile.read(file);
		assertEquals(ReplayFile.VERSION, contents.version());
		assertEquals("{\"version\":1}", contents.header());
		List<ReplayFile.Frame> frames = contents.frames();
		assertEquals(List.of(ReplayFile.TURN, ReplayFile.CHECKPOINT, ReplayFile.PACKET, ReplayFile.PACKET, ReplayFile.TURN,
				ReplayFile.END), frames.stream().map(ReplayFile.Frame::kind).toList());
		assertEquals(1, frames.get(0).turn());
		assertEquals("cobblemon:battle_initialize", frames.get(1).id());
		assertArrayEquals(new byte[] { 1, 2, 3 }, frames.get(1).payload());
		assertEquals(40, frames.get(2).t());
		assertArrayEquals(new byte[] { 4, 5 }, frames.get(2).payload());
		assertEquals(2, frames.get(4).turn());
		assertEquals(1500, frames.get(5).t());
	}

	@Test
	void aFileCutShortPlaysUpToItsCut() throws IOException {
		ReplayFile.Writer writer = new ReplayFile.Writer("{}");
		writer.turn(0, 1);
		writer.packet(10, "cobblemon:battle_message", new byte[] { 9 });
		byte[] whole = writer.finish(20);
		// The same frames without the END frame: what a crash in the middle of a battle leaves.
		java.io.ByteArrayOutputStream raw = new java.io.ByteArrayOutputStream();
		try (var in = new java.util.zip.GZIPInputStream(new java.io.ByteArrayInputStream(whole))) {
			byte[] all = in.readAllBytes();
			java.io.ByteArrayOutputStream cut = new java.io.ByteArrayOutputStream();
			try (var out = new java.util.zip.GZIPOutputStream(cut)) {
				out.write(Arrays.copyOf(all, all.length - 5));
			}
			raw.write(cut.toByteArray());
		}
		List<ReplayFile.Frame> frames = ReplayFile.read(raw.toByteArray()).frames();
		assertEquals(2, frames.size());
		assertEquals(ReplayFile.PACKET, frames.get(1).kind());
	}

	@Test
	void refusesWhatIsNoReplay() throws IOException {
		java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
		try (var out = new java.util.zip.GZIPOutputStream(bytes)) {
			out.write("hello".getBytes());
		}
		assertThrows(IOException.class, () -> ReplayFile.read(bytes.toByteArray()));
	}
}
