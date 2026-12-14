package io.github.thegrinderski.materiallist.ui;

import io.github.thegrinderski.materiallist.compat.SchematicSource;
import io.github.thegrinderski.materiallist.compat.Schematics;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Auswahl einer in Litematica geladenen Platzierung, zum Verknuepfen oder um daraus eine Liste zu machen. */
public class PlacementScreen extends Screen {
	public enum Mode { LINK, CREATE }

	private static final int ROW_H = 24;

	private final Screen parent;
	private final Mode mode;
	private final Consumer<SchematicSource.Placement> onPick;
	private List<SchematicSource.Placement> placements = List.of();
	private int px;
	private int py;
	private int pw;
	private int ph;
	private int scroll;

	public PlacementScreen(Screen parent, Mode mode, Consumer<SchematicSource.Placement> onPick) {
		super(Component.translatable(mode == Mode.LINK ? "materiallist.placement.title_link" : "materiallist.placement.title_create"));
		this.parent = parent;
		this.mode = mode;
		this.onPick = onPick;
	}

	@Override
	protected void init() {
		SchematicSource src = Schematics.get();
		placements = src == null ? List.of() : src.placements();
		pw = Math.min(320, width - 16);
		ph = Math.min(height - 70, 44 + Math.max(3, placements.size()) * ROW_H);
		px = width / 2 - pw / 2;
		py = Math.max(8, height / 2 - ph / 2 - 12);
		addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> onClose())
				.bounds(width / 2 - 50, py + ph + 6, 100, 20).build());
	}

	private int listTop() {
		return py + 36;
	}

	private int visible() {
		return Math.max(1, (py + ph - 4 - listTop()) / ROW_H);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		Ui.panel(g, px, py, pw, ph);
		Ui.header(g, px, py, pw, 18);
		g.centeredText(font, title, width / 2, py + 5, Ui.TEXT);
		String hint = Component.translatable(mode == Mode.LINK ? "materiallist.placement.hint_link" : "materiallist.placement.hint_create").getString();
		g.text(font, Ui.fit(font, hint, pw - 16), px + 8, py + 23, Ui.MUTED);

		if (placements.isEmpty()) {
			int ty = listTop() + 8;
			String key = Schematics.available() ? "materiallist.placement.none" : "materiallist.sync.no_litematica";
			for (var line : font.split(Component.translatable(key), pw - 24)) {
				g.centeredText(font, line, width / 2, ty, Ui.TEXT);
				ty += 10;
			}
		}
		int y = listTop();
		int n = visible();
		for (int i = scroll; i < Math.min(placements.size(), scroll + n); i++) {
			SchematicSource.Placement pl = placements.get(i);
			boolean hover = Ui.inside(mx, my, px + 4, y, pw - 8, ROW_H - 2);
			g.fill(px + 4, y, px + pw - 4, y + ROW_H - 2, hover ? Ui.ROW_HOVER : Ui.ROW_ALT);
			g.item(new ItemStack(Items.PAPER), px + 8, y + 3);
			g.text(font, Ui.fit(font, pl.name(), pw - 40), px + 28, y + 3, pl.enabled() ? Ui.TEXT : Ui.MUTED);
			String sub = Component.translatable(pl.enabled() ? "materiallist.placement.origin" : "materiallist.placement.origin_disabled",
					pl.x(), pl.y(), pl.z()).getString();
			g.text(font, Ui.fit(font, sub, pw - 40), px + 28, y + 13, Ui.MUTED);
			y += ROW_H;
		}
		MainScreen.drawScrollbar(g, px + pw - 8, listTop(), n * ROW_H, placements.size(), n, scroll);
		super.extractRenderState(g, mx, my, a);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		int y = listTop();
		for (int i = scroll; i < Math.min(placements.size(), scroll + visible()); i++) {
			if (Ui.inside(event.x(), event.y(), px + 4, y, pw - 8, ROW_H - 2)) {
				SchematicSource.Placement pl = placements.get(i);
				minecraft.gui.setScreen(parent);
				onPick.accept(pl);
				return true;
			}
			y += ROW_H;
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		int max = Math.max(0, placements.size() - visible());
		scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(sy)));
		return true;
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}
}
