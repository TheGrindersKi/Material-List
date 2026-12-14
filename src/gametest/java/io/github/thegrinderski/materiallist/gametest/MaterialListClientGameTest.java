package io.github.thegrinderski.materiallist.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.litematica.selection.AreaSelection;
import fi.dy.masa.litematica.selection.Box;
import io.github.thegrinderski.materiallist.ItemNames;
import io.github.thegrinderski.materiallist.MaterialListClient;
import io.github.thegrinderski.materiallist.ModState;
import io.github.thegrinderski.materiallist.SchematicSync;
import io.github.thegrinderski.materiallist.compat.SchematicSource;
import io.github.thegrinderski.materiallist.compat.Schematics;
import io.github.thegrinderski.materiallist.core.ClientSettings;
import io.github.thegrinderski.materiallist.core.MaterialProject;
import io.github.thegrinderski.materiallist.mixin.AbstractContainerScreenAccessor;
import io.github.thegrinderski.materiallist.ui.CalculatorScreen;
import io.github.thegrinderski.materiallist.ui.ImportScreen;
import io.github.thegrinderski.materiallist.ui.MainScreen;
import io.github.thegrinderski.materiallist.ui.PlacementScreen;
import io.github.thegrinderski.materiallist.ui.SettingsScreen;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;

/**
 * Ende-zu-Ende-Test im echten Spiel: Liste importieren, Kisten verknuepfen, Inhalt zaehlen,
 * und von allen Fenstern Screenshots machen.
 */
@SuppressWarnings("UnstableApiUsage")
public class MaterialListClientGameTest implements FabricClientGameTest {
	private static final String CSV = String.join("\n",
			"\"Item\",\"Total\",\"Missing\",\"Available\",\"Total (sb)\",\"Missing (sb)\"",
			"\"Bruchstein\",3500,3500,0,\"2,03 SB\",\"2,03 SB\"",
			"\"Laterne\",48,48,0,\"0,06 SB\",\"0,06 SB\"",
			"\"Oak Planks\",640,640,0,\"0,37 SB\",\"0,37 SB\"",
			"\"Glas\",200,200,0,\"0,12 SB\",\"0,12 SB\"",
			"\"Stone Bricks\",1200,1200,0,\"0,69 SB\",\"0,69 SB\"",
			"\"Torch\",64,64,0,\"0,04 SB\",\"0,04 SB\"",
			"\"Fantasieblock\",10,10,0,\"0,01 SB\",\"0,01 SB\"",
			"");

	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(mc -> mc.options.guiScale().set(2));
		// Deutsch, damit die laengeren deutschen Texte im Layout geprueft werden
		context.runOnClient(mc -> {
			mc.options.languageCode = "de_de";
			mc.getLanguageManager().setSelected("de_de");
			mc.reloadResourcePacks();
		});
		context.waitTicks(2);
		context.waitFor(mc -> mc.gui.overlay() == null, 1200);
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			server.runCommand("gamerule doDaylightCycle false");
			server.runCommand("time set noon");
			server.runCommand("fill -6 99 -6 6 99 6 minecraft:smooth_stone");
			server.runCommand("fill -6 100 -6 6 104 6 minecraft:air");
			server.runCommand("setblock 0 100 3 minecraft:chest[facing=north]");
			server.runCommand("setblock 2 100 3 minecraft:barrel[facing=up]");
			server.runCommand("item replace block 0 100 3 container.0 with minecraft:cobblestone 64");
			server.runCommand("item replace block 0 100 3 container.1 with minecraft:cobblestone 64");
			server.runCommand("item replace block 0 100 3 container.2 with minecraft:shulker_box[minecraft:container=[{slot:0,item:{id:\"minecraft:lantern\",count:32}},{slot:1,item:{id:\"minecraft:cobblestone\",count:64}}]]");
			server.runCommand("item replace block 2 100 3 container.0 with minecraft:oak_planks 20");
			server.runCommand("tp @a 1 100 0 0 30");
			server.runCommand("give @a minecraft:glass 64");
			server.runCommand("give @a minecraft:stone_bricks 32");
			context.waitTicks(40);

			// 1) Leeres Hauptfenster
			context.setScreen(() -> new MainScreen(null));
			context.waitTicks(5);
			context.takeScreenshot("01-main-empty");

