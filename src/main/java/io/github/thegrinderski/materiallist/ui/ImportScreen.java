package io.github.thegrinderski.materiallist.ui;

import com.mojang.blaze3d.Blaze3D;
import io.github.thegrinderski.materiallist.ItemNames;
import io.github.thegrinderski.materiallist.MaterialListClient;
import io.github.thegrinderski.materiallist.ModState;
import io.github.thegrinderski.materiallist.SchematicSync;
import io.github.thegrinderski.materiallist.compat.Schematics;
import io.github.thegrinderski.materiallist.core.Importer;
import io.github.thegrinderski.materiallist.core.Requirement;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Import einer Litematica-Exportdatei. Zeigt Dateien aus dem Litematica-Ordner, dem Import-Ordner
 * und dem Download-Ordner; Dateien koennen auch einfach in das Fenster gezogen werden.
 */
public class ImportScreen extends Screen {
	private static final int ROW_H = 24;
	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale.GERMANY);

	private record Candidate(Path path, String folder, long modified) {
	}

	private final Screen parent;
	private final List<Candidate> files = new ArrayList<>();
	private Path selected;
	private Importer.Result preview;
	private String error;
	private String nameValue = "";
	private int scroll;
	private Button importButton;

	private int listX;
	private int listW;
	private int prevX;
	private int prevW;
	private int top;
	private int bottom;

	public ImportScreen(Screen parent) {
		this(parent, null);
	}

	public ImportScreen(Screen parent, Path preselect) {
		super(Component.translatable("materiallist.import.title"));
		this.parent = parent;
		this.selected = preselect;
	}

	static Path importDir() {
		return ModState.configDir().resolve("import");
	}

	@Override
	protected void init() {
		top = 24;
		bottom = height - 32;
		listX = 8;
		listW = Math.max(160, (width - 24) / 2);
		prevX = listX + listW + 8;
		prevW = width - prevX - 8;
		scanFiles();
		if (selected != null && preview == null) {
			select(selected);
		}

		EditBox nameBox = new EditBox(font, prevX + 6, bottom - 50, prevW - 12, 18, Component.translatable("materiallist.import.name"));
		nameBox.setMaxLength(64);
		nameBox.setValue(nameValue);
		nameBox.setResponder(s -> nameValue = s);
		nameBox.setVisible(preview != null);
		addRenderableWidget(nameBox);

		importButton = addRenderableWidget(Button.builder(Component.translatable("materiallist.button.do_import"), b -> doImport())
				.bounds(prevX + 6, bottom - 26, prevW - 12, 20).build());
		importButton.active = preview != null;

		int fy = height - 26;
		boolean lite = Schematics.available();
		int n = lite ? 4 : 3;
		int bw = Math.min(100, (width - 16 - (n - 1) * 4) / n);
		int fx = width / 2 - (n * bw + (n - 1) * 4) / 2;
		if (lite) {
			addRenderableWidget(Button.builder(Component.translatable("materiallist.button.from_litematica"), b ->
					minecraft.gui.setScreen(new PlacementScreen(this, PlacementScreen.Mode.CREATE, pl -> {
						minecraft.gui.setScreen(new MainScreen(null));
						SchematicSync.createFrom(pl, created -> { });
					}))).bounds(fx, fy, bw, 20).tooltip(Tooltip.create(Component.translatable("materiallist.tooltip.from_litematica"))).build());
			fx += bw + 4;
		}
		addRenderableWidget(Button.builder(Component.translatable("materiallist.button.open_folder"), b -> {
			try {
				Files.createDirectories(importDir());
			} catch (IOException ignored) {
				// Ordner wird beim Oeffnen sonst nur nicht gefunden
			}
			Blaze3D.openPath(importDir());
		}).bounds(fx, fy, bw, 20).tooltip(Tooltip.create(Component.translatable("materiallist.tooltip.open_folder"))).build());
		fx += bw + 4;
		addRenderableWidget(Button.builder(Component.translatable("materiallist.button.refresh"), b -> rebuildWidgets())
				.bounds(fx, fy, bw, 20).build());
		fx += bw + 4;
		addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> onClose()).bounds(fx, fy, bw, 20).build());
	}

	private void scanFiles() {
		files.clear();
		Path game = FabricLoader.getInstance().getGameDir();
		addFrom(FabricLoader.getInstance().getConfigDir().resolve("litematica"), "Litematica", true);
		addFrom(importDir(), "Import", false);
		addFrom(Path.of(System.getProperty("user.home"), "Downloads"), "Downloads", false);
		addFrom(game.resolve("schematics"), "schematics", true);
		files.sort(Comparator.comparingLong(Candidate::modified).reversed());
		if (files.size() > 200) {
			files.subList(200, files.size()).clear();
		}
	}

	private void addFrom(Path dir, String label, boolean onlyMaterialLists) {
		if (!Files.isDirectory(dir)) {
			return;
		}
		try (Stream<Path> s = Files.list(dir)) {
			s.filter(Files::isRegularFile).forEach(p -> {
				String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
				if (!(n.endsWith(".txt") || n.endsWith(".csv"))) {
					return;
				}
				if (onlyMaterialLists && !n.contains("material")) {
					return;
				}
				try {
					files.add(new Candidate(p, label, Files.getLastModifiedTime(p).toMillis()));
				} catch (IOException ignored) {
					// Datei nicht lesbar, ueberspringen
				}
			});
		} catch (IOException e) {
			MaterialListClient.LOGGER.warn("Ordner {} nicht lesbar: {}", dir, e.toString());
		}
	}

	private void select(Path path) {
		selected = path;
		error = null;
		try {
			preview = Importer.fromFile(path, ItemNames.index());
			nameValue = preview.project().name;
			if (preview.project().requirements.isEmpty()) {
				error = Component.translatable("materiallist.import.empty").getString();
				preview = null;
			}
		} catch (IOException | RuntimeException e) {
			preview = null;
			error = e.getMessage() == null ? e.toString() : e.getMessage();
		}
	}

	private void doImport() {
		if (preview == null) {
			return;
		}
		var project = preview.project();
		if (!nameValue.isBlank()) {
			project.name = nameValue.trim();
		}
		ModState.store().projects.add(project);
		ModState.store().activeId = project.id;
		ModState.markDirty();
		ModState.saveNow();
		if (parent instanceof MainScreen main) {
			main.selectProject(project);
			minecraft.gui.setScreen(main);
		} else {
			minecraft.gui.setScreen(parent);
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		g.centeredText(font, title, width / 2, 8, Ui.TEXT);
		// Dateiliste
		Ui.panel(g, listX, top, listW, bottom - top);
		Ui.header(g, listX, top, listW, 14);
		g.text(font, Component.translatable("materiallist.import.files"), listX + 6, top + 3, Ui.MUTED);
		int y0 = top + 16;
		int n = Math.max(1, (bottom - y0) / ROW_H);
		scroll = Math.max(0, Math.min(scroll, Math.max(0, files.size() - n)));
		for (int i = scroll; i < Math.min(files.size(), scroll + n); i++) {
			Candidate c = files.get(i);
			int y = y0 + (i - scroll) * ROW_H;
			boolean sel = c.path().equals(selected);
			if (sel) {
				g.fill(listX + 2, y, listX + listW - 2, y + ROW_H - 2, 0x3355C2F0);
				g.fill(listX + 2, y, listX + 4, y + ROW_H - 2, Ui.ACCENT);
			} else if (Ui.inside(mx, my, listX + 2, y, listW - 4, ROW_H - 2)) {
				g.fill(listX + 2, y, listX + listW - 2, y + ROW_H - 2, Ui.ROW_ALT);
			}
			g.text(font, Ui.fit(font, c.path().getFileName().toString(), listW - 16), listX + 8, y + 2, Ui.TEXT);
			String meta = c.folder() + "  ·  " + DATE.format(Instant.ofEpochMilli(c.modified()).atZone(ZoneId.systemDefault()));
			g.text(font, Ui.fit(font, meta, listW - 16), listX + 8, y + 12, Ui.MUTED);
		}
		if (files.isEmpty()) {
			int ty = y0 + 6;
			for (var line : font.split(Component.translatable("materiallist.import.no_files"), listW - 14)) {
				g.text(font, line, listX + 7, ty, Ui.MUTED);
				ty += 10;
			}
		}
		MainScreen.drawScrollbar(g, listX + listW - 6, y0, bottom - y0 - 1, files.size(), n, scroll);

		// Vorschau
		Ui.panel(g, prevX, top, prevW, bottom - top);
		Ui.header(g, prevX, top, prevW, 14);
		g.text(font, Component.translatable("materiallist.import.preview"), prevX + 6, top + 3, Ui.MUTED);
		if (error != null) {
			int ty = top + 24;
			for (var line : font.split(Component.literal(error), prevW - 12)) {
				g.text(font, line, prevX + 6, ty, Ui.RED);
				ty += 10;
			}
		} else if (preview == null) {
			int ty = top + 24;
			for (var line : font.split(Component.translatable("materiallist.import.hint"), prevW - 12)) {
				g.text(font, line, prevX + 6, ty, Ui.MUTED);
				ty += 10;
			}
		} else {
			var reqs = preview.project().requirements;
			long total = reqs.stream().mapToLong(r -> r.needed).sum();
			g.text(font, Component.translatable("materiallist.import.summary", reqs.size(), Ui.num(total)), prevX + 6, top + 20, Ui.TEXT);
			if (preview.unresolved() > 0) {
				g.text(font, Component.translatable("materiallist.import.unresolved", preview.unresolved()), prevX + 6, top + 32, Ui.YELLOW);
			} else {
				g.text(font, Component.translatable("materiallist.import.all_resolved"), prevX + 6, top + 32, Ui.GREEN);
			}
			int ty = top + 46;
			int maxRows = Math.max(0, (bottom - 78 - ty) / 18);
			if (reqs.size() > maxRows) {
				maxRows = Math.max(0, maxRows - 1); // Platz fuer die Zeile "... und X weitere"
			}
			for (int i = 0; i < Math.min(maxRows, reqs.size()); i++) {
				Requirement r = reqs.get(i);
				g.item(ItemNames.stack(r.itemId), prevX + 6, ty);
				String shown = r.itemId == null ? r.name : ItemNames.displayName(r.itemId, r.name);
				g.text(font, Ui.fit(font, shown, prevW - 90), prevX + 26, ty + 4, r.itemId == null ? Ui.RED : Ui.TEXT);
				String amount = Ui.num(r.needed);
				g.text(font, amount, prevX + prevW - 8 - font.width(amount), ty + 4, Ui.MUTED);
				ty += 18;
			}
			if (reqs.size() > maxRows) {
				g.text(font, Component.translatable("materiallist.import.more", reqs.size() - maxRows), prevX + 26, ty + 2, Ui.MUTED);
			}
			g.text(font, Component.translatable("materiallist.import.name"), prevX + 6, bottom - 61, Ui.MUTED);
		}
		super.extractRenderState(g, mx, my, a);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		int y0 = top + 16;
		if (Ui.inside(event.x(), event.y(), listX, y0, listW, bottom - y0)) {
			int idx = scroll + (int) ((event.y() - y0) / ROW_H);
			if (idx >= 0 && idx < files.size()) {
				select(files.get(idx).path());
				rebuildWidgets();
				if (doubleClick && preview != null) {
					doImport();
				}
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		if (Ui.inside(mx, my, listX, top, listW, bottom - top)) {
			scroll = Math.max(0, scroll - (int) Math.signum(sy) * 2);
			return true;
		}
		return super.mouseScrolled(mx, my, sx, sy);
	}

	@Override
	public void onFilesDrop(List<Path> dropped) {
		if (!dropped.isEmpty()) {
			select(dropped.get(0));
			rebuildWidgets();
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}
}
