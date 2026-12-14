package io.github.thegrinderski.materiallist;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.thegrinderski.materiallist.render.ChestHighlighter;
import io.github.thegrinderski.materiallist.ui.CalculatorScreen;
import io.github.thegrinderski.materiallist.ui.ContainerPanel;
import io.github.thegrinderski.materiallist.ui.HudOverlay;
import io.github.thegrinderski.materiallist.ui.MainScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client-Einstiegspunkt. Die Mod laeuft nur auf dem Client und schickt nichts Eigenes an den Server.
 */
public class MaterialListClient implements ClientModInitializer {
	public static final String MOD_ID = "materiallist";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static KeyMapping openKey;
	private static KeyMapping linkKey;
	private static KeyMapping hudKey;
	private static KeyMapping calcKey;
	private static KeyMapping syncKey;

	/** Taste zum Verknuepfen der Kiste unter dem Fadenkreuz (auch fuer Tests). */
	public static KeyMapping linkKey() {
		return linkKey;
	}

	public static KeyMapping openKey() {
		return openKey;
	}

	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
		openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.materiallist.open", InputConstants.KEY_M, category));
		linkKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.materiallist.link", InputConstants.KEY_K, category));
		hudKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.materiallist.hud", InputConstants.KEY_H, category));
		calcKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.materiallist.calculator", InputConstants.KEY_N, category));
		// ohne Vorbelegung: nur sinnvoll mit Litematica
		syncKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.materiallist.sync", InputConstants.UNKNOWN.getValue(), category));

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (openKey.consumeClick()) {
				mc.gui.setScreen(new MainScreen(null));
			}
			while (calcKey.consumeClick()) {
				mc.gui.setScreen(new CalculatorScreen(null, 0, null));
			}
			while (syncKey.consumeClick()) {
				var active = ModState.store().active();
				if (active != null) {
					SchematicSync.start(active);
				}
			}
			while (linkKey.consumeClick()) {
				ContainerTracker.toggleLookedAt(mc);
			}
			while (hudKey.consumeClick()) {
				var store = ModState.store();
				store.hudVisible = !store.hudVisible;
				ModState.markDirty();
				if (mc.player != null) {
					mc.player.sendOverlayMessage(Component.translatable(store.hudVisible ? "materiallist.msg.hud_on" : "materiallist.msg.hud_off"));
				}
			}
			ModState.tick();
		});

		ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> ModState.onJoin());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> ModState.onDisconnect());

		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide()) {
				ContainerTracker.onUseBlock(level, hit.getBlockPos());
			}
			return InteractionResult.PASS;
		});

		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof AbstractContainerScreen<?> acs) {
				ContainerTracker.Target t = ContainerTracker.onContainerOpened(acs.getMenu());
				if (t != null) {
					ContainerPanel.attach(mc, acs, t);
				}
			}
		});

		HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath(MOD_ID, "overview"), HudOverlay::extract);
		LevelRenderEvents.BEFORE_TRANSLUCENT_TERRAIN.register(ChestHighlighter::render);

		LOGGER.info("Material List geladen");
	}
}
