package dev.brian.warpwheel.client;

import dev.brian.warpwheel.network.WarpListPayload;
import dev.brian.warpwheel.network.WarpRequest;
import dev.brian.warpwheel.network.WarpRequest.Action;
import dev.brian.warpwheel.warp.Warp;
import dev.brian.warpwheel.warp.WarpBook;
import dev.brian.warpwheel.warp.WarpRules;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The warp list. Plain vanilla widgets so mouse, keyboard and Controlify's controller navigation all work.
 * Rows: name + where, then Go / Rename / X. "Add Here" saves the current spot (blank name = biome + coords).
 */
public class WarpScreen extends Screen {
	static final int ROWS_PER_PAGE = 6;
	private static final int ROW_H = 22;
	private static final int TOP = 62;

	/** Last list the server sent, so reopening the screen shows warps immediately. */
	private static List<Warp> cached = List.of();
	private static Component costLine = Component.empty();

	private Component status = Component.empty();
	private int page;
	private EditBox nameBox;
	private String pendingName = "";

	public WarpScreen() {
		super(Component.translatable("gui.warpwheel.title"));
	}

	/** Server reply: refresh rows and show the result of the last action. */
	public void accept(WarpListPayload payload) {
		remember(payload);
		if (!payload.status().getString().isEmpty()) status = payload.status();
		page = Math.min(page, maxPage());
		rebuildWidgets();
	}

	static void remember(WarpListPayload payload) {
		cached = List.copyOf(payload.warps());
		costLine = payload.cost();
	}

	static void clearCache() {
		cached = List.of();
		costLine = Component.empty();
	}

	public static List<Warp> warps() {
		return cached;
	}

	private int maxPage() {
		return Math.max(0, (cached.size() - 1) / ROWS_PER_PAGE);
	}

	private int panelWidth() {
		return Math.min(width - 20, 360);
	}

