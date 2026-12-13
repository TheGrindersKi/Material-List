package io.github.thegrinderski.materiallist.ui;

import io.github.thegrinderski.materiallist.ContainerTracker;
import io.github.thegrinderski.materiallist.ItemNames;
import io.github.thegrinderski.materiallist.ModState;
import io.github.thegrinderski.materiallist.core.ChestRef;
import io.github.thegrinderski.materiallist.core.MaterialProject;
import io.github.thegrinderski.materiallist.core.ProjectStore;
import io.github.thegrinderski.materiallist.mixin.AbstractContainerScreenAccessor;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Seitenpanel neben Kisten, Faessern und Shulkerboxen: zeigt die Liste, den Fortschritt,
 * die fehlenden Items und einen Knopf, um die Kiste als Sammelkiste zu verknuepfen.
 * Items im eigenen Inventar, die noch gebraucht werden, werden gruen markiert.
 * Die Liste scrollt mit dem Mausrad; das Panel laesst sich ausblenden (x) und wieder einblenden (+).
 */
public final class ContainerPanel {
	/** Breite im Normalfall; bei wenig Platz (grosse GUI-Skalierung) wird das Panel schmaler. */
	private static final int FULL_W = 164;
	/** Unter dieser Breite zeigt das Panel nur Icons und Mengen. */
	private static final int COMPACT_BELOW = 150;
	private static final int MIN_W = 46;

	private ContainerPanel() {
	}

	/** Laufzustand eines geoeffneten Panels: Scrollposition und zuletzt gezeichnete Listengroesse. */
	private static final class State {
		int scroll;
		int visibleRows;
		int totalRows;
		int listTop;
		int listBottom;
	}

	private static boolean shown() {
		return ModState.settings().containerPanel;
	}

	public static void attach(Minecraft mc, AbstractContainerScreen<?> screen, ContainerTracker.Target target) {
		AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) screen;
		int left = acc.materiallist$getLeftPos();
		int top = acc.materiallist$getTopPos();
		int iw = acc.materiallist$getImageWidth();
		int ih = acc.materiallist$getImageHeight();
		// Seite mit mehr Platz waehlen, rechts bevorzugt
		int spaceRight = screen.width - (left + iw) - 6;
		int spaceLeft = left - 6;
		boolean right = spaceRight >= FULL_W || spaceRight >= spaceLeft;
		int space = right ? spaceRight : spaceLeft;
		if (space < MIN_W) {
			return; // kein Platz neben dem Fenster
		}
		final int W = Math.min(FULL_W, space);
		final boolean compact = W < COMPACT_BELOW;
		final int panelX = right ? left + iw + 4 : left - W - 4;
		final int panelY = top;
		final int panelH = Math.max(ih, 120);
		final State state = new State();

		Button link = Button.builder(Component.empty(), b -> {
			ProjectStore store = ModState.store();
			if (store.projects.isEmpty()) {
				mc.gui.setScreen(new MainScreen(null));
				return;
			}
			mc.player.sendOverlayMessage(ContainerTracker.toggleLink(target, store.active()));
		}).bounds(panelX + 4, panelY + panelH - 24, W - 8, 20).build();
		Button prev = Button.builder(Component.literal("\u25C0"), b -> {
			cycle(-1);
			state.scroll = 0;
		}).bounds(panelX + 4, panelY + 4, 14, 14).build();
		Button next = Button.builder(Component.literal("\u25B6"), b -> {
			cycle(1);
			state.scroll = 0;
		}).bounds(panelX + W - 34, panelY + 4, 14, 14).build();
		// Panel aus- und wieder einblenden, direkt in der Kistenansicht
		Button hide = Button.builder(Component.literal("\u00D7"), b -> setShown(false))
				.bounds(panelX + W - 18, panelY + 4, 14, 14)
				.tooltip(Tooltip.create(Component.translatable("materiallist.panel.hide"))).build();
		int showX = right ? left + iw + 2 : left - 18;
		Button show = Button.builder(Component.literal("+"), b -> setShown(true))
				.bounds(showX, top + 2, 16, 16)
				.tooltip(Tooltip.create(Component.translatable("materiallist.panel.show"))).build();
		List<net.minecraft.client.gui.components.AbstractWidget> widgets = Screens.getWidgets(screen);
		widgets.add(link);
		widgets.add(prev);
		widgets.add(next);
		widgets.add(hide);
		widgets.add(show);
		update(link, prev, next, hide, show, compact);

