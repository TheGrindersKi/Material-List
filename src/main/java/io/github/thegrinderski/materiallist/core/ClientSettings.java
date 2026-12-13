package io.github.thegrinderski.materiallist.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Einstellungen, die fuer alle Server gelten (Darstellung der Uebersicht). */
public final class ClientSettings {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public static final int MIN_ROWS = 1;
	public static final int MAX_ROWS = 30;

	/** Wie fehlende Mengen in der Uebersicht angezeigt werden. */
	public enum AmountMode {
		/** reine Zahl, z. B. 3.308 */
		NUMBER,
		/** aufgeteilt, z. B. 1 SB + 24 St + 44 */
		STACKS;

		public AmountMode next() {
			return values()[(ordinal() + 1) % values().length];
		}
	}

	public AmountMode hudAmounts = AmountMode.NUMBER;
	public int hudRows = 5;
	/** Panel neben Kisten, Faessern und Shulkerboxen anzeigen. */
	public boolean containerPanel = true;
	/** Erledigte Items in Uebersicht und Kistenpanel ausblenden. */
	public boolean hideDone = true;

	public void setHudRows(int rows) {
		hudRows = Math.max(MIN_ROWS, Math.min(MAX_ROWS, rows));
	}

	private void sanitize() {
		if (hudAmounts == null) {
			hudAmounts = AmountMode.NUMBER;
		}
		setHudRows(hudRows);
	}

	public static ClientSettings load(Path file) throws IOException {
		if (!Files.exists(file)) {
			return new ClientSettings();
		}
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			ClientSettings s = GSON.fromJson(reader, ClientSettings.class);
			if (s == null) {
				s = new ClientSettings();
			}
			s.sanitize();
			return s;
		} catch (JsonParseException e) {
			throw new IOException("Datei ist kein gueltiges JSON: " + file, e);
		}
	}

	public void save(Path file) throws IOException {
		Files.createDirectories(file.getParent());
		Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
		try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
			GSON.toJson(this, writer);
		}
		Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
	}
}
