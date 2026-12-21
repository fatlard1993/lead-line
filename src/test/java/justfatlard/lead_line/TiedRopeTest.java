package justfatlard.lead_line;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A tied rope is measured from its high end, and a player takes hold of it where it passes nearest them, never past either end. */
class TiedRopeTest {
	private static final double EPSILON = 1.0E-9;

	private static void assertAt(Vec3 expected, Vec3 actual, String message) {
		assertEquals(0, expected.distanceTo(actual), EPSILON, message + ": expected " + expected + " but was " + actual);
	}

	@Test
	void measuredFromTheHighEndWhicheverIsGivenFirst() {
		Vec3 high = new Vec3(0, 10, 0);
		Vec3 low = new Vec3(3, 6, 0);
		for (TiedRopes.Rope rope : new TiedRopes.Rope[] {TiedRopes.Rope.between(high, low), TiedRopes.Rope.between(low, high)}) {
			assertAt(high, rope.top(), "the rope's top is its high end");
			assertAt(low, rope.bottom(), "the rope's bottom is its low end");
			assertEquals(5, rope.length(), EPSILON, "a three-four-five rope is five long");
		}
	}

	@Test
	void downTheRopeRunsFromTopToBottom() {
		TiedRopes.Rope rope = TiedRopes.Rope.between(new Vec3(0, 10, 0), new Vec3(0, 2, 0));
		assertAt(new Vec3(0, 10, 0), rope.at(0), "nothing down the rope is its top");
		assertAt(new Vec3(0, 6, 0), rope.at(4), "four down a vertical rope is four below its top");
		assertAt(new Vec3(0, 2, 0), rope.at(8), "its whole length down is its bottom");
	}

	@Test
	void takenHoldOfWhereItPassesNearest() {
		TiedRopes.Rope rope = TiedRopes.Rope.between(new Vec3(0, 10, 0), new Vec3(0, 2, 0));
		assertEquals(3, rope.nearest(new Vec3(1, 7, 0)), EPSILON, "a waist beside the rope holds it level with itself");
		assertEquals(0, rope.nearest(new Vec3(0, 14, 0)), EPSILON, "above the top, the rope is held at its top, not past it");
		assertEquals(8, rope.nearest(new Vec3(0, -5, 0)), EPSILON, "below the foot, the rope is held at its foot, not past it");

		TiedRopes.Rope slanted = TiedRopes.Rope.between(new Vec3(0, 4, 0), new Vec3(4, 0, 0));
		assertAt(new Vec3(2, 2, 0), slanted.at(slanted.nearest(new Vec3(3, 3, 0))), "a slanted rope is held where it passes nearest, square to it");
	}

	@Test
	void aRopeOfNoLengthIsOnlyItsTop() {
		Vec3 point = new Vec3(1, 2, 3);
		TiedRopes.Rope rope = TiedRopes.Rope.between(point, point);
		assertEquals(0, rope.nearest(new Vec3(5, 5, 5)), "a rope of no length is held at its top");
		assertAt(point, rope.at(1), "anywhere down a rope of no length is its top, not a point divided by nothing");
	}
}
