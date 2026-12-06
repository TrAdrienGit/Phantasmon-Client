package com.mystaria.phantasmon.client.gui;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.network.chat.Component;

import com.mystaria.phantasmon.client.PhantasmonKeybinds;
import com.mystaria.phantasmon.client.replay.ReplayClient;
import com.mystaria.phantasmon.client.replay.ReplayClient.ReplayEntry;
import com.mystaria.phantasmon.client.replay.ReplayClient.ReplayList;

/**
 * The replay menu (specifications/replays-cahier-des-charges.md §5, 2026-11-29), opened and closed by its key (K):
 * the player's recorded battles ("Mes replays") and those shared with them ("Partagés avec moi"), newest first, on the
 * left; the selected one on the right — its scene, both teams, how long it lasted — with its actions: launch, share
 * with a player by name, rename, favourite, delete. Same canvas and look as the PC.
 */
public final class PhantasmonReplayScreen extends PhantasmonCanvasScreen {

	private enum Tab {
		OWN("OWN", "phantasmon.replay.tab.own"), SHARED("SHARED", "phantasmon.replay.tab.shared");

		final String kind;
		final String key;

		Tab(String kind, String key) {
			this.kind = kind;
			this.key = key;
		}
	}

	private enum Modal { NONE, SHARE, RENAME, DELETE }

	// ---- Layout (canvas px) ----
	private static final int CLOSE_SIZE = 38;
	private static final int CLOSE_X = 1585 - 10 - CLOSE_SIZE;
	private static final int CLOSE_Y = 20;
	private static final int LIST_X = 15;
	private static final int LIST_Y = 72;
	private static final int LIST_W = 860;
	private static final int LIST_H = 758;
	private static final int TABS_Y = LIST_Y + 48;
	private static final int TAB_H = 40;
	private static final int TAB_W = (LIST_W - 18 - 10) / 2;
	private static final int ROWS_TOP = TABS_Y + TAB_H + 10;
	private static final int ROWS_BOTTOM = LIST_Y + LIST_H - 10;
	private static final int ROWS_H = ROWS_BOTTOM - ROWS_TOP;
	private static final int TRACK_W = 6;
	private static final int TRACK_X = LIST_X + LIST_W - 16;
	private static final int ROW_X = LIST_X + 9;
	private static final int ROW_W = TRACK_X - 10 - ROW_X;
	private static final int ROW_H = 92;
	private static final int ROW_GAP = 8;
	private static final int STAR_SIZE = 44;
	private static final int DETAIL_X = 890;
	private static final int DETAIL_W = 695;
	private static final int IN_X = DETAIL_X + 10;
	private static final int IN_W = DETAIL_W - 20;
	private static final int IMG_Y = LIST_Y + 46;
	private static final int IMG_H = 264;
	private static final int INFO_Y = IMG_Y + IMG_H + 12;
	private static final int TEAM_A_Y = INFO_Y + 50;
	private static final int TEAM_LABEL_H = 22;
	private static final int CELL_H = 96;
	private static final int CELL_GAP = 6;
	private static final int CELL_W = (IN_W - 5 * CELL_GAP) / 6;
	private static final int TEAM_B_Y = TEAM_A_Y + TEAM_LABEL_H + CELL_H + 8;
	private static final int LAUNCH_Y = TEAM_B_Y + TEAM_LABEL_H + CELL_H + 12;
	private static final int LAUNCH_H = 52;
	private static final int ACTIONS_Y = LAUNCH_Y + LAUNCH_H + 10;
	private static final int ACTION_H = 42;
	private static final int ACTION_W = (IN_W - 3 * 10) / 4;
	private static final float CELL_MODEL_SCALE = SLOT_MODEL_SCALE * 78 / 142f;
	// Modal window.
	private static final int MODAL_X = 480;
	private static final int MODAL_Y = 280;
	private static final int MODAL_W = 640;
	private static final int MODAL_H = 300;
	private static final int FIELD_X = MODAL_X + 40;
	private static final int FIELD_Y = MODAL_Y + 112;
	private static final int FIELD_W = MODAL_W - 80;
	private static final int FIELD_H = 44;
	private static final int MODAL_BUTTON_W = 250;
	private static final int MODAL_BUTTON_H = 44;
	private static final int MODAL_BUTTON_Y = MODAL_Y + MODAL_H - 70;
	private static final int MODAL_CANCEL_X = MODAL_X + 40;
	private static final int MODAL_OK_X = MODAL_X + MODAL_W - 40 - MODAL_BUTTON_W;
	private static final int SUGGESTION_Y = FIELD_Y + FIELD_H + 10;
	private static final int SUGGESTION_H = 30;
	private static final int NAME_MAX = 16;

	/** Format ids to their names ({@code GET /battles/formats}), read once per game. */
	private static final Map<String, String> FORMAT_NAMES = new HashMap<>();
	private static boolean formatsAsked;

	private Tab tab = Tab.OWN;
	private final Map<Tab, ReplayList> lists = new EnumMap<>(Tab.class);
	private final Map<Tab, Boolean> failed = new EnumMap<>(Tab.class);
	private final Map<Tab, Integer> scrolls = new EnumMap<>(Tab.class);
	private UUID selected;
	private Modal modal = Modal.NONE;
	private String field = "";
	private boolean busy;
	private String status;
	private int statusColor;
	private long statusUntil;
	private boolean dragging;
	private double dragOffset;

	/** The Phantasmon menu it was opened from (its Replays tab, 2026-12-06): Escape goes back to it. */
	private final net.minecraft.client.gui.screens.Screen parent;

	public PhantasmonReplayScreen(net.minecraft.client.gui.screens.Screen parent) {
		super(Component.translatable("phantasmon.replay.title"));
		this.parent = parent;
	}

	@Override
	public void onClose() {
		Minecraft.getInstance().setScreen(parent);
	}

	/** Closes the menu it was opened from too: a replay starting, the close button, the menu's key. */
	private void closeAll() {
		if (parent != null) {
			parent.onClose();
		} else {
			Minecraft.getInstance().setScreen(null);
		}
	}

