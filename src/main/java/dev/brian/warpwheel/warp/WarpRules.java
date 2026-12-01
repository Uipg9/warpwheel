package dev.brian.warpwheel.warp;

import java.util.Locale;
import java.util.Optional;

/** Pure rules and labels shared by the server handler and the screen. No game classes, so it unit-tests cleanly. */
public final class WarpRules {
	/** Translation-key suffixes for refusal messages (prefixed with {@code message.warpwheel.}). */
	public static final String NEED_XP = "need_xp";
	public static final String NEED_PEARLS = "need_pearls";
	public static final String CANT_NOW = "cant_now";

	private WarpRules() {}

	/** "minecraft:dark_forest" -> "Dark Forest". */
	public static String prettyId(String id) {
		String path = id.substring(id.indexOf(':') + 1);
		StringBuilder out = new StringBuilder();
		for (String word : path.split("[_/]")) {
			if (word.isEmpty()) continue;
			if (!out.isEmpty()) out.append(' ');
			out.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
		}
		return out.toString();
	}

	/** Friendly dimension name; vanilla ones drop the "The". */
	public static String dimensionLabel(String dimensionId) {
		return switch (dimensionId) {
			case "minecraft:overworld" -> "Overworld";
			case "minecraft:the_nether" -> "Nether";
			case "minecraft:the_end" -> "End";
			default -> prettyId(dimensionId);
		};
	}

	/** Why the player can't pay for a warp, or empty if they can (or it's free). */
	public static Optional<String> costProblem(WarpConfig cfg, boolean creative, int xpLevels, int enderPearls) {
		if (creative || cfg.isFree()) return Optional.empty();
		return switch (cfg.costType()) {
			case XP_LEVELS -> xpLevels >= cfg.costAmount() ? Optional.empty() : Optional.of(NEED_XP);
			case ENDER_PEARLS -> enderPearls >= cfg.costAmount() ? Optional.empty() : Optional.of(NEED_PEARLS);
			case NONE -> Optional.empty();
		};
	}

	/** Why the player can't save a warp here (dead/dying, or below the level's build floor), or empty if they can. */
	public static Optional<String> addProblem(boolean deadOrDying, double y, int minBuildHeight) {
		return deadOrDying || y < minBuildHeight ? Optional.of(CANT_NOW) : Optional.empty();
	}

	/** Whole seconds (rounded up) until the next warp is allowed; 20 ticks per second. */
	public static int cooldownSecondsLeft(int cooldownSeconds, long lastWarpTick, long nowTick) {
		if (cooldownSeconds <= 0 || lastWarpTick == Long.MIN_VALUE) return 0;
		long left = lastWarpTick + cooldownSeconds * 20L - nowTick;
		return left <= 0 ? 0 : (int) ((left + 19) / 20);
	}

	/** Horizontal+vertical block distance to the warp, only when it's in the player's dimension. */
	public static Optional<Integer> distance(Warp w, String playerDimension, double px, double py, double pz) {
		if (!w.dimension().equals(playerDimension)) return Optional.empty();
		double dx = w.x() - px, dy = w.y() - py, dz = w.z() - pz;
		return Optional.of((int) Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz)));
	}
}
