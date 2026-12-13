package io.github.thegrinderski.materiallist.ui;

import io.github.thegrinderski.materiallist.ModState;
import io.github.thegrinderski.materiallist.core.ClientSettings;
import io.github.thegrinderski.materiallist.core.MaterialProject;
import io.github.thegrinderski.materiallist.core.ProjectStore;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * Kleine Uebersicht oben links: aktive Liste, Fortschritt und die naechsten fehlenden Items.
 * Anzahl der Zeilen und die Darstellung der Mengen kommen aus den Einstellungen.
 */
public final class HudOverlay {
	static final int X = 4;
	static final int Y = 4;
	private static final int MIN_W = 130;
	private static final int ROW_H = 12;

	private HudOverlay() {
	}

	public static void extract(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.gui.screen() != null) {
			return;
		}
		ProjectStore store = ModState.store();
		if (!store.hudVisible) {
			return;
		}
		MaterialProject p = store.active();
		if (p == null || p.requirements.isEmpty()) {
			return;
		}
		draw(g, mc.font, p, ModState.settings(), g.guiWidth(), g.guiHeight());
	}

	/**
	 * Zeichnet die Uebersicht oben links. Wird auch fuer die Vorschau im Einstellungsfenster benutzt.
	 *
	 * @return die rechte Kante der Uebersicht
	 */
	static int draw(GuiGraphicsExtractor g, Font font, MaterialProject p, ClientSettings settings, int screenW, int screenH) {
		int maxRows = Math.max(1, (screenH - Y - 34) / ROW_H);
		int rows = Math.min(settings.hudRows, maxRows);
		List<Rows.Row> all = Rows.overview(p, settings.hideDone);
		List<Rows.Row> missing = all.size() > rows ? all.subList(0, rows) : all;
		boolean stacks = settings.hudAmounts == ClientSettings.AmountMode.STACKS;

		// Breite an die laengste Menge anpassen, damit die Aufteilung "1 SB + 24 St + 44" passt
		int amountW = 0;
		int nameW = 0;
		for (Rows.Row r : missing) {
			amountW = Math.max(amountW, font.width(amount(r, stacks)));
			nameW = Math.max(nameW, font.width(r.name()));
		}
		int maxW = Math.max(MIN_W, screenW / 2 - X);
		int w = Math.min(maxW, Math.max(MIN_W, 20 + Math.min(nameW, 110) + 8 + amountW + 6));

		int h = 30 + Math.max(1, missing.size()) * ROW_H;
		g.fill(X, Y, X + w, Y + h, 0x9010141A);
		g.fill(X, Y, X + 2, Y + h, Ui.ACCENT);
		g.text(font, Ui.fit(font, p.name, w - 12), X + 6, Y + 4, Ui.TEXT);
		Ui.barWithText(g, font, X + 6, Y + 15, w - 12, 10, p.progress());
		int ty = Y + 29;
		if (missing.isEmpty()) {
			g.text(font, Ui.fit(font, Component.translatable("materiallist.panel.all_done").getString(), w - 12), X + 6, ty + 1, Ui.GREEN);
			return X + w;
		}
		for (Rows.Row r : missing) {
			g.pose().pushMatrix();
			g.pose().translate(X + 5, ty - 1);
			g.pose().scale(0.75f, 0.75f);
			g.fakeItem(r.stack(), 0, 0);
			g.pose().popMatrix();
			boolean done = r.done();
			String amount = Ui.fit(font, amount(r, stacks), w - 26);
			int aw = font.width(amount);
			int room = w - 26 - aw - 6;
			if (room >= 16) {
				g.text(font, Ui.fit(font, r.name(), room), X + 20, ty + 1, done ? 0xFFB8E6C4 : 0xFFD8DDE2);
			}
			g.text(font, amount, X + w - 6 - aw, ty + 1, done ? Ui.GREEN : Ui.RED);
			ty += ROW_H;
		}
		return X + w;
	}

	private static String amount(Rows.Row r, boolean stacks) {
		if (r.done()) {
			return "\u2714";
		}
		return stacks ? Ui.stacks(r.missing(), r.stackSize()) : Ui.num(r.missing());
	}
}