	/** The backend says the lists changed (a battle recorded, a replay shared): an open menu reads them again. */
	public static void refreshIfOpen() {
		if (Minecraft.getInstance().screen instanceof PhantasmonReplayScreen screen) {
			screen.load(Tab.OWN);
			screen.load(Tab.SHARED);
		}
	}

	@Override
	protected void init() {
		super.init();
		if (lists.isEmpty()) {
			load(Tab.OWN);
			load(Tab.SHARED);
		}
		loadFormats();
	}

	private void load(Tab which) {
		ReplayClient.list(which.kind).whenComplete((list, failure) -> Minecraft.getInstance().execute(() -> {
			if (failure != null) {
				failed.put(which, true);
				return;
			}
			failed.put(which, false);
			lists.put(which, list);
			if (which == tab && entry() == null && list.entries != null && !list.entries.isEmpty() && selected == null) {
				select(list.entries.get(0));
			}
		}));
	}

	private static void loadFormats() {
		if (formatsAsked) {
			return;
		}
		formatsAsked = true;
		com.mystaria.phantasmon.client.api.PhantasmonApi.get("/battles/formats", Object[].class).thenAccept(formats -> {
			Map<String, String> names = new HashMap<>();
			for (Object format : formats) {
				if (format instanceof Map<?, ?> map && map.get("id") != null && map.get("name") != null) {
					names.put(map.get("id").toString(), map.get("name").toString());
				}
			}
			Minecraft.getInstance().execute(() -> FORMAT_NAMES.putAll(names));
		}).exceptionally(failure -> {
			formatsAsked = false;
			return null;
		});
	}

	// =====================================================================
	// State
	// =====================================================================

	private List<ReplayEntry> entries(Tab which) {
		ReplayList list = lists.get(which);
		return list == null || list.entries == null ? List.of() : list.entries;
	}

	private ReplayEntry entry() {
		for (ReplayEntry entry : entries(tab)) {
			if (entry.entryUuid.equals(selected)) {
				return entry;
			}
		}
		return null;
	}

	private void select(ReplayEntry entry) {
		selected = entry == null ? null : entry.entryUuid;
		if (entry != null && !entry.seen) {
			// A replay received is "new" until opened once.
			entry.seen = true;
			ReplayClient.update(entry.entryUuid, null, null, true);
		}
	}

	private void switchTab(Tab to) {
		if (tab == to) {
			return;
		}
		tab = to;
		List<ReplayEntry> shown = entries(to);
		select(shown.isEmpty() ? null : shown.get(0));
	}

	private int unseen() {
		int count = 0;
		for (ReplayEntry entry : entries(Tab.SHARED)) {
			if (!entry.seen) {
				count++;
			}
		}
		return count;
	}

	private void replace(ReplayEntry updated) {
		ReplayList list = lists.get(tab);
		if (list == null || list.entries == null) {
			return;
		}
		List<ReplayEntry> copy = new ArrayList<>(list.entries);
		for (int i = 0; i < copy.size(); i++) {
			if (copy.get(i).entryUuid.equals(updated.entryUuid)) {
				copy.set(i, updated);
			}
		}
		list.entries = copy;
	}

	private void say(String message, int color) {
		status = message;
		statusColor = color;
		statusUntil = System.currentTimeMillis() + 6000;
	}

	private void sayError(Throwable failure) {
		String code = ReplayClient.errorCode(failure);
		String key = code == null ? "phantasmon.replay.error.network"
				: "phantasmon.replay.error." + code.replace("ERROR_REPLAY_", "").toLowerCase(Locale.ROOT);
		say(Component.translatable(key).getString(), ERROR_TEXT);
	}

	/** Runs a call to the backend, one at a time; {@code done} on the client thread once it answered. */
	private <T> void call(CompletableFuture<T> future, java.util.function.Consumer<T> done) {
		busy = true;
		future.whenComplete((answer, failure) -> Minecraft.getInstance().execute(() -> {
			busy = false;
			if (failure != null) {
				sayError(failure);
			} else {
				done.accept(answer);
			}
		}));
	}

	// ---- Actions ----

	private void toggleFavourite(ReplayEntry entry) {
		if (busy) {
			return;
		}
		call(ReplayClient.update(entry.entryUuid, !entry.favourite, null, null), updated -> {
			replace(updated);
			say(Component.translatable(updated.favourite ? "phantasmon.replay.favourite_on" : "phantasmon.replay.favourite_off")
					.getString(), CYAN);
		});
	}

	private void confirmModal() {
		ReplayEntry entry = entry();
		if (entry == null || busy) {
			return;
		}
		switch (modal) {
			case SHARE -> {
				String name = field.strip();
				if (name.isEmpty()) {
					return;
				}
				call(ReplayClient.share(entry.entryUuid, name), recipient -> {
					modal = Modal.NONE;
					say(Component.translatable("phantasmon.replay.shared", recipient).getString(), READY_TEXT);
				});
			}
			case RENAME -> call(ReplayClient.update(entry.entryUuid, null, field.strip(), null), updated -> {
				modal = Modal.NONE;
				replace(updated);
			});
			case DELETE -> call(ReplayClient.delete(entry.entryUuid), ignored -> {
				modal = Modal.NONE;
				List<ReplayEntry> shown = new ArrayList<>(entries(tab));
				int index = shown.indexOf(entry);
				shown.remove(entry);
				ReplayList list = lists.get(tab);
				if (list != null) {
					list.entries = shown;
				}
				select(shown.isEmpty() ? null : shown.get(Math.min(Math.max(index, 0), shown.size() - 1)));
				say(Component.translatable("phantasmon.replay.deleted").getString(), MUTED);
			});
			default -> {
			}
		}
	}

	private void openModal(Modal which) {
		ReplayEntry entry = entry();
		if (entry == null) {
			return;
		}
		modal = which;
		field = which == Modal.RENAME && entry.title != null ? entry.title : "";
	}

