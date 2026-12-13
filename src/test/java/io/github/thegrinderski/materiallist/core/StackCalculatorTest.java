package io.github.thegrinderski.materiallist.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class StackCalculatorTest {
	@Test
	void breaksDownStackableItems() {
		var b = StackCalculator.breakdown(2 * 1728 + 5 * 64 + 12, 64);
		assertEquals(2, b.shulkers());
		assertEquals(5, b.stacks());
		assertEquals(12, b.items());
		assertEquals("2 SB + 5 St + 12", b.toShortString());
	}

	@Test
	void respectsSmallStackSizes() {
		var eggs = StackCalculator.breakdown(16 * 27 + 17, 16);
		assertEquals("1 SB + 1 St + 1", eggs.toShortString());
		var swords = StackCalculator.breakdown(30, 1);
		assertEquals("1 SB + 3 St", swords.toShortString());
	}

	@Test
	void zeroAndExactValues() {
		assertEquals("0", StackCalculator.breakdown(0, 64).toShortString());
		assertEquals("1 St", StackCalculator.breakdown(64, 64).toShortString());
		assertEquals("1 SB", StackCalculator.breakdown(1728, 64).toShortString());
	}

	@Test
	void containersNeededRoundUp() {
		assertEquals(28, StackCalculator.slotsNeeded(1729, 64));
		assertEquals(2, StackCalculator.shulkersNeeded(1729, 64));
		assertEquals(1, StackCalculator.doubleChestsNeeded(3456, 64));
		assertEquals(2, StackCalculator.doubleChestsNeeded(3457, 64));
		assertEquals(0, StackCalculator.shulkersNeeded(0, 64));
	}

	@Test
	void rejectsInvalidInput() {
		assertThrows(IllegalArgumentException.class, () -> StackCalculator.breakdown(-1, 64));
		assertThrows(IllegalArgumentException.class, () -> StackCalculator.breakdown(10, 0));
	}
}
