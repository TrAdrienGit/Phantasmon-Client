package com.mystaria.phantasmon.client.battle;

import java.nio.charset.StandardCharsets;
import java.util.List;

import com.google.gson.Gson;

/**
 * Illusion (Zoroark, Zorua) for the Pokémon's own trainer (2026-12-09). On the field everyone sees the disguise, as in
 * the games and in Cobblemon (its {@code IllusionEffect} disguises the world entity for every viewer). Cobblemon's
 * packets only give the disguise to the opponents and spectators, though: its owner's packets carry the real Pokémon,
 * which its battle UI needs. So the host tells the owner's client, right before the packet that sends it out, which
 * Pokémon it looks like; {@link BattleVisuals} builds the field entity from that until Cobblemon's
 * {@code BattleReplacePokemonPacket} ends the illusion. Which Pokémon is chosen is Showdown's own rule (its {@code [is]}
 * switch argument): the last Pokémon of the team, in its current order, that has not fainted and is not itself.
 *
 * @param pnx        battle position ({@code p1a}...)
 * @param uuid       the real Pokémon's uuid, as its owner's packets carry it
 * @param properties the disguise's species, form, gender and shiny flag ({@code PokemonProperties} string); null: no
 *                   illusion on this switch-in (clears an earlier one)
 * @param aspects    the disguise's aspects
 */
public record IllusionVisual(String pnx, String uuid, String properties, List<String> aspects) {

	/** Relayed to the guest inside a {@code BattlePacket}, next to the real Cobblemon packets. */
	public static final String PACKET_ID = "phantasmon:illusion";

	private static final Gson GSON = new Gson();

	public static IllusionVisual none(String pnx, String uuid) {
		return new IllusionVisual(pnx, uuid, null, List.of());
	}

	/** Whether this switch-in is disguised. */
	public boolean disguised() {
		return properties != null && !properties.isBlank();
	}

	public byte[] toBytes() {
		return GSON.toJson(this).getBytes(StandardCharsets.UTF_8);
	}

	public static IllusionVisual fromBytes(byte[] bytes) {
		IllusionVisual read = GSON.fromJson(new String(bytes, StandardCharsets.UTF_8), IllusionVisual.class);
		return read.aspects() == null ? new IllusionVisual(read.pnx(), read.uuid(), read.properties(), List.of()) : read;
	}
}