	/** Downloads the recording (or reads it from the cache), then plays it on the spot, the menu closed. */
	private void launch(ReplayEntry entry) {
		if (busy) {
			return;
		}
		String refusal = com.mystaria.phantasmon.client.replay.ReplayPlayer.refusal();
		if (refusal != null) {
			say(Component.translatable(refusal).getString(), ERROR_TEXT);
			return;
		}
		say(Component.translatable("phantasmon.replay.player.loading").getString(), CYAN);
		busy = true;
		com.mystaria.phantasmon.client.replay.ReplayPlayer.load(entry.replayUuid)
				.whenComplete((contents, failure) -> Minecraft.getInstance().execute(() -> {
					busy = false;
					if (failure != null) {
						if (ReplayClient.errorCode(failure) != null) {
							sayError(failure);
						} else {
							say(Component.translatable("phantasmon.replay.error.unreadable").getString(), ERROR_TEXT);
						}
						return;
					}
					String now = com.mystaria.phantasmon.client.replay.ReplayPlayer.refusal();
					if (now != null) {
						say(Component.translatable(now).getString(), ERROR_TEXT);
						return;
					}
					if (Minecraft.getInstance().screen == this) {
						closeAll();
					}
					if (!com.mystaria.phantasmon.client.replay.ReplayPlayer.start(contents, entry.winnerUuid)
							&& Minecraft.getInstance().player != null) {
						Minecraft.getInstance().player.displayClientMessage(Component.translatable("phantasmon.replay.error.unreadable")
								.withStyle(net.minecraft.ChatFormatting.RED), false);
					}
				}));
	}

	/** Names to offer when sharing: the players of this server and the Global Hub, matching what is typed. */
	private List<String> suggestions() {
		List<String> names = new ArrayList<>();
		String typed = field.strip().toLowerCase(Locale.ROOT);
		var connection = Minecraft.getInstance().getConnection();
		String self = Minecraft.getInstance().getUser().getName();
		if (connection != null) {
			for (var info : connection.getOnlinePlayers()) {
				String name = info.getProfile().getName();
				if (!name.equalsIgnoreCase(self) && name.toLowerCase(Locale.ROOT).startsWith(typed) && !names.contains(name)) {
					names.add(name);
				}
			}
		}
		names.sort(String.CASE_INSENSITIVE_ORDER);
		return names.subList(0, Math.min(4, names.size()));
	}

	// =====================================================================
	// List geometry
	// =====================================================================

	private int scroll() {
		return scrolls.getOrDefault(tab, 0);
	}

	private int contentHeight() {
		int count = entries(tab).size();
		return count == 0 ? 0 : count * (ROW_H + ROW_GAP) - ROW_GAP;
	}

	private int clampScroll(int value) {
		return Math.max(0, Math.min(value, Math.max(0, contentHeight() - ROWS_H)));
	}

	private int[] thumb() {
		int content = contentHeight();
		int thumbH = Math.max(30, ROWS_H * ROWS_H / Math.max(1, content));
		int thumbY = ROWS_TOP + (ROWS_H - thumbH) * scroll() / Math.max(1, content - ROWS_H);
		return new int[] { thumbY, thumbH };
	}

	private int rowY(int index) {
		return ROWS_TOP + index * (ROW_H + ROW_GAP) - scroll();
	}

	private int rowAt(double x, double y) {
		if (y < ROWS_TOP || y >= ROWS_BOTTOM || x < ROW_X || x >= ROW_X + ROW_W) {
			return -1;
		}
		List<ReplayEntry> shown = entries(tab);
		for (int i = 0; i < shown.size(); i++) {
			if (inside(x, y, ROW_X, rowY(i), ROW_W, ROW_H)) {
				return i;
			}
		}
		return -1;
	}

	private static int starX() {
		return ROW_X + ROW_W - STAR_SIZE - 14;
	}

	private int launchX() {
		return IN_X;
	}

	private static int actionX(int index) {
		return IN_X + index * (ACTION_W + 10);
	}

	private static int tabX(Tab which) {
		return LIST_X + 9 + which.ordinal() * (TAB_W + 10);
	}

