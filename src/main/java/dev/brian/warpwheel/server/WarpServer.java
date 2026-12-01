package dev.brian.warpwheel.server;

import dev.brian.warpwheel.Warpwheel;
import dev.brian.warpwheel.network.WarpListPayload;
import dev.brian.warpwheel.network.WarpRequest;
import dev.brian.warpwheel.warp.Warp;
import dev.brian.warpwheel.warp.WarpBook;
import dev.brian.warpwheel.warp.WarpConfig;
import dev.brian.warpwheel.warp.WarpRules;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Handles {@link WarpRequest}s on the (integrated) server. Nothing here checks command permissions,
 * which is why warps work in survival worlds with cheats off.
 */
public final class WarpServer {
	private static final Map<UUID, Long> LAST_WARP_TICK = new HashMap<>();
	private static WarpConfig config = WarpConfig.DEFAULT;

	private WarpServer() {}

	public static void setConfig(WarpConfig cfg) {
		config = cfg;
	}

	public static void handle(WarpRequest req, ServerPlayer player) {
		WarpData data = WarpData.get(player.level().getServer());
		WarpBook book = data.book(player.getUUID());
		Component status = switch (req.action()) {
			case LIST -> Component.empty();
			case ADD -> add(book, data, player, req.name());
			case TELEPORT -> teleport(book, player, req.name());
			case DELETE -> {
				boolean removed = book.remove(req.name());
				if (removed) data.setDirty();
				yield removed ? msg("deleted", req.name()) : msg("not_found", req.name());
			}
			case RENAME -> rename(book, data, req.name(), req.arg());
		};
		ServerPlayNetworking.send(player, new WarpListPayload(book.list(), status, costLine()));
	}

	private static Component add(WarpBook book, WarpData data, ServerPlayer player, String requestedName) {
		Optional<String> problem = WarpRules.addProblem(player.isDeadOrDying(), player.getY(), player.level().getMinY());
		if (problem.isPresent()) return msg(problem.get());
		String name = requestedName;
		if (WarpBook.sanitizeName(name).isEmpty()) {
			BlockPos pos = player.blockPosition();
			String biome = player.level().getBiome(pos).unwrapKey()
				.map(k -> WarpRules.prettyId(k.identifier().toString())).orElse("Warp");
			name = WarpBook.defaultName(biome, pos.getX(), pos.getZ());
		}
		Warp warp = new Warp(name, player.level().dimension().identifier().toString(),
			player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
		WarpBook.Result result = book.add(warp);
		if (result instanceof WarpBook.Ok ok) {
			data.setDirty();
			return msg("added", ok.name());
		}
		return msg(((WarpBook.Err) result).reason());
	}

	private static Component rename(WarpBook book, WarpData data, String oldName, String newName) {
		WarpBook.Result result = book.rename(oldName, newName);
		if (result instanceof WarpBook.Ok ok) {
			data.setDirty();
			return msg("renamed", ok.name());
		}
		return msg(((WarpBook.Err) result).reason(), oldName);
	}

	private static Component teleport(WarpBook book, ServerPlayer player, String name) {
		Optional<Warp> found = book.get(name);
		if (found.isEmpty()) return msg("not_found", name);
		Warp warp = found.get();
		if (player.isDeadOrDying() || player.isSleeping()) return msg("cant_now");

		Identifier dimId = Identifier.tryParse(warp.dimension());
		ServerLevel target = dimId == null ? null
			: player.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, dimId));
		if (target == null) return msg("missing_dimension", warp.dimension());

		boolean creative = player.isCreative() || player.isSpectator();
		long now = player.level().getServer().overworld().getGameTime();
		int wait = creative ? 0 : WarpRules.cooldownSecondsLeft(config.cooldownSeconds(),
			LAST_WARP_TICK.getOrDefault(player.getUUID(), Long.MIN_VALUE), now);
		if (wait > 0) return msg("cooldown", wait);

		Optional<String> problem = WarpRules.costProblem(config, creative, player.experienceLevel,
			countPearls(player.getInventory()));
		if (problem.isPresent()) return msg(problem.get(), config.costAmount());

		if (player.isPassenger()) player.stopRiding();
		ServerLevel from = player.level();
		from.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, 1f);
		if (!player.teleportTo(target, warp.x(), warp.y(), warp.z(), Set.of(), warp.yRot(), warp.xRot(), true)) {
			return msg("failed");
		}
		player.fallDistance = 0;
		target.playSound(null, warp.x(), warp.y(), warp.z(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, 1f);
		if (!creative) pay(player);
		LAST_WARP_TICK.put(player.getUUID(), now);
		return msg("teleported", warp.name());
	}

	private static void pay(ServerPlayer player) {
		if (config.isFree()) return;
		switch (config.costType()) {
			case XP_LEVELS -> player.giveExperienceLevels(-config.costAmount());
			case ENDER_PEARLS -> takePearls(player.getInventory(), config.costAmount());
			case NONE -> {}
		}
	}

	private static int countPearls(Inventory inv) {
		int n = 0;
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (s.is(Items.ENDER_PEARL)) n += s.getCount();
		}
		return n;
	}

	private static void takePearls(Inventory inv, int amount) {
		for (int i = 0; i < inv.getContainerSize() && amount > 0; i++) {
			ItemStack s = inv.getItem(i);
			if (s.is(Items.ENDER_PEARL)) {
				int take = Math.min(amount, s.getCount());
				s.shrink(take);
				amount -= take;
			}
		}
		inv.setChanged();
	}

	private static Component costLine() {
		if (config.isFree()) return Component.translatable("gui.warpwheel.cost.free");
		return switch (config.costType()) {
			case XP_LEVELS -> Component.translatable("gui.warpwheel.cost.xp", config.costAmount());
			case ENDER_PEARLS -> Component.translatable("gui.warpwheel.cost.pearls", config.costAmount());
			case NONE -> Component.translatable("gui.warpwheel.cost.free");
		};
	}

	private static Component msg(String key, Object... args) {
		return Component.translatable("message." + Warpwheel.MOD_ID + "." + key, args);
	}

	/** Forget cooldowns when the server stops (so a new world starts clean). */
	public static void reset() {
		LAST_WARP_TICK.clear();
	}
}
