package com.mystaria.phantasmon.client.gui.menu;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletionException;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.network.chat.Component;

import com.mystaria.phantasmon.client.auth.AccountClient;
import com.mystaria.phantasmon.client.gui.PhantasmonTheme;
import com.mystaria.phantasmon.client.network.BackendApiException;
import com.mystaria.phantasmon.client.network.BackendConfig;
import com.mystaria.phantasmon.client.network.BackendErrorMessages;
import com.mystaria.phantasmon.client.network.BackendUrlFile;

/**
 * Settings: the backend's address ({@code config/phantasmon.json}, none by default: the player enters their
 * community's), tested, saved and used at once (2026-11-25: no restart); the look (Cobblemon or V1). Under the address,
 * how to leave: forget the address, or also delete the account and its data (D-45). A second tab says what the backend
 * knows of the player ({@code PRIVACY.md} in short).
 */
final class SettingsPage implements MenuPage {

	private static final int CHIP_H = 14;
	private static final String POLICY = "https://github.com/TrAdrienGit/Phantasmon-Client/blob/main/PRIVACY.md";
	private static final String[] PRIVACY_SECTIONS = { "who", "data", "seen", "kept", "delete", "contact" };

	private final PhantasmonMenuScreen screen;
	private final AccountClient account = new AccountClient();
	private boolean privacy;
	private int x;
	private int y;
	private int right;
	private final RowList list = new RowList();
	private final RowList.Field url;

	SettingsPage(PhantasmonMenuScreen screen) {
		this.screen = screen;
		this.url = new RowList.Field(BackendUrlFile.saved(BackendConfig.FILE), 200, "https://phantasmon.example.org",
				value -> BackendUrlFile.parse(value) != null, this::save);
		rebuild();
	}

	@Override
	public Component title() {
		return Component.translatable("phantasmon.menu.category.settings");
	}

	private void rebuild() {
		list.clear();
		if (privacy) {
			for (String section : PRIVACY_SECTIONS) {
				list.header(Component.translatable("phantasmon.privacy." + section + ".title"));
				list.note(Component.translatable("phantasmon.privacy." + section));
			}
			list.buttons(RowList.button(Component.translatable("phantasmon.privacy.open"),
					() -> ConfirmLinkScreen.confirmLinkNow(screen, POLICY)));
			return;
		}
		list.header(Component.translatable("phantasmon.settings.backend"));
		list.note(BackendConfig.isSet() ? Component.translatable("phantasmon.settings.in_use", BackendConfig.BASE_URL.toString())
				: Component.translatable("phantasmon.settings.none_in_use"));
		list.field(Component.translatable("phantasmon.settings.url"), url);
		list.buttons(RowList.button(Component.translatable("phantasmon.settings.test"), this::test),
				RowList.primary(Component.translatable("phantasmon.settings.save"), this::save));
		list.note(Component.translatable("phantasmon.settings.hint"));
		if (BackendConfig.isSet()) {
			list.buttons(RowList.button(Component.translatable("phantasmon.settings.leave"), this::askLeave));
			list.buttons(RowList.danger(Component.translatable("phantasmon.settings.delete"), this::askDelete));
		}
		list.header(Component.translatable("phantasmon.settings.other"));
		list.select(Component.translatable("phantasmon.ui.theme",
				Component.translatable("phantasmon.ui.theme." + PhantasmonTheme.current().id)), true, () -> {
					PhantasmonTheme.toggle();
					rebuild();
				});
		boolean updates = BackendUrlFile.checksUpdates(BackendConfig.FILE);
		list.toggle(Component.translatable("phantasmon.settings.check_updates"), updates, () -> {
			if (!BackendUrlFile.saveChecksUpdates(BackendConfig.FILE, !updates)) {
				screen.status(Component.translatable("phantasmon.settings.save_failed"), MenuUi.p().danger());
			}
			rebuild();
		});
		list.note(Component.translatable("phantasmon.settings.check_updates.hint"));
		var toggles = com.mystaria.phantasmon.client.api.PhantasmonApi.settingToggles();
		if (!toggles.isEmpty()) {
			list.header(Component.translatable("phantasmon.settings.addons"));
			for (var each : toggles) {
				list.toggle(each.label(), each.on().getAsBoolean(), () -> {
					each.toggle().run();
					rebuild();
				});
				if (each.hint() != null) {
					list.note(each.hint());
				}
			}
		}
	}

	private void test() {
		URI uri = BackendUrlFile.parse(url.value);
		if (uri == null) {
			screen.status(Component.translatable("phantasmon.settings.url_invalid"), MenuUi.p().danger());
			return;
		}
		screen.status(Component.translatable("phantasmon.settings.testing", uri.toString()), MenuUi.p().muted());
		HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()
				.sendAsync(HttpRequest.newBuilder(uri.resolve("/health")).timeout(Duration.ofSeconds(5)).GET().build(),
						HttpResponse.BodyHandlers.ofString())
				.whenComplete((response, error) -> Minecraft.getInstance().execute(() -> {
					boolean up = error == null && response.statusCode() == 200 && response.body().contains("UP");
					screen.status(Component.translatable(up ? "phantasmon.settings.test_ok" : "phantasmon.settings.test_failed",
							uri.toString()), up ? MenuUi.p().good() : MenuUi.p().danger());
				}));
	}

