package io.github.thegrinderski.materiallist.ui;

import io.github.thegrinderski.materiallist.ModState;
import io.github.thegrinderski.materiallist.SchematicSync;
import io.github.thegrinderski.materiallist.compat.Schematics;
import io.github.thegrinderski.materiallist.core.MaterialProject;
import io.github.thegrinderski.materiallist.core.ProjectStore;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Hauptfenster: links alle Listen, rechts die Items der gewaehlten Liste mit Fortschritt.
 */
public class MainScreen extends Screen {
	private static final int ROW_H = 20;
	private static final int LIST_ROW_H = 30;

	private final Screen parent;
	private String search = "";
	private Rows.Filter filter = Rows.Filter.ALL;
	private Rows.Sort sort = Rows.Sort.MISSING;
	private int scroll;
	private int listScroll;
	private boolean confirmDelete;
	/** Knopf "Abgleichen" (nur mit Litematica), sonst {@code null}. */
	private Button syncButton;
	private long seenSyncedAt;
	private String seenActiveId;
	private List<Rows.Row> rows = new ArrayList<>();

	// Layout
	private int leftX;
	private int leftW;
	private int rightX;
	private int rightW;
	private int top;
	private int bottom;
	private int tableY;

	public MainScreen(Screen parent) {
		super(Component.translatable("materiallist.title"));
		this.parent = parent;
	}

	private ProjectStore store() {
		return ModState.store();
	}

