package io.github.thegrinderski.materiallist.core;

/**
 * Eine Zeile aus einer importierten Materialliste.
 *
 * @param name  Anzeigename des Items, so wie er in der Datei steht (deutsch oder englisch)
 * @param total benoetigte Gesamtmenge
 */
public record MaterialListEntry(String name, long total) {
}
