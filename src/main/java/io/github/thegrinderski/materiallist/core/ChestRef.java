package io.github.thegrinderski.materiallist.core;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Eine Sammelkiste: Position, bei Doppelkisten die zweite Haelfte, und der zuletzt gesehene Inhalt.
 * Die Position ist immer die "kleinere" der beiden Haelften, damit eine Doppelkiste nur einmal zaehlt.
 */
public final class ChestRef {
	public String dimension;
	public int x;
	public int y;
	public int z;
	/** Zweite Haelfte einer Doppelkiste, sonst {@code null}. */
	public int[] partner;
	/** Inhalt beim letzten Oeffnen: Item-ID -> Anzahl (inklusive Inhalt von Shulkerboxen). */
	public Map<String, Long> contents = new LinkedHashMap<>();
	/** Zeitpunkt des letzten Zaehlens (Millisekunden), 0 = nie geoeffnet. */
	public long updatedAt;

	public ChestRef() {
	}

	public ChestRef(String dimension, int x, int y, int z, int[] partner) {
		this.dimension = dimension;
		this.x = x;
		this.y = y;
		this.z = z;
		this.partner = partner;
	}

	/** Prueft, ob die Kiste (oder ihre zweite Haelfte) an dieser Position steht. */
	public boolean covers(String dim, int px, int py, int pz) {
		if (!Objects.equals(dimension, dim)) {
			return false;
		}
		if (x == px && y == py && z == pz) {
			return true;
		}
		return partner != null && partner.length == 3 && partner[0] == px && partner[1] == py && partner[2] == pz;
	}

	public long count(String itemId) {
		if (contents == null || itemId == null) {
			return 0;
		}
		return contents.getOrDefault(itemId, 0L);
	}

	/** Liefert die kanonische Position: die lexikographisch kleinere der beiden Haelften. */
	public static int[] canonical(int[] a, int[] b) {
		if (b == null) {
			return a;
		}
		for (int i = 0; i < 3; i++) {
			if (a[i] != b[i]) {
				return a[i] < b[i] ? a : b;
			}
		}
		return a;
	}
}
