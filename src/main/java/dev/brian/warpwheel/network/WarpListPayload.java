package dev.brian.warpwheel.network;

import dev.brian.warpwheel.Warpwheel;
import dev.brian.warpwheel.warp.Warp;
import java.util.List;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client: the player's warps, a status line (result of the last action, may be empty),
 * and a short description of the warp cost ("Free", "Costs 1 XP level"...).
 */
public record WarpListPayload(List<Warp> warps, Component status, Component cost) implements CustomPacketPayload {
	public static final Type<WarpListPayload> TYPE = new Type<>(Warpwheel.id("list"));

	public static final StreamCodec<RegistryFriendlyByteBuf, WarpListPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.fromCodec(Warp.CODEC.listOf(), NbtAccounter::defaultQuota), WarpListPayload::warps,
		ComponentSerialization.STREAM_CODEC, WarpListPayload::status,
		ComponentSerialization.STREAM_CODEC, WarpListPayload::cost,
		WarpListPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
