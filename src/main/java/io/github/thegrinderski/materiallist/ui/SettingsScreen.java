package io.github.thegrinderski.materiallist.ui;

import io.github.thegrinderski.materiallist.ModState;
import io.github.thegrinderski.materiallist.core.ClientSettings;
import io.github.thegrinderski.materiallist.core.MaterialProject;
import io.github.thegrinderski.materiallist.core.ProjectStore;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Einstellungen: Uebersicht oben links (an/aus, Mengen als Zahl oder als Shulker/Stacks,
 * Anzahl der Eintraege) und Markierung der Sammelkisten. Oben links laeuft eine Live-Vorschau mit.
 */
public class SettingsScreen extends Screen {
	private static final int PANEL_W = 300;
	private static final int ROW = 24;

	private final Screen parent;
	private int px;
	private int py;
	private int pw;
	private int rowsY;

	public SettingsScreen(Screen parent) {
		super(Component.translatable("materiallist.settings.title"));
		this.parent = parent;
	}

	private static ClientSettings settings() {
		return ModState.settings();
	}

	private static ProjectStore store() {
		return ModState.store();
	}

	@Override
	protected void init() {
		pw = Math.min(PANEL_W, width - 16);
		// Rechts von der Vorschau bleiben, wenn Platz ist, sonst mittig
		px = Math.max(width / 2 - pw / 2, Math.min(width - pw - 8, 280));
		py = Math.max(8, height / 2 - 100);
		int cw = Math.min(140, pw / 2 - 6);
		int cx = px + pw - 8 - cw;
		int y = py + 38;

		addRenderableWidget(Button.builder(onOff(store().hudVisible), b -> {
			store().hudVisible = !store().hudVisible;
			ModState.markDirty();
			b.setMessage(onOff(store().hudVisible));
		}).bounds(cx, y, cw, 20).build());
		y += ROW;

		addRenderableWidget(Button.builder(amountLabel(), b -> {
			settings().hudAmounts = settings().hudAmounts.next();
			ModState.saveSettings();
			b.setMessage(amountLabel());
		}).bounds(cx, y, cw, 20).tooltip(Tooltip.create(Component.translatable("materiallist.settings.amounts.tooltip"))).build());
		y += ROW;

		rowsY = y;
		addRenderableWidget(Button.builder(Component.literal("-"), b -> changeRows(-1))
				.bounds(cx, y, 20, 20).tooltip(Tooltip.create(Component.translatable("materiallist.settings.rows.tooltip"))).build());
		addRenderableWidget(Button.builder(Component.literal("+"), b -> changeRows(1))
				.bounds(cx + cw - 20, y, 20, 20).tooltip(Tooltip.create(Component.translatable("materiallist.settings.rows.tooltip"))).build());
		y += ROW + 14;

		addRenderableWidget(Button.builder(onOff(store().highlightChests), b -> {
			store().highlightChests = !store().highlightChests;
			ModState.markDirty();
			b.setMessage(onOff(store().highlightChests));
		}).bounds(cx, y, cw, 20).tooltip(Tooltip.create(Component.translatable("materiallist.tooltip.highlight"))).build());

		addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
				.bounds(px + pw / 2 - 50, py + panelH() + 6, 100, 20).build());
	}

	private int panelH() {
		return 38 + 3 * ROW + 14 + ROW + 8;
	}

	private void changeRows(int delta) {
		int step = minecraft.hasShiftDown() ? 5 : 1;
		settings().setHudRows(settings().hudRows + delta * step);
		ModState.saveSettings();
	}

	private static Component onOff(boolean on) {
		return Component.translatable(on ? "options.on" : "options.off");
	}

	private static Component amountLabel() {
		return Component.translatable("materiallist.settings.amounts." + settings().hudAmounts.name().toLowerCase());
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		if (Ui.inside(mx, my, px, rowsY - 2, pw, 24) && sy != 0) {
			changeRows(sy > 0 ? 1 : -1);
			return true;
		}
		return super.mouseScrolled(mx, my, sx, sy);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		// Live-Vorschau der Uebersicht an ihrem echten Platz
		MaterialProject p = store().active();
		if (p != null && !p.requirements.isEmpty() && store().hudVisible) {
			HudOverlay.draw(g, font, p, settings(), width, height);
		}

		Ui.panel(g, px, py, pw, panelH());
		Ui.header(g, px, py, pw, 18);
		g.centeredText(font, title, px + pw / 2, py + 5, Ui.TEXT);

		int lx = px + 10;
		int lw = pw / 2 - 10;
		int y = py + 24;
		g.text(font, Component.translatable("materiallist.settings.section_hud"), lx, y, Ui.ACCENT);
		y += 14;
		label(g, "materiallist.settings.hud_visible", lx, y, lw);
		y += ROW;
		label(g, "materiallist.settings.hud_amounts", lx, y, lw);
		y += ROW;
		label(g, "materiallist.settings.hud_rows", lx, y, lw);
		int cw = Math.min(140, pw / 2 - 6);
		int cx = px + pw - 8 - cw;
		g.centeredText(font, Component.literal(Integer.toString(settings().hudRows)), cx + cw / 2, y + 6, Ui.TEXT);
		y += ROW;
		g.text(font, Component.translatable("materiallist.settings.section_world"), lx, y + 2, Ui.ACCENT);
		y += 14;
		label(g, "materiallist.settings.highlight", lx, y, lw);

		if (p == null) {
			g.text(font, Ui.fit(font, Component.translatable("materiallist.settings.no_preview").getString(), pw - 20),
					lx, py + panelH() - 12, Ui.MUTED);
		}
		super.extractRenderState(g, mx, my, a);
	}

	private void label(GuiGraphicsExtractor g, String key, int x, int y, int w) {
		g.text(font, Ui.fit(font, Component.translatable(key).getString(), w), x, y + 6, Ui.TEXT);
	}

	@Override
	public void onClose() {
		ModState.saveSettings();
		ModState.saveNow();
		minecraft.gui.setScreen(parent);
	}
}
