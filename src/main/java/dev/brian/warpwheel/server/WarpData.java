package dev.brian.warpwheel.server;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.brian.warpwheel.Warpwheel;
import dev.brian.warpwheel.warp.WarpBook;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Every player's warps for this world, keyed by UUID string. Saved once, on the overworld. */
public class WarpData extends SavedData {
	private final Map<String, WarpBook> books;

	public WarpData() {
		this(Map.of());
	}

	private WarpData(Map<String, WarpBook> books) {
		this.books = new HashMap<>(books);
	}

	public static final Codec<WarpData> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.unboundedMap(Codec.STRING, WarpBook.CODEC).optionalFieldOf("players", Map.of()).forGetter(d -> d.books)
	).apply(i, WarpData::new));

	// dataFixType must be non-null on 26.3 (same as Shopkeeper).
	public static final SavedDataType<WarpData> TYPE = new SavedDataType<>(
		Warpwheel.id("warps"), WarpData::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

	public static WarpData get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	/** The player's book (created empty on first use). Call {@link #setDirty()} after changing it. */
	public WarpBook book(UUID player) {
		return books.computeIfAbsent(player.toString(), k -> new WarpBook());
	}
}
