package dev.marso16.bearings.util;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Helpers for dimension ids and names. */
public final class Dimensions {
	public static final String OVERWORLD = "minecraft:overworld";
	public static final String NETHER = "minecraft:the_nether";
	public static final String END = "minecraft:the_end";

	/** Overworld blocks per Nether block. */
	public static final int NETHER_SCALE = 8;

	private Dimensions() {
	}

	/** e.g. "minecraft:the_nether" */
	public static String id(ResourceKey<Level> dimension) {
		return dimension.identifier().toString();
	}

	/** e.g. "the Nether", "the Overworld", or a tidied name for modded dimensions. */
	public static String displayName(String id) {
		return switch (id) {
			case OVERWORLD -> "the Overworld";
			case NETHER -> "the Nether";
			case END -> "the End";
			default -> Text.prettify(id.substring(id.indexOf(':') + 1));
		};
	}

	/** e.g. "Overworld", "Nether", "End" (no "the"), for compact text. */
	public static String shortName(String id) {
		return switch (id) {
			case OVERWORLD -> "Overworld";
			case NETHER -> "Nether";
			case END -> "End";
			default -> displayName(id);
		};
	}
}