	@Override
	protected void init() {
		leftX = 8;
		leftW = Math.max(96, Math.min(180, width / 4));
		rightX = leftX + leftW + 8;
		rightW = width - rightX - 8;
		top = 24;
		bottom = height - 30;
		tableY = top + 70;

		MaterialProject active = store().active();
		seenActiveId = active == null ? null : active.id;
		int bw = (leftW - 4) / 2;
		int by = bottom - 44;
		addRenderableWidget(Button.builder(Component.translatable("materiallist.button.import"), b -> minecraft.gui.setScreen(new ImportScreen(this)))
				.bounds(leftX, by, leftW, 20).tooltip(Tooltip.create(Component.translatable("materiallist.tooltip.import"))).build());
		Button rename = addRenderableWidget(Button.builder(Component.translatable("materiallist.button.rename"), b -> {
			if (store().active() != null) {
				minecraft.gui.setScreen(new RenameScreen(this, store().active()));
			}
		}).bounds(leftX, by + 24, bw, 20).build());
		Button delete = addRenderableWidget(Button.builder(Component.translatable(confirmDelete ? "materiallist.button.delete_confirm" : "materiallist.button.delete"), b -> {
			MaterialProject p = store().active();
			if (p == null) {
				return;
			}
			if (!confirmDelete) {
				confirmDelete = true;
			} else {
				store().remove(p);
				ModState.markDirty();
				confirmDelete = false;
				scroll = 0;
			}
			rebuildWidgets();
		}).bounds(leftX + bw + 4, by + 24, bw, 20).build());
		rename.active = active != null;
		delete.active = active != null;

		// Abgleich mit Litematica (nur wenn installiert)
		syncButton = null;
		if (active != null && Schematics.available()) {
			int sw = Math.max(70, Math.min(120, rightW / 3));
			syncButton = addRenderableWidget(Button.builder(Component.empty(), b -> onSyncClicked())
					.bounds(rightX + rightW - sw - 6, top + 5, sw, 20).build());
			updateSyncButton();
		}

		// Suche, Filter, Sortierung (nur wenn eine Liste offen ist)
		if (active != null) {
			int cy = top + 46;
			int bwc = Math.max(56, Math.min(90, (rightW - 8) / 3));
			int searchW = Math.max(50, rightW - 2 * bwc - 8);
			EditBox searchBox = new EditBox(font, rightX, cy, searchW, 18, Component.translatable("materiallist.search"));
			searchBox.setHint(Component.translatable("materiallist.search"));
			searchBox.setValue(search);
			searchBox.setResponder(s -> {
				search = s;
				scroll = 0;
				refreshRows();
			});
			addRenderableWidget(searchBox);
			int x = rightX + searchW + 4;
			addRenderableWidget(Button.builder(filterLabel(), b -> {
				filter = Rows.Filter.values()[(filter.ordinal() + 1) % Rows.Filter.values().length];
				b.setMessage(filterLabel());
				scroll = 0;
				refreshRows();
			}).bounds(x, cy - 1, bwc, 20).build());
			addRenderableWidget(Button.builder(sortLabel(), b -> {
				sort = Rows.Sort.values()[(sort.ordinal() + 1) % Rows.Sort.values().length];
				b.setMessage(sortLabel());
				refreshRows();
			}).bounds(x + bwc + 4, cy - 1, bwc, 20).build());
		}

		// untere Leiste
		int fy = height - 26;
		int fbw = Math.max(70, Math.min(110, (width - 16 - 8) / 3));
		int fx = width / 2 - (3 * fbw + 8) / 2;
		addRenderableWidget(Button.builder(Component.translatable("materiallist.button.settings"), b -> minecraft.gui.setScreen(new SettingsScreen(this)))
				.bounds(fx, fy, fbw, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("materiallist.button.calculator"), b -> minecraft.gui.setScreen(new CalculatorScreen(this, 0, null)))
				.bounds(fx + fbw + 4, fy, fbw, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(fx + 2 * (fbw + 4), fy, fbw, 20).build());

		refreshRows();
	}

	private Component filterLabel() {
		return Component.translatable("materiallist.filter." + filter.name().toLowerCase());
	}

	private Component sortLabel() {
		return Component.translatable("materiallist.sort." + sort.name().toLowerCase());
	}

	private void refreshRows() {
		rows = Rows.build(store().active(), search, filter, sort);
		scroll = Math.max(0, Math.min(scroll, maxScroll()));
	}

	private int visibleRows() {
		return Math.max(1, (bottom - (tableY + 14)) / ROW_H);
	}

	private int maxScroll() {
		return Math.max(0, rows.size() - visibleRows());
	}

	private int visibleLists() {
		return Math.max(1, (bottom - 50 - (top + 16)) / LIST_ROW_H);
	}

	private void onSyncClicked() {
		MaterialProject p = store().active();
		if (p == null) {
			return;
		}
		if (p.placement == null || minecraft.hasShiftDown()) {
			minecraft.gui.setScreen(new PlacementScreen(this, PlacementScreen.Mode.LINK, pl -> {
				SchematicSync.link(p, pl);
				SchematicSync.start(p);
			}));
			return;
		}
		SchematicSync.start(p);
		updateSyncButton();
	}

	private void updateSyncButton() {
		MaterialProject p = store().active();
		if (syncButton == null || p == null) {
			return;
		}
		boolean running = SchematicSync.isRunning(p);
		syncButton.active = !running;
		if (running) {
			syncButton.setMessage(Component.translatable("materiallist.sync.button_running"));
			syncButton.setTooltip(Tooltip.create(Component.translatable("materiallist.sync.tooltip_running")));
		} else if (p.placement == null) {
			syncButton.setMessage(Component.translatable("materiallist.sync.button_link"));
			syncButton.setTooltip(Tooltip.create(Component.translatable("materiallist.sync.tooltip_link")));
		} else {
			syncButton.setMessage(Component.translatable("materiallist.sync.button"));
			syncButton.setTooltip(Tooltip.create(Component.translatable("materiallist.sync.tooltip",
					p.placement.name, p.placement.x, p.placement.y, p.placement.z, Ui.ago(p.syncedAt))));
		}
	}

	@Override
	public void tick() {
		MaterialProject active = store().active();
		String activeId = active == null ? null : active.id;
		if (!java.util.Objects.equals(activeId, seenActiveId)) {
			// z. B. neue Liste aus Litematica fertig: Bedienelemente neu aufbauen
			seenActiveId = activeId;
			rebuildWidgets();
		}
		updateSyncButton();
		if (active != null && active.syncedAt != seenSyncedAt) {
			seenSyncedAt = active.syncedAt;
			refreshRows();
		}
		// Kisten koennen sich waehrend das Fenster offen ist nicht aendern, aber andere Fenster koennten Daten geaendert haben
		if (minecraft.level != null && minecraft.level.getGameTime() % 20 == 0) {
			refreshRows();
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		g.centeredText(font, title, width / 2, 8, Ui.TEXT);
		drawLeft(g, mouseX, mouseY);
		drawRight(g, mouseX, mouseY);
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	private void drawLeft(GuiGraphicsExtractor g, int mx, int my) {
		int h = bottom - top;
		Ui.panel(g, leftX, top, leftW, h);
		Ui.header(g, leftX, top, leftW, 14);
		g.text(font, Component.translatable("materiallist.lists"), leftX + 6, top + 3, Ui.MUTED);

		List<MaterialProject> projects = store().projects;
		MaterialProject active = store().active();
		int y = top + 16;
		int n = visibleLists();
		listScroll = Math.max(0, Math.min(listScroll, Math.max(0, projects.size() - n)));
		for (int i = listScroll; i < Math.min(projects.size(), listScroll + n); i++) {
			MaterialProject p = projects.get(i);
			boolean sel = p == active;
			boolean hover = Ui.inside(mx, my, leftX + 2, y, leftW - 4, LIST_ROW_H - 2);
			if (sel) {
				g.fill(leftX + 2, y, leftX + leftW - 2, y + LIST_ROW_H - 2, 0x3355C2F0);
				g.fill(leftX + 2, y, leftX + 4, y + LIST_ROW_H - 2, Ui.ACCENT);
			} else if (hover) {
				g.fill(leftX + 2, y, leftX + leftW - 2, y + LIST_ROW_H - 2, Ui.ROW_ALT);
			}
			g.text(font, Ui.fit(font, p.name, leftW - 16), leftX + 8, y + 3, sel ? Ui.TEXT : 0xFFD0D6DC);
			double prog = p.progress();
			Ui.bar(g, leftX + 8, y + 15, leftW - 50, 6, prog);
			g.text(font, Ui.percent(prog), leftX + leftW - 38, y + 14, Ui.MUTED);
			y += LIST_ROW_H;
		}
		if (projects.isEmpty()) {
			int ty = top + 24;
			for (var line : font.split(Component.translatable("materiallist.no_lists_short"), leftW - 12)) {
				g.text(font, line, leftX + 6, ty, Ui.MUTED);
				ty += 10;
			}
		}
	}

	private void drawRight(GuiGraphicsExtractor g, int mx, int my) {
		int h = bottom - top;
		Ui.panel(g, rightX, top, rightW, h);
		MaterialProject p = store().active();
		if (p == null) {
			drawEmptyState(g);
			return;
		}
		// Kopf: Name, Kennzahlen, Gesamtfortschritt
		int headW = rightW - 12 - (syncButton != null ? syncButton.getWidth() + 6 : 0);
		g.text(font, Ui.fit(font, p.name, headW), rightX + 6, top + 6, Ui.TEXT);
		int done = p.completeCount();
		String info = Component.translatable("materiallist.info", done, p.requirements.size(), p.chests.size()).getString();
		if (p.placement != null) {
			// Abgleich-Stand nur, wenn er ganz passt (sonst steht er im Tooltip des Knopfs)
			String withSync = info + "  \u00B7  " + Component.translatable("materiallist.info.synced", Ui.ago(p.syncedAt)).getString();
			if (font.width(withSync) <= headW) {
				info = withSync;
			}
		}
		g.text(font, Ui.fit(font, info, headW), rightX + 6, top + 18, Ui.MUTED);
		Ui.barWithText(g, font, rightX + 6, top + 30, rightW - 12, 12, p.progress());

		// Tabellenkopf: Spalten von rechts nach links, je nach Platz (Fehlt und Benoetigt immer)
		boolean linked = p.placement != null || !p.placed.isEmpty();
		int numW = Math.max(font.width("88.888"), Math.max(font.width(Component.translatable("materiallist.col.have").getString()),
				font.width(Component.translatable("materiallist.col.placed").getString()))) + 8;
		int edge = rightX + rightW - 10;
		int colName = rightX + 26;
		int room = rightW - 26 - 70;
		boolean showHave = room >= 3 * numW;
		boolean showPlaced = linked && room >= (showHave ? 4 : 3) * numW;
		int colMissR = edge;
		int x = edge - numW;
		int colHaveR = showHave ? x : 0;
		if (showHave) {
			x -= numW;
		}
		int colPlacedR = showPlaced ? x : 0;
		if (showPlaced) {
			x -= numW;
		}
		int colNeedR = x;
		int nameW = colNeedR - numW - colName;
		Ui.header(g, rightX, tableY, rightW, 13);
		g.text(font, Component.translatable("materiallist.col.item"), colName, tableY + 3, Ui.MUTED);
		rightText(g, Component.translatable("materiallist.col.needed").getString(), colNeedR, tableY + 3, Ui.MUTED);
		if (showPlaced) {
			rightText(g, Component.translatable("materiallist.col.placed").getString(), colPlacedR, tableY + 3, Ui.MUTED);
		}
		if (showHave) {
			rightText(g, Component.translatable("materiallist.col.have").getString(), colHaveR, tableY + 3, Ui.MUTED);
		}
		rightText(g, Component.translatable("materiallist.col.missing").getString(), colMissR, tableY + 3, Ui.MUTED);

		int y0 = tableY + 14;
		int n = visibleRows();
		Rows.Row hovered = null;
		g.enableScissor(rightX + 1, y0, rightX + rightW - 1, bottom - 1);
		for (int i = scroll; i < Math.min(rows.size(), scroll + n + 1); i++) {
			Rows.Row r = rows.get(i);
			int y = y0 + (i - scroll) * ROW_H;
			boolean hover = Ui.inside(mx, my, rightX + 1, y, rightW - 8, ROW_H) && my < bottom;
			if (hover) {
				hovered = r;
				g.fill(rightX + 1, y, rightX + rightW - 7, y + ROW_H, Ui.ROW_HOVER);
			} else if ((i & 1) == 1) {
				g.fill(rightX + 1, y, rightX + rightW - 7, y + ROW_H, Ui.ROW_ALT);
			}
			g.item(r.stack(), rightX + 6, y + 2);
			int nameColor = r.req().itemId == null ? Ui.RED : (r.done() ? 0xFFB8E6C4 : Ui.TEXT);
			g.text(font, Ui.fit(font, r.name(), nameW + 4), colName, y + 3, nameColor);
			// kleiner Fortschrittsbalken unter dem Namen
			Ui.bar(g, colName, y + 13, Math.max(20, Math.min(80, nameW)), 3, r.fraction());
			rightText(g, Ui.num(r.req().needed), colNeedR, y + 6, Ui.TEXT);
			if (showPlaced) {
				rightText(g, Ui.num(r.placed()), colPlacedR, y + 6, r.placed() > 0 ? Ui.ACCENT : Ui.MUTED);
			}
			if (showHave) {
				rightText(g, Ui.num(r.inChests()), colHaveR, y + 6, Ui.colorFor(r.have(), r.req().needed));
			}
			if (r.req().itemId == null) {
				rightText(g, "?", colMissR, y + 6, Ui.RED);
			} else if (r.done()) {
				rightText(g, "\u2714", colMissR, y + 6, Ui.GREEN);
			} else {
				rightText(g, Ui.num(r.missing()), colMissR, y + 6, Ui.RED);
			}
		}
		g.disableScissor();
		if (rows.isEmpty()) {
			g.centeredText(font, Component.translatable("materiallist.no_rows"), rightX + rightW / 2, y0 + 20, Ui.MUTED);
		}
		drawScrollbar(g, rightX + rightW - 6, y0, bottom - y0 - 1, rows.size(), n, scroll);

		if (hovered != null) {
			g.setComponentTooltipForNextFrame(font, tooltipFor(hovered, true), mx, my);
		}
	}

	private void drawEmptyState(GuiGraphicsExtractor g) {
		int cx = rightX + rightW / 2;
		int y = top + (bottom - top) / 2 - 30;
		g.centeredText(font, Component.translatable("materiallist.empty.title"), cx, y, Ui.TEXT);
		y += 16;
		for (var line : font.split(Component.translatable("materiallist.empty.text"), rightW - 40)) {
			g.centeredText(font, line, cx, y, Ui.MUTED);
			y += 10;
		}
	}

	private void rightText(GuiGraphicsExtractor g, String s, int rightEdge, int y, int color) {
		g.text(font, s, rightEdge - font.width(s), y, color);
	}

	static void drawScrollbar(GuiGraphicsExtractor g, int x, int y, int h, int total, int visible, int scroll) {
		if (total <= visible) {
			return;
		}
		g.fill(x, y, x + 4, y + h, 0x44000000);
		int thumbH = Math.max(12, h * visible / total);
		int maxScroll = total - visible;
		int thumbY = y + (h - thumbH) * scroll / Math.max(1, maxScroll);
		g.fill(x, thumbY, x + 4, thumbY + thumbH, 0xFF8A96A3);
	}

	static List<Component> tooltipFor(Rows.Row r, boolean clickHint) {
		List<Component> lines = new ArrayList<>();
		lines.add(Component.literal(r.name()));
		if (r.req().itemId == null) {
			lines.add(Component.translatable("materiallist.tooltip.unknown", r.req().name).withColor(Ui.RED));
			return lines;
		}
		int ss = r.stackSize();
		lines.add(Component.translatable("materiallist.tooltip.needed", Ui.num(r.req().needed), Ui.stacks(r.req().needed, ss)).withColor(Ui.TEXT));
		long chests = r.inChests();
		lines.add((chests > 0
				? Component.translatable("materiallist.tooltip.have", Ui.num(chests), Ui.stacks(chests, ss))
				: Component.translatable("materiallist.tooltip.have_none")).withColor(Ui.colorFor(r.have(), r.req().needed)));
		if (r.placed() > 0) {
			lines.add(Component.translatable("materiallist.tooltip.placed", Ui.num(r.placed()), Ui.stacks(r.placed(), ss)).withColor(Ui.ACCENT));
		}
		if (r.missing() > 0) {
			lines.add(Component.translatable("materiallist.tooltip.missing", Ui.num(r.missing()), Ui.stacks(r.missing(), ss)).withColor(Ui.RED));
		}
		lines.add(Component.literal(r.req().itemId).withColor(0xFF6C7681));
		if (clickHint) {
			lines.add(Component.translatable("materiallist.tooltip.rightclick").withColor(0xFF6C7681));
		}
		return lines;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		double mx = event.x();
		double my = event.y();
		// Liste auswaehlen
		if (Ui.inside(mx, my, leftX, top + 16, leftW, bottom - 50 - (top + 16))) {
			int idx = listScroll + (int) ((my - (top + 16)) / LIST_ROW_H);
			List<MaterialProject> projects = store().projects;
			if (idx >= 0 && idx < projects.size()) {
				store().activeId = projects.get(idx).id;
				ModState.markDirty();
				confirmDelete = false;
				scroll = 0;
				rebuildWidgets();
				return true;
			}
		}
		// Rechtsklick auf Zeile: im Rechner oeffnen
		int y0 = tableY + 14;
		if (event.button() == 1 && Ui.inside(mx, my, rightX, y0, rightW, bottom - y0)) {
			int idx = scroll + (int) ((my - y0) / ROW_H);
			if (idx >= 0 && idx < rows.size()) {
				Rows.Row r = rows.get(idx);
				long amount = r.missing() > 0 ? r.missing() : r.req().needed;
				minecraft.gui.setScreen(new CalculatorScreen(this, amount, r.req().itemId));
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		if (Ui.inside(mx, my, leftX, top, leftW, bottom - top)) {
			listScroll = Math.max(0, listScroll - (int) Math.signum(sy));
			return true;
		}
		if (Ui.inside(mx, my, rightX, top, rightW, bottom - top)) {
			int step = minecraft.hasShiftDown() ? visibleRows() : 3;
			scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(sy) * step));
			return true;
		}
		return super.mouseScrolled(mx, my, sx, sy);
	}

	@Override
	public void onFilesDrop(List<Path> files) {
		minecraft.gui.setScreen(new ImportScreen(this, files.isEmpty() ? null : files.get(0)));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		ModState.saveNow();
		minecraft.gui.setScreen(parent);
	}

	/** Wird nach dem Import aufgerufen, um die neue Liste zu zeigen. */
	public void selectProject(MaterialProject p) {
		store().activeId = p.id;
		ModState.markDirty();
		scroll = 0;
		search = "";
	}

}
