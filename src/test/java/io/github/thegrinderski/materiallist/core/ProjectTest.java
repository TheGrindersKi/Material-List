package io.github.thegrinderski.materiallist.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProjectTest {
	private static NameIndex names() {
		NameIndex idx = new NameIndex();
		idx.put("Bruchstein", "minecraft:cobblestone");
		idx.put("Cobblestone", "minecraft:cobblestone");
		idx.put("Laterne", "minecraft:lantern");
		return idx;
	}

	@Test
	void progressSumsAcrossChestsAndCapsPerItem() {
		MaterialProject p = new MaterialProject("Test");
		p.requirements.add(new Requirement("Bruchstein", "minecraft:cobblestone", 100));
		p.requirements.add(new Requirement("Laterne", "minecraft:lantern", 10));
		ChestRef a = new ChestRef("minecraft:overworld", 0, 64, 0, null);
		a.contents.put("minecraft:cobblestone", 60L);
		a.contents.put("minecraft:lantern", 50L); // mehr als noetig zaehlt nur bis 10
		ChestRef b = new ChestRef("minecraft:overworld", 5, 64, 0, null);
		b.contents.put("minecraft:cobblestone", 30L);
		p.chests.add(a);
		p.chests.add(b);
		assertEquals(90, p.collected("minecraft:cobblestone"));
		assertEquals(100.0 / 110.0, p.progress(), 1e-9);
		assertEquals(1, p.completeCount());
	}

	@Test
	void doubleChestIsFoundByBothHalves() {
		int[] a = {10, 64, 5};
		int[] b = {10, 64, 6};
		int[] canon = ChestRef.canonical(b, a);
		assertSame(a, canon);
		ChestRef chest = new ChestRef("minecraft:overworld", a[0], a[1], a[2], b);
		assertTrue(chest.covers("minecraft:overworld", 10, 64, 6));
		assertTrue(chest.covers("minecraft:overworld", 10, 64, 5));
		assertFalse(chest.covers("minecraft:the_nether", 10, 64, 5));
	}

	@Test
	void importMergesDuplicatesAndCountsUnknownNames() {
		ParsedMaterialList parsed = new ParsedMaterialList("Dach", List.of(
				new MaterialListEntry("Bruchstein", 100),
				new MaterialListEntry("Cobblestone", 28),
				new MaterialListEntry("Seltsamer Block", 5)));
		Importer.Result r = Importer.build("Dach", parsed, names());
		assertEquals(2, r.project().requirements.size());
		assertEquals(128, r.project().requirements.get(0).needed);
		assertEquals(1, r.unresolved());
		assertNull(r.project().requirements.get(1).itemId);
	}

	@Test
	void storeRoundTripAndOwnership(@TempDir Path dir) throws Exception {
		ProjectStore store = new ProjectStore();
		MaterialProject p = new MaterialProject("Bahnhof");
		p.requirements.add(new Requirement("Laterne", "minecraft:lantern", 4));
		ChestRef chest = new ChestRef("minecraft:overworld", 1, 2, 3, new int[] {1, 2, 4});
		chest.contents.put("minecraft:lantern", 3L);
		p.chests.add(chest);
		store.projects.add(p);
		store.activeId = p.id;

		Path file = dir.resolve("sub/server.json");
		store.save(file);
		assertTrue(Files.exists(file));

		ProjectStore loaded = ProjectStore.load(file);
		assertEquals(1, loaded.projects.size());
		MaterialProject lp = loaded.active();
		assertNotNull(lp);
		assertEquals("Bahnhof", lp.name);
		assertEquals(3, lp.collected("minecraft:lantern"));
		assertSame(lp, loaded.ownerOf("minecraft:overworld", 1, 2, 4));
		assertTrue(loaded.unlink("minecraft:overworld", 1, 2, 4));
		assertNull(loaded.ownerOf("minecraft:overworld", 1, 2, 3));
	}

	@Test
	void importsRealFile(@TempDir Path dir) throws Exception {
		Path f = dir.resolve("material_list_2026-12-13.csv");
		Files.writeString(f, "\"Item\",\"Total\",\"Missing\",\"Available\"\n\"Laterne\",12,12,0\n");
		Importer.Result r = Importer.fromFile(f, names());
		assertEquals("material_list_2026-12-13", r.project().name);
		assertEquals("minecraft:lantern", r.project().requirements.get(0).itemId);
		assertEquals(0, r.unresolved());
	}

	@Test
	void loadMissingFileGivesEmptyStore(@TempDir Path dir) throws Exception {
		ProjectStore s = ProjectStore.load(dir.resolve("nope.json"));
		assertTrue(s.projects.isEmpty());
		assertNull(s.active());
	}

	@Test
	void placedBlocksCountTowardsProgress() {
		MaterialProject p = new MaterialProject("Test");
		p.requirements.add(new Requirement("Bruchstein", "minecraft:cobblestone", 100));
		p.requirements.add(new Requirement("Laterne", "minecraft:lantern", 10));
		ChestRef a = new ChestRef("minecraft:overworld", 0, 64, 0, null);
		a.contents.put("minecraft:cobblestone", 30L);
		p.chests.add(a);
		java.util.Map<String, long[]> sync = new java.util.HashMap<>();
		sync.put("minecraft:cobblestone", new long[] {100, 40}); // 60 verbaut
		sync.put("minecraft:lantern", new long[] {10, 10}); // nichts verbaut
		sync.put("minecraft:stone", new long[] {5, 0}); // nicht in der Liste: stoert nicht
		p.applySync(sync, 1234L);
		assertEquals(60, p.placedCount("minecraft:cobblestone"));
		assertEquals(0, p.placedCount("minecraft:lantern"));
		assertEquals(1234L, p.syncedAt);
		assertEquals(30, p.collected("minecraft:cobblestone"), "Kisten zaehlen weiter getrennt");
		assertEquals(90.0 / 110.0, p.progress(), 1e-9);
		// erneuter Abgleich ersetzt den alten Stand
		sync.put("minecraft:cobblestone", new long[] {100, 0});
		p.applySync(sync, 2000L);
		assertEquals(100, p.placedCount("minecraft:cobblestone"));
		assertEquals(1, p.completeCount());
	}

	@Test
	void placementLinkSurvivesSaveAndLoad(@TempDir Path dir) throws Exception {
		ProjectStore store = new ProjectStore();
		MaterialProject p = new MaterialProject("Bahnhof");
		p.placement = new MaterialProject.PlacementLink("abc", "bahnhof.litematic", 1, 64, -3);
		p.placed.put("minecraft:cobblestone", 42L);
		p.syncedAt = 99L;
		store.projects.add(p);
		Path f = dir.resolve("s.json");
		store.save(f);
		MaterialProject loaded = ProjectStore.load(f).projects.get(0);
		assertEquals("abc", loaded.placement.key);
		assertEquals(-3, loaded.placement.z);
		assertEquals(42L, loaded.placedCount("minecraft:cobblestone"));
		assertEquals(99L, loaded.syncedAt);
	}

	@Test
	void oldFilesWithoutPlacementStillLoad(@TempDir Path dir) throws Exception {
		Path f = dir.resolve("alt.json");
		Files.writeString(f, "{\"projects\":[{\"id\":\"x\",\"name\":\"Alt\",\"requirements\":[],\"chests\":[]}]}");
		MaterialProject loaded = ProjectStore.load(f).projects.get(0);
		assertNull(loaded.placement);
		assertEquals(0, loaded.placedCount("minecraft:cobblestone"));
	}
}
