package io.github.thegrinderski.materiallist.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Liest die Materiallisten, die Litematica per "Export" schreibt.
 *
 * <p>Litematica (26.3) erzeugt zwei Formate mit denselben Spalten
 * {@code Item | Total | Missing | Available | Total (sb) | Missing (sb)}:
 * <ul>
 *   <li>{@code .txt}: eine Text-Tabelle mit {@code |} als Spaltentrenner und {@code +---+} als Trennlinien,
 *       darueber eine Kopfzeile mit dem Titel der Liste.</li>
 *   <li>{@code .csv} (Export mit gedrueckter Umschalt-Taste): Textspalten in Anfuehrungszeichen, Zahlen ohne.</li>
 * </ul>
 * Aeltere Versionen haben nur die ersten vier Spalten. Die Spaltentitel sind immer englisch,
 * die Item-Namen stehen in der Spielsprache dessen, der exportiert hat.
 */
public final class MaterialListParser {
	private MaterialListParser() {
	}

	/** Erkennt das Format selbst und liest die Liste. */
	public static ParsedMaterialList parse(List<String> lines) {
		for (String line : lines) {
			String t = stripBom(line).trim();
			if (t.isEmpty()) {
				continue;
			}
			if (t.startsWith("+") || t.startsWith("|")) {
				return parseAscii(lines);
			}
			return parseCsv(lines);
		}
		return new ParsedMaterialList(null, List.of());
	}

	/** Liest das Text-Tabellenformat ({@code .txt}). */
	public static ParsedMaterialList parseAscii(List<String> lines) {
		String title = null;
		int columns = -1;
		int totalIndex = 1;
		List<MaterialListEntry> entries = new ArrayList<>();

		for (String raw : lines) {
			String line = stripBom(raw).trim();
			if (!line.startsWith("|")) {
				continue; // Trennlinien (+----+) und Leerzeilen
			}
			List<String> cells = splitAscii(line);
			if (cells.isEmpty()) {
				continue;
			}
			if (columns < 0) {
				if (isTitleRow(cells)) {
					columns = cells.size();
					totalIndex = findTotalIndex(cells);
				} else if (cells.size() == 1 && title == null) {
					title = cells.get(0);
				}
				continue;
			}
			if (isTitleRow(cells)) {
				continue; // Titelzeile kann am Ende wiederholt werden
			}
			MaterialListEntry entry = toEntry(cells, columns, totalIndex);
			if (entry != null) {
				entries.add(entry);
			}
		}
		return new ParsedMaterialList(title, entries);
	}

	/** Liest das CSV-Format ({@code .csv}). */
	public static ParsedMaterialList parseCsv(List<String> lines) {
		int columns = -1;
		int totalIndex = 1;
		List<MaterialListEntry> entries = new ArrayList<>();

		for (String raw : lines) {
			String line = stripBom(raw);
			if (line.isBlank()) {
				continue;
			}
			List<String> cells = splitCsv(line);
			if (columns < 0 && isTitleRow(cells)) {
				columns = cells.size();
				totalIndex = findTotalIndex(cells);
				continue;
			}
			MaterialListEntry entry = toEntry(cells, columns < 0 ? cells.size() : columns, totalIndex);
			if (entry != null) {
				entries.add(entry);
			}
		}
		return new ParsedMaterialList(null, entries);
	}

	private static MaterialListEntry toEntry(List<String> cells, int columns, int totalIndex) {
		if (cells.size() < 2) {
			return null;
		}
		// Falls ein Item-Name selbst das Trennzeichen enthaelt, gibt es mehr Zellen als Spalten:
		// die ueberzaehligen gehoeren vorne zum Namen.
		int extra = Math.max(0, cells.size() - columns);
		String name = String.join("|", cells.subList(0, 1 + extra)).trim();
		int idx = totalIndex + extra;
		if (name.isEmpty() || idx >= cells.size()) {
			return null;
		}
		Long total = parseCount(cells.get(idx));
		if (total == null) {
			return null;
		}
		return new MaterialListEntry(name, total);
	}

	private static boolean isTitleRow(List<String> cells) {
		return cells.size() >= 2
				&& cells.get(0).trim().equalsIgnoreCase("Item")
				&& cells.get(1).trim().toLowerCase(Locale.ROOT).startsWith("total");
	}

	private static int findTotalIndex(List<String> cells) {
		for (int i = 0; i < cells.size(); i++) {
			String c = cells.get(i).trim().toLowerCase(Locale.ROOT);
			if (c.startsWith("total") && !c.contains("(sb)")) {
				return i;
			}
		}
		return 1;
	}

	private static Long parseCount(String s) {
		String t = s.trim().replace(".", "").replace(",", "").replace(" ", "");
		if (t.isEmpty()) {
			return null;
		}
		try {
			long v = Long.parseLong(t);
			return v < 0 ? null : v;
		} catch (NumberFormatException e) {
			return null;
		}
	}

	static List<String> splitAscii(String line) {
		String inner = line.trim();
		if (inner.startsWith("|")) {
			inner = inner.substring(1);
		}
		if (inner.endsWith("|")) {
			inner = inner.substring(0, inner.length() - 1);
		}
		List<String> cells = new ArrayList<>();
		for (String part : inner.split("\\|", -1)) {
			cells.add(part.trim());
		}
		return cells;
	}

	static List<String> splitCsv(String line) {
		List<String> cells = new ArrayList<>();
		StringBuilder cur = new StringBuilder();
		boolean quoted = false;
		for (int i = 0; i < line.length(); i++) {
			char c = line.charAt(i);
			if (quoted) {
				if (c == '"') {
					if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
						cur.append('"');
						i++;
					} else {
						quoted = false;
					}
				} else {
					cur.append(c);
				}
			} else if (c == '"') {
				quoted = true;
			} else if (c == ',' || c == ';') {
				cells.add(cur.toString().trim());
				cur.setLength(0);
			} else {
				cur.append(c);
			}
		}
		cells.add(cur.toString().trim());
		return cells;
	}

	private static String stripBom(String s) {
		return !s.isEmpty() && s.charAt(0) == '﻿' ? s.substring(1) : s;
	}
}
