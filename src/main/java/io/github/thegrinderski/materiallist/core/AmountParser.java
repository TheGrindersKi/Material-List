package io.github.thegrinderski.materiallist.core;

import java.util.Locale;

/**
 * Liest Mengenangaben fuer den Rechner, z. B. {@code 3500}, {@code 3.500}, {@code 2 sb + 5 st + 12},
 * {@code 4*64} oder {@code 1 dk}. Einheiten: {@code sb} (Shulkerbox), {@code dk} (Doppelkiste),
 * {@code k}/{@code kiste} (Kiste), {@code st}/{@code stack}.
 */
public final class AmountParser {
	private AmountParser() {
	}

	/** Gibt die Menge zurueck oder -1, wenn die Eingabe nicht verstanden wurde. */
	public static long parse(String input, int stackSize) {
		if (input == null) {
			return -1;
		}
		String s = input.toLowerCase(Locale.ROOT).replace(" ", "").replace(".", "").replace("'", "");
		if (s.isEmpty()) {
			return -1;
		}
		long total = 0;
		for (String part : s.split("\\+", -1)) {
			long v = term(part, stackSize);
			if (v < 0) {
				return -1;
			}
			total += v;
			if (total < 0) {
				return -1;
			}
		}
		return total;
	}

	private static long term(String part, int stackSize) {
		if (part.isEmpty()) {
			return -1;
		}
		long product = 1;
		for (String f : part.split("[*x×]", -1)) {
			long v = factor(f, stackSize);
			if (v < 0) {
				return -1;
			}
			product = Math.multiplyExact(product, v);
		}
		return product;
	}

	private static long factor(String f, int stackSize) {
		int i = 0;
		while (i < f.length() && Character.isDigit(f.charAt(i))) {
			i++;
		}
		String digits = f.substring(0, i);
		String unit = f.substring(i);
		long n;
		if (digits.isEmpty()) {
			if (unit.isEmpty()) {
				return -1;
			}
			n = 1;
		} else {
			try {
				n = Long.parseLong(digits);
			} catch (NumberFormatException e) {
				return -1;
			}
		}
		long mult = switch (unit) {
			case "" -> 1;
			case "st", "stack", "stacks", "s" -> stackSize;
			case "sb", "shulker", "shulkers" -> 27L * stackSize;
			case "k", "kiste", "kisten", "c", "chest" -> 27L * stackSize;
			case "dk", "doppelkiste", "doppelkisten", "dc" -> 54L * stackSize;
			default -> -1;
		};
		return mult < 0 ? -1 : n * mult;
	}
}
