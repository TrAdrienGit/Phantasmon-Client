package com.mystaria.phantasmon.client.gui.menu;

import org.lwjgl.glfw.GLFW;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;

import com.mystaria.phantasmon.client.PhantasmonKeybinds;
import com.mystaria.phantasmon.client.network.BackendConfig;
import com.mystaria.phantasmon.client.network.BackendUrlFile;
import com.mystaria.phantasmon.client.network.CommunityBackend;

/**
 * The question asked on the Cobblemon Academy server to a player who has no backend address (D-44): use the
 * community's? Yes saves it and logs in at once; No is remembered. Escape answers nothing: asked again at the next
 * launch of the game. Only a click accepts, never Enter: the window opens by itself, over whatever the player was doing.
 */
public final class CommunityOfferScreen extends Screen {

	/** Ticks in the world with no screen open before asking: the server's own welcome screens come first. */
	private static final int DELAY_TICKS = 60;

	/** Ticks left before asking; -1: nothing to ask. */
	private static int ticksLeft = -1;
	/** Shown since the game started: a server behind a proxy "joins" several times. */
	private static boolean shown;

	private final MenuDialog dialog;

	private CommunityOfferScreen() {
		super(Component.translatable("phantasmon.community_offer.title"));
		dialog = new MenuDialog(title, Component.translatable("phantasmon.community_offer.accept"), false, values -> accept())
				.line(Component.translatable("phantasmon.community_offer.question").withStyle(ChatFormatting.WHITE))
				.line(Component.literal(" "))
				.line(Component.translatable("phantasmon.community_offer.data", CommunityBackend.URL.getHost()))
				.line(Component.literal(" "))
				.line(Component.translatable("phantasmon.community_offer.later", PhantasmonKeybinds.menuKeyName()))
				.line(Component.translatable("phantasmon.community_offer.privacy"));
		dialog.cancelLabel = Component.translatable("phantasmon.community_offer.decline");
	}

	/** A world or server was joined. Client thread. */
	public static void onJoin(Minecraft client) {
		ServerData server = client.isLocalServer() ? null : client.getCurrentServer();
		ticksLeft = !shown && CommunityBackend.shouldOffer(server == null ? null : server.ip, BackendConfig.FILE) ? DELAY_TICKS : -1;
	}

	public static void onDisconnect() {
		ticksLeft = -1;
	}

	public static void tick(Minecraft client) {
		if (ticksLeft < 0 || client.player == null || client.screen != null || client.getOverlay() != null) {
			return;
		}
		if (BackendConfig.isSet()) {
			ticksLeft = -1; // entered in Settings meanwhile
		} else if (--ticksLeft < 0) {
			shown = true;
			client.setScreen(new CommunityOfferScreen());
		}
	}

	private void accept() {
		if (!BackendUrlFile.save(BackendConfig.FILE, CommunityBackend.URL)) {
			dialog.error = Component.translatable("phantasmon.settings.save_failed");
			return;
		}
		BackendUrlFile.saveOfferAnswered(BackendConfig.FILE);
		onClose();
		BackendConfig.use(CommunityBackend.URL); // logs in, and says how it went in the chat
	}

	private void decline() {
		BackendUrlFile.saveOfferAnswered(BackendConfig.FILE);
		onClose();
		if (minecraft.player != null) {
			minecraft.player.displayClientMessage(Component.translatable("phantasmon.community_offer.declined",
					PhantasmonKeybinds.menuKeyName(), CommunityBackend.URL.toString()).withStyle(ChatFormatting.GRAY), false);
		}
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		dialog.layout(width, height);
		dialog.render(g, width, height, mouseX, mouseY);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button == 0 && !dialog.click(mouseX, mouseY)) {
			decline();
		}
		return true;
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
			onClose();
		}
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
