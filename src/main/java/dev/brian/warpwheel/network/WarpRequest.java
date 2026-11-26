package dev.brian.warpwheel.network;

import dev.brian.warpwheel.Warpwheel;
import dev.brian.warpwheel.warp.WarpBook;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client -> server: one message for every warp action. {@code name} is the warp the action targets
 * (or the new warp's name for ADD, blank = biome + coords); {@code arg} is the new name for RENAME.
 */
public record WarpRequest(Action action, String name, String arg) implements CustomPacketPayload {
	public enum Action { LIST, ADD, TELEPORT, DELETE, RENAME }

	public static final Type<WarpRequest> TYPE = new Type<>(Warpwheel.id("request"));

	private static final StreamCodec<io.netty.buffer.ByteBuf, Action> ACTION_CODEC = ByteBufCodecs.VAR_INT.map(
		i -> i >= 0 && i < Action.values().length ? Action.values()[i] : Action.LIST, Action::ordinal);

	// Generous cap; the server sanitizes and truncates to WarpBook.MAX_NAME_LENGTH anyway.
	private static final int MAX_WIRE = WarpBook.MAX_NAME_LENGTH * 4;

	public static final StreamCodec<FriendlyByteBuf, WarpRequest> CODEC = StreamCodec.composite(
		ACTION_CODEC, WarpRequest::action,
		ByteBufCodecs.stringUtf8(MAX_WIRE), WarpRequest::name,
		ByteBufCodecs.stringUtf8(MAX_WIRE), WarpRequest::arg,
		WarpRequest::new);

	public static WarpRequest list() {
		return new WarpRequest(Action.LIST, "", "");
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
