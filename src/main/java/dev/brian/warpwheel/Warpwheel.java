package dev.brian.warpwheel;

import dev.brian.warpwheel.network.WarpListPayload;
import dev.brian.warpwheel.network.WarpRequest;
import dev.brian.warpwheel.server.WarpServer;
import dev.brian.warpwheel.warp.WarpConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Warpwheel implements ModInitializer {
	public static final String MOD_ID = "warpwheel";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// Payload types must be registered on both sides, so this lives in the common initializer.
		PayloadTypeRegistry.serverboundPlay().register(WarpRequest.TYPE, WarpRequest.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(WarpListPayload.TYPE, WarpListPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(WarpRequest.TYPE, (req, ctx) -> WarpServer.handle(req, ctx.player()));

		// Re-read the config each time a world starts, so edits apply without restarting the game.
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			WarpServer.reset();
			WarpServer.setConfig(WarpConfig.load(FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".json")));
		});
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