	@Override
	protected void init() {
		int w = panelWidth();
		int left = (width - w) / 2;

		if (nameBox != null) pendingName = nameBox.getValue();
		nameBox = new EditBox(font, left, 36, w - 84, 20, Component.translatable("gui.warpwheel.name"));
		nameBox.setMaxLength(WarpBook.MAX_NAME_LENGTH);
		nameBox.setHint(Component.translatable("gui.warpwheel.name_hint"));
		nameBox.setValue(pendingName);
		addRenderableWidget(nameBox);
		addRenderableWidget(Button.builder(Component.translatable("gui.warpwheel.add"), b -> {
			send(Action.ADD, nameBox.getValue(), "");
			nameBox.setValue("");
		}).bounds(left + w - 80, 36, 80, 20).build());

		int start = page * ROWS_PER_PAGE;
		for (int i = 0; i < ROWS_PER_PAGE && start + i < cached.size(); i++) {
			Warp warp = cached.get(start + i);
			int y = TOP + i * ROW_H;
			int x = left + w - 134;
			addRenderableWidget(Button.builder(Component.translatable("gui.warpwheel.go"), b -> {
				send(Action.TELEPORT, warp.name(), "");
				onClose();
			}).bounds(x, y, 44, 20).build());
			addRenderableWidget(Button.builder(Component.translatable("gui.warpwheel.rename"),
				b -> minecraft.gui.setScreen(new RenameScreen(this, warp.name()))).bounds(x + 46, y, 64, 20).build());
			addRenderableWidget(Button.builder(Component.literal("X"), b -> confirmDelete(warp.name()))
				.bounds(x + 112, y, 22, 20).build());
		}

		int bottom = TOP + ROWS_PER_PAGE * ROW_H + 8;
		Button prev = addRenderableWidget(Button.builder(Component.literal("<"), b -> {
			page--;
			rebuildWidgets();
		}).bounds(left, bottom, 30, 20).build());
		prev.active = page > 0;
		Button next = addRenderableWidget(Button.builder(Component.literal(">"), b -> {
			page++;
			rebuildWidgets();
		}).bounds(left + 34, bottom, 30, 20).build());
		next.active = page < maxPage();
		addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
			.bounds(left + w - 80, bottom, 80, 20).build());
	}

	private void confirmDelete(String name) {
		minecraft.gui.setScreen(new ConfirmScreen(yes -> {
			minecraft.gui.setScreen(this);
			if (yes) send(Action.DELETE, name, "");
		}, Component.translatable("gui.warpwheel.delete_title"), Component.literal(name)));
	}

	static void send(Action action, String name, String arg) {
		if (ClientPlayNetworking.canSend(WarpRequest.TYPE)) {
			ClientPlayNetworking.send(new WarpRequest(action, name, arg));
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick);
		int w = panelWidth();
		int left = (width - w) / 2;
		g.centeredText(font, title, width / 2, 8, 0xFFFFFFFF);
		g.centeredText(font, costLine, width / 2, 20, 0xFFA0A0A0);

		if (cached.isEmpty()) {
			g.centeredText(font, Component.translatable("gui.warpwheel.empty"), width / 2, TOP + 6, 0xFFA0A0A0);
		}
		String dim = minecraft.player == null ? "" : minecraft.player.level().dimension().identifier().toString();
		int start = page * ROWS_PER_PAGE;
		int textW = w - 140;
		for (int i = 0; i < ROWS_PER_PAGE && start + i < cached.size(); i++) {
			Warp warp = cached.get(start + i);
			int y = TOP + i * ROW_H;
			g.text(font, font.plainSubstrByWidth(warp.name(), textW), left, y + 1, 0xFFFFFFFF);
			String where = WarpRules.dimensionLabel(warp.dimension()) + "  " + (int) Math.floor(warp.x()) + ", "
				+ (int) Math.floor(warp.y()) + ", " + (int) Math.floor(warp.z());
			if (minecraft.player != null) {
				where += WarpRules.distance(warp, dim, minecraft.player.getX(), minecraft.player.getY(), minecraft.player.getZ())
					.map(d -> "  (" + d + "m)").orElse("");
			}
			g.text(font, font.plainSubstrByWidth(where, textW), left, y + 11, 0xFF909090);
		}

		int bottom = TOP + ROWS_PER_PAGE * ROW_H + 8;
		if (maxPage() > 0) {
			g.text(font, (page + 1) + "/" + (maxPage() + 1), left + 70, bottom + 6, 0xFFA0A0A0);
		}
		g.centeredText(font, status, width / 2, bottom + 28, 0xFFFFFF80);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Small "rename this warp" screen. */
	static class RenameScreen extends Screen {
		private final WarpScreen parent;
		private final String oldName;
		private EditBox box;

		RenameScreen(WarpScreen parent, String oldName) {
			super(Component.translatable("gui.warpwheel.rename_title"));
			this.parent = parent;
			this.oldName = oldName;
		}

		@Override
		protected void init() {
			int w = Math.min(width - 20, 240);
			int left = (width - w) / 2;
			box = new EditBox(font, left, height / 2 - 20, w, 20, Component.translatable("gui.warpwheel.name"));
			box.setMaxLength(WarpBook.MAX_NAME_LENGTH);
			box.setValue(oldName);
			addRenderableWidget(box);
			setInitialFocus(box);
			addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> {
				minecraft.gui.setScreen(parent);
				send(Action.RENAME, oldName, box.getValue());
			}).bounds(left, height / 2 + 6, w / 2 - 2, 20).build());
			addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
				.bounds(left + w / 2 + 2, height / 2 + 6, w / 2 - 2, 20).build());
		}

		@Override
		public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
			super.extractRenderState(g, mouseX, mouseY, partialTick);
			g.centeredText(font, title, width / 2, height / 2 - 36, 0xFFFFFFFF);
		}

		@Override
		public void onClose() {
			minecraft.gui.setScreen(parent);
		}

		@Override
		public boolean isPauseScreen() {
			return false;
		}
	}
}
