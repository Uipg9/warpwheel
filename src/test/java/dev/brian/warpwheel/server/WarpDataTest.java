package dev.brian.warpwheel.server;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import dev.brian.warpwheel.warp.Warp;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WarpDataTest {
	@Test
	void codecRoundTripTwoPlayers() {
		UUID alice = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID bob = UUID.fromString("00000000-0000-0000-0000-000000000002");
		WarpData data = new WarpData();
		data.book(alice).add(new Warp("Home", "minecraft:overworld", 1.5, 64, -2.5, 90f, 10f));
		data.book(alice).add(new Warp("Mine", "minecraft:overworld", 10, -40, 3, 0f, 0f));
		data.book(bob).add(new Warp("Fort", "minecraft:the_nether", -10, 70, 3.25, -45f, 0f));

		JsonElement json = WarpData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
		WarpData back = WarpData.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();

		assertEquals(data.book(alice).list(), back.book(alice).list());
		assertEquals(data.book(bob).list(), back.book(bob).list());
		assertEquals(2, back.book(alice).size());
		assertEquals(List.of("Fort"), back.book(bob).list().stream().map(Warp::name).toList());
	}
}
