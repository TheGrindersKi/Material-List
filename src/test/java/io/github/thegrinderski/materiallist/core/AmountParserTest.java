package io.github.thegrinderski.materiallist.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AmountParserTest {
	@Test
	void plainNumbersAndSeparators() {
		assertEquals(3500, AmountParser.parse("3500", 64));
		assertEquals(3500, AmountParser.parse("3.500", 64));
		assertEquals(3500, AmountParser.parse(" 3 500 ", 64));
	}

	@Test
	void unitsAndExpressions() {
		assertEquals(2 * 1728 + 5 * 64 + 12, AmountParser.parse("2 sb + 5 st + 12", 64));
		assertEquals(256, AmountParser.parse("4*64", 64));
		assertEquals(3456, AmountParser.parse("1dk", 64));
		assertEquals(27 * 16, AmountParser.parse("sb", 16));
		assertEquals(10 * 64, AmountParser.parse("10 stacks", 64));
	}

	@Test
	void invalidInput() {
		assertEquals(-1, AmountParser.parse("", 64));
		assertEquals(-1, AmountParser.parse("abc", 64));
		assertEquals(-1, AmountParser.parse("3 + ", 64));
		assertEquals(-1, AmountParser.parse("3*", 64));
	}
}