		ScreenEvents.afterTick(screen).register(s -> {
			ContainerTracker.onContainerTick();
			update(link, prev, next, hide, show, compact);
		});
		ScreenEvents.remove(screen).register(s -> {
			ContainerTracker.onContainerClosed();
			ModState.saveNow();
		});
		ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, h, v) -> {
			if (!shown() || v == 0 || !Ui.inside(mx, my, panelX, state.listTop, W, state.listBottom - state.listTop)) {
				return true;
			}
			int max = Math.max(0, state.totalRows - state.visibleRows);
			state.scroll = Math.max(0, Math.min(max, state.scroll - (int) Math.signum(v)));
			return false; // Scrollen gehoert dem Panel
		});
		ScreenEvents.afterExtract(screen).register((s, g, mx, my, delta) -> {
			if (!shown()) {
				return;
			}
			draw(mc, g, panelX, panelY, W, panelH, compact, target, mx, my, state);
			// Knoepfe liegen sonst unter dem Panel-Hintergrund: erneut obenauf zeichnen
			link.extractRenderState(g, mx, my, delta);
			hide.extractRenderState(g, mx, my, delta);
			if (prev.visible) {
				prev.extractRenderState(g, mx, my, delta);
				next.extractRenderState(g, mx, my, delta);
			}
			highlightInventory(screen, g, left, top);
		});
	}

	private static void setShown(boolean on) {
		ModState.settings().containerPanel = on;
		ModState.saveSettings();
	}

	private static void cycle(int dir) {
		ProjectStore store = ModState.store();
		if (store.projects.isEmpty() || ContainerTracker.ownerOfOpen() != null) {
			return;
		}
		int i = store.projects.indexOf(store.active());
		int n = store.projects.size();
		store.activeId = store.projects.get(((i + dir) % n + n) % n).id;
		ModState.markDirty();
	}

	private static void update(Button link, Button prev, Button next, Button hide, Button show, boolean compact) {
		boolean on = shown();
		show.visible = !on;
		hide.visible = on;
		link.visible = on;
		ProjectStore store = ModState.store();
		MaterialProject owner = ContainerTracker.ownerOfOpen();
		boolean many = on && store.projects.size() > 1 && owner == null;
		prev.visible = many;
		next.visible = many;
		if (store.projects.isEmpty()) {
			link.setMessage(Component.translatable(compact ? "materiallist.panel.create_list_short" : "materiallist.panel.create_list"));
			link.setTooltip(Tooltip.create(Component.translatable("materiallist.panel.create_list")));
		} else if (owner != null) {
			link.setMessage(Component.translatable(compact ? "materiallist.panel.unlink_short" : "materiallist.panel.unlink"));
			link.setTooltip(Tooltip.create(Component.translatable("materiallist.tooltip.unlink")));
		} else {
			link.setMessage(Component.translatable(compact ? "materiallist.panel.link_short" : "materiallist.panel.link"));
			link.setTooltip(Tooltip.create(Component.translatable("materiallist.tooltip.link", store.active().name)));
		}
	}

	private static void draw(Minecraft mc, GuiGraphicsExtractor g, int x, int y, int W, int h, boolean compact,
			ContainerTracker.Target target, int mx, int my, State state) {
		Font font = mc.font;
		ProjectStore store = ModState.store();
		MaterialProject owner = ContainerTracker.ownerOfOpen();
		MaterialProject shown = owner != null ? owner : store.active();
		Ui.panel(g, x, y, W, h);
		Ui.header(g, x, y, W, 22);
		if (shown == null) {
			g.centeredText(font, Ui.fit(font, Component.translatable("materiallist.title").getString(), W - 24), x + (W - 16) / 2, y + 7, Ui.TEXT);
			int ty = y + 30;
			for (var line : font.split(Component.translatable(compact ? "materiallist.panel.no_lists_short" : "materiallist.panel.no_lists"), W - 12)) {
				g.text(font, line, x + 6, ty, Ui.MUTED);
				ty += 10;
			}
			state.totalRows = 0;
			return;
		}
		boolean arrows = store.projects.size() > 1 && owner == null;
		int titleW = arrows ? W - 60 : W - 26;
		int titleCx = arrows ? x + 4 + 14 + (W - 4 - 14 - 34) / 2 : x + (W - 16) / 2;
		g.centeredText(font, Ui.fit(font, shown.name, titleW), titleCx, y + 7, Ui.TEXT);
		int ty = y + 26;
		if (compact) {
			// Statuspunkt statt Text: gruen = Sammelkiste, grau = nicht verknuepft
			int c = owner != null ? Ui.GREEN : Ui.MUTED;
			g.fill(x + 6, ty + 2, x + 11, ty + 7, c);
			g.text(font, Ui.fit(font, Component.translatable(owner != null ? "materiallist.panel.is_collection_short"
					: "materiallist.panel.not_collection_short").getString(), W - 20), x + 14, ty, c);
		} else if (owner != null) {
			g.text(font, Ui.fit(font, Component.translatable("materiallist.panel.is_collection").getString(), W - 12), x + 6, ty, Ui.GREEN);
		} else {
			g.text(font, Ui.fit(font, Component.translatable("materiallist.panel.not_collection").getString(), W - 12), x + 6, ty, Ui.MUTED);
		}
		ty += 12;
		Ui.barWithText(g, font, x + 6, ty, W - 12, 11, shown.progress());
		ty += 15;
		if (owner != null && !compact) {
			ChestRef chest = owner.findChest(target.dimension(), target.pos().getX(), target.pos().getY(), target.pos().getZ());
			long inThis = 0;
			if (chest != null) {
				for (var r : owner.requirements) {
					inThis += Math.min(r.needed, chest.count(r.itemId));
				}
			}
			g.text(font, Ui.fit(font, Component.translatable("materiallist.panel.in_this", Ui.num(inThis)).getString(), W - 12), x + 6, ty, Ui.MUTED);
			ty += 12;
		}
		boolean hideDone = ModState.settings().hideDone;
		List<Rows.Row> rows = Rows.overview(shown, hideDone);
		String head = Component.translatable(hideDone ? "materiallist.panel.missing" : "materiallist.panel.items").getString();
		g.text(font, Ui.fit(font, head, W - 12), x + 6, ty, Ui.MUTED);
		ty += 11;

		int maxRows = Math.max(0, (y + h - 28 - ty) / 17);
		state.totalRows = rows.size();
		state.visibleRows = maxRows;
		state.listTop = ty;
		state.listBottom = ty + maxRows * 17;
		state.scroll = Math.max(0, Math.min(state.scroll, rows.size() - maxRows));
		if (rows.isEmpty()) {
			for (var line : font.split(Component.translatable("materiallist.panel.all_done"), W - 12)) {
				g.text(font, line, x + 6, ty + 2, Ui.GREEN);
				ty += 10;
			}
			return;
		}
		boolean scrollbar = rows.size() > maxRows;
		int rowW = scrollbar ? W - 6 : W;
		for (int i = state.scroll; i < Math.min(rows.size(), state.scroll + maxRows); i++) {
			Rows.Row r = rows.get(i);
			if (Ui.inside(mx, my, x + 2, ty - 1, rowW - 4, 17)) {
				g.fill(x + 2, ty - 1, x + rowW - 2, ty + 16, Ui.ROW_HOVER);
				g.setComponentTooltipForNextFrame(font, MainScreen.tooltipFor(r, false), mx, my);
			}
			g.item(r.stack(), x + 5, ty);
			boolean done = r.done();
			String amount = done ? "\u2714" : Ui.num(r.missing());
			int aw = font.width(amount);
			int nameW = rowW - 32 - aw - 4;
			if (nameW >= 24) {
				g.text(font, Ui.fit(font, r.name(), nameW), x + 24, ty + 4, done ? 0xFFB8E6C4 : Ui.TEXT);
			}
			g.text(font, Ui.fit(font, amount, rowW - 28), x + rowW - 6 - Math.min(aw, rowW - 28), ty + 4, done ? Ui.GREEN : Ui.RED);
			ty += 17;
		}
		if (scrollbar) {
			MainScreen.drawScrollbar(g, x + W - 6, state.listTop, maxRows * 17, rows.size(), maxRows, state.scroll);
		}
	}

	/** Markiert Items im Spielerinventar, die in der Liste noch fehlen. */
	private static void highlightInventory(AbstractContainerScreen<?> screen, GuiGraphicsExtractor g, int left, int top) {
		MaterialProject owner = ContainerTracker.ownerOfOpen();
		MaterialProject shown = owner != null ? owner : ModState.store().active();
		if (shown == null) {
			return;
		}
		Set<String> needed = new HashSet<>();
		for (Rows.Row r : Rows.missing(shown, Integer.MAX_VALUE)) {
			if (r.req().itemId != null) {
				needed.add(r.req().itemId);
			}
		}
		if (needed.isEmpty()) {
			return;
		}
		for (Slot slot : screen.getMenu().slots) {
			if (!(slot.container instanceof Inventory) || !slot.hasItem()) {
				continue;
			}
			if (needed.contains(ItemNames.idOf(slot.getItem()))) {
				int sx = left + slot.x;
				int sy = top + slot.y;
				g.fill(sx, sy, sx + 16, sy + 16, 0x5544DD66);
				g.outline(sx - 1, sy - 1, 18, 18, 0xCC44DD66);
			}
		}
	}
}