	// =====================================================================
	// Input
	// =====================================================================

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (modal != Modal.NONE) {
			switch (keyCode) {
				case 256 -> modal = Modal.NONE; // Escape
				case 257, 335 -> confirmModal(); // Enter
				case 259 -> {
					if (!field.isEmpty()) {
						field = field.substring(0, field.length() - 1);
					}
				}
				case 258 -> {
					// Tab: completes the name with the first suggestion.
					List<String> names = modal == Modal.SHARE ? suggestions() : List.of();
					if (!names.isEmpty()) {
						field = names.get(0);
					}
				}
				default -> {
				}
			}
			return true;
		}
		if (keyCode == 256) {
			onClose();
			return true;
		}
		if (PhantasmonKeybinds.isMenuKey(keyCode, scanCode)) {
			closeAll(); // the menu's key closes it, from its sub-screens too
			return true;
		}
		List<ReplayEntry> shown = entries(tab);
		int index = shown.indexOf(entry());
		if ((keyCode == 264 || keyCode == 265) && !shown.isEmpty()) { // down / up
			int next = Math.max(0, Math.min(shown.size() - 1, index + (keyCode == 264 ? 1 : -1)));
			select(shown.get(next));
			int top = next * (ROW_H + ROW_GAP);
			if (top < scroll()) {
				scrolls.put(tab, clampScroll(top));
			} else if (top + ROW_H > scroll() + ROWS_H) {
				scrolls.put(tab, clampScroll(top + ROW_H - ROWS_H));
			}
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean charTyped(char chr, int modifiers) {
		if (modal == Modal.SHARE || modal == Modal.RENAME) {
			int max = modal == Modal.SHARE ? NAME_MAX : 40;
			boolean allowed = modal == Modal.RENAME ? chr >= 32 && chr != 127
					: Character.isLetterOrDigit(chr) || chr == '_';
			if (allowed && field.length() < max) {
				field += chr;
			}
			return true;
		}
		return super.charTyped(chr, modifiers);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		double x = toCanvasX(mouseX);
		double y = toCanvasY(mouseY);
		if (modal != Modal.NONE) {
			if (button == 0) {
				clickModal(x, y);
			}
			return true;
		}
		if (button != 0) {
			return super.mouseClicked(mouseX, mouseY, button);
		}
		if (inside(x, y, CLOSE_X, CLOSE_Y, CLOSE_SIZE, CLOSE_SIZE)) {
			closeAll();
			return true;
		}
		for (Tab which : Tab.values()) {
			if (inside(x, y, tabX(which), TABS_Y, TAB_W, TAB_H)) {
				click();
				switchTab(which);
				return true;
			}
		}
		if (contentHeight() > ROWS_H && inside(x, y, TRACK_X - 5, ROWS_TOP, TRACK_W + 10, ROWS_H)) {
			int[] thumb = thumb();
			if (y < thumb[0] || y >= thumb[0] + thumb[1]) {
				scrollThumbTo(y - thumb[1] / 2.0);
				thumb = thumb();
			}
			dragging = true;
			dragOffset = y - thumb[0];
			return true;
		}
		int row = rowAt(x, y);
		if (row >= 0) {
			ReplayEntry entry = entries(tab).get(row);
			if (inside(x, y, starX(), rowY(row) + (ROW_H - STAR_SIZE) / 2, STAR_SIZE, STAR_SIZE)) {
				click();
				toggleFavourite(entry);
			} else if (!entry.entryUuid.equals(selected)) {
				click();
				select(entry);
			}
			return true;
		}
		ReplayEntry entry = entry();
		if (entry != null) {
			if (inside(x, y, launchX(), LAUNCH_Y, IN_W, LAUNCH_H)) {
				click();
				launch(entry);
			} else if (inside(x, y, actionX(0), ACTIONS_Y, ACTION_W, ACTION_H)) {
				click();
				openModal(Modal.SHARE);
			} else if (inside(x, y, actionX(1), ACTIONS_Y, ACTION_W, ACTION_H)) {
				click();
				openModal(Modal.RENAME);
			} else if (inside(x, y, actionX(2), ACTIONS_Y, ACTION_W, ACTION_H)) {
				click();
				toggleFavourite(entry);
			} else if (inside(x, y, actionX(3), ACTIONS_Y, ACTION_W, ACTION_H)) {
				click();
				openModal(Modal.DELETE);
			}
		}
		return true;
	}

	private void clickModal(double x, double y) {
		if (inside(x, y, MODAL_CANCEL_X, MODAL_BUTTON_Y, MODAL_BUTTON_W, MODAL_BUTTON_H)) {
			click();
			modal = Modal.NONE;
		} else if (inside(x, y, MODAL_OK_X, MODAL_BUTTON_Y, MODAL_BUTTON_W, MODAL_BUTTON_H)) {
			click();
			confirmModal();
		} else if (modal == Modal.SHARE) {
			float sx = FIELD_X;
			for (String name : suggestions()) {
				int w = Math.round(textWidth(name, 2f, false, 0f)) + 24;
				if (inside(x, y, Math.round(sx), SUGGESTION_Y, w, SUGGESTION_H)) {
					click();
					field = name;
					return;
				}
				sx += w + 8;
			}
		}
	}

	private static void click() {
		com.mystaria.phantasmon.client.audio.PhantasmonSounds.play(com.mystaria.phantasmon.client.audio.PhantasmonSounds.Sfx.PRESSING_A);
	}

	private void scrollThumbTo(double thumbTop) {
		int[] thumb = thumb();
		int range = ROWS_H - thumb[1];
		double ratio = range <= 0 ? 0 : (thumbTop - ROWS_TOP) / range;
		scrolls.put(tab, clampScroll((int) Math.round(ratio * Math.max(0, contentHeight() - ROWS_H))));
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		if (!dragging) {
			return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
		}
		scrollThumbTo(toCanvasY(mouseY) - dragOffset);
		return true;
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		dragging = false;
		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (modal == Modal.NONE) {
			scrolls.put(tab, clampScroll(scroll() - (int) Math.round(scrollY * (ROW_H + ROW_GAP) / 2.0)));
		}
		return true;
	}

	// =====================================================================
	// Rendering
	// =====================================================================

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		renderWorldBackdrop(graphics, mouseX, mouseY, partialTick);
		double mx = modal != Modal.NONE ? -1 : toCanvasX(mouseX);
		double my = modal != Modal.NONE ? -1 : toCanvasY(mouseY);
		beginCanvas(graphics);
		renderRootPanel(graphics);
		renderHeaderPlates(graphics);
		drawText(graphics, upper(Component.translatable("phantasmon.replay.title").getString()), 31, 32, 2f, WHITE, true, 1.5f);
		String keyHint = Component.translatable("phantasmon.replay.key_hint",
				PhantasmonKeybinds.menuKeyName()).getString();
		drawText(graphics, fitText(keyHint, 600, 2f, false, 0f), CLOSE_X - 16 - Math.min(600, textWidth(keyHint, 2f, false, 0f)),
				32, 2f, DIM, false, 0f);
		renderCloseButton(graphics, CLOSE_X, CLOSE_Y, CLOSE_SIZE, inside(mx, my, CLOSE_X, CLOSE_Y, CLOSE_SIZE, CLOSE_SIZE));

		PokemonGuiRendering.beginAnimated("replays");
		try {
			renderList(graphics, mx, my);
			renderDetail(graphics, mx, my);
		} finally {
			PokemonGuiRendering.endAnimated();
		}
		if (status != null && System.currentTimeMillis() < statusUntil) {
			renderFooterBar(graphics, status, statusColor, 1546);
		} else {
			renderFooterHints(graphics, Component.translatable("phantasmon.replay.hints").getString(), 1546);
		}
		endCanvas(graphics);
		if (modal != Modal.NONE) {
			renderModal(graphics, mouseX, mouseY);
		}
	}

