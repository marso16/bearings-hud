package dev.marso16.bearings;

import java.util.List;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Draws the cached HUD lines in the top-left corner, on a translucent panel like the F3 screen. */
final class HudRenderer implements HudElement {
	private static final int MARGIN = 4;
	private static final int PADDING = 3;
	private static final int LINE_GAP = 2;
	private static final int TEXT_COLOR = 0xFFFFFFFF;       // ARGB: opaque white
	private static final int BACKGROUND_COLOR = 0x90000000; // ARGB: translucent black

	private final BearingsConfig config;
	private final HudInfo info;

	HudRenderer(BearingsConfig config, HudInfo info) {
		this.config = config;
		this.info = info;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		if (!config.visible) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		List<Component> lines = info.lines();

		// Nothing to show, or the F3 debug screen is open (it already shows this info).
		if (lines.isEmpty() || mc.getDebugOverlay().showDebugScreen()) {
			return;
		}

		Font font = mc.font;
		int lineHeight = font.lineHeight + LINE_GAP;

		int width = 0;
		for (Component line : lines) {
			width = Math.max(width, font.width(line));
		}
		int height = lines.size() * lineHeight - LINE_GAP;

		graphics.fill(MARGIN, MARGIN,
				MARGIN + width + PADDING * 2, MARGIN + height + PADDING * 2,
				BACKGROUND_COLOR);

		int x = MARGIN + PADDING;
		int y = MARGIN + PADDING;
		for (Component line : lines) {
			graphics.text(font, line, x, y, TEXT_COLOR, true);
			y += lineHeight;
		}
	}
}
