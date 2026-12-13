package io.github.thegrinderski.materiallist.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class NameIndexTest {
	@Test
	void resolvesGermanAndEnglishIgnoringCase() {
		NameIndex idx = new NameIndex();
		idx.put("Bruchstein", "minecraft:cobblestone");
		idx.put("Cobblestone", "minecraft:cobblestone");
		idx.put("Eichenholztreppe", "minecraft:oak_stairs");
		assertEquals("minecraft:cobblestone", idx.resolve("bruchstein"));
		assertEquals("minecraft:cobblestone", idx.resolve("  COBBLESTONE "));
		assertEquals("minecraft:oak_stairs", idx.resolve("Eichenholztreppe"));
		assertNull(idx.resolve("Gibt es nicht"));
	}

	@Test
	void firstEntryWinsOnDuplicates() {
		NameIndex idx = new NameIndex();
		idx.put("Stone", "minecraft:stone");
		idx.put("Stone", "minecraft:other");
		assertEquals("minecraft:stone", idx.resolve("stone"));
	}

	@Test
	void collapsesWhitespaceAndNbsp() {
		NameIndex idx = new NameIndex();
		idx.put("Polished  Andesite", "minecraft:polished_andesite");
		assertEquals("minecraft:polished_andesite", idx.resolve("Polished Andesite"));
	}
}
