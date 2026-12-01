package dev.brian.warpwheel.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.brian.warpwheel.Warpwheel;
import dev.brian.warpwheel.network.WarpListPayload;
import dev.brian.warpwheel.network.WarpRequest;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * "Open Warps" key (unbound by default, set it in Controls). With Controlify installed,
 * {@link WarpwheelControlify} adds a controller binding that presses this key and can sit on the radial menu.
 */
public class WarpwheelClient implements ClientModInitializer {
	public static final String KEY_NAME = "key.warpwheel.open_warps";
	private static KeyMapping openWarps;

	/** Registered on first use: Controlify's entrypoint may run before ours. */
	public static synchronized KeyMapping openWarpsKey() {
		if (openWarps == null) {
			KeyMapping.Category category = KeyMapping.Category.register(Warpwheel.id("warpwheel"));
			openWarps = KeyMappingHelper.registerKeyMapping(
				new KeyMapping(KEY_NAME, InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category));
		}
		return openWarps;
	}

	@Override
	public void onInitializeClient() {
		KeyMapping key = openWarpsKey();
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (key.consumeClick()) {
				if (mc.player != null && mc.gui.screen() == null) open(mc);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(WarpListPayload.TYPE, (payload, ctx) -> {
			if (ctx.client().gui.screen() instanceof WarpScreen screen) {
				screen.accept(payload);
			} else {
				// Screen already closed (e.g. after Go): cache the list and show the result above the hotbar.
				WarpScreen.remember(payload);
				if (ctx.player() != null && !payload.status().getString().isEmpty()) {
					ctx.player().sendOverlayMessage(payload.status());
				}
			}
		});
		// Don't show the previous world's warps when joining another one.
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> WarpScreen.clearCache());
	}

	/** Opens the warp screen; if the server doesn't have the mod, says so instead. */
	public static void open(Minecraft mc) {
		if (!ClientPlayNetworking.canSend(WarpRequest.TYPE)) {
			if (mc.player != null) mc.player.sendOverlayMessage(Component.translatable("message.warpwheel.no_server"));
			return;
		}
		mc.gui.setScreen(new WarpScreen());
		ClientPlayNetworking.send(WarpRequest.list());
	}
}