			// 2) Import ueber das Import-Fenster
			Path file = context.computeOnClient(mc -> {
				try {
					Path dir = ModState.configDir().resolve("import");
					Files.createDirectories(dir);
					Path f = dir.resolve("bahnhof-dach.csv");
					Files.writeString(f, CSV);
					return f;
				} catch (java.io.IOException e) {
					throw new java.io.UncheckedIOException(e);
				}
			});
			context.setScreen(() -> new ImportScreen(new MainScreen(null), file));
			context.waitTicks(5);
			context.takeScreenshot("02-import-preview");
			context.clickScreenButton("materiallist.button.do_import");
			context.waitForScreen(MainScreen.class);
			context.waitTicks(5);
			context.takeScreenshot("03-main-imported");
			context.setScreen(() -> null);

			String resolved = context.computeOnClient(mc -> {
				MaterialProject p = ModState.store().active();
				StringBuilder sb = new StringBuilder();
				p.requirements.forEach(r -> sb.append(r.name).append(" -> ").append(r.itemId).append("; "));
				return sb.toString();
			});
			MaterialListClient.LOGGER.info("GAMETEST Namen: {}", resolved);
			check(resolved.contains("Oak Planks -> minecraft:oak_planks"), "englischer Name nicht erkannt: " + resolved);
			check(resolved.contains("Fantasieblock -> null"), "Fantasieblock sollte unbekannt sein");

			// 3) Kiste per Taste verknuepfen
			context.getInput().lookAt(new BlockPos(0, 100, 3));
			context.waitTicks(2);
			context.getInput().pressKey(MaterialListClient.linkKey());
			context.waitTicks(2);

			// 4) Kiste oeffnen: Seitenpanel, Zaehlen inkl. Shulker-Inhalt
			context.getInput().pressKey(options -> options.keyUse);
			context.waitFor(mc -> mc.gui.screen() instanceof AbstractContainerScreen<?>);
			context.waitTicks(20);
			context.takeScreenshot("04-chest-panel");
			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			context.waitFor(mc -> mc.gui.screen() == null);

			// 5) Fass oeffnen und ueber den Knopf im Panel verknuepfen
			context.getInput().lookAt(new BlockPos(2, 100, 3));
			context.waitTicks(2);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitFor(mc -> mc.gui.screen() instanceof AbstractContainerScreen<?>);
			context.waitTicks(10);
			context.takeScreenshot("05-barrel-before-link");
			context.clickScreenButton("materiallist.panel.link");
			context.waitTicks(10);
			context.takeScreenshot("06-barrel-linked");
			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			context.waitFor(mc -> mc.gui.screen() == null);

			long cobble = context.computeOnClient(mc -> ModState.store().active().collected("minecraft:cobblestone"));
			long lantern = context.computeOnClient(mc -> ModState.store().active().collected("minecraft:lantern"));
			long planks = context.computeOnClient(mc -> ModState.store().active().collected("minecraft:oak_planks"));
			MaterialListClient.LOGGER.info("GAMETEST Zaehlung: cobble={} lantern={} planks={}", cobble, lantern, planks);
			check(cobble == 192, "Bruchstein sollte 192 sein (2 Stacks + 1 Stack in Shulker), ist " + cobble);
			check(lantern == 32, "Laternen in Shulker sollten 32 sein, ist " + lantern);
			check(planks == 20, "Bretter im Fass sollten 20 sein, ist " + planks);

			// 6) HUD und Kisten-Markierung in der Welt
			context.getInput().lookAt(new BlockPos(1, 100, 4));
			context.waitTicks(10);
			context.takeScreenshot("07-world-hud-highlight");

			// 7) Hauptfenster mit Fortschritt und Tooltip
			context.setScreen(() -> new MainScreen(null));
			context.waitTicks(5);
			context.takeScreenshot("08-main-progress");

			// 8) Rechner
			context.setScreen(() -> new CalculatorScreen(null, 3308, "minecraft:cobblestone"));
			context.waitTicks(5);
			context.takeScreenshot("09-calculator");
			context.setScreen(() -> null);

