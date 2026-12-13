package io.github.thegrinderski.materiallist.core;

/**
 * Rechnet Item-Mengen in Shulkerboxen, Stacks und Rest um.
 * Reine Logik ohne Minecraft-Abhaengigkeit, damit sie ohne Spiel getestet werden kann.
 */
public final class StackCalculator {
	/** Slots einer Shulkerbox oder einfachen Kiste. */
	public static final int SLOTS_SHULKER = 27;
	/** Slots einer Doppelkiste. */
	public static final int SLOTS_DOUBLE_CHEST = 54;

	private StackCalculator() {
	}

	/**
	 * Zerlegt eine Menge in volle Shulkerboxen, volle Stacks und Rest.
	 *
	 * @param count     Anzahl Items, mindestens 0
	 * @param stackSize maximale Stackgroesse des Items (64, 16 oder 1)
	 */
	public static Breakdown breakdown(long count, int stackSize) {
		if (count < 0) {
			throw new IllegalArgumentException("count darf nicht negativ sein: " + count);
		}
		if (stackSize < 1) {
			throw new IllegalArgumentException("stackSize muss mindestens 1 sein: " + stackSize);
		}
		long perShulker = (long) SLOTS_SHULKER * stackSize;
		long shulkers = count / perShulker;
		long remainder = count % perShulker;
		long stacks = remainder / stackSize;
		long items = remainder % stackSize;
		return new Breakdown(count, stackSize, shulkers, stacks, items);
	}

	/** Wie viele Slots (Stacks, angefangene mitgezaehlt) die Menge belegt. */
	public static long slotsNeeded(long count, int stackSize) {
		return (count + stackSize - 1) / stackSize;
	}

	/** Wie viele Shulkerboxen man braucht, angefangene mitgezaehlt. */
	public static long shulkersNeeded(long count, int stackSize) {
		return (slotsNeeded(count, stackSize) + SLOTS_SHULKER - 1) / SLOTS_SHULKER;
	}

	/** Wie viele Doppelkisten man braucht, angefangene mitgezaehlt. */
	public static long doubleChestsNeeded(long count, int stackSize) {
		return (slotsNeeded(count, stackSize) + SLOTS_DOUBLE_CHEST - 1) / SLOTS_DOUBLE_CHEST;
	}

	/** Ergebnis einer Zerlegung. */
	public record Breakdown(long count, int stackSize, long shulkers, long stacks, long items) {
		/** Kurzform wie "2 SB + 5 St + 12", leere Teile werden weggelassen. */
		public String toShortString() {
			StringBuilder sb = new StringBuilder();
			append(sb, shulkers, "SB");
			append(sb, stacks, "St");
			if (items > 0 || sb.isEmpty()) {
				if (!sb.isEmpty()) {
					sb.append(" + ");
				}
				sb.append(items);
			}
			return sb.toString();
		}

		private static void append(StringBuilder sb, long value, String unit) {
			if (value <= 0) {
				return;
			}
			if (!sb.isEmpty()) {
				sb.append(" + ");
			}
			sb.append(value).append(' ').append(unit);
		}
	}
}
