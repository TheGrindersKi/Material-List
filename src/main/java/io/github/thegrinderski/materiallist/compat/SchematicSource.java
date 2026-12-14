package io.github.thegrinderski.materiallist.compat;

import java.util.List;
import java.util.function.Consumer;

/**
 * Zugriff auf geladene Schematic-Platzierungen (Litematica). Die Mod kennt nur diese
 * Schnittstelle, damit sie auch ohne Litematica laeuft.
 */
public interface SchematicSource {
	/** Eine geladene Platzierung. {@code key} bleibt ueber Neustarts gleich, solange die Platzierung bleibt. */
	record Placement(String key, String name, int x, int y, int z, boolean enabled) {
	}

	/** Ein Item der Platzierung: benoetigt insgesamt und davon noch nicht (richtig) gesetzt. */
	record Entry(String itemId, String displayName, long total, long missing) {
	}

	List<Placement> placements();

	/**
	 * Zaehlt die Platzierung gegen die Welt (wie Litematicas eigene Materialliste) und ruft
	 * {@code onDone} auf dem Client-Thread auf. Gibt {@code false} zurueck, wenn die Platzierung
	 * nicht gefunden wurde.
	 */
	boolean count(String key, Consumer<List<Entry>> onDone);
}
