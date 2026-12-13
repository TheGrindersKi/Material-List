package io.github.thegrinderski.materiallist.ui;

import io.github.thegrinderski.materiallist.ModState;
import io.github.thegrinderski.materiallist.core.MaterialProject;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** Kleines Fenster zum Umbenennen einer Liste. */
public class RenameScreen extends Screen {
	private final Screen parent;
	private final MaterialProject project;
	private EditBox box;

	public RenameScreen(Screen parent, MaterialProject project) {
		super(Component.translatable("materiallist.rename.title"));
		this.parent = parent;
		this.project = project;
	}

	@Override
	protected void init() {
		int w = Math.min(260, width - 40);
		int x = width / 2 - w / 2;
		int y = height / 2 - 20;
		box = new EditBox(font, x, y, w, 20, Component.translatable("materiallist.import.name"));
		box.setMaxLength(64);
		box.setValue(project.name);
		addRenderableWidget(box);
		setInitialFocus(box);
		addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> apply()).bounds(x, y + 28, w / 2 - 2, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose()).bounds(x + w / 2 + 2, y + 28, w / 2 - 2, 20).build());
	}

	private void apply() {
		String v = box.getValue().trim();
		if (!v.isEmpty()) {
			project.name = v;
			ModState.markDirty();
		}
		onClose();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == 257 || event.key() == 335) { // Enter
			apply();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		int w = Math.min(280, width - 30);
		Ui.panel(g, width / 2 - w / 2, height / 2 - 46, w, 104);
		g.centeredText(font, title, width / 2, height / 2 - 38, Ui.TEXT);
		super.extractRenderState(g, mx, my, a);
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
