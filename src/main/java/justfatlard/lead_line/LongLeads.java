package justfatlard.lead_line;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * What a lead from one post to another needs of the game once it runs past vanilla's twelve blocks.
 *
 * <p>The game looks for the leads on a post, or in a hand, within sixteen blocks only. A longer one
 * would not tie to the second post, would not come off it by hand, and would be dropped when any
 * other lead left that post, the knot taken for empty. And its two posts can be chunks apart, so one
 * can unload while the other still ticks, which the game takes for the post being gone.
 */
public final class LongLeads {
	private LongLeads() {}

	/** What the game found near here, and every lead from a post or an arrow that passes the test and could reach. */
	public static List<Leashable> withFar(ServerLevel level, Vec3 center, Predicate<Leashable> test, List<Leashable> near) {
		double across = 2 * (Tethers.LONGEST + 2);
		List<CopperGolem> far = Tethers.golemsIn(level, AABB.ofSize(center, across, across, across),
			golem -> Tethers.isHolder(golem) && test.test(golem) && !near.contains(golem));
		if (far.isEmpty()) return near;
		List<Leashable> all = new ArrayList<>(near);
		all.addAll(far);
		return all;
	}

	/** Whether this is a post's knot that went only because its chunk unloaded: the post still stands. */
	static boolean unloaded(Entity end) {
		return end instanceof LeashFenceKnotEntity && end.getRemovalReason() == Entity.RemovalReason.UNLOADED_TO_CHUNK;
	}

	/** Whether this lead's second post is out of the loaded world, to be left tied until it is back. Back, it is tied to it again. */
	public static boolean awaitsPost(ServerLevel level, CopperGolem golem) {
		if (!Tethers.isHolder(golem) || !(golem.getLeashHolder() instanceof LeashFenceKnotEntity knot) || !unloaded(knot)) return false;
		BlockPos post = knot.getPos();
		if (!level.isLoaded(post)) return true;
		golem.setLeashedTo(LeashFenceKnotEntity.getOrCreateKnot(level, post), true);
		return false;
	}
}