	private void renderList(GuiGraphics g, double mx, double my) {
		ReplayList list = lists.get(tab);
		String title = Component.translatable(tab.key).getString();
		if (list != null && list.entries != null) {
			long favourites = list.entries.stream().filter(entry -> entry.favourite).count();
			title += "  ·  " + (list.entries.size() - favourites) + " / " + list.limit + (favourites > 0 ? "  ·  ★ " + favourites : "");
		}
		renderRailFrame(g, LIST_X, LIST_Y, LIST_W, LIST_H, title, null);
		for (Tab which : Tab.values()) {
			int x = tabX(which);
			boolean active = which == tab;
			boolean hovered = !active && inside(mx, my, x, TABS_Y, TAB_W, TAB_H);
			renderPrimaryButtonFrame(g, x, TABS_Y, TAB_W, TAB_H, hovered, active);
			String label = upper(Component.translatable(which.key).getString());
			drawCentered(g, fitText(label, TAB_W - 60, 2f, true, 1f), x + TAB_W / 2f, TABS_Y + 13, 2f, active ? WHITE : MUTED, true, 1f);
			int count = which == Tab.SHARED ? unseen() : 0;
			if (count > 0) {
				// New replays received: a badge that breathes a little.
				String badge = String.valueOf(count);
				int bw = Math.round(textWidth(badge, 1.5f, true, 0f)) + 14;
				int bx = x + TAB_W - bw - 8;
				float pulse = 0.75f + 0.25f * (float) Math.sin(clockSeconds() * 4f);
				blackBorder(g, bx, TABS_Y + 9, bw, 22, palette().black());
				g.fill(bx, TABS_Y + 9, bx + bw, TABS_Y + 31, withAlpha(palette().danger(), pulse));
				drawCentered(g, badge, bx + bw / 2f, TABS_Y + 14, 1.5f, WHITE, true, 0f);
			}
		}

		List<ReplayEntry> shown = entries(tab);
		if (list == null) {
			String text = Component.translatable(Boolean.TRUE.equals(failed.get(tab)) ? "phantasmon.replay.error.network"
					: "phantasmon.replay.loading").getString();
			drawCentered(g, text, LIST_X + LIST_W / 2f, ROWS_TOP + 60, 2f, DIM, false, 0f);
			return;
		}
		if (shown.isEmpty()) {
			List<String> lines = wrap(Component.translatable(tab == Tab.OWN ? "phantasmon.replay.empty_own"
					: "phantasmon.replay.empty_shared").getString(), LIST_W - 120, 3);
			for (int i = 0; i < lines.size(); i++) {
				drawCentered(g, lines.get(i), LIST_X + LIST_W / 2f, ROWS_TOP + 60 + 26 * i, 2f, DIM, false, 0f);
			}
			return;
		}
		int hovered = dragging ? -1 : rowAt(mx, my);
		enableCanvasScissor(g, LIST_X, ROWS_TOP, LIST_W, ROWS_H);
		for (int i = 0; i < shown.size(); i++) {
			int y = rowY(i);
			if (y + ROW_H < ROWS_TOP || y > ROWS_BOTTOM) {
				continue;
			}
			renderRow(g, shown.get(i), ROW_X, y, i == hovered, mx, my);
		}
		g.disableScissor();
		if (contentHeight() > ROWS_H) {
			g.fill(TRACK_X, ROWS_TOP, TRACK_X + TRACK_W, ROWS_BOTTOM, LINE_20);
			int[] thumb = thumb();
			boolean hot = dragging || inside(mx, my, TRACK_X - 5, thumb[0], TRACK_W + 10, thumb[1]);
			g.fill(TRACK_X, thumb[0], TRACK_X + TRACK_W, thumb[0] + thumb[1], hot ? WHITE : CYAN);
		}
	}

	private void renderRow(GuiGraphics g, ReplayEntry entry, int x, int y, boolean hovered, double mx, double my) {
		var p = palette();
		boolean isSelected = entry.entryUuid.equals(selected);
		blackBorder(g, x, y, ROW_W, ROW_H, p.black());
		if (isSelected) {
			g.fillGradient(x, y, x + ROW_W, y + ROW_H, p.accentDim(), p.panel());
			g.fill(x, y, x + 5, y + ROW_H, p.accent());
		} else {
			g.fill(x, y, x + ROW_W, y + ROW_H, hovered ? p.raised() : p.panel());
		}
		raisedEdge(g, x, y, ROW_W, ROW_H);

		// Date: day then hour.
		ZonedDateTime when = playedAt(entry);
		drawText(g, fitText(dayLabel(when), 156, 2f, false, 0f), x + 16, y + 22, 2f, WHITE, false, 0f);
		drawText(g, when == null ? "" : when.format(DateTimeFormatter.ofPattern("HH:mm")), x + 16, y + 56, 2f, MUTED, false, 0f);
		g.fill(x + 184, y + 12, x + 185, y + ROW_H - 12, LINE_30);

		// The two players, the winner crowned.
		float nx = x + 200;
		nx = renderPlayer(g, entry.playerAUuid, entry.playerAName, entry.playerAUuid != null && entry.playerAUuid.equals(entry.winnerUuid),
				nx, y + 14, 28, 2f);
		drawText(g, "VS", nx + 10, y + 21, 1.5f, CYAN, true, 1f);
		nx += 10 + textWidth("VS", 1.5f, true, 1f) + 12;
		renderPlayer(g, entry.playerBUuid, entry.playerBName, entry.playerBUuid != null && entry.playerBUuid.equals(entry.winnerUuid),
				nx, y + 14, 28, 2f);

		// Second line: name given, format, turns and length, who shared it, interrupted, new.
		float lx = x + 200;
		float ly = y + 56;
		if (entry.title != null && !entry.title.isEmpty()) {
			lx = drawText(g, fitText(entry.title, 200, 2f, false, 0f), lx, ly, 2f, CYAN, false, 0f) + 14;
		}
		// drawBadge answers its width, not where it ends.
		lx += drawBadge(g, formatLabel(entry.format), p.dark(), lx, ly - 2, 1.5f) + 12;
		lx = drawText(g, Component.translatable("phantasmon.replay.turns_short", entry.turns, duration(entry.durationMs)).getString(),
				lx, ly, 2f, MUTED, false, 0f) + 14;
		if (entry.sharedByName != null) {
			lx = drawText(g, Component.translatable("phantasmon.replay.from", entry.sharedByName).getString(), lx, ly, 2f, TEXT2, false,
					0f) + 14;
		}
		if (entry.interrupted) {
			lx = drawText(g, Component.translatable("phantasmon.replay.interrupted").getString(), lx, ly, 2f, ERROR_TEXT, false, 0f) + 14;
		}
		if (!entry.seen) {
			drawBadge(g, upper(Component.translatable("phantasmon.replay.new").getString()), p.danger(), lx, ly - 2, 1.5f);
		}

		// Favourite star.
		int sx = starX();
		int sy = y + (ROW_H - STAR_SIZE) / 2;
		boolean starHovered = inside(mx, my, sx, sy, STAR_SIZE, STAR_SIZE);
		drawCentered(g, entry.favourite ? "★" : "☆", sx + STAR_SIZE / 2f, sy + 8, 3f,
				entry.favourite ? STAR : starHovered ? WHITE : DIM, false, 0f);
	}

