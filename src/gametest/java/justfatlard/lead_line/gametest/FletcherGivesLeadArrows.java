package justfatlard.lead_line.gametest;

import justfatlard.pandorical.gametest.LootFinds;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

import java.util.Map;

/** A fletcher gives a hero of the village four lead arrows now and then, and what the game gives as often as ever. */
public final class FletcherGivesLeadArrows implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!Smoke.full()) return;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			String wrong = world.getServer().computeOnServer(s -> wrong(s.overworld(), world.getConnection().getServerPlayer().blockPosition()));
			if (!wrong.isEmpty()) throw new AssertionError(wrong);
		}
		System.out.println("[lead-line test] PASSED FletcherGivesLeadArrows");
	}

	private static String wrong(ServerLevel level, BlockPos at) {
		return LootFinds.wrong(level, at, BuiltInLootTables.FLETCHER_GIFT, Map.of("4 lead-line-justfatlard:lead_arrow", 0.1), 20_000);
	}
}
