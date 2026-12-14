package io.github.thegrinderski.materiallist.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Alle Listen eines Servers, gespeichert als JSON-Datei.
 */
public final class ProjectStore {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	public int version = 1;
	public String activeId;
	public boolean hudVisible = true;
	public boolean highlightChests = true;
	public List<MaterialProject> projects = new ArrayList<>();

	public MaterialProject active() {
		for (MaterialProject p : projects) {
			if (p.id.equals(activeId)) {
				return p;
			}
		}
		if (!projects.isEmpty()) {
			activeId = projects.get(0).id;
			return projects.get(0);
		}
		return null;
	}

	public MaterialProject byId(String id) {
		for (MaterialProject p : projects) {
			if (p.id.equals(id)) {
				return p;
			}
		}
		return null;
	}

	/** Liste, zu der die Kiste an dieser Position gehoert, oder {@code null}. */
	public MaterialProject ownerOf(String dim, int x, int y, int z) {
		for (MaterialProject p : projects) {
			if (p.findChest(dim, x, y, z) != null) {
				return p;
			}
		}
		return null;
	}

	/** Entfernt die Kiste aus allen Listen. Gibt zurueck, ob etwas entfernt wurde. */
	public boolean unlink(String dim, int x, int y, int z) {
		boolean removed = false;
		for (MaterialProject p : projects) {
			for (Iterator<ChestRef> it = p.chests.iterator(); it.hasNext(); ) {
				if (it.next().covers(dim, x, y, z)) {
					it.remove();
					removed = true;
				}
			}
		}
		return removed;
	}

	public void remove(MaterialProject project) {
		projects.remove(project);
		if (project.id.equals(activeId)) {
			activeId = projects.isEmpty() ? null : projects.get(0).id;
		}
	}

	public static ProjectStore load(Path file) throws IOException {
		if (!Files.exists(file)) {
			return new ProjectStore();
		}
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			ProjectStore store = GSON.fromJson(reader, ProjectStore.class);
			if (store == null) {
				return new ProjectStore();
			}
			if (store.projects == null) {
				store.projects = new ArrayList<>();
			}
			for (MaterialProject p : store.projects) {
				if (p.requirements == null) {
					p.requirements = new ArrayList<>();
				}
				if (p.chests == null) {
					p.chests = new ArrayList<>();
				}
				if (p.placed == null) {
					p.placed = new java.util.HashMap<>();
				}
			}
			return store;
		} catch (JsonParseException e) {
			throw new IOException("Datei ist kein gueltiges JSON: " + file, e);
		}
	}

	public void save(Path file) throws IOException {
		Files.createDirectories(file.getParent());
		Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
		try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
			GSON.toJson(this, writer);
		}
		try {
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
		}
	}
}
