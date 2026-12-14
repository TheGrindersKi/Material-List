package io.github.thegrinderski.materiallist.compat;

import io.github.thegrinderski.materiallist.MaterialListClient;
import net.fabricmc.loader.api.FabricLoader;

/** Liefert die Litematica-Anbindung, wenn Litematica installiert ist und zur Version passt. */
public final class Schematics {
	private static boolean checked;
	private static SchematicSource source;

	private Schematics() {
	}

	/** @return die Anbindung oder {@code null}, wenn Litematica fehlt */
	public static SchematicSource get() {
		if (!checked) {
			checked = true;
			if (FabricLoader.getInstance().isModLoaded("litematica")) {
				try {
					// per Reflexion, damit ohne Litematica keine Litematica-Klasse geladen wird
					source = (SchematicSource) Class.forName("io.github.thegrinderski.materiallist.compat.litematica.LitematicaSource")
							.getDeclaredConstructor().newInstance();
					MaterialListClient.LOGGER.info("Litematica gefunden, Abgleich mit Platzierungen ist verfuegbar");
				} catch (Throwable t) {
					MaterialListClient.LOGGER.warn("Litematica gefunden, aber die Anbindung passt nicht zu dieser Version", t);
					source = null;
				}
			}
		}
		return source;
	}

	public static boolean available() {
		return get() != null;
	}
}
