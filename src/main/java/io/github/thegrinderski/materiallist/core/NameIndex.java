package io.github.thegrinderski.materiallist.core;

import java.text.Normalizer;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Ordnet Anzeigenamen (deutsch, englisch, ...) einer Item-ID zu.
 * Gross-/Kleinschreibung, doppelte Leerzeichen und Unicode-Varianten werden ignoriert.
 * Wird ein Name von mehreren Items benutzt, gewinnt der zuerst eingetragene.
 */
public final class NameIndex {
	private final Map<String, String> byName = new HashMap<>();

	/** Traegt einen Namen fuer eine Item-ID ein. Leere Namen werden ignoriert. */
	public void put(String name, String itemId) {
		if (name == null || itemId == null) {
			return;
		}
		String key = normalize(name);
		if (!key.isEmpty()) {
			byName.putIfAbsent(key, itemId);
		}
	}

	/**
	 * Sucht die Item-ID zu einem Namen. Akzeptiert auch direkt eine ID wie {@code minecraft:stone}
	 * oder {@code stone}, falls diese bekannt ist.
	 */
	public String resolve(String name) {
		if (name == null) {
			return null;
		}
		String key = normalize(name);
		String id = byName.get(key);
		if (id != null) {
			return id;
		}
		return byName.get(normalize(key.replace('_', ' ')));
	}

	public int size() {
		return byName.size();
	}

	static String normalize(String s) {
		String n = Normalizer.normalize(s, Normalizer.Form.NFC)
				.replace(' ', ' ')
				.trim()
				.toLowerCase(Locale.ROOT);
		return n.replaceAll("\\s+", " ");
	}
}
