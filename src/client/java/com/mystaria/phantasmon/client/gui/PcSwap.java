package com.mystaria.phantasmon.client.gui;

import java.util.HashSet;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

import com.cobblemon.mod.common.client.CobblemonClient;
import com.cobblemon.mod.common.client.gui.pc.PCGUI;
import com.cobblemon.mod.common.client.gui.pc.PCGUIConfiguration;
import com.cobblemon.mod.common.client.storage.ClientPC;
import com.cobblemon.mod.common.net.messages.server.storage.pc.UnlinkPlayerFromPCPacket;

import com.mystaria.phantasmon.client.auth.AuthSession;
import com.mystaria.phantasmon.client.pokemon.PokemonClient;

/**
 * The swap between Cobblemon's PC and the Phantasmon PC (2026-12-06): a PC block (or Cobblemon's /pc) opens Cobblemon's
 * PC as always, with a button at its top right that turns it into the Phantasmon PC; the Phantasmon PC opened that way
 * has a button back. The server's link to the PC stays while the player is in the Phantasmon PC (Cobblemon's own GUI
 * is only replaced, not closed), and closing the Phantasmon PC unlinks it as Cobblemon's PC would.
 */
public final class PcSwap {

	private static final int SIZE = 18;

	private static PokemonClient pokemonClient;
	private static AuthSession session;

	private PcSwap() {
	}

	/** Cobblemon's PC this Phantasmon PC came from: its button goes back to it, closing it unlinks the server's PC. */
	public record Link(ClientPC pc) {

		/** Back to Cobblemon's PC, on the box last viewed there. */
		public void back() {
			Minecraft.getInstance().setScreen(new PCGUI(pc, CobblemonClient.INSTANCE.getStorage().getParty(),
					new PCGUIConfiguration(), CobblemonClient.INSTANCE.getLastPcBoxViewed(), new HashSet<>()));
		}

		/** The Phantasmon PC is closed: the server lets go of the PC, as when Cobblemon's PC closes. */
		public void unlink() {
			new UnlinkPlayerFromPCPacket().sendToServer();
		}
	}

	public static void register(PokemonClient pokemons, AuthSession auth) {
		pokemonClient = pokemons;
		session = auth;
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			// Only Cobblemon's own PC (a PC block, /pc), not the PC screens other features open to pick a Pokémon.
			if (!(screen instanceof PCGUI gui) || gui.getConfiguration().getSelectOverride() != null
					|| !gui.getConfiguration().getShowParty()
					|| !com.mystaria.phantasmon.client.network.BackendGate.open() || !session.isAuthenticated()) {
				return;
			}
			int x = (width + PCGUI.BASE_WIDTH) / 2 - SIZE;
			int y = (height - PCGUI.BASE_HEIGHT) / 2 - SIZE - 3;
			Screens.getButtons(screen).add(new SwapButton(x, y, gui));
		});
	}

	/**
	 * The ⇄ button, the same on both PCs: an 18 × 18 grid of {@code px}-sized pixels at (x, y) — 1 on Cobblemon's PC,
	 * 2 on the Phantasmon PC's canvas, outside its frame at the top right.
	 */
	public static void drawIcon(GuiGraphics g, int x, int y, int px, boolean hot) {
		int s = SIZE * px;
		g.fill(x, y, x + s, y + s, 0xFF161616);
		g.fillGradient(x + px, y + px, x + s - px, y + s - px, hot ? 0xFF8D8D8D : 0xFF6A6A6A, hot ? 0xFF5A5A5A : 0xFF3F3F3F);
		g.fill(x + px, y + px, x + s - px, y + 2 * px, hot ? 0xFFB5B5B5 : 0xFF959595); // top light
		g.fill(x + px, y + s - 2 * px, x + s - px, y + s - px, 0xFF2F2F2F); // bottom shade
		int c = hot ? 0xFF7FF0E8 : 0xFF38C4BC;
		int[][] arrows = {
				{ 4, 6, 13, 7 }, { 11, 4, 12, 9 }, { 12, 5, 13, 8 }, // upper arrow, pointing right
				{ 5, 11, 14, 12 }, { 6, 9, 7, 14 }, { 5, 10, 6, 13 } }; // lower arrow, pointing left
		for (int[] r : arrows) {
			g.fill(x + r[0] * px, y + r[1] * px, x + r[2] * px, y + r[3] * px, c);
		}
	}

	/** The icon's side at {@code px}. */
	public static int iconSize(int px) {
		return SIZE * px;
	}

	private static void toPhantasmon(PCGUI gui) {
		Minecraft.getInstance().setScreen(new PhantasmonPcScreen(pokemonClient, session, null, null, new Link(gui.getPc())));
	}

	/** Cobblemon's grey relief, with two turquoise arrows: Cobblemon's PC ⇄ Phantasmon's. */
	private static final class SwapButton extends AbstractWidget {

		private final PCGUI gui;

		SwapButton(int x, int y, PCGUI gui) {
			super(x, y, SIZE, SIZE, Component.translatable("phantasmon.pc.swap.to_phantasmon"));
			this.gui = gui;
			setTooltip(Tooltip.create(Component.translatable("phantasmon.pc.swap.to_phantasmon")));
		}

		@Override
		public void onClick(double mouseX, double mouseY) {
			toPhantasmon(gui);
		}

		@Override
		protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
			drawIcon(g, getX(), getY(), 1, isHoveredOrFocused());
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output) {
			defaultButtonNarrationText(output);
		}
	}
}
