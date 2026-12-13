package io.github.thegrinderski.materiallist.core;

/**
 * Ein benoetigtes Item einer Liste.
 */
public final class Requirement {
	/** Name, wie er in der importierten Datei stand. */
	public String name;
	/** Erkannte Item-ID, z. B. {@code minecraft:cobblestone}, oder {@code null}, wenn unbekannt. */
	public String itemId;
	/** Benoetigte Menge. */
	public long needed;

	public Requirement() {
	}

	public Requirement(String name, String itemId, long needed) {
		this.name = name;
		this.itemId = itemId;
		this.needed = needed;
	}
}
