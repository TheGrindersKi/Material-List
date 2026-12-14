package io.github.thegrinderski.materiallist.ui;

import io.github.thegrinderski.materiallist.core.StackCalculator;
import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Farben und Zeichenhilfen fuer ein einheitliches Aussehen. */
public final class Ui {
	public static final int BG = 0xE612161B;
	public static final int BG_SOFT = 0xCC1A2027;
	public static final int ROW_ALT = 0x22FFFFFF;
	public static final int ROW_HOVER = 0x3355C2F0;
	public static final int BORDER = 0xFF3A4450;
	public static final int HEADER = 0xFF202830;
	public static final int TEXT = 0xFFEDEFF2;
	public static final int MUTED = 0xFF98A2AD;
	public static final int ACCENT = 0xFF55C2F0;
	public static final int GREEN = 0xFF5BD27A;
	public static final int YELLOW = 0xFFF2C94C;
	public static final int RED = 0xFFEB6A6A;
	public static final int BAR_BG = 0xFF2B323A;

	private Ui() {
	}

	public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		g.fill(x, y, x + w, y + h, BG);
		g.outline(x, y, w, h, BORDER);
	}

	public static void header(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		g.fill(x + 1, y + 1, x + w - 1, y + h, HEADER);
	}

	/** Fortschrittsbalken mit Rahmen; Farbe richtet sich nach dem Fortschritt. */
	public static void bar(GuiGraphicsExtractor g, int x, int y, int w, int h, double fraction) {
		double f = Math.max(0, Math.min(1, fraction));
		g.fill(x, y, x + w, y + h, BAR_BG);
		int filled = (int) Math.round((w - 2) * f);
		if (filled > 0) {
			g.fill(x + 1, y + 1, x + 1 + filled, y + h - 1, colorFor(f));
		}
	}

	/** Balken mit zentriertem Prozenttext. */
	public static void barWithText(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, double fraction) {
		bar(g, x, y, w, h, fraction);
		String txt = percent(fraction);
		g.centeredText(font, txt, x + w / 2, y + (h - font.lineHeight) / 2 + 1, TEXT);
	}

	public static int colorFor(double fraction) {
		if (fraction >= 0.999) {
			return GREEN;
		}
		return fraction > 0 ? YELLOW : RED;
	}

	public static int colorFor(long have, long need) {
		if (have >= need) {
			return GREEN;
		}
		return have > 0 ? YELLOW : RED;
	}

	public static String percent(double fraction) {
		double f = Math.max(0, Math.min(1, fraction));
		int p = (int) Math.floor(f * 100);
		if (p == 100 && f < 1) {
			p = 99;
		}
		return p + " %";
	}

	/** Zahl mit Tausenderpunkten, z. B. 3.500. */
	public static String num(long n) {
		return String.format(Locale.GERMANY, "%,d", n);
	}

	/** Kurzform wie "2 SB + 5 St + 12". */
	public static String stacks(long n, int stackSize) {
		return StackCalculator.breakdown(n, stackSize).toShortString();
	}

	/** Kuerzt Text auf eine Breite und haengt ".." an. */
	public static String fit(Font font, String s, int width) {
		if (s == null) {
			return "";
		}
		if (font.width(s) <= width) {
			return s;
		}
		return font.plainSubstrByWidth(s, Math.max(0, width - font.width(".."))) + "..";
	}

	public static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	/** "gerade eben", "vor 5 Min", "vor 2 Std" oder Datum; 0 = "noch nie". */
	public static String ago(long millis) {
		if (millis <= 0) {
			return net.minecraft.network.chat.Component.translatable("materiallist.time.never").getString();
		}
		long min = (System.currentTimeMillis() - millis) / 60000L;
		if (min < 1) {
			return net.minecraft.network.chat.Component.translatable("materiallist.time.now").getString();
		}
		if (min < 60) {
			return net.minecraft.network.chat.Component.translatable("materiallist.time.minutes", min).getString();
		}
		if (min < 24 * 60) {
			return net.minecraft.network.chat.Component.translatable("materiallist.time.hours", min / 60).getString();
		}
		return new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm").format(new java.util.Date(millis));
	}
}
