package justfatlard.lead_line;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * The words of the reading on the action bar and block-tip's card, from positions alone: kept apart
 * from {@link Tethers}, which needs a running game to load, so the wording can be checked without one.
 */
final class Reading {
	private Reading() {}

	/** How far out the feet are from the post the lead leaves from, how far above or below it, and the length the lead is held at. */
	static String describe(Vec3 anchor, Vec3 feet, Double length) {
		BlockPos post = BlockPos.containing(anchor);
		double across = Math.hypot(feet.x - (post.getX() + 0.5), feet.z - (post.getZ() + 0.5));
		double rise = feet.y - post.getY();
		String height = Math.abs(rise) < 0.5 ? "level with the post" : one(Math.abs(rise)) + (rise > 0 ? " up" : " down");
		String line = one(across) + " blocks out, " + height;
		return length == null ? line : line + ", held at " + one(length);
	}

	/** To a tenth, with a point whatever the server's language. */
	static String one(double value) {
		return String.format(java.util.Locale.ROOT, "%.1f", value);
	}
}
