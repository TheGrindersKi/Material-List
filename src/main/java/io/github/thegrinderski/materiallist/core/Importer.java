package io.github.thegrinderski.materiallist.core;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Macht aus einer Exportdatei eine neue Liste und loest die Item-Namen auf.
 */
public final class Importer {
	private Importer() {
	}

	/** Ergebnis eines Imports: die Liste und wie viele Namen nicht erkannt wurden. */
	public record Result(MaterialProject project, int unresolved) {
	}

	public static List<String> readLines(Path file) throws IOException {
		try {
			return Files.readAllLines(file, StandardCharsets.UTF_8);
		} catch (CharacterCodingException e) {
			// Von Excel gespeicherte Dateien sind oft Windows-1252
			return Files.readAllLines(file, java.nio.charset.Charset.forName("windows-1252"));
		}
	}

	public static Result fromFile(Path file, NameIndex names) throws IOException {
		ParsedMaterialList parsed = MaterialListParser.parse(readLines(file));
		String fileName = file.getFileName().toString();
		String base = fileName.replaceFirst("\\.[^.]+$", "");
		String title = parsed.title() != null && !parsed.title().isBlank() ? parsed.title() : base;
		Result result = build(title, parsed, names);
		result.project().sourceFile = fileName;
		return result;
	}

	public static Result build(String title, ParsedMaterialList parsed, NameIndex names) {
		MaterialProject project = new MaterialProject(title);
		// gleiche Items zusammenfassen (z. B. wenn eine Liste aus mehreren Exporten zusammenkopiert wurde)
		Map<String, Requirement> merged = new LinkedHashMap<>();
		int unresolved = 0;
		for (MaterialListEntry e : parsed.entries()) {
			String id = names.resolve(e.name());
			String key = id != null ? id : "?" + NameIndex.normalize(e.name());
			Requirement existing = merged.get(key);
			if (existing != null) {
				existing.needed += e.total();
			} else {
				merged.put(key, new Requirement(e.name(), id, e.total()));
				if (id == null) {
					unresolved++;
				}
			}
		}
		project.requirements.addAll(merged.values());
		return new Result(project, unresolved);
	}
}
