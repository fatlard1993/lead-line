package justfatlard.lead_line.gametest;

import justfatlard.pandorical.gametest.Curios;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.trading.MerchantOffer;

/** A wandering trader's curio can be a few lead arrows. */
public final class TraderCurio implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!Smoke.full()) return;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			String wrong = world.getServer().computeOnServer(s -> wrong(s.overworld(), world.getConnection().getServerPlayer().blockPosition()));
			if (!wrong.isEmpty()) throw new AssertionError(wrong);
		}
		System.out.println("[lead-line test] PASSED TraderCurio");
	}

	private static String wrong(ServerLevel level, BlockPos at) {
		MerchantOffer offer = Curios.offers(level, at, "lead-line-justfatlard:curio", 1).getFirst();
		String gives = offer.getResult().getCount() + " " + offer.getResult().getItem();
		if (!gives.equals("4 lead-line-justfatlard:lead_arrow")) return "a trader gives " + gives;
		return offer.getBaseCostA().getCount() == 3 ? "" : "a trader asks " + offer.getBaseCostA().getCount() + " emeralds";
	}
}
