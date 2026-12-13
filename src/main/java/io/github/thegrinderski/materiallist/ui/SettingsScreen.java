package io.github.thegrinderski.materiallist.ui;

import io.github.thegrinderski.materiallist.ModState;
import io.github.thegrinderski.materiallist.core.ClientSettings;
import io.github.thegrinderski.materiallist.core.MaterialProject;
import io.github.thegrinderski.materiallist.core.ProjectStore;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Einstellungen: Uebersicht oben links (an/aus, Mengen als Zahl oder als Shulker/Stacks,
 * Anzahl der Eintraege), Panel in der Kistenansicht, erledigte Items ausblenden und Markierung
 * der Sammelkisten. Oben links laeuft eine Live-Vorschau der Uebersicht mit.
 */
public class SettingsScreen extends Screen {
	private static final int PANEL_W = 300;
	private static final int ROW = 22;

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

	/** Aufbau des Fensters: Ueberschriften und Zeilen (Beschriftung links, Bedienelement rechts). */
	private static final Object[] LAYOUT = {
		"materiallist.settings.section_hud",
		Row.HUD_VISIBLE, Row.HUD_AMOUNTS, Row.HUD_ROWS,
		"materiallist.settings.section_container",
		Row.CONTAINER_PANEL,
		"materiallist.settings.section_general",
		Row.HIDE_DONE, Row.HIGHLIGHT,
	};

	private enum Row {
		HUD_VISIBLE("materiallist.settings.hud_visible"),
		HUD_AMOUNTS("materiallist.settings.hud_amounts"),
		HUD_ROWS("materiallist.settings.hud_rows"),
		CONTAINER_PANEL("materiallist.settings.container_panel"),
		HIDE_DONE("materiallist.settings.hide_done"),
		HIGHLIGHT("materiallist.settings.highlight");

		final String key;

		Row(String key) {
			this.key = key;
		}
	}

	private static final int SECTION = 14;

	private int panelH;

	@Override
	protected void init() {
		pw = Math.min(PANEL_W, width - 16);
		panelH = 24;
		for (Object o : LAYOUT) {
			panelH += o instanceof String ? SECTION : ROW;
		}
		panelH += 4;
		// Rechts von der Vorschau bleiben, wenn Platz ist, sonst mittig
		px = Math.max(width / 2 - pw / 2, Math.min(width - pw - 8, 280));
		py = Math.max(8, Math.min(height / 2 - panelH / 2 - 12, height - panelH - 36));
		int cw = controlW();
		int cx = px + pw - 8 - cw;
		int y = py + 24;
		for (Object o : LAYOUT) {
			if (o instanceof String) {
				y += SECTION;
				continue;
			}
			addControl((Row) o, cx, y, cw);
			y += ROW;
		}
		addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
				.bounds(px + pw / 2 - 50, py + panelH + 6, 100, 20).build());
	}

	private int controlW() {
		return Math.min(140, pw / 2 - 6);
	}

	private void addControl(Row row, int cx, int y, int cw) {
		switch (row) {
			case HUD_VISIBLE -> toggle(cx, y, cw, () -> store().hudVisible, v -> {
				store().hudVisible = v;
				ModState.markDirty();
			}, null);
			case HUD_AMOUNTS -> addRenderableWidget(Button.builder(amountLabel(), b -> {
				settings().hudAmounts = settings().hudAmounts.next();
				ModState.saveSettings();
				b.setMessage(amountLabel());
			}).bounds(cx, y, cw, 20).tooltip(Tooltip.create(Component.translatable("materiallist.settings.amounts.tooltip"))).build());
			case HUD_ROWS -> {
				rowsY = y;
				Tooltip tip = Tooltip.create(Component.translatable("materiallist.settings.rows.tooltip"));
				addRenderableWidget(Button.builder(Component.literal("-"), b -> changeRows(-1)).bounds(cx, y, 20, 20).tooltip(tip).build());
				addRenderableWidget(Button.builder(Component.literal("+"), b -> changeRows(1)).bounds(cx + cw - 20, y, 20, 20).tooltip(tip).build());
			}
			case CONTAINER_PANEL -> toggle(cx, y, cw, () -> settings().containerPanel, v -> {
				settings().containerPanel = v;
				ModState.saveSettings();
			}, "materiallist.settings.container_panel.tooltip");
			case HIDE_DONE -> toggle(cx, y, cw, () -> settings().hideDone, v -> {
				settings().hideDone = v;
				ModState.saveSettings();
			}, "materiallist.settings.hide_done.tooltip");
			case HIGHLIGHT -> toggle(cx, y, cw, () -> store().highlightChests, v -> {
				store().highlightChests = v;
				ModState.markDirty();
			}, "materiallist.tooltip.highlight");
		}
	}

	private void toggle(int x, int y, int w, BooleanSupplier get, Consumer<Boolean> set, String tooltipKey) {
		Button.Builder b = Button.builder(onOff(get.getAsBoolean()), btn -> {
			set.accept(!get.getAsBoolean());
			btn.setMessage(onOff(get.getAsBoolean()));
		}).bounds(x, y, w, 20);
		if (tooltipKey != null) {
			b.tooltip(Tooltip.create(Component.translatable(tooltipKey)));
		}
		addRenderableWidget(b.build());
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

		Ui.panel(g, px, py, pw, panelH);
		Ui.header(g, px, py, pw, 18);
		g.centeredText(font, title, px + pw / 2, py + 5, Ui.TEXT);

		int lx = px + 10;
		int lw = pw / 2 - 10;
		int cw = controlW();
		int cx = px + pw - 8 - cw;
		int y = py + 24;
		for (Object o : LAYOUT) {
			if (o instanceof String key) {
				g.text(font, Component.translatable(key), lx, y + 3, Ui.ACCENT);
				y += SECTION;
				continue;
			}
			Row row = (Row) o;
			g.text(font, Ui.fit(font, Component.translatable(row.key).getString(), lw), lx, y + 6, Ui.TEXT);
			if (row == Row.HUD_ROWS) {
				g.centeredText(font, Component.literal(Integer.toString(settings().hudRows)), cx + cw / 2, y + 6, Ui.TEXT);
			}
			y += ROW;
		}
		if (p == null) {
			g.centeredText(font, Ui.fit(font, Component.translatable("materiallist.settings.no_preview").getString(), width - 20),
					width / 2, py + panelH + 30, Ui.MUTED);
		}
		super.extractRenderState(g, mx, my, a);
	}

	@Override
	public void onClose() {
		ModState.saveSettings();
		ModState.saveNow();
		minecraft.gui.setScreen(parent);
	}
}
