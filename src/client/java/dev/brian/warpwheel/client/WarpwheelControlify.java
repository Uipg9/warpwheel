package dev.brian.warpwheel.client;

import dev.isxander.controlify.api.ControlifyEntrypoint;
import dev.isxander.controlify.api.action.ActionEvents;
import dev.isxander.controlify.api.action.ActionSpec;
import dev.isxander.controlify.api.action.BuiltinActionLayers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Optional Controlify hook, only loaded through Controlify's "controlify" entrypoint (the mod runs fine without it).
 * Adds an "Open Warps" controller action that presses the Open Warps key. Its entry in
 * assets/controlify/controller/radial_icons.json (ender pearl) is what makes Controlify offer it in the radial
 * menu editor.
 */
public class WarpwheelControlify implements ControlifyEntrypoint {
	public static final String BIND_PATH = "open_warps";

	@Override
	public void onControlifyInitialize() {
		Identifier id = Identifier.fromNamespaceAndPath("warpwheel", BIND_PATH);
		ActionEvents.REGISTER_ACTIONS.subscribeForever(actions -> actions.register(ActionSpec.builder()
			.id(id)
			.name(Component.translatable(WarpwheelClient.KEY_NAME))
			.description(Component.translatable("controlify.binding.warpwheel.open_warps.desc"))
			.category(Component.translatable("key.category.warpwheel.warpwheel"))
			.layer(BuiltinActionLayers.IN_GAME)
			.build()));
		ActionEvents.REGISTER_PROXIES.subscribeForever(proxies -> proxies.proxyKeyMapping(id, WarpwheelClient.openWarpsKey()));
	}
}
