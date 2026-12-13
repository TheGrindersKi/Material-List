package io.github.thegrinderski.materiallist.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.Test;

class MaterialListParserTest {
	/** Nachbau des .txt-Exports von Litematica 26.3 (6 Spalten). */
	private static final List<String> ASCII_26_3 = List.of(
			"+-----------------+-------+---------+-----------+------------+--------------+",
			"| Bahnhof Dach                                                              |",
			"+-----------------+-------+---------+-----------+------------+--------------+",
			"| Item            | Total | Missing | Available | Total (sb) | Missing (sb) |",
			"+-----------------+-------+---------+-----------+------------+--------------+",
			"| Bruchstein      |  3500 |    3400 |       100 |    2,03 SB |      1,97 SB |",
			"| Eichentreppe    |   512 |     512 |         0 |    0,30 SB |      0,30 SB |",
			"| Laterne         |    40 |      40 |         0 |    0,02 SB |      0,02 SB |",
			"+-----------------+-------+---------+-----------+------------+--------------+"
	);

	@Test
	void parsesAsciiExport() {
		ParsedMaterialList list = MaterialListParser.parse(ASCII_26_3);
		assertEquals("Bahnhof Dach", list.title());
		assertEquals(List.of(
				new MaterialListEntry("Bruchstein", 3500),
				new MaterialListEntry("Eichentreppe", 512),
				new MaterialListEntry("Laterne", 40)), list.entries());
	}

	@Test
	void parsesOlderFourColumnAsciiExportWithMultiplier() {
		List<String> lines = List.of(
				"+--------------+------------+---------+-----------+",
				"| Tower                                            |",
				"+--------------+------------+---------+-----------+",
				"| Item         | Total (x2) | Missing | Available |",
				"+--------------+------------+---------+-----------+",
				"| Cobblestone  |        128 |     128 |         0 |",
				"+--------------+------------+---------+-----------+",
				"| Item         | Total (x2) | Missing | Available |",
				"+--------------+------------+---------+-----------+");
		ParsedMaterialList list = MaterialListParser.parse(lines);
		assertEquals("Tower", list.title());
		assertEquals(List.of(new MaterialListEntry("Cobblestone", 128)), list.entries());
	}

	@Test
	void parsesCsvExport() {
		List<String> lines = List.of(
				"﻿\"Item\",\"Total\",\"Missing\",\"Available\",\"Total (sb)\",\"Missing (sb)\"",
				"\"Stone Bricks\",3500,3400,100,\"2.03 SB\",\"1.97 SB\"",
				"\"Oak Stairs\",512,512,0,\"0,30 SB\",\"0,30 SB\"",
				"\"Name with \"\"quotes\"\", comma\",7,7,0,\"0.00 SB\",\"0.00 SB\"");
		ParsedMaterialList list = MaterialListParser.parse(lines);
		assertNull(list.title());
		assertEquals(List.of(
				new MaterialListEntry("Stone Bricks", 3500),
				new MaterialListEntry("Oak Stairs", 512),
				new MaterialListEntry("Name with \"quotes\", comma", 7)), list.entries());
	}

	@Test
	void parsesCsvResavedWithSemicolons() {
		List<String> lines = List.of(
				"Item;Total;Missing;Available",
				"Bruchstein;64;64;0");
		assertEquals(List.of(new MaterialListEntry("Bruchstein", 64)),
				MaterialListParser.parse(lines).entries());
	}

	@Test
	void emptyInputGivesEmptyList() {
		assertEquals(0, MaterialListParser.parse(List.of("", "  ")).entries().size());
	}
}