	/** A player's head and name (a crown before it for the winner); answers where the name ends. */
	private float renderPlayer(GuiGraphics g, UUID uuid, String name, boolean winner, float x, int y, int head, float textScale) {
		if (uuid != null) {
			PlayerFaceRenderer.draw(g, com.mystaria.phantasmon.client.hub.HubAvatars.skinOf(uuid), Math.round(x), y, head);
		}
		float tx = x + head + 8;
		float ty = y + (head - 7 * snapTextScale(textScale)) / 2f;
		if (winner) {
			tx = drawText(g, "♛ ", tx, ty, textScale, STAR, true, 0f);
		}
		return drawText(g, fitText(name == null ? "?" : name, 190, textScale, true, 0f), tx, ty, textScale, winner ? WHITE : TEXT2, true, 0f);
	}

	private void renderDetail(GuiGraphics g, double mx, double my) {
		ReplayEntry entry = entry();
		String title = entry == null ? Component.translatable("phantasmon.replay.detail").getString()
				: entry.title != null && !entry.title.isEmpty() ? entry.title : entry.playerAName + " vs " + entry.playerBName;
		renderRailFrame(g, DETAIL_X, LIST_Y, DETAIL_W, LIST_H, title, null);
		if (entry == null) {
			drawCentered(g, Component.translatable("phantasmon.replay.pick").getString(), DETAIL_X + DETAIL_W / 2f, LIST_Y + LIST_H / 2f,
					2f, DIM, false, 0f);
			return;
		}
		renderScene(g, entry);

		// When, how long, what format; then the result.
		ZonedDateTime when = playedAt(entry);
		String info = (when == null ? "" : when.format(DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", locale()))) + "   ·   "
				+ Component.translatable("phantasmon.replay.turns_long", entry.turns, duration(entry.durationMs)).getString()
				+ "   ·   " + formatLabel(entry.format)
				// Its real size, to set the caps from real battles (spec §3).
				+ (entry.sizeBytes > 0 ? "   ·   " + String.format(Locale.ROOT, "%.0f Ko", entry.sizeBytes / 1024f) : "");
		drawText(g, fitText(info, IN_W, 2f, false, 0f), IN_X, INFO_Y, 2f, WHITE, false, 0f);
		String result;
		int resultColor;
		if (entry.interrupted) {
			result = Component.translatable("phantasmon.replay.result.interrupted").getString();
			resultColor = ERROR_TEXT;
		} else if (entry.winnerUuid == null) {
			result = Component.translatable("phantasmon.replay.result.draw").getString();
			resultColor = MUTED;
		} else {
			String winner = entry.winnerUuid.equals(entry.playerAUuid) ? entry.playerAName : entry.playerBName;
			result = Component.translatable("phantasmon.replay.result.won", winner).getString();
			resultColor = STAR;
		}
		if (entry.sharedByName != null) {
			result += "   ·   " + Component.translatable("phantasmon.replay.from", entry.sharedByName).getString();
		}
		float resultRoom = IN_W;
		if (ReplayClient.otherVersion(entry.versions)) {
			// Recorded with another Cobblemon or Showtime: it plays all the same, but may look different.
			String warning = Component.translatable("phantasmon.replay.other_version").getString();
			float warningWidth = textWidth(warning, 1.5f, false, 0f);
			drawText(g, warning, IN_X + IN_W - warningWidth, INFO_Y + 26, 1.5f, ERROR_TEXT, false, 0f);
			resultRoom = IN_W - warningWidth - 20;
		}
		drawText(g, fitText(result, resultRoom, 1.5f, false, 0f), IN_X, INFO_Y + 26, 1.5f, resultColor, false, 0f);

		renderTeam(g, entry, "a", entry.playerAUuid, entry.playerAName, TEAM_A_Y);
		renderTeam(g, entry, "b", entry.playerBUuid, entry.playerBName, TEAM_B_Y);

		// Launch: a light sweeping across it and a breathing glow, to call the eye.
		boolean launchHovered = inside(mx, my, launchX(), LAUNCH_Y, IN_W, LAUNCH_H);
		float breath = 0.25f + 0.2f * (float) Math.sin(clockSeconds() * 2.4f);
		glowOutside(g, launchX(), LAUNCH_Y, IN_W, LAUNCH_H, palette().accent() & 0xFFFFFF, launchHovered ? 0.6f : breath, 8);
		renderPrimaryButtonFrame(g, launchX(), LAUNCH_Y, IN_W, LAUNCH_H, launchHovered, true);
		renderGlint(g, launchX() + 2, LAUNCH_Y + 2, IN_W - 4, LAUNCH_H - 4, 3.2f, 0f, 0xFFFFFF);
		drawCentered(g, "▶  " + upper(Component.translatable("phantasmon.replay.launch").getString()), launchX() + IN_W / 2f,
				LAUNCH_Y + (LAUNCH_H - 7 * snapTextScale(2.5f)) / 2f, 2.5f, WHITE, true, 2f);

		String[] keys = { "phantasmon.replay.share", "phantasmon.replay.rename",
				entry.favourite ? "phantasmon.replay.unfavourite" : "phantasmon.replay.favourite", "phantasmon.replay.delete" };
		for (int i = 0; i < keys.length; i++) {
			renderButton(g, actionX(i), ACTIONS_Y, ACTION_W, ACTION_H, keys[i], i == 3,
					inside(mx, my, actionX(i), ACTIONS_Y, ACTION_W, ACTION_H), 1.5f);
		}
	}

	/** The scene's picture: the League Reborn field, else the lobby's ambiance (preset, ambiance or stadium). */
	private void renderScene(GuiGraphics g, ReplayEntry entry) {
		String[] scene = (entry.scene == null ? "none|none" : entry.scene).split("\\|", 2);
		String ambiance = scene.length > 0 && !"none".equals(scene[0]) ? scene[0] : null;
		String fieldId = scene.length > 1 && !"none".equals(scene[1]) ? scene[1] : null;
		LobbyPreviews.Preview preview = fieldId != null ? LobbyPreviews.get("field", fieldId) : null;
		for (String kind : new String[] { "preset", "ambiance", "stadium" }) {
			if (preview == null && ambiance != null) {
				preview = LobbyPreviews.get(kind, ambiance);
			}
		}
		blackBorder(g, IN_X, IMG_Y, IN_W, IMG_H, palette().black());
		if (preview != null) {
			float s = Math.max((float) IN_W / preview.width(), (float) IMG_H / preview.height());
			int u = Math.round((preview.width() - IN_W / s) / 2f);
			int v = Math.round((preview.height() - IMG_H / s) / 2f);
			RenderSystem.enableBlend();
			g.blit(preview.texture(), IN_X, IMG_Y, IN_W, IMG_H, u, v, Math.round(IN_W / s), Math.round(IMG_H / s), preview.width(),
					preview.height());
		} else {
			// No scene of its own (each player saw theirs): a backdrop with drifting dust.
			g.fillGradient(IN_X, IMG_Y, IN_X + IN_W, IMG_Y + IMG_H, 0xFF14232B, 0xFF05080C);
			renderDust(g, IN_X, IMG_Y, IN_W, IMG_H, 7, CYAN);
			drawCentered(g, Component.translatable("phantasmon.replay.no_scene").getString(), IN_X + IN_W / 2f,
					IMG_Y + IMG_H / 2f - 7, 2f, 0x60FFFFFF, false, 0f);
		}
		g.fillGradient(IN_X, IMG_Y + IMG_H - 60, IN_X + IN_W, IMG_Y + IMG_H, 0x00000000, 0xC0000000);
		// Both heads over the picture, facing each other.
		renderPlayer(g, entry.playerAUuid, entry.playerAName, entry.playerAUuid != null && entry.playerAUuid.equals(entry.winnerUuid),
				IN_X + 14, IMG_Y + IMG_H - 46, 36, 2f);
		String b = entry.playerBName == null ? "?" : entry.playerBName;
		boolean bWon = entry.playerBUuid != null && entry.playerBUuid.equals(entry.winnerUuid);
		float bWidth = textWidth((bWon ? "♛ " : "") + fitText(b, 190, 2f, true, 0f), 2f, true, 0f) + 36 + 8;
		renderPlayer(g, entry.playerBUuid, b, bWon, IN_X + IN_W - 14 - bWidth, IMG_Y + IMG_H - 46, 36, 2f);
		raisedEdge(g, IN_X, IMG_Y, IN_W, IMG_H);
	}

	@SuppressWarnings("unchecked")
	private void renderTeam(GuiGraphics g, ReplayEntry entry, String side, UUID uuid, String name, int y) {
		renderPlayer(g, uuid, name, uuid != null && uuid.equals(entry.winnerUuid), IN_X, y, 18, 1.5f);
		Object raw = entry.teams == null ? null : entry.teams.get(side);
		List<Object> team = raw instanceof List<?> list ? (List<Object>) list : List.of();
		int top = y + TEAM_LABEL_H;
		var p = palette();
		for (int i = 0; i < 6; i++) {
			int x = IN_X + i * (CELL_W + CELL_GAP);
			blackBorder(g, x, top, CELL_W, CELL_H, p.black());
			g.fill(x, top, x + CELL_W, top + CELL_H, p.panel());
			sunkenEdge(g, x, top, CELL_W, CELL_H);
			if (i >= team.size() || !(team.get(i) instanceof Map<?, ?> mon)) {
				continue;
			}
			String species = String.valueOf(mon.get("species"));
			species = species.contains(":") ? species.substring(species.indexOf(':') + 1) : species;
			String form = mon.get("form") == null ? null : mon.get("form").toString();
			boolean shiny = Boolean.TRUE.equals(mon.get("shiny"));
			g.flush();
			enableCanvasScissor(g, x + 1, top + 1, CELL_W - 2, CELL_H - 2);
			PokemonGuiRendering.renderModel(g, species, form, shiny, null, x + CELL_W / 2f,
					slotModelAnchorY(top + 4 + 78 / 2f, CELL_MODEL_SCALE), CELL_MODEL_SCALE);
			g.disableScissor();
			if (shiny) {
				drawText(g, "★", x + 5, top + 5, 1f, STAR, true, 0f);
			}
			Object level = mon.get("level");
			if (level instanceof Number number) {
				String text = Component.translatable("phantasmon.trade.screen.level_short", number.intValue()).getString();
				drawText(g, text, x + CELL_W - 5 - textWidth(text, 1f, false, 0f), top + 5, 1f, SLOT_TOP, false, 0f);
			}
			if (mon.get("item") != null) {
				PokemonGuiRendering.renderHeldItem(g, mon.get("item").toString(), x + CELL_W - 22, top + CELL_H - 22, 18);
			}
		}
	}

	private void renderModal(GuiGraphics g, int mouseX, int mouseY) {
		beginModalLayer(g, 1f);
		double mx = toCanvasX(mouseX);
		double my = toCanvasY(mouseY);
		renderModalCard(g, MODAL_X, MODAL_Y, MODAL_W, MODAL_H, 1f);
		ReplayEntry entry = entry();
		String who = entry == null ? "?" : entry.playerAName + " vs " + entry.playerBName;
		String titleKey = switch (modal) {
			case SHARE -> "phantasmon.replay.share_title";
			case RENAME -> "phantasmon.replay.rename_title";
			default -> "phantasmon.replay.delete_title";
		};
		drawCentered(g, fitText(upper(Component.translatable(titleKey).getString()), MODAL_W - 60, 2f, true, 2f), MODAL_X + MODAL_W / 2f,
				MODAL_Y + 28, 2f, TITLE, true, 2f);
		drawCentered(g, fitText(who, MODAL_W - 60, 2f, false, 0f), MODAL_X + MODAL_W / 2f, MODAL_Y + 62, 2f, TEXT2, false, 0f);
		if (modal == Modal.DELETE) {
			for (int i = 0; i < 2; i++) {
				String line = Component.translatable(i == 0 ? "phantasmon.replay.delete_text" : "phantasmon.replay.delete_text2").getString();
				drawCentered(g, fitText(line, MODAL_W - 60, 2f, false, 0f), MODAL_X + MODAL_W / 2f, FIELD_Y + 4 + i * 30, 2f, MUTED,
						false, 0f);
			}
		} else {
			blackBorder(g, FIELD_X, FIELD_Y, FIELD_W, FIELD_H, CYAN);
			g.fill(FIELD_X, FIELD_Y, FIELD_X + FIELD_W, FIELD_Y + FIELD_H, INFO_BOX_BG);
			String hint = Component.translatable(modal == Modal.SHARE ? "phantasmon.replay.share_field" : "phantasmon.replay.rename_field")
					.getString();
			float textY = FIELD_Y + (FIELD_H - 14) / 2f;
			float end = drawText(g, fitText(field.isEmpty() ? hint : field, FIELD_W - 30, 2f, false, 0f), FIELD_X + 10, textY, 2f,
					field.isEmpty() ? DIM : WHITE, false, 0f);
			if ((System.currentTimeMillis() / 500) % 2 == 0) {
				drawText(g, "_", field.isEmpty() ? FIELD_X + 10 : end + 2, textY, 2f, CYAN, false, 0f);
			}
			if (modal == Modal.SHARE) {
				float sx = FIELD_X;
				for (String name : suggestions()) {
					int w = Math.round(textWidth(name, 2f, false, 0f)) + 24;
					boolean hot = inside(mx, my, Math.round(sx), SUGGESTION_Y, w, SUGGESTION_H);
					renderPrimaryButtonFrame(g, Math.round(sx), SUGGESTION_Y, w, SUGGESTION_H, hot, false);
					drawText(g, name, sx + 12, SUGGESTION_Y + 8, 2f, hot ? WHITE : CYAN, false, 0f);
					sx += w + 8;
				}
			} else {
				drawText(g, Component.translatable("phantasmon.replay.rename_hint").getString(), FIELD_X, SUGGESTION_Y + 6, 1.5f, DIM,
						false, 0f);
			}
		}
		renderButton(g, MODAL_CANCEL_X, MODAL_BUTTON_Y, MODAL_BUTTON_W, MODAL_BUTTON_H, "phantasmon.trade.screen.cancel", false,
				inside(mx, my, MODAL_CANCEL_X, MODAL_BUTTON_Y, MODAL_BUTTON_W, MODAL_BUTTON_H), 2f);
		String okKey = switch (modal) {
			case SHARE -> busy ? "phantasmon.replay.sending" : "phantasmon.replay.send";
			case RENAME -> "phantasmon.replay.rename_ok";
			default -> "phantasmon.replay.delete";
		};
		renderButton(g, MODAL_OK_X, MODAL_BUTTON_Y, MODAL_BUTTON_W, MODAL_BUTTON_H, okKey, modal == Modal.DELETE,
				inside(mx, my, MODAL_OK_X, MODAL_BUTTON_Y, MODAL_BUTTON_W, MODAL_BUTTON_H), 2f);
		endModalLayer(g);
	}

	// =====================================================================
	// Text helpers
	// =====================================================================

	private static Locale locale() {
		String code = Minecraft.getInstance().getLanguageManager().getSelected();
		return Locale.forLanguageTag(code.replace('_', '-'));
	}

	private static ZonedDateTime playedAt(ReplayEntry entry) {
		try {
			return Instant.parse(entry.playedAt).atZone(ZoneId.systemDefault());
		} catch (Exception ex) {
			return null;
		}
	}

	/** "Aujourd'hui", "Hier", or the day ("27 nov."). */
	private static String dayLabel(ZonedDateTime when) {
		if (when == null) {
			return "?";
		}
		LocalDate day = when.toLocalDate();
		LocalDate today = LocalDate.now();
		if (day.equals(today)) {
			return Component.translatable("phantasmon.replay.today").getString();
		}
		if (day.equals(today.minusDays(1))) {
			return Component.translatable("phantasmon.replay.yesterday").getString();
		}
		return when.format(DateTimeFormatter.ofPattern(day.getYear() == today.getYear() ? "d MMM" : "d MMM yy", locale()));
	}

	/** {@code m:ss}, or {@code h:mm:ss} past an hour. */
	static String duration(long millis) {
		long seconds = Math.max(0, millis / 1000);
		long hours = seconds / 3600;
		return hours > 0 ? String.format("%d:%02d:%02d", hours, seconds / 60 % 60, seconds % 60)
				: String.format("%d:%02d", seconds / 60, seconds % 60);
	}

	private static String formatLabel(String id) {
		if (id == null || id.isEmpty()) {
			return Component.translatable("phantasmon.replay.no_format").getString();
		}
		return FORMAT_NAMES.getOrDefault(id, id);
	}
}
