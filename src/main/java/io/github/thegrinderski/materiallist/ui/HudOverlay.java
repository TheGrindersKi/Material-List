package io.github.thegrinderski.materiallist.ui;

import io.github.thegrinderski.materiallist.ModState;
import io.github.thegrinderski.materiallist.core.MaterialProject;
import io.github.thegrinderski.materiallist.core.ProjectStore;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Kleine Uebersicht oben links: aktive Liste, Fortschritt und die naechsten fehlenden Items. */
public final class HudOverlay {
	private static final int W = 150;
	private static final int ROWS = 5;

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
		Font font = mc.font;
		List<Rows.Row> missing = Rows.missing(p, ROWS);
		int x = 4;
		int y = 4;
		int h = 30 + Math.max(1, missing.size()) * 12;
		g.fill(x, y, x + W, y + h, 0x9010141A);
		g.fill(x, y, x + 2, y + h, Ui.ACCENT);
		g.text(font, Ui.fit(font, p.name, W - 12), x + 6, y + 4, Ui.TEXT);
		Ui.barWithText(g, font, x + 6, y + 15, W - 12, 10, p.progress());
		int ty = y + 29;
		if (missing.isEmpty()) {
			g.text(font, net.minecraft.network.chat.Component.translatable("materiallist.panel.all_done"), x + 6, ty + 1, Ui.GREEN);
			return;
		}
		for (Rows.Row r : missing) {
			g.pose().pushMatrix();
			g.pose().translate(x + 5, ty - 1);
			g.pose().scale(0.75f, 0.75f);
			g.fakeItem(r.stack(), 0, 0);
			g.pose().popMatrix();
			String amount = Ui.num(r.missing());
			int aw = font.width(amount);
			g.text(font, Ui.fit(font, r.name(), W - 26 - aw - 6), x + 20, ty + 1, 0xFFD8DDE2);
			g.text(font, amount, x + W - 6 - aw, ty + 1, Ui.RED);
			ty += 12;
		}
	}
}
