package dev.brian.warpwheel.warp;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class WarpBookTest {
	private static Warp warp(String name) {
		return new Warp(name, "minecraft:overworld", 1.5, 64, -2.5, 90f, 10f);
	}

	@Test
	void sanitizeStripsControlCharsAndSectionSign() {
		assertEquals(Optional.of("Home"), WarpBook.sanitizeName("H\u0001o\u007Fm§e"));
	}

	@Test
	void sanitizeCollapsesWhitespaceAndTrims() {
		assertEquals(Optional.of("My Base"), WarpBook.sanitizeName("  My  　  Base  "));
		assertEquals(Optional.of("My Base"), WarpBook.sanitizeName("My \t\n Base"));
	}

	@Test
	void sanitizeTruncatesToMaxLength() {
		String raw = "a".repeat(40);
		assertEquals(WarpBook.MAX_NAME_LENGTH, WarpBook.sanitizeName(raw).orElseThrow().length());
		// Truncation that ends on a space gets re-trimmed.
		String spaced = "b".repeat(31) + " c";
		assertEquals("b".repeat(31), WarpBook.sanitizeName(spaced).orElseThrow());
	}

	@Test
	void sanitizeEmptyAndNull() {
		assertTrue(WarpBook.sanitizeName(null).isEmpty());
		assertTrue(WarpBook.sanitizeName("").isEmpty());
		assertTrue(WarpBook.sanitizeName(" \t \u0002§ ").isEmpty());
	}

	@Test
	void defaultNameFormat() {
		assertEquals("Plains 120, -45", WarpBook.defaultName("Plains", 120, -45));
		String longName = WarpBook.defaultName("X".repeat(40), 1, 2);
		assertTrue(longName.length() <= WarpBook.MAX_NAME_LENGTH);
		assertFalse(longName.isEmpty());
	}

	@Test
	void addReturnsSanitizedName() {
		WarpBook book = new WarpBook();
		assertEquals(new WarpBook.Ok("Home"), book.add(warp("  Home ")));
		assertEquals("Home", book.get("home").orElseThrow().name());
	}

	@Test
	void addInvalidName() {
		WarpBook book = new WarpBook();
		assertEquals(new WarpBook.Err(WarpBook.INVALID_NAME), book.add(warp("   ")));
		assertEquals(0, book.size());
	}

	@Test
	void addDedupesCaseInsensitive() {
		WarpBook book = new WarpBook();
		book.add(warp("Home"));
		assertEquals(new WarpBook.Ok("home (2)"), book.add(warp("home")));
		assertEquals(new WarpBook.Ok("HOME (3)"), book.add(warp("HOME")));
		assertEquals(3, book.size());
	}

	@Test
	void addDedupeTruncatesLongBase() {
		WarpBook book = new WarpBook();
		String name = "n".repeat(WarpBook.MAX_NAME_LENGTH);
		book.add(warp(name));
		String expected = "n".repeat(WarpBook.MAX_NAME_LENGTH - 4) + " (2)";
		assertEquals(new WarpBook.Ok(expected), book.add(warp(name)));
		assertEquals(WarpBook.MAX_NAME_LENGTH, expected.length());
	}

	@Test
	void addFullAt64() {
		WarpBook book = new WarpBook();
		for (int i = 0; i < WarpBook.MAX_WARPS; i++) {
			assertInstanceOf(WarpBook.Ok.class, book.add(warp("w" + i)));
		}
		assertEquals(new WarpBook.Err(WarpBook.FULL), book.add(warp("extra")));
		assertEquals(WarpBook.MAX_WARPS, book.size());
	}

	@Test
	void renameNotFound() {
		assertEquals(new WarpBook.Err(WarpBook.NOT_FOUND), new WarpBook().rename("nope", "x"));
	}

	@Test
	void renameInvalidName() {
		WarpBook book = new WarpBook();
		book.add(warp("A"));
		assertEquals(new WarpBook.Err(WarpBook.INVALID_NAME), book.rename("A", "§ "));
	}

	@Test
	void renameDedupesAndKeepsOrder() {
		WarpBook book = new WarpBook();
		book.add(warp("A"));
		book.add(warp("B"));
		book.add(warp("C"));
		assertEquals(new WarpBook.Ok("c (2)"), book.rename("a", "c"));
		assertEquals(List.of("c (2)", "B", "C"), book.list().stream().map(Warp::name).toList());
		Warp renamed = book.list().get(0);
		assertEquals(1.5, renamed.x());
		assertEquals(90f, renamed.yRot());
	}

	@Test
	void renameSelfDifferentCaseAllowed() {
		WarpBook book = new WarpBook();
		book.add(warp("home"));
		assertEquals(new WarpBook.Ok("Home"), book.rename("HOME", "Home"));
		assertEquals("Home", book.list().get(0).name());
	}

	@Test
	void removeAndGetCaseInsensitive() {
		WarpBook book = new WarpBook();
		book.add(warp("Base"));
		assertTrue(book.get("bAsE").isPresent());
		assertFalse(book.remove("other"));
		assertTrue(book.remove("BASE"));
		assertTrue(book.get("Base").isEmpty());
		assertEquals(0, book.size());
	}

	@Test
	void listIsUnmodifiable() {
		WarpBook book = new WarpBook();
		book.add(warp("A"));
		assertThrows(UnsupportedOperationException.class, () -> book.list().add(warp("B")));
	}

	@Test
	void withNameKeepsOtherFields() {
		Warp w = warp("A").withName("B");
		assertEquals("B", w.name());
		assertEquals("minecraft:overworld", w.dimension());
		assertEquals(10f, w.xRot());
	}

	@Test
	void codecRoundTrip() {
		WarpBook book = new WarpBook();
		book.add(warp("A"));
		book.add(new Warp("Nether", "minecraft:the_nether", -10, 70, 3.25, -45f, 0f));
		JsonElement json = WarpBook.CODEC.encodeStart(JsonOps.INSTANCE, book).getOrThrow();
		WarpBook back = WarpBook.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
		assertEquals(book.list(), back.list());
	}

	@Test
	void warpCodecUsesSpecFieldNames() {
		JsonElement json = Warp.CODEC.encodeStart(JsonOps.INSTANCE, warp("A")).getOrThrow();
		var obj = json.getAsJsonObject();
		for (String k : List.of("name", "dimension", "x", "y", "z", "yRot", "xRot")) {
			assertTrue(obj.has(k), k);
		}
	}

	@Test
	void listIsSnapshotNotLiveView() {
		WarpBook book = new WarpBook();
		book.add(warp("A"));
		List<Warp> sent = book.list();
		book.add(warp("B"));
		book.remove("A");
		assertEquals(List.of("A"), sent.stream().map(Warp::name).toList());
	}

	private static boolean hasLoneSurrogate(String s) {
		return s.codePoints().anyMatch(cp -> Character.charCount(cp) == 1 && Character.isSurrogate((char) cp));
	}

	@Test
	void sanitizeTruncatesOnCodePointBoundary() {
		String name = WarpBook.sanitizeName("a".repeat(31) + "😀").orElseThrow();
		assertFalse(hasLoneSurrogate(name), name);
		assertEquals("a".repeat(31), name);
	}

	@Test
	void dedupeTruncatesOnCodePointBoundary() {
		WarpBook book = new WarpBook();
		String raw = "a".repeat(27) + "😀" + "aaa";
		assertEquals(new WarpBook.Ok(raw), book.add(warp(raw)));
		WarpBook.Ok second = assertInstanceOf(WarpBook.Ok.class, book.add(warp(raw)));
		assertFalse(hasLoneSurrogate(second.name()), second.name());
		assertTrue(second.name().length() <= WarpBook.MAX_NAME_LENGTH);
		assertEquals("a".repeat(27) + " (2)", second.name());
		assertTrue(book.get(second.name()).isPresent());
	}
}
