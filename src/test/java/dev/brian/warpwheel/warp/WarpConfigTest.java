package dev.brian.warpwheel.warp;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WarpConfigTest {
	@TempDir
	Path dir;

	@Test
	void missingFileWritesDefaults() throws Exception {
		Path file = dir.resolve("sub").resolve("warpwheel.json");
		assertEquals(WarpConfig.DEFAULT, WarpConfig.load(file));
		assertTrue(Files.exists(file));
		String text = Files.readString(file);
		var obj = JsonParser.parseString(text).getAsJsonObject();
		assertEquals("NONE", obj.get("costType").getAsString());
		assertEquals(1, obj.get("costAmount").getAsInt());
		assertEquals(0, obj.get("cooldownSeconds").getAsInt());
		assertTrue(obj.has("_comment"));
		assertTrue(text.contains("\n"), "pretty printed");
		// Re-reading the written file yields the same config.
		assertEquals(WarpConfig.DEFAULT, WarpConfig.load(file));
	}

	@Test
	void readsValues() throws Exception {
		Path file = dir.resolve("c.json");
		Files.writeString(file, "{\"costType\":\"XP_LEVELS\",\"costAmount\":3,\"cooldownSeconds\":30}");
		assertEquals(new WarpConfig(WarpConfig.CostType.XP_LEVELS, 3, 30), WarpConfig.load(file));
	}

	@Test
	void malformedReturnsDefaultAndLeavesFile() throws Exception {
		Path file = dir.resolve("c.json");
		String junk = "{ this is not json";
		Files.writeString(file, junk);
		assertEquals(WarpConfig.DEFAULT, WarpConfig.load(file));
		assertEquals(junk, Files.readString(file));
	}

	@Test
	void unknownCostTypeReturnsDefault() throws Exception {
		Path file = dir.resolve("c.json");
		String content = "{\"costType\":\"DIAMONDS\",\"costAmount\":3,\"cooldownSeconds\":30}";
		Files.writeString(file, content);
		assertEquals(WarpConfig.DEFAULT, WarpConfig.load(file));
		assertEquals(content, Files.readString(file));
	}

	@Test
	void clampsValues() throws Exception {
		Path file = dir.resolve("c.json");
		Files.writeString(file, "{\"costType\":\"ENDER_PEARLS\",\"costAmount\":999,\"cooldownSeconds\":-5}");
		assertEquals(new WarpConfig(WarpConfig.CostType.ENDER_PEARLS, 64, 0), WarpConfig.load(file));
		Files.writeString(file, "{\"costType\":\"ENDER_PEARLS\",\"costAmount\":-1,\"cooldownSeconds\":99999}");
		assertEquals(new WarpConfig(WarpConfig.CostType.ENDER_PEARLS, 0, 3600), WarpConfig.load(file));
	}

	@Test
	void isFree() {
		assertTrue(WarpConfig.DEFAULT.isFree());
		assertTrue(new WarpConfig(WarpConfig.CostType.XP_LEVELS, 0, 0).isFree());
		assertFalse(new WarpConfig(WarpConfig.CostType.XP_LEVELS, 1, 0).isFree());
	}

	@Test
	void costTypeIsCaseInsensitive() throws Exception {
		Path file = dir.resolve("c.json");
		Files.writeString(file, "{\"costType\":\"xp_levels\",\"costAmount\":2,\"cooldownSeconds\":5}");
		assertEquals(new WarpConfig(WarpConfig.CostType.XP_LEVELS, 2, 5), WarpConfig.load(file));
	}
}
