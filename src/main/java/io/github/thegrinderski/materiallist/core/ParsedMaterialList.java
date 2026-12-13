package io.github.thegrinderski.materiallist.core;

import java.util.List;

/**
 * Ergebnis des Imports einer Litematica-Exportdatei.
 *
 * @param title   Titel der Liste aus der Datei (nur im .txt-Format vorhanden), sonst {@code null}
 * @param entries alle Items mit ihrer Gesamtmenge
 */
public record ParsedMaterialList(String title, List<MaterialListEntry> entries) {
	public ParsedMaterialList {
		entries = List.copyOf(entries);
	}
}
