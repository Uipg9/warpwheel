package dev.brian.warpwheel.warp;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Server-side warp settings, read from a small JSON file. */
public record WarpConfig(CostType costType, int costAmount, int cooldownSeconds) {
	public enum CostType { NONE, XP_LEVELS, ENDER_PEARLS }

	public static final WarpConfig DEFAULT = new WarpConfig(CostType.NONE, 1, 0);

	private static final Logger LOGGER = LoggerFactory.getLogger("warpwheel");
	private static final int MAX_COST = 64;
	private static final int MAX_COOLDOWN = 3600;
	private static final String COMMENT =
			"costType: NONE | XP_LEVELS | ENDER_PEARLS. costAmount: 0-64 per warp. cooldownSeconds: 0-3600.";
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public boolean isFree() {
		return costType == CostType.NONE || costAmount == 0;
	}

	/** Loads the config; writes defaults if missing. Malformed files fall back to DEFAULT and are left untouched. */
	public static WarpConfig load(Path file) {
		if (!Files.exists(file)) {
			writeDefaults(file);
			return DEFAULT;
		}
		try {
			JsonObject obj = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
			CostType type = CostType.valueOf(obj.get("costType").getAsString().trim().toUpperCase(Locale.ROOT));
			int amount = clamp(intOr(obj.get("costAmount"), DEFAULT.costAmount), 0, MAX_COST);
			int cooldown = clamp(intOr(obj.get("cooldownSeconds"), DEFAULT.cooldownSeconds), 0, MAX_COOLDOWN);
			return new WarpConfig(type, amount, cooldown);
		} catch (IOException | RuntimeException e) {
			LOGGER.warn("Could not read {} ({}); using defaults: free warps, no cooldown", file, e.toString());
			return DEFAULT;
		}
	}

	private static int intOr(JsonElement e, int fallback) {
		return e == null || e.isJsonNull() ? fallback : e.getAsInt();
	}

	private static int clamp(int v, int min, int max) {
		return Math.max(min, Math.min(max, v));
	}

	private static void writeDefaults(Path file) {
		JsonObject obj = new JsonObject();
		obj.addProperty("_comment", COMMENT);
		obj.addProperty("costType", DEFAULT.costType.name());
		obj.addProperty("costAmount", DEFAULT.costAmount);
		obj.addProperty("cooldownSeconds", DEFAULT.cooldownSeconds);
		try {
			Path parent = file.getParent();
			if (parent != null) Files.createDirectories(parent);
			Files.writeString(file, GSON.toJson(obj));
		} catch (IOException ignored) {
			// Unwritable config dir: run with defaults.
		}
	}
}
