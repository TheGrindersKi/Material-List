package io.github.thegrinderski.materiallist.ui;

import io.github.thegrinderski.materiallist.ItemNames;
import io.github.thegrinderski.materiallist.core.MaterialProject;
import io.github.thegrinderski.materiallist.core.Requirement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.world.item.ItemStack;

/** Aufbereitete Zeilen einer Liste fuer die Anzeige. */
public final class Rows {
	public enum Filter { ALL, MISSING, DONE }

	public enum Sort { MISSING, NAME, NEEDED }

	/**
	 * Eine Zeile. {@code have} = in Sammelkisten + verbaut, {@code placed} = davon verbaut
	 * (laut letztem Abgleich mit Litematica).
	 */
	public record Row(Requirement req, String name, ItemStack stack, long have, long placed, long missing, int stackSize) {
		public long inChests() {
			return have - placed;
		}

		public boolean done() {
			return req.itemId != null && missing == 0;
		}

		public double fraction() {
			return req.needed == 0 ? 1 : Math.min(1.0, (double) have / req.needed);
		}
	}

	private Rows() {
	}

	public static List<Row> build(MaterialProject p, String search, Filter filter, Sort sort) {
		List<Row> rows = new ArrayList<>();
		if (p == null) {
			return rows;
		}
		Map<String, Long> totals = p.collectedTotals();
		String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
		for (Requirement r : p.requirements) {
			long placed = p.placedCount(r.itemId);
			long have = r.itemId == null ? 0 : totals.getOrDefault(r.itemId, 0L) + placed;
			long missing = Math.max(0, r.needed - have);
			String name = ItemNames.displayName(r.itemId, r.name);
			Row row = new Row(r, name, ItemNames.stack(r.itemId), have, placed, missing, ItemNames.maxStackSize(r.itemId));
			if (filter == Filter.MISSING && row.done()) {
				continue;
			}
			if (filter == Filter.DONE && !row.done()) {
				continue;
			}
			if (!q.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(q) && !r.name.toLowerCase(Locale.ROOT).contains(q)) {
				continue;
			}
			rows.add(row);
		}
		Comparator<Row> cmp = switch (sort) {
			case MISSING -> Comparator.comparing(Row::done).thenComparing(Comparator.comparingLong(Row::missing).reversed());
			case NAME -> Comparator.comparing(r -> r.name().toLowerCase(Locale.ROOT));
			case NEEDED -> Comparator.comparingLong((Row r) -> r.req().needed).reversed();
		};
		rows.sort(cmp.thenComparing(r -> r.name().toLowerCase(Locale.ROOT)));
		return rows;
	}

	/** Die fehlenden Items, meiste zuerst. */
	/** Alle Zeilen fuer Uebersicht und Kistenpanel: fehlende zuerst, erledigte am Ende oder ganz weg. */
	public static List<Row> overview(MaterialProject p, boolean hideDone) {
		return build(p, "", hideDone ? Filter.MISSING : Filter.ALL, Sort.MISSING);
	}

	public static List<Row> missing(MaterialProject p, int limit) {
		List<Row> all = build(p, "", Filter.MISSING, Sort.MISSING);
		return all.size() > limit ? all.subList(0, limit) : all;
	}
}
