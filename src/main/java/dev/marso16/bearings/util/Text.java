package dev.marso16.bearings.util;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Shared text and chat formatting helpers. */
public final class Text {
	private Text() {
	}

	/** The gold "[Bearings] " prefix used on all chat messages from the mod. */
	public static MutableComponent prefix() {
		return Component.literal("[Bearings] ").withStyle(ChatFormatting.GOLD);
	}

	/** "123 / 64 / -456" */
	public static String xyz(int x, int y, int z) {
		return x + " / " + y + " / " + z;
	}

	/** "home" -> "Home" */
	public static String capitalize(String s) {
		return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
	}

	/** "dark_forest" -> "Dark Forest" */
	public static String prettify(String id) {
		StringBuilder out = new StringBuilder();
		for (String word : id.split("[_/]")) {
			if (word.isEmpty()) continue;
			if (!out.isEmpty()) out.append(' ');
			out.append(capitalize(word));
		}
		return out.toString();
	}
}
