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

	public ChestRef findChest(String dim, int x, int y, int z) {
		for (ChestRef chest : chests) {
			if (chest.covers(dim, x, y, z)) {
				return chest;
			}
		}
		return null;
	}

	/** Gesamtfortschritt 0..1: gesammelte Menge (je Item hoechstens die benoetigte) durch benoetigte Menge. */
	public double progress() {
		Map<String, Long> totals = collectedTotals();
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
		Map<String, Long> totals = collectedTotals();
		int done = 0;
		for (Requirement r : requirements) {
			if (r.itemId != null && totals.getOrDefault(r.itemId, 0L) >= r.needed) {
				done++;
			}
		}
		return done;
	}
}
