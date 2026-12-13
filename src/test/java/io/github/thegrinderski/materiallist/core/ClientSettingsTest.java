package io.github.thegrinderski.materiallist.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ClientSettingsTest {
	@TempDir
	Path dir;

	@Test
	void savesAndLoads() throws Exception {
		ClientSettings s = new ClientSettings();
		s.hudAmounts = ClientSettings.AmountMode.STACKS;
		s.setHudRows(12);
		Path f = dir.resolve("settings.json");
		s.save(f);
		ClientSettings loaded = ClientSettings.load(f);
		assertEquals(ClientSettings.AmountMode.STACKS, loaded.hudAmounts);
		assertEquals(12, loaded.hudRows);
	}

	@Test
	void clampsBrokenValues() throws Exception {
		Path f = dir.resolve("settings.json");
		Files.writeString(f, "{\"hudRows\": 999, \"hudAmounts\": \"QUATSCH\"}");
		ClientSettings loaded = ClientSettings.load(f);
		assertEquals(ClientSettings.MAX_ROWS, loaded.hudRows);
		assertEquals(ClientSettings.AmountMode.NUMBER, loaded.hudAmounts);
	}

	@Test
	void missingFileGivesDefaults() throws Exception {
		ClientSettings loaded = ClientSettings.load(dir.resolve("gibtsnicht.json"));
		assertEquals(5, loaded.hudRows);
		assertEquals(ClientSettings.AmountMode.NUMBER, loaded.hudAmounts);
	}
}
