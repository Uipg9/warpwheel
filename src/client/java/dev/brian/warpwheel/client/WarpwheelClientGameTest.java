package dev.brian.warpwheel.client;

import dev.brian.warpwheel.Warpwheel;
import dev.brian.warpwheel.network.WarpRequest.Action;
import dev.brian.warpwheel.warp.Warp;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/**
 * In-game check in a survival world: open the warp screen, add a warp, walk away (server-side move),
 * warp back and confirm the player really moved; then rename and delete it.
 */
public class WarpwheelClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!FabricLoader.getInstance().isModLoaded(Warpwheel.MOD_ID)) {
			throw new AssertionError(Warpwheel.MOD_ID + " is not loaded");
		}
		context.waitForScreen(TitleScreen.class);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.waitTicks(60);
			world.getServer().runOnServer(server -> {
				for (ServerPlayer p : server.getPlayerList().getPlayers()) p.setGameMode(GameType.SURVIVAL);
			});
			context.waitTicks(5);

			context.runOnClient(WarpwheelClient::open);
			context.waitTicks(10);
			context.runOnClient(mc -> WarpScreen.send(Action.ADD, "", ""));
			context.waitTicks(10);
			List<Warp> warps = context.computeOnClient(mc -> WarpScreen.warps());
			if (warps.size() != 1) throw new AssertionError("expected 1 warp after Add Here, got " + warps);
			Warp home = warps.getFirst();
			if (!home.name().matches(".+ -?\\d+, -?\\d+")) {
				throw new AssertionError("default name should be '<Biome> x, z' but was '" + home.name() + "'");
			}
			context.takeScreenshot("warp_screen_one_warp");

			// Move the player 200 blocks away on the server, then warp back.
			world.getServer().runOnServer(server -> {
				ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
				p.teleportTo(p.getX() + 200, p.getY() + 40, p.getZ());
			});
			context.waitTicks(20);
			context.runOnClient(mc -> WarpScreen.send(Action.TELEPORT, home.name(), ""));
			context.waitTicks(20);
			double dist = context.computeOnClient(mc -> Math.sqrt(mc.player.distanceToSqr(home.x(), home.y(), home.z())));
			if (dist > 1.0) throw new AssertionError("warp did not move the player back (distance " + dist + ")");

			context.runOnClient(mc -> WarpScreen.send(Action.RENAME, home.name(), "Base"));
			context.waitTicks(10);
			String renamed = context.computeOnClient(mc -> WarpScreen.warps().getFirst().name());
			if (!"Base".equals(renamed)) throw new AssertionError("rename failed, name is " + renamed);
			context.runOnClient(WarpwheelClient::open);
			context.waitTicks(10);
			context.takeScreenshot("warp_screen_renamed");
			context.runOnClient(mc -> WarpScreen.send(Action.DELETE, "Base", ""));
			context.waitTicks(10);
			int left = context.computeOnClient(mc -> WarpScreen.warps().size());
			if (left != 0) throw new AssertionError("delete failed, " + left + " warps left");
		}
	}
}
