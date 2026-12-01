package dev.brian.warpwheel.warp;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** One player's ordered list of warps. Names are unique case-insensitively. */
public final class WarpBook {
	public static final int MAX_WARPS = 64;
	public static final int MAX_NAME_LENGTH = 32;

	public static final String INVALID_NAME = "invalid_name";
	public static final String FULL = "full";
	public static final String NOT_FOUND = "not_found";

	public static final Codec<WarpBook> CODEC = Warp.CODEC.listOf().xmap(WarpBook::new, WarpBook::list);

	public sealed interface Result permits Ok, Err {}

	public record Ok(String name) implements Result {}

	public record Err(String reason) implements Result {}

	private final List<Warp> warps = new ArrayList<>();

	public WarpBook() {}

	public WarpBook(List<Warp> warps) {
		this.warps.addAll(warps);
	}

	public static Optional<String> sanitizeName(String raw) {
		if (raw == null) return Optional.empty();
		StringBuilder sb = new StringBuilder(raw.length());
		boolean pendingSpace = false;
		for (int i = 0; i < raw.length(); i++) {
			char c = raw.charAt(i);
			if (c == '§' || c == 0x7F || c < 0x20) continue;
			if (Character.isWhitespace(c) || Character.isSpaceChar(c)) {
				pendingSpace = true;
				continue;
			}
			if (pendingSpace && !sb.isEmpty()) sb.append(' ');
			pendingSpace = false;
			sb.append(c);
		}
		String s = sb.toString().trim();
		if (s.length() > MAX_NAME_LENGTH) s = truncate(s, MAX_NAME_LENGTH).trim();
		return s.isEmpty() ? Optional.empty() : Optional.of(s);
	}

	public static String defaultName(String biomeName, int x, int z) {
		String coords = " " + x + ", " + z;
		String biome = sanitizeName(biomeName).orElse("Warp");
		int room = MAX_NAME_LENGTH - coords.length();
		if (biome.length() > room) biome = room <= 0 ? "" : truncate(biome, room).trim();
		return sanitizeName(biome + coords).orElse("Warp");
	}

	public Result add(Warp w) {
		Optional<String> clean = sanitizeName(w.name());
		if (clean.isEmpty()) return new Err(INVALID_NAME);
		if (warps.size() >= MAX_WARPS) return new Err(FULL);
		String name = uniqueName(clean.get(), -1);
		warps.add(w.withName(name));
		return new Ok(name);
	}

	public Result rename(String oldName, String newName) {
		int idx = indexOf(oldName);
		if (idx < 0) return new Err(NOT_FOUND);
		Optional<String> clean = sanitizeName(newName);
		if (clean.isEmpty()) return new Err(INVALID_NAME);
		String name = uniqueName(clean.get(), idx);
		warps.set(idx, warps.get(idx).withName(name));
		return new Ok(name);
	}

	public boolean remove(String name) {
		int idx = indexOf(name);
		if (idx < 0) return false;
		warps.remove(idx);
		return true;
	}

	public Optional<Warp> get(String name) {
		int idx = indexOf(name);
		return idx < 0 ? Optional.empty() : Optional.of(warps.get(idx));
	}

	/** Immutable snapshot: safe to hand to a payload that is encoded later on the network thread. */
	public List<Warp> list() {
		return List.copyOf(warps);
	}

	/** {@code s} cut to at most {@code max} chars without splitting a surrogate pair. */
	private static String truncate(String s, int max) {
		if (s.length() <= max) return s;
		int end = Character.isHighSurrogate(s.charAt(max - 1)) ? max - 1 : max;
		return s.substring(0, end);
	}

	public int size() {
		return warps.size();
	}

	private int indexOf(String name) {
		if (name == null) return -1;
		for (int i = 0; i < warps.size(); i++) {
			if (warps.get(i).name().equalsIgnoreCase(name)) return i;
		}
		return -1;
	}

	/** Returns {@code base} or "base (n)" not used by any warp other than {@code ignoreIndex}. */
	private String uniqueName(String base, int ignoreIndex) {
		if (!taken(base, ignoreIndex)) return base;
		for (int n = 2; ; n++) {
			String suffix = " (" + n + ")";
			String trimmedBase = base;
			if (trimmedBase.length() + suffix.length() > MAX_NAME_LENGTH) {
				trimmedBase = truncate(trimmedBase, MAX_NAME_LENGTH - suffix.length()).trim();
			}
			String candidate = trimmedBase + suffix;
			if (!taken(candidate, ignoreIndex)) return candidate;
		}
	}

	private boolean taken(String name, int ignoreIndex) {
		for (int i = 0; i < warps.size(); i++) {
			if (i != ignoreIndex && warps.get(i).name().equalsIgnoreCase(name)) return true;
		}
		return false;
	}
}
