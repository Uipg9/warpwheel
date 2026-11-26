package dev.brian.warpwheel.client;

import dev.isxander.controlify.api.ControlifyApi;
import dev.isxander.controlify.api.entrypoint.ControlifyEntrypoint;
import dev.isxander.controlify.api.entrypoint.InitContext;
import dev.isxander.controlify.api.entrypoint.PreInitContext;
import dev.isxander.controlify.bindings.BindContext;
import net.minecraft.network.chat.Component;

/**
 * Optional Controlify hook, only loaded through Controlify's "controlify" entrypoint (the mod runs fine without it).
 * Adds an "Open Warps" controller binding that presses the Open Warps key. Its entry in
 * assets/controlify/radial_icons.json (ender pearl) is what makes Controlify offer it in the radial menu editor;
 * the builder's radialCandidate() is deprecated for removal.
 */
public class WarpwheelControlify implements ControlifyEntrypoint {
	public static final String BIND_PATH = "open_warps";

	@Override
	public void onControlifyPreInit(PreInitContext ctx) {
		ctx.bindings().registerBinding(builder -> builder
			.id("warpwheel", BIND_PATH)
			.name(Component.translatable(WarpwheelClient.KEY_NAME))
			.description(Component.translatable("controlify.binding.warpwheel.open_warps.desc"))
			.category(Component.translatable("key.category.warpwheel.warpwheel"))
			.allowedContexts(BindContext.IN_GAME)
			.addKeyCorrelation(WarpwheelClient.openWarpsKey())
			.keyEmulation(WarpwheelClient.openWarpsKey()));
	}

	@Override
	public void onControlifyInit(InitContext ctx) {}

	@Override
	public void onControllersDiscovered(ControlifyApi controlify) {}
}