			// 8b) Einstellungen: Mengen als Shulker/Stacks, 8 Eintraege
			context.setScreen(() -> new SettingsScreen(new MainScreen(null)));
			context.waitTicks(5);
			context.clickScreenButton("materiallist.settings.amounts.number");
			context.runOnClient(mc -> ModState.settings().setHudRows(8));
			context.waitTicks(3);
			context.takeScreenshot("12-settings");
			check(context.computeOnClient(mc -> ModState.settings().hudAmounts) == ClientSettings.AmountMode.STACKS,
					"Mengen-Modus sollte auf Shulker/Stacks stehen");
			context.setScreen(() -> null);
			context.waitTicks(5);
			context.takeScreenshot("13-hud-stacks");
			check(context.computeOnClient(mc -> {
				try {
					return ClientSettings.load(ModState.configDir().resolve("settings.json")).hudAmounts;
				} catch (java.io.IOException e) {
					throw new java.io.UncheckedIOException(e);
				}
			}) == ClientSettings.AmountMode.STACKS, "Einstellung wurde nicht gespeichert");

			// 8c) Kistenpanel: scrollen, ausblenden, wieder einblenden
			context.getInput().lookAt(new BlockPos(0, 100, 3));
			context.waitTicks(2);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitFor(mc -> mc.gui.screen() instanceof AbstractContainerScreen<?>);
			context.waitTicks(10);
			double[] cursor = context.computeOnClient(mc -> {
				AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) mc.gui.screen();
				double scale = mc.getWindow().getGuiScale();
				int x = acc.materiallist$getLeftPos() + acc.materiallist$getImageWidth() + 4 + 60;
				int y = acc.materiallist$getTopPos() + 95;
				return new double[] {x * scale, y * scale};
			});
			context.getInput().setCursorPos(cursor[0], cursor[1]);
			context.waitTicks(2);
			context.getInput().scroll(-1);
			context.getInput().scroll(-1);
			context.waitTicks(3);
			context.takeScreenshot("14-chest-scrolled");
			context.clickScreenButton("×");
			context.waitTicks(3);
			context.takeScreenshot("15-chest-panel-hidden");
			check(!context.computeOnClient(mc -> ModState.settings().containerPanel), "Panel sollte ausgeblendet sein");
			context.clickScreenButton("+");
			context.waitTicks(3);
			check(context.computeOnClient(mc -> ModState.settings().containerPanel), "Panel sollte wieder eingeblendet sein");
			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			context.waitFor(mc -> mc.gui.screen() == null);

			// 8d) Laternen vervollstaendigen und erledigte Items einblenden
			server.runCommand("item replace block 2 100 3 container.1 with minecraft:lantern 16");
			context.getInput().lookAt(new BlockPos(2, 100, 3));
			context.waitTicks(2);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitFor(mc -> mc.gui.screen() instanceof AbstractContainerScreen<?>);
			context.waitTicks(10);
			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			context.waitFor(mc -> mc.gui.screen() == null);
			long lanternsNow = context.computeOnClient(mc -> ModState.store().active().collected("minecraft:lantern"));
			check(lanternsNow == 48, "Laternen sollten jetzt 48 sein, ist " + lanternsNow);
			context.runOnClient(mc -> {
				ModState.settings().hideDone = false;
				ModState.settings().setHudRows(10);
			});
			context.getInput().lookAt(new BlockPos(1, 100, 4));
			context.waitTicks(5);
			context.takeScreenshot("16-hud-with-done");
			context.runOnClient(mc -> ModState.settings().hideDone = true);
			context.waitTicks(2);
			context.takeScreenshot("17-hud-hide-done");

			// 8e) Litematica: Schematic aus der Welt, platzieren, Bloecke entfernen, abgleichen
			server.runCommand("fill 3 100 -5 5 100 -3 minecraft:stone_bricks");
			server.runCommand("setblock 3 101 -5 minecraft:glass");
			server.runCommand("setblock 4 101 -5 minecraft:glass");
			context.waitTicks(10);
			context.runOnClient(mc -> {
				AreaSelection area = new AreaSelection();
				area.addSubRegionBox(new Box(new BlockPos(3, 100, -5), new BlockPos(5, 101, -3), "main"), false);
				area.setExplicitOrigin(new BlockPos(3, 100, -5));
				LitematicaSchematic schem = LitematicaSchematic.createFromWorld(mc.level, area,
						new LitematicaSchematic.SchematicSaveInfo(false, true), "gametest", s -> MaterialListClient.LOGGER.info("Litematica: {}", s));
				check(schem != null, "Schematic konnte nicht erstellt werden");
				SchematicPlacement pl = SchematicPlacement.createFor(schem, new BlockPos(3, 100, -5), "testbau.litematic", true, true);
				DataManager.getSchematicPlacementManager().addSchematicPlacement(pl, false);
			});
			// 1 Steinziegel und 1 Glas wieder abbauen
			server.runCommand("setblock 4 100 -4 minecraft:air");
			server.runCommand("setblock 3 101 -5 minecraft:air");
			context.waitTicks(60);
			check(context.computeOnClient(mc -> Schematics.available()), "Litematica-Anbindung nicht verfuegbar");

			context.setScreen(() -> new PlacementScreen(new MainScreen(null), PlacementScreen.Mode.LINK, pl -> { }));
			context.waitTicks(5);
			context.takeScreenshot("18-placement-pick");
			context.setScreen(() -> null);

			context.runOnClient(mc -> {
				MaterialProject p = ModState.store().active();
				SchematicSource.Placement pl = Schematics.get().placements().get(0);
				SchematicSync.link(p, pl);
				check(SchematicSync.start(p), "Abgleich startet nicht");
			});
			context.waitFor(mc -> !SchematicSync.isRunning(ModState.store().active()), 1200);
			long placedBricks = context.computeOnClient(mc -> ModState.store().active().placedCount("minecraft:stone_bricks"));
			long placedGlass = context.computeOnClient(mc -> ModState.store().active().placedCount("minecraft:glass"));
			MaterialListClient.LOGGER.info("GAMETEST Abgleich: Steinziegel={} Glas={}", placedBricks, placedGlass);
			check(placedBricks == 8, "8 Steinziegel sollten verbaut sein, sind " + placedBricks);
			check(placedGlass == 1, "1 Glas sollte verbaut sein, ist " + placedGlass);
			context.setScreen(() -> new MainScreen(null));
			context.waitTicks(5);
			context.takeScreenshot("19-main-synced");
			context.setScreen(() -> null);

			// Liste direkt aus der Platzierung erstellen
			int before = context.computeOnClient(mc -> ModState.store().projects.size());
			context.runOnClient(mc -> SchematicSync.createFrom(Schematics.get().placements().get(0), x -> { }));
			context.waitFor(mc -> ModState.store().projects.size() == before + 1, 1200);
			String created = context.computeOnClient(mc -> {
				MaterialProject p = ModState.store().active();
				StringBuilder sb = new StringBuilder(p.name).append(": ");
				p.requirements.forEach(r -> sb.append(r.itemId).append('=').append(r.needed).append('/').append(p.placedCount(r.itemId)).append("; "));
				return sb.toString();
			});
			MaterialListClient.LOGGER.info("GAMETEST Neue Liste: {}", created);
			check(created.contains("minecraft:stone_bricks=9/8"), "Neue Liste falsch: " + created);
			check(created.contains("minecraft:glass=2/1"), "Neue Liste falsch: " + created);
			context.setScreen(() -> new MainScreen(null));
			context.waitTicks(5);
			context.takeScreenshot("20-main-from-litematica");
			context.setScreen(() -> null);

			// 9) Kompakte Darstellung bei grosser GUI-Skalierung
			context.runOnClient(mc -> mc.options.guiScale().set(4));
			context.waitTicks(5);
			context.getInput().lookAt(new BlockPos(0, 100, 3));
			context.waitTicks(2);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitFor(mc -> mc.gui.screen() instanceof AbstractContainerScreen<?>);
			context.waitTicks(10);
			context.takeScreenshot("10-chest-compact");
			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			context.waitFor(mc -> mc.gui.screen() == null);
			context.setScreen(() -> new MainScreen(null));
			context.waitTicks(5);
			context.takeScreenshot("11-main-compact");
			context.setScreen(() -> null);
			context.runOnClient(mc -> mc.options.guiScale().set(2));
		// Deutsch, damit die laengeren deutschen Texte im Layout geprueft werden
		context.runOnClient(mc -> {
			mc.options.languageCode = "de_de";
			mc.getLanguageManager().setSelected("de_de");
			mc.reloadResourcePacks();
		});
		context.waitTicks(2);
		context.waitFor(mc -> mc.gui.overlay() == null, 1200);

			// 10) Speichern und Laden
			context.runOnClient(mc -> ModState.saveNow());
			check(context.computeOnClient(mc -> ItemNames.index().size()) > 1000, "Namensindex zu klein");
		}
	}

	private static void check(boolean ok, String message) {
		if (!ok) {
			throw new AssertionError(message);
		}
	}
}
