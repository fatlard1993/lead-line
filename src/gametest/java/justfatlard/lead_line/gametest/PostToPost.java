package justfatlard.lead_line.gametest;

import justfatlard.lead_line.Tethers;
import justfatlard.lead_line.TiedRopes;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * A lead tied from one post to another forty-five blocks off, through the game's own clicks: it ties
 * there, holds, is taken hold of at its far end, stays when another lead leaves its second post, stays
 * when that post's chunk unloads and comes back, and is taken back in hand from it.
 */
public final class PostToPost implements FabricClientGameTest {
	private static final int LENGTH = 45;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			TestServerConnection connection = world.getConnection();
			connection.waitForChunksRender();
			BlockPos feet = server.computeOnServer(s -> connection.getServerPlayer().blockPosition());
			// At its chunk's east edge, so the second post is three chunks off: past what a loaded chunk keeps loaded.
			BlockPos near = new BlockPos((feet.getX() & ~15) + 15, feet.getY(), feet.getZ());
			BlockPos far = near.east(LENGTH);
			BlockPos beside = far.south(4);
			for (BlockPos post : List.of(near, far, beside)) {
				stand(server, post.north(), context);
				server.runOnServer(s -> s.overworld().setBlockAndUpdate(post, Blocks.OAK_FENCE.defaultBlockState()));
			}

			stand(server, near.north(), context);
			click(server, connection, near, new ItemStack(Items.LEAD));
			stand(server, far.north(), context);
			// A spare lead in hand, as a player stringing posts has: the click ties off the one, and starts no other.
			click(server, connection, far, new ItemStack(Items.LEAD));
			context.waitTicks(40);
			check(server.computeOnServer(s -> Tethers.holderOf(connection.getServerPlayer()) == null), "the lead is still in hand after clicking the second post");
			check(tied(server, near, far), "the lead does not run from the first post to the second");
			check(server.computeOnServer(s -> connection.getServerPlayer().getMainHandItem().getCount()) == 1, "tying off the lead spent another");

			// Taken hold of at its far end, away from the golem at its first post.
			context.getInput().holdKey(options -> options.keyShift);
			stand(server, far.west(), context);
			check(server.computeOnServer(s -> TiedRopes.downOf(connection.getServerPlayer()) != null), "the rope could not be taken hold of at its far end");
			context.getInput().releaseKey(options -> options.keyShift);
			server.runOnServer(s -> Tethers.toggle(connection.getServerPlayer()));

			// Another lead between the second post and one beside it, broken off: the long one stays.
			stand(server, far.north(), context);
			context.waitTicks(5);
			server.runOnServer(s -> connection.getServerPlayer().setShiftKeyDown(false));
			click(server, connection, beside, new ItemStack(Items.LEAD));
			click(server, connection, far, ItemStack.EMPTY);
			context.waitTicks(5);
			check(tied(server, beside, far), "the short lead is not tied to the second post");
			server.runOnServer(s -> s.overworld().setBlockAndUpdate(beside, Blocks.AIR.defaultBlockState()));
			context.waitTicks(10);
			check(!tied(server, beside, far), "the short lead outlived its post");
			check(tied(server, near, far), "the long lead went when a short one left its second post");
			clearDrops(server, near, far);

			// The second post's chunk unloads while the first's still ticks.
			server.runCommand("forceload add " + near.getX() + " " + near.getZ());
			server.runCommand("tp @a " + near.getX() + " " + (near.getY() + 1) + " " + (near.getZ() + 2000));
			server.waitFor(s -> !s.overworld().isLoaded(far));
			context.waitTicks(40);
			check(server.computeOnServer(s -> !s.overworld().isLoaded(far) && s.overworld().isPositionEntityTicking(near)), "the second post did not unload alone, so this proves nothing");
			check(server.computeOnServer(s -> golemAt(s, near) != null && golemAt(s, near).getLeashData() != null), "the lead dropped when its second post unloaded");
			stand(server, far.north(), context);
			server.waitFor(s -> s.overworld().isPositionEntityTicking(far));
			context.waitTicks(20);
			check(tied(server, near, far), "the lead is not tied to its second post once that is back");
			check(drops(server, near, far) == 0, "a lead dropped over the second post's unloading");

			// Taken back in hand from the second post.
			server.runOnServer(s -> {
				ServerPlayer player = connection.getServerPlayer();
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				LeashFenceKnotEntity knot = LeashFenceKnotEntity.getKnot(s.overworld(), far).orElseThrow();
				player.interactOn(knot, InteractionHand.MAIN_HAND, Vec3.ZERO);
			});
			context.waitTicks(5);
			check(server.computeOnServer(s -> Tethers.holderOf(connection.getServerPlayer()) != null), "clicking the second post's knot did not take the lead back in hand");

			// Tied off again, and the second post broken: that does drop it.
			click(server, connection, far, ItemStack.EMPTY);
			context.waitTicks(5);
			check(tied(server, near, far), "the lead did not tie off a second time");
			server.runOnServer(s -> LeashFenceKnotEntity.getKnot(s.overworld(), far).orElseThrow().discard());
			context.waitTicks(5);
			check(server.computeOnServer(s -> golemAt(s, near) == null) && drops(server, near, far) == 1, "its second knot gone, the lead did not drop once");
			System.out.println("[lead-line-test] post to post passed");
		}
	}

	private static void click(TestServerContext server, TestServerConnection connection, BlockPos fence, ItemStack held) {
		server.runOnServer(s -> {
			ServerPlayer player = connection.getServerPlayer();
			player.setItemInHand(InteractionHand.MAIN_HAND, held);
			player.gameMode.useItemOn(player, s.overworld(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(fence), Direction.UP, fence, false));
		});
	}

	private static CopperGolem golemAt(MinecraftServer s, BlockPos post) {
		return s.overworld().getEntitiesOfClass(CopperGolem.class, new AABB(post).inflate(1), Tethers::isHolder).stream().findFirst().orElse(null);
	}

	private static boolean tied(TestServerContext server, BlockPos from, BlockPos to) {
		return server.computeOnServer(s -> {
			CopperGolem golem = golemAt(s, from);
			return golem != null && golem.getLeashHolder() instanceof LeashFenceKnotEntity knot && !knot.isRemoved() && knot.getPos().equals(to);
		});
	}

	private static List<ItemEntity> dropped(MinecraftServer s, BlockPos one, BlockPos other) {
		return s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(one).minmax(new AABB(other)).inflate(8), item -> item.getItem().is(Items.LEAD));
	}

	private static int drops(TestServerContext server, BlockPos one, BlockPos other) {
		return server.computeOnServer(s -> dropped(s, one, other).size());
	}

	private static void clearDrops(TestServerContext server, BlockPos one, BlockPos other) {
		server.runOnServer(s -> dropped(s, one, other).forEach(ItemEntity::discard));
	}

	private static void stand(TestServerContext server, BlockPos at, ClientGameTestContext context) {
		server.runCommand("tp @a " + (at.getX() + 0.5) + " " + at.getY() + " " + (at.getZ() + 0.5));
		context.waitTicks(10);
	}

	private static void check(boolean holds, String otherwise) {
		if (!holds) throw new AssertionError(otherwise);
	}
}
