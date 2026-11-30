package com.mystaria.phantasmon.client.replay;

import com.mystaria.phantasmon.client.gui.menu.MenuUi;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

/**
 * Drawing in screen pixels instead of GUI pixels, as the PC screen draws (2026-11-30): its edges are one screen pixel
 * thin and its text two screen pixels per font pixel, where GUI pixels (three screen pixels at GUI scale 3) made the
 * replay bar look coarse. Between {@link #begin} and {@link #end}, coordinates are "fine" pixels: one screen pixel each,
 * two above a 1080p height so the bar keeps its size on large screens.
 */
final class FinePaint {

	static final int SHINE = 0x30FFFFFF;
	static final int SHADE = 0x50000000;
	private static final ResourceLocation UNIFORM = ResourceLocation.withDefaultNamespace("uniform");

	private FinePaint() {
	}

	/** Screen pixels per fine pixel. */
	static int unit() {
		return Math.max(1, Math.round(Minecraft.getInstance().getWindow().getHeight() / 1080f));
	}

	/** Fine pixels per GUI pixel: a GUI coordinate times this is a fine one. */
	static double perGui() {
		return Minecraft.getInstance().getWindow().getGuiScale() / unit();
	}

	static void begin(GuiGraphics g) {
		float scale = (float) (1.0 / perGui());
		g.pose().pushPose();
		g.pose().scale(scale, scale, 1f);
	}

	static void end(GuiGraphics g) {
		g.pose().popPose();
	}

	// ---- Relief (PhantasmonCanvasScreen's, one fine pixel thick) ----

	/** A border around the box, outside it. */
	static void border(GuiGraphics g, int x, int y, int w, int h, int color) {
		g.fill(x - 1, y - 1, x + w + 1, y, color);
		g.fill(x - 1, y + h, x + w + 1, y + h + 1, color);
		g.fill(x - 1, y, x, y + h, color);
		g.fill(x + w, y, x + w + 1, y + h, color);
	}

	/** Light on top and left, shade below and right: the shape stands out. */
	static void raised(GuiGraphics g, int x, int y, int w, int h) {
		g.fill(x, y, x + w, y + 1, SHINE);
		g.fill(x, y + 1, x + 1, y + h, SHINE);
		g.fill(x, y + h - 1, x + w, y + h, SHADE);
		g.fill(x + w - 1, y, x + w, y + h - 1, SHADE);
	}

	/** Shade on top and left, light below and right: the shape sinks in. */
	static void sunken(GuiGraphics g, int x, int y, int w, int h) {
		g.fill(x, y, x + w, y + 1, SHADE);
		g.fill(x, y + 1, x + 1, y + h, SHADE);
		g.fill(x, y + h - 1, x + w, y + h, SHINE);
		g.fill(x + w - 1, y, x + w, y + h - 1, SHINE);
	}

	/** The PC's fine grid of dots. */
	static void dots(GuiGraphics g, int x, int y, int w, int h) {
		int color = MenuUi.p().dots();
		for (int dy = 14; dy < h - 4; dy += 28) {
			for (int dx = 14; dx < w - 4; dx += 28) {
				g.fill(x + dx, y + dy, x + dx + 2, y + dy + 2, color);
			}
		}
	}

	/** A PC button's frame: black rim, a vertical gradient, raised. */
	static void key(GuiGraphics g, int x, int y, int w, int h, int top, int bottom) {
		border(g, x, y, w, h, MenuUi.p().black());
		g.fillGradient(x, y, x + w, y + h, top, bottom);
		raised(g, x, y, w, h);
	}

	// ---- Text: scale 1 in Minecraft's font, scale 2 in Cobblemon's uniform font (as the PC) ----

	private static MutableComponent styled(String text, int scale, boolean bold) {
		MutableComponent component = Component.literal(text);
		if (scale >= 2) {
			component = component.withStyle(style -> style.withFont(UNIFORM));
		}
		return bold ? component.withStyle(ChatFormatting.BOLD) : component;
	}

	/** Drawn width in fine pixels, letter spacing included. */
	static int width(String text, int scale, boolean bold, int spacing) {
		if (text == null || text.isEmpty()) {
			return 0;
		}
		Font font = Minecraft.getInstance().font;
		int glyphs = text.codePointCount(0, text.length());
		if (spacing <= 0) {
			return font.width(styled(text, scale, bold)) * scale;
		}
		int total = 0;
		for (int i = 0; i < text.length(); ) {
			int codePoint = text.codePointAt(i);
			total += font.width(styled(new String(Character.toChars(codePoint)), scale, bold)) * scale;
			i += Character.charCount(codePoint);
		}
		return total + spacing * (glyphs - 1);
	}

	/** {@code text} with its glyph top at {@code y}; returns where it ends. */
	static int text(GuiGraphics g, String text, int x, int y, int scale, int color, boolean bold, int spacing) {
		if (text == null || text.isEmpty()) {
			return x;
		}
		Font font = Minecraft.getInstance().font;
		g.pose().pushPose();
		g.pose().translate(x, y, 0);
		g.pose().scale(scale, scale, 1f);
		if (spacing <= 0) {
			g.drawString(font, styled(text, scale, bold), 0, 0, color, false);
		} else {
			float cursor = 0;
			for (int i = 0; i < text.length(); ) {
				int codePoint = text.codePointAt(i);
				MutableComponent glyph = styled(new String(Character.toChars(codePoint)), scale, bold);
				g.pose().pushPose();
				g.pose().translate(cursor, 0, 0);
				g.drawString(font, glyph, 0, 0, color, false);
				g.pose().popPose();
				cursor += font.width(glyph) + spacing / (float) scale;
				i += Character.charCount(codePoint);
			}
		}
		g.pose().popPose();
		return x + width(text, scale, bold, spacing);
	}

	static void centered(GuiGraphics g, String text, int centerX, int y, int scale, int color, boolean bold, int spacing) {
		text(g, text, centerX - width(text, scale, bold, spacing) / 2, y, scale, color, bold, spacing);
	}

	/** Cut with "…" only when it does not fit {@code max} fine pixels. */
	static String fit(String text, int max, int scale, boolean bold, int spacing) {
		if (width(text, scale, bold, spacing) <= max) {
			return text;
		}
		String cut = text;
		while (!cut.isEmpty() && width(cut + "…", scale, bold, spacing) > max) {
			cut = cut.substring(0, cut.length() - 1);
		}
		return cut.stripTrailing() + "…";
	}

	// ---- Icons ----

	/** A triangle pointing right (or left), {@code size * 2 + 1} high, its middle at {@code cy}, its flat side at {@code x}. */
	static void triangle(GuiGraphics g, int x, int cy, int size, boolean pointsRight, int color) {
		for (int row = -size; row <= size; row++) {
			int w = size + 1 - Math.abs(row);
			if (pointsRight) {
				g.fill(x, cy + row, x + w, cy + row + 1, color);
			} else {
				g.fill(x + size + 1 - w, cy + row, x + size + 1, cy + row + 1, color);
			}
		}
	}

	/** A cross {@code size} wide, two pixels thick, centred on ({@code cx}, {@code cy}). */
	static void cross(GuiGraphics g, int cx, int cy, int size, int color) {
		int half = size / 2;
		for (int i = 0; i < size; i++) {
			g.fill(cx - half + i, cy - half + i, cx - half + i + 2, cy - half + i + 1, color);
			g.fill(cx + half - i - 2, cy - half + i, cx + half - i, cy - half + i + 1, color);
		}
	}
}
