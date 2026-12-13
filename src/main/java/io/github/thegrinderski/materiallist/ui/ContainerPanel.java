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
 */
public final class ContainerPanel {
	private static final int W = 164;

	private ContainerPanel() {
	}

	public static void attach(Minecraft mc, AbstractContainerScreen<?> screen, ContainerTracker.Target target) {
		AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) screen;
		int left = acc.materiallist$getLeftPos();
		int top = acc.materiallist$getTopPos();
		int iw = acc.materiallist$getImageWidth();
		int ih = acc.materiallist$getImageHeight();
		int px = left + iw + 4;
		if (px + W > screen.width - 2) {
			px = left - W - 4;
		}
		if (px < 2) {
			return; // kein Platz neben dem Fenster
		}
		final int panelX = px;
		final int panelY = top;
		final int panelH = Math.max(ih, 120);

		Button link = Button.builder(Component.empty(), b -> {
			ProjectStore store = ModState.store();
			if (store.projects.isEmpty()) {
				mc.gui.setScreen(new MainScreen(null));
				return;
			}
			mc.player.sendOverlayMessage(ContainerTracker.toggleLink(target, store.active()));
		}).bounds(panelX + 4, panelY + panelH - 24, W - 8, 20).build();
		Button prev = Button.builder(Component.literal("◀"), b -> cycle(-1)).bounds(panelX + 4, panelY + 4, 14, 14).build();
		Button next = Button.builder(Component.literal("▶"), b -> cycle(1)).bounds(panelX + W - 18, panelY + 4, 14, 14).build();
		List<net.minecraft.client.gui.components.AbstractWidget> widgets = Screens.getWidgets(screen);
		widgets.add(link);
		widgets.add(prev);
		widgets.add(next);
		update(link, prev, next, target);

		ScreenEvents.afterTick(screen).register(s -> {
			ContainerTracker.onContainerTick();
			update(link, prev, next, target);
		});
		ScreenEvents.remove(screen).register(s -> {
			ContainerTracker.onContainerClosed();
			ModState.saveNow();
		});
		ScreenEvents.afterExtract(screen).register((s, g, mx, my, delta) -> {
			draw(mc, s, g, panelX, panelY, panelH, target);
			highlightInventory(screen, g, left, top);
		});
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

	private static void update(Button link, Button prev, Button next, ContainerTracker.Target target) {
		ProjectStore store = ModState.store();
		MaterialProject owner = ContainerTracker.ownerOfOpen();
		boolean many = store.projects.size() > 1 && owner == null;
		prev.visible = many;
		next.visible = many;
		if (store.projects.isEmpty()) {
			link.setMessage(Component.translatable("materiallist.panel.create_list"));
			link.setTooltip(null);
		} else if (owner != null) {
			link.setMessage(Component.translatable("materiallist.panel.unlink"));
			link.setTooltip(Tooltip.create(Component.translatable("materiallist.tooltip.unlink")));
		} else {
			link.setMessage(Component.translatable("materiallist.panel.link"));
			link.setTooltip(Tooltip.create(Component.translatable("materiallist.tooltip.link", store.active().name)));
		}
	}

	private static void draw(Minecraft mc, Screen s, GuiGraphicsExtractor g, int x, int y, int h, ContainerTracker.Target target) {
		Font font = mc.font;
		ProjectStore store = ModState.store();
		MaterialProject owner = ContainerTracker.ownerOfOpen();
		MaterialProject shown = owner != null ? owner : store.active();
		Ui.panel(g, x, y, W, h);
		Ui.header(g, x, y, W, 22);
		if (shown == null) {
			g.centeredText(font, Component.translatable("materiallist.title"), x + W / 2, y + 7, Ui.TEXT);
			int ty = y + 30;
			for (var line : font.split(Component.translatable("materiallist.panel.no_lists"), W - 12)) {
				g.text(font, line, x + 6, ty, Ui.MUTED);
				ty += 10;
			}
			return;
		}
		g.centeredText(font, Ui.fit(font, shown.name, W - 44), x + W / 2, y + 7, Ui.TEXT);
		int ty = y + 26;
		if (owner != null) {
			g.text(font, Component.translatable("materiallist.panel.is_collection"), x + 6, ty, Ui.GREEN);
		} else {
			g.text(font, Component.translatable("materiallist.panel.not_collection"), x + 6, ty, Ui.MUTED);
		}
		ty += 12;
		Ui.barWithText(g, font, x + 6, ty, W - 12, 11, shown.progress());
		ty += 15;
		if (owner != null) {
			ChestRef chest = owner.findChest(target.dimension(), target.pos().getX(), target.pos().getY(), target.pos().getZ());
			long inThis = 0;
			if (chest != null) {
				for (var r : owner.requirements) {
					inThis += Math.min(r.needed, chest.count(r.itemId));
				}
			}
			g.text(font, Component.translatable("materiallist.panel.in_this", Ui.num(inThis)), x + 6, ty, Ui.MUTED);
			ty += 12;
		}
		g.text(font, Component.translatable("materiallist.panel.missing"), x + 6, ty, Ui.MUTED);
		ty += 11;
		int maxRows = Math.max(0, (y + h - 28 - ty) / 17);
		List<Rows.Row> missing = Rows.missing(shown, maxRows);
		if (missing.isEmpty()) {
			g.text(font, Component.translatable("materiallist.panel.all_done"), x + 6, ty + 2, Ui.GREEN);
		}
		for (Rows.Row r : missing) {
			g.item(r.stack(), x + 5, ty);
			String amount = Ui.num(r.missing());
			int aw = font.width(amount);
			g.text(font, Ui.fit(font, r.name(), W - 32 - aw - 4), x + 24, ty + 4, Ui.TEXT);
			g.text(font, amount, x + W - 6 - aw, ty + 4, Ui.RED);
			ty += 17;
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
