package justfatlard.kragle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class BoxTest {
	private static final Box TEN = new Box(0, 0, 0, 9, 9, 9);

	/** Every block of the box is in exactly one piece or in the cut, never both, never neither. */
	private static void coversExactly(Box whole, Box cut, List<Box> pieces) {
		for (int x = whole.minX(); x <= whole.maxX(); x++) {
			for (int y = whole.minY(); y <= whole.maxY(); y++) {
				for (int z = whole.minZ(); z <= whole.maxZ(); z++) {
					int holding = 0;
					for (Box piece : pieces) if (piece.contains(x, y, z)) holding++;
					boolean cutOut = cut.contains(x, y, z);
					assertEquals(cutOut ? 0 : 1, holding, "block " + x + " " + y + " " + z + " is in " + holding + " pieces");
				}
			}
		}
		for (Box piece : pieces) {
			assertTrue(piece.minX() >= whole.minX() && piece.maxX() <= whole.maxX()
				&& piece.minY() >= whole.minY() && piece.maxY() <= whole.maxY()
				&& piece.minZ() >= whole.minZ() && piece.maxZ() <= whole.maxZ(), piece + " reaches outside " + whole);
		}
	}

	@Test
	void aHoleInTheMiddleLeavesSixPieces() {
		Box hole = new Box(3, 3, 3, 5, 5, 5);
		List<Box> left = TEN.minus(hole);
		assertEquals(6, left.size());
		coversExactly(TEN, hole, left);
	}

	@Test
	void aCutThroughOneSideLeavesTheRest() {
		Box cut = new Box(-5, -5, 7, 20, 20, 20);
		List<Box> left = TEN.minus(cut);
		assertEquals(List.of(new Box(0, 0, 0, 9, 9, 6)), left);
	}

	@Test
	void aCornerCutCoversTheRest() {
		Box cut = new Box(6, -2, 6, 12, 4, 12);
		coversExactly(TEN, cut, TEN.minus(cut));
	}

	@Test
	void aCutThatSwallowsTheBoxLeavesNothing() {
		assertTrue(TEN.minus(new Box(-1, -1, -1, 10, 10, 10)).isEmpty());
		assertTrue(TEN.minus(TEN).isEmpty());
	}

	@Test
	void aCutElsewhereLeavesTheBoxWhole() {
		Box away = new Box(10, 0, 0, 12, 9, 9);
		assertFalse(TEN.intersects(away));
		assertEquals(List.of(TEN), TEN.minus(away));
	}

	@Test
	void oneBlockOutOfOne() {
		Box one = new Box(4, 4, 4, 4, 4, 4);
		assertTrue(one.minus(one).isEmpty());
		assertEquals(1, one.volume());
	}
}
