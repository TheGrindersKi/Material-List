package io.github.thegrinderski.materiallist.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Eine importierte Materialliste mit ihren Sammelkisten.
 */
public final class MaterialProject {
	public String id = UUID.randomUUID().toString();
	public String name;
	public String sourceFile;
	public long createdAt;
	public List<Requirement> requirements = new ArrayList<>();
	public List<ChestRef> chests = new ArrayList<>();
	/** Verknuepfte Litematica-Platzierung, oder {@code null}. */
	public PlacementLink placement;
	/** Beim letzten Abgleich bereits richtig verbaute Menge je Item. */
	public Map<String, Long> placed = new HashMap<>();
	/** Zeitpunkt des letzten Abgleichs (ms), 0 = nie. */
	public long syncedAt;

	/** Verweis auf eine Litematica-Platzierung: Schluessel (Hash oder Name+Ursprung), Name und Ursprung. */
	public static final class PlacementLink {
		public String key;
		public String name;
		public int x;
		public int y;
		public int z;

		public PlacementLink() {
		}

		public PlacementLink(String key, String name, int x, int y, int z) {
			this.key = key;
			this.name = name;
			this.x = x;
			this.y = y;
			this.z = z;
		}
	}

	public MaterialProject() {
	}

	public MaterialProject(String name) {
		this.name = name;
		this.createdAt = System.currentTimeMillis();
	}

	/** Summe eines Items ueber alle Sammelkisten. */
	public long collected(String itemId) {
		long sum = 0;
		for (ChestRef chest : chests) {
			sum += chest.count(itemId);
		}
		return sum;
	}

	/** Summe aller Items ueber alle Sammelkisten. */
	public Map<String, Long> collectedTotals() {
		Map<String, Long> totals = new HashMap<>();
		for (ChestRef chest : chests) {
			if (chest.contents != null) {
				chest.contents.forEach((k, v) -> totals.merge(k, v, Long::sum));
			}
		}
		return totals;
	}

	/** Verbaute Menge eines Items laut letztem Abgleich. */
	public long placedCount(String itemId) {
		return itemId == null || placed == null ? 0 : placed.getOrDefault(itemId, 0L);
	}

	/** Vorhanden je Item: in Sammelkisten plus bereits verbaut. */
	public Map<String, Long> haveTotals() {
		Map<String, Long> totals = collectedTotals();
		if (placed != null) {
			placed.forEach((k, v) -> totals.merge(k, v, Long::sum));
		}
		return totals;
	}

	/**
	 * Uebernimmt das Ergebnis eines Abgleichs: verbaut = gesamt - fehlt (je Item, nie negativ).
	 * Items, die in der Platzierung nicht vorkommen, gelten als nicht verbaut.
	 */
	public void applySync(Map<String, long[]> totalAndMissing, long now) {
		Map<String, Long> result = new HashMap<>();
		totalAndMissing.forEach((id, tm) -> {
			long done = Math.max(0, tm[0] - tm[1]);
			if (done > 0) {
				result.merge(id, done, Long::sum);
			}
		});
		placed = result;
		syncedAt = now;
	}

	public ChestRef findChest(String dim, int x, int y, int z) {
		for (ChestRef chest : chests) {
			if (chest.covers(dim, x, y, z)) {
				return chest;
			}
		}
		return null;
	}

	/** Gesamtfortschritt 0..1: gesammelte und verbaute Menge (je Item hoechstens die benoetigte) durch benoetigte Menge. */
	public double progress() {
		Map<String, Long> totals = haveTotals();
		long need = 0;
		long have = 0;
		for (Requirement r : requirements) {
			need += r.needed;
			if (r.itemId != null) {
				have += Math.min(r.needed, totals.getOrDefault(r.itemId, 0L));
			}
		}
		return need == 0 ? 1.0 : (double) have / need;
	}

	/** Anzahl der Zeilen, die vollstaendig gesammelt sind. */
	public int completeCount() {
		Map<String, Long> totals = haveTotals();
		int done = 0;
		for (Requirement r : requirements) {
			if (r.itemId != null && totals.getOrDefault(r.itemId, 0L) >= r.needed) {
				done++;
			}
		}
		return done;
	}
}
