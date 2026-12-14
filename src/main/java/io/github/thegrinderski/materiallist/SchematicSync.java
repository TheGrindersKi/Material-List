package io.github.thegrinderski.materiallist;

import io.github.thegrinderski.materiallist.compat.SchematicSource;
import io.github.thegrinderski.materiallist.compat.Schematics;
import io.github.thegrinderski.materiallist.core.MaterialProject;
import io.github.thegrinderski.materiallist.core.Requirement;
import io.github.thegrinderski.materiallist.ui.Ui;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Abgleich einer Liste mit einer Litematica-Platzierung: Bereits richtig gesetzte Bloecke
 * zaehlen als vorhanden. Litematica zaehlt dabei wie in seiner eigenen Materialliste und wartet,
 * bis alle Chunks der Platzierung geladen sind.
 */
public final class SchematicSync {
	/** Listen-IDs, deren Abgleich gerade laeuft. */
	private static final Set<String> RUNNING = new HashSet<>();

	private SchematicSync() {
	}

	public static boolean isRunning(MaterialProject p) {
		return p != null && RUNNING.contains(p.id);
	}

	/** Sucht die verknuepfte Platzierung: zuerst ueber den Schluessel, dann ueber Name und Ursprung, dann ueber den Namen. */
	public static SchematicSource.Placement findPlacement(MaterialProject p) {
		SchematicSource src = Schematics.get();
		if (src == null || p.placement == null) {
			return null;
		}
		List<SchematicSource.Placement> all = src.placements();
		for (SchematicSource.Placement pl : all) {
			if (pl.key().equals(p.placement.key)) {
				return pl;
			}
		}
		for (SchematicSource.Placement pl : all) {
			if (pl.name().equals(p.placement.name) && pl.x() == p.placement.x && pl.y() == p.placement.y && pl.z() == p.placement.z) {
				return pl;
			}
		}
		SchematicSource.Placement byName = null;
		for (SchematicSource.Placement pl : all) {
			if (pl.name().equals(p.placement.name)) {
				if (byName != null) {
					return null; // mehrdeutig
				}
				byName = pl;
			}
		}
		return byName;
	}

	public static void link(MaterialProject p, SchematicSource.Placement pl) {
		p.placement = new MaterialProject.PlacementLink(pl.key(), pl.name(), pl.x(), pl.y(), pl.z());
		ModState.markDirty();
	}

	/** Startet den Abgleich. Meldungen erscheinen ueber der Hotbar. */
	public static boolean start(MaterialProject p) {
		Minecraft mc = Minecraft.getInstance();
		SchematicSource src = Schematics.get();
		if (src == null) {
			message(mc, Component.translatable("materiallist.sync.no_litematica"));
			return false;
		}
		if (p.placement == null) {
			message(mc, Component.translatable("materiallist.sync.not_linked"));
			return false;
		}
		if (RUNNING.contains(p.id)) {
			message(mc, Component.translatable("materiallist.sync.already_running"));
			return false;
		}
		SchematicSource.Placement pl = findPlacement(p);
		if (pl == null) {
			message(mc, Component.translatable("materiallist.sync.placement_missing", p.placement.name));
			return false;
		}
		if (!pl.key().equals(p.placement.key)) {
			link(p, pl); // Platzierung wurde neu geladen: Verweis auffrischen
		}
		String id = p.id;
		boolean ok = src.count(pl.key(), entries -> finish(id, entries));
		if (ok) {
			RUNNING.add(id);
			message(mc, Component.translatable("materiallist.sync.started", pl.name()));
		}
		return ok;
	}

	private static void finish(String projectId, List<SchematicSource.Entry> entries) {
		RUNNING.remove(projectId);
		MaterialProject p = ModState.store().byId(projectId);
		if (p == null) {
			return;
		}
		Map<String, long[]> sync = new HashMap<>();
		for (SchematicSource.Entry e : entries) {
			sync.merge(e.itemId(), new long[] {e.total(), e.missing()}, (a, b) -> new long[] {a[0] + b[0], a[1] + b[1]});
		}
		p.applySync(sync, System.currentTimeMillis());
		ModState.markDirty();
		long placed = 0;
		long needed = 0;
		for (Requirement r : p.requirements) {
			needed += r.needed;
			placed += Math.min(r.needed, p.placedCount(r.itemId));
		}
		message(Minecraft.getInstance(), Component.translatable("materiallist.sync.done", Ui.num(placed), Ui.num(needed)));
		MaterialListClient.LOGGER.info("Abgleich '{}' fertig: {} von {} verbaut", p.name, placed, needed);
	}

	/** Neue Liste aus einer Platzierung: Mengen wie in Litematicas Materialliste, gleich verknuepft. */
	public static boolean createFrom(SchematicSource.Placement pl, java.util.function.Consumer<MaterialProject> onCreated) {
		SchematicSource src = Schematics.get();
		if (src == null) {
			return false;
		}
		boolean ok = src.count(pl.key(), entries -> {
			MaterialProject p = new MaterialProject(stripExtension(pl.name()));
			p.sourceFile = "litematica:" + pl.name();
			Map<String, long[]> sync = new HashMap<>();
			Map<String, Requirement> byId = new java.util.LinkedHashMap<>();
			for (SchematicSource.Entry e : entries) {
				Requirement r = byId.computeIfAbsent(e.itemId(), id -> new Requirement(e.displayName(), id, 0));
				r.needed += e.total();
				sync.merge(e.itemId(), new long[] {e.total(), e.missing()}, (a, b) -> new long[] {a[0] + b[0], a[1] + b[1]});
			}
			p.requirements.addAll(byId.values());
			p.requirements.sort((a, b) -> Long.compare(b.needed, a.needed));
			p.placement = new MaterialProject.PlacementLink(pl.key(), pl.name(), pl.x(), pl.y(), pl.z());
			p.applySync(sync, System.currentTimeMillis());
			ModState.store().projects.add(p);
			ModState.store().activeId = p.id;
			ModState.markDirty();
			onCreated.accept(p);
		});
		if (ok) {
			message(Minecraft.getInstance(), Component.translatable("materiallist.sync.started", pl.name()));
		}
		return ok;
	}

	private static String stripExtension(String name) {
		return name.endsWith(".litematic") ? name.substring(0, name.length() - ".litematic".length()) : name;
	}

	private static void message(Minecraft mc, Component c) {
		if (mc.player != null) {
			mc.player.sendOverlayMessage(c);
		}
	}
}