	private void save() {
		URI uri = BackendUrlFile.parse(url.value);
		if (uri == null) {
			screen.status(Component.translatable("phantasmon.settings.url_invalid"), MenuUi.p().danger());
			return;
		}
		if (!BackendUrlFile.save(BackendConfig.FILE, uri)) {
			screen.status(Component.translatable("phantasmon.settings.save_failed"), MenuUi.p().danger());
			return;
		}
		url.value = uri.toString();
		boolean same = uri.equals(BackendConfig.BASE_URL);
		boolean connected = screen.connected();
		if (!same || !connected) {
			BackendConfig.use(uri); // the old session ends, the login on this one starts
		}
		screen.status(Component.translatable(same && connected ? "phantasmon.settings.saved_same"
				: "phantasmon.settings.saved_applied"), MenuUi.p().good());
		rebuild();
	}

	private void askLeave() {
		screen.openDialog(new MenuDialog(Component.translatable("phantasmon.settings.leave.title"),
				Component.translatable("phantasmon.settings.leave.confirm"), false, values -> {
					screen.closeDialog();
					leave("phantasmon.settings.left");
				}).line(Component.translatable("phantasmon.settings.leave.text")));
	}

	/** Ends the session and forgets the address; {@code doneKey} is what the footer then says. */
	private void leave(String doneKey) {
		boolean saved = BackendUrlFile.clear(BackendConfig.FILE);
		url.value = "";
		BackendConfig.use(null);
		screen.status(Component.translatable(saved ? doneKey : "phantasmon.settings.save_failed"),
				saved ? MenuUi.p().good() : MenuUi.p().danger());
		rebuild();
	}

	private void askDelete() {
		if (!screen.connected()) {
			screen.status(Component.translatable("phantasmon.settings.delete.offline"), MenuUi.p().danger());
			return;
		}
		String username = screen.session().username();
		MenuDialog[] dialog = new MenuDialog[1];
		dialog[0] = new MenuDialog(Component.translatable("phantasmon.settings.delete.title"),
				Component.translatable("phantasmon.settings.delete.confirm"), true, values -> delete(dialog[0], username, values.get(0)))
				.line(Component.translatable("phantasmon.settings.delete.text"))
				.line(Component.translatable("phantasmon.settings.delete.kept"))
				.line(Component.translatable("phantasmon.settings.delete.final").withStyle(ChatFormatting.RED))
				.input(Component.translatable("phantasmon.settings.delete.name", username), MenuDialog.Kind.TEXT, 16, "", username);
		screen.openDialog(dialog[0]);
	}

	/** The address is forgotten only once the backend has answered that the account is gone. */
	private void delete(MenuDialog dialog, String username, String typed) {
		if (!typed.equalsIgnoreCase(username)) {
			dialog.error = Component.translatable("phantasmon.settings.delete.wrong_name");
			return;
		}
		if (!screen.connected()) {
			dialog.error = Component.translatable("phantasmon.settings.delete.offline");
			return;
		}
		dialog.busy = true;
		dialog.error = null;
		account.delete(screen.session().accessToken()).whenComplete((ignored, error) -> Minecraft.getInstance().execute(() -> {
			dialog.busy = false;
			if (error == null) {
				if (screen.dialog() == dialog) {
					screen.closeDialog();
				}
				leave("phantasmon.settings.deleted");
				return;
			}
			Throwable cause = error instanceof CompletionException ? error.getCause() : error;
			dialog.error = Component.translatable(cause instanceof BackendApiException api
					? BackendErrorMessages.translationKey(api.errorCode()) : "phantasmon.error.network");
			screen.status(dialog.error, MenuUi.p().danger());
		}));
	}

	private int chipW() {
		return (right - x - 3) / 2;
	}

	private void show(boolean privacyTab) {
		if (privacy != privacyTab) {
			privacy = privacyTab;
			list.resetScroll();
			rebuild();
		}
	}

	@Override
	public void layout(int x, int y, int right, int bottom) {
		this.x = x;
		this.y = y;
		this.right = right;
		list.layout(x, y + CHIP_H + 5, right, bottom);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY) {
		int w = chipW();
		MenuUi.chip(g, x, y, w, CHIP_H, Component.translatable("phantasmon.settings.tab.general"), !privacy,
				MenuUi.inside(mouseX, mouseY, x, y, w, CHIP_H));
		MenuUi.chip(g, x + w + 3, y, w, CHIP_H, Component.translatable("phantasmon.settings.tab.privacy"), privacy,
				MenuUi.inside(mouseX, mouseY, x + w + 3, y, w, CHIP_H));
		list.render(g, mouseX, mouseY);
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		for (int i = 0; i < 2; i++) {
			if (MenuUi.inside(mouseX, mouseY, x + i * (chipW() + 3), y, chipW(), CHIP_H)) {
				MenuUi.click();
				show(i == 1);
				return true;
			}
		}
		return list.click(mouseX, mouseY);
	}

	@Override
	public boolean drag(double mouseX, double mouseY) {
		return list.drag(mouseY);
	}

	@Override
	public void release() {
		list.release();
	}

	@Override
	public boolean scroll(double mouseX, double mouseY, double amount) {
		return list.scroll(mouseX, mouseY, amount);
	}

	@Override
	public boolean charTyped(char chr) {
		return list.charTyped(chr);
	}

	@Override
	public boolean key(int keyCode, boolean control) {
		return list.key(keyCode, control);
	}
}
