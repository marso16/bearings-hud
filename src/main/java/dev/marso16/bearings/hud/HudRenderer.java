package dev.marso16.bearings.hud;

import java.util.List;

import org.joml.Matrix3x2fStack;

import dev.marso16.bearings.config.BearingsConfig;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Draws the cached HUD lines in the configured corner, on a translucent panel like the F3 screen. */
public final class HudRenderer implements HudElement {
	private static final int MARGIN = 4;
	private static final int PADDING = 3;
	private static final int LINE_GAP = 2;

	private final BearingsConfig config;
	private final HudInfo info;

	public HudRenderer(BearingsConfig config, HudInfo info) {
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

		// Nothing to show, or the F3 debug screen is open (it already shows most of this).
		if (lines.isEmpty() || mc.getDebugOverlay().showDebugScreen()) {
			return;
		}

		Font font = mc.font;
		int lineHeight = font.lineHeight + LINE_GAP;
		int textWidth = 0;
		for (Component line : lines) {
			textWidth = Math.max(textWidth, font.width(line));
		}
		int boxWidth = textWidth + PADDING * 2;
		int boxHeight = lines.size() * lineHeight - LINE_GAP + PADDING * 2;

		float scale = config.scale;
		// Work in "scaled" coordinates: the screen is smaller by the scale factor.
		int screenW = (int) (graphics.guiWidth() / scale);
		int screenH = (int) (graphics.guiHeight() / scale);
		boolean right = config.corner == BearingsConfig.Corner.TOP_RIGHT || config.corner == BearingsConfig.Corner.BOTTOM_RIGHT;
		boolean bottom = config.corner == BearingsConfig.Corner.BOTTOM_LEFT || config.corner == BearingsConfig.Corner.BOTTOM_RIGHT;
		int left = right ? screenW - MARGIN - boxWidth : MARGIN;
		int top = bottom ? screenH - MARGIN - boxHeight : MARGIN;

		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.scale(scale, scale);

		if (config.backgroundOpacity > 0) {
			int alpha = Math.round(config.backgroundOpacity * 2.55f);
			graphics.fill(left, top, left + boxWidth, top + boxHeight, alpha << 24);
		}

		int x = left + PADDING;
		int y = top + PADDING;
		int color = config.textColor.argb;
		for (Component line : lines) {
			// Right-aligned text looks tidier in the right-hand corners.
			int lineX = right ? left + boxWidth - PADDING - font.width(line) : x;
			graphics.text(font, line, lineX, y, color, true);
			y += lineHeight;
		}

		pose.popMatrix();
	}
}
