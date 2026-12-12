package com.mystaria.phantasmon.client.network;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Nothing of the mod works until a backend address is set (2026-12-03): no key, command, wheel entry, overlay or
 * menu page but the menu's Settings, where the player enters it. Without this, an action reaching for the backend
 * crashed the game or failed silently (Events' Tournaments page, 2026-12-03).
 */
public final class BackendGate {

	private BackendGate() {
	}

	/** Whether the mod may act: a backend address is set. */
	public static boolean open() {
		return BackendConfig.isSet();
	}

	/** {@link #open()}; when closed, tells the player in the chat where to enter the address. Client thread. */
	public static boolean check() {
		if (open()) {
			return true;
		}
		var player = Minecraft.getInstance().player;
		if (player != null) {
			player.displayClientMessage(Component.translatable("phantasmon.no_backend", com.mystaria.phantasmon.client.PhantasmonKeybinds.menuKey()).withStyle(ChatFormatting.GOLD), false);
		}
		return false;
	}
}
