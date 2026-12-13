package io.github.thegrinderski.materiallist.ui;

import io.github.thegrinderski.materiallist.ItemNames;
import io.github.thegrinderski.materiallist.core.AmountParser;
import io.github.thegrinderski.materiallist.core.StackCalculator;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Rechner: Menge eingeben (auch "2 sb + 5 st + 12" oder "4*64") und sehen,
 * wie viele Shulkerboxen, Stacks und Kisten das sind.
 */
public class CalculatorScreen extends Screen {
	private static final int[] STACK_SIZES = {64, 16, 1};

	private final Screen parent;
	private final String itemId;
	private String input;
	private int stackSize;
	private long amount = -1;

	public CalculatorScreen(Screen parent, long initial, String itemId) {
		super(Component.translatable("materiallist.calc.title"));
		this.parent = parent;
		this.itemId = itemId;
		this.input = initial > 0 ? Long.toString(initial) : "";
		this.stackSize = itemId != null ? ItemNames.maxStackSize(itemId) : 64;
		recompute();
	}

	private int panelW() {
		return Math.min(320, width - 20);
	}

	private int panelX() {
		return width / 2 - panelW() / 2;
	}

	private int panelY() {
		return Math.max(10, height / 2 - 110);
	}

	@Override
	protected void init() {
		int x = panelX() + 10;
		int w = panelW() - 20;
		int y = panelY() + 46;
		EditBox box = new EditBox(font, x, y, w, 20, Component.translatable("materiallist.calc.input"));
		box.setMaxLength(48);
		box.setValue(input);
		box.setHint(Component.translatable("materiallist.calc.hint"));
		box.setResponder(s -> {
			input = s;
			recompute();
		});
		addRenderableWidget(box);
		setInitialFocus(box);

		int bw = (w - 8) / 3;
		for (int i = 0; i < STACK_SIZES.length; i++) {
			int size = STACK_SIZES[i];
			Button b = addRenderableWidget(Button.builder(Component.translatable("materiallist.calc.stack", size), btn -> {
				stackSize = size;
				recompute();
				rebuildWidgets();
			}).bounds(x + i * (bw + 4), y + 24, bw, 20).build());
			b.active = stackSize != size;
		}
		addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> onClose())
				.bounds(width / 2 - 50, panelY() + 214, 100, 20).build());
	}

	private void recompute() {
		amount = AmountParser.parse(input, stackSize);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		int px = panelX();
		int py = panelY();
		int pw = panelW();
		Ui.panel(g, px, py, pw, 208);
		Ui.header(g, px, py, pw, 18);
		g.centeredText(font, title, width / 2, py + 5, Ui.TEXT);
		if (itemId != null) {
			g.item(ItemNames.stack(itemId), px + 10, py + 23);
			g.text(font, Ui.fit(font, ItemNames.displayName(itemId, itemId), pw - 40), px + 30, py + 27, Ui.TEXT);
		} else {
			g.text(font, Component.translatable("materiallist.calc.help"), px + 10, py + 27, Ui.MUTED);
		}

		int y = py + 98;
		if (amount < 0) {
			if (!input.isBlank()) {
				g.text(font, Component.translatable("materiallist.calc.invalid"), px + 10, y, Ui.RED);
			}
		} else {
			StackCalculator.Breakdown bd = StackCalculator.breakdown(amount, stackSize);
			g.text(font, Component.translatable("materiallist.calc.items", Ui.num(amount)), px + 10, y, Ui.MUTED);
			y += 14;
			// grosse Hauptzeile
			String main = bd.toShortString();
			g.pose().pushMatrix();
			g.pose().translate(px + 10, y);
			g.pose().scale(1.5f, 1.5f);
			g.text(font, main, 0, 0, Ui.ACCENT);
			g.pose().popMatrix();
			y += 20;
			g.text(font, Component.translatable("materiallist.calc.breakdown", bd.shulkers(), bd.stacks(), bd.items()), px + 10, y, Ui.TEXT);
			y += 16;
			line(g, px, pw, y, "materiallist.calc.stacks_total", StackCalculator.slotsNeeded(amount, stackSize));
			y += 12;
			line(g, px, pw, y, "materiallist.calc.shulkers_needed", StackCalculator.shulkersNeeded(amount, stackSize));
			y += 12;
			line(g, px, pw, y, "materiallist.calc.chests_needed", StackCalculator.shulkersNeeded(amount, stackSize));
			y += 12;
			line(g, px, pw, y, "materiallist.calc.double_chests_needed", StackCalculator.doubleChestsNeeded(amount, stackSize));
		}
		super.extractRenderState(g, mx, my, a);
	}

	private void line(GuiGraphicsExtractor g, int px, int pw, int y, String key, long value) {
		g.text(font, Component.translatable(key), px + 10, y, Ui.MUTED);
		String v = Ui.num(value);
		g.text(font, v, px + pw - 10 - font.width(v), y, Ui.TEXT);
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
