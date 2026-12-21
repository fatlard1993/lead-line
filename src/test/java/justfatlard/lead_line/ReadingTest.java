package justfatlard.lead_line;

import java.util.Locale;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The reading on the action bar and block-tip's card: how far out from the post, how far up or down, and the length held. */
class ReadingTest {
	/** A post at block 10, 64, 10: its lead leaves from somewhere inside that block. */
	private static final Vec3 ANCHOR = new Vec3(10.5, 64.6, 10.5);

	@Test
	void outAndLevelWithThePost() {
		assertEquals("3.0 blocks out, level with the post", Reading.describe(ANCHOR, new Vec3(13.5, 64.2, 10.5), null),
			"three blocks east of the post's middle, within half a block of its height, is level with it");
	}

	@Test
	void upOrDownFromThePost() {
		assertEquals("4.0 blocks out, 2.0 up", Reading.describe(ANCHOR, new Vec3(10.5, 66, 14.5), null), "two above the post reads up");
		assertEquals("5.0 blocks out, 7.5 down", Reading.describe(ANCHOR, new Vec3(13.5, 56.5, 14.5), null), "below the post reads down, without a minus sign");
	}

	@Test
	void saysTheLengthOnlyWhenHeld() {
		assertEquals("0.0 blocks out, level with the post, held at 12.5", Reading.describe(ANCHOR, new Vec3(10.5, 64, 10.5), 12.5),
			"a held lead says the length it is held at");
	}

	@Test
	void writtenTheSameWhateverTheServersLanguage() {
		Locale before = Locale.getDefault();
		try {
			Locale.setDefault(Locale.GERMANY);
			assertEquals("2.5", Reading.one(2.5), "a server in German still writes a point, not a comma");
		} finally {
			Locale.setDefault(before);
		}
	}
}
