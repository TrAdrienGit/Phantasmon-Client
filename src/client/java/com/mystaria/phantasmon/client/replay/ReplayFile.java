package com.mystaria.phantasmon.client.replay;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * A battle replay's file, {@code .phr} (specifications/replays-cahier-des-charges.md §3): gzip of a header then frames.
 *
 * <pre>
 * "PHR" version(byte)  headerLength(int) header(UTF-8 JSON)
 * frame*: kind(byte) t(int, ms since the recording began) then
 *   PACKET     id(UTF) length(int) payload    one packet of the spectator stream (Cobblemon codec, or Phantasmon's
 *                                             action effect / forme change), as a spectator gets it
 *   TURN       turn(int)                      a new turn starts here
 *   CHECKPOINT id(UTF) length(int) payload    the whole battle as it stands, seen by a spectator
 *                                             (BattleInitializePacket): where playback starts again to go back
 *   END                                       the recording is over
 * </pre>
 *
 * The backend never reads it. Pure Java, no Minecraft class: written on the battle thread, read by the player.
 */
public final class ReplayFile {

	public static final int VERSION = 1;
	static final byte[] MAGIC = "PHR".getBytes(StandardCharsets.US_ASCII);

	public static final byte PACKET = 1;
	public static final byte TURN = 2;
	public static final byte CHECKPOINT = 3;
	public static final byte END = 4;

	/** One frame; {@code id}/{@code payload} for packets and checkpoints, {@code turn} for turns. */
	public record Frame(byte kind, int t, String id, byte[] payload, int turn) {
	}

	/** A whole file once read. */
	public record Contents(int version, String header, List<Frame> frames) {
	}

	private ReplayFile() {
	}

	/** Writes a file frame by frame, compressed as it goes. Not thread-safe: its owner keeps it to one thread at a time. */
	public static final class Writer {
		private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		private final DataOutputStream out;
		private long rawSize;
		private boolean closed;

		public Writer(String headerJson) throws IOException {
			out = new DataOutputStream(new GZIPOutputStream(bytes));
			out.write(MAGIC);
			out.writeByte(VERSION);
			byte[] header = headerJson.getBytes(StandardCharsets.UTF_8);
			out.writeInt(header.length);
			out.write(header);
			rawSize = MAGIC.length + 5L + header.length;
		}

		public void packet(int t, String id, byte[] payload) throws IOException {
			withPayload(PACKET, t, id, payload);
		}

		public void checkpoint(int t, String id, byte[] payload) throws IOException {
			withPayload(CHECKPOINT, t, id, payload);
		}

		public void turn(int t, int turn) throws IOException {
			out.writeByte(TURN);
			out.writeInt(t);
			out.writeInt(turn);
			rawSize += 9;
		}

		private void withPayload(byte kind, int t, String id, byte[] payload) throws IOException {
			out.writeByte(kind);
			out.writeInt(t);
			out.writeUTF(id);
			out.writeInt(payload.length);
			out.write(payload);
			rawSize += 11L + id.length() + payload.length;
		}

		/** Bytes written so far, before compression. */
		public long rawSize() {
			return rawSize;
		}

		/** Ends the file ({@code END} frame) and gives it, compressed. */
		public byte[] finish(int t) throws IOException {
			if (!closed) {
				out.writeByte(END);
				out.writeInt(t);
				out.close();
				closed = true;
			}
			return bytes.toByteArray();
		}
	}

	public static Contents read(byte[] file) throws IOException {
		try (DataInputStream in = new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(file)))) {
			byte[] magic = in.readNBytes(MAGIC.length);
			if (!java.util.Arrays.equals(magic, MAGIC)) {
				throw new IOException("Not a replay file");
			}
			int version = in.readUnsignedByte();
			if (version > VERSION) {
				throw new IOException("Replay file version " + version + " is newer than this mod's " + VERSION);
			}
			String header = new String(in.readNBytes(in.readInt()), StandardCharsets.UTF_8);
			List<Frame> frames = new ArrayList<>();
			while (true) {
				int kind;
				try {
					kind = in.readUnsignedByte();
				} catch (EOFException end) {
					break; // a file cut short (crash) still plays up to there
				}
				int t = in.readInt();
				switch (kind) {
					case PACKET, CHECKPOINT -> {
						String id = in.readUTF();
						byte[] payload = in.readNBytes(in.readInt());
						frames.add(new Frame((byte) kind, t, id, payload, 0));
					}
					case TURN -> frames.add(new Frame(TURN, t, null, null, in.readInt()));
					case END -> {
						frames.add(new Frame(END, t, null, null, 0));
						return new Contents(version, header, frames);
					}
					default -> throw new IOException("Unknown replay frame " + kind);
				}
			}
			return new Contents(version, header, frames);
		}
	}
}
