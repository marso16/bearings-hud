package dev.marso16.bearings.hud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Which ores are most common at a given Y level, based on vanilla ore generation.
 * Most ores generate in a "triangle": most often at a peak height, fading to zero at the edges.
 */
final class OreHints {
	/** An ore band: generates between minY and maxY, most often halfway between them. */
	private record Band(String ore, int minY, int maxY) {
		/** 1.0 at the peak, 0.0 at or outside the edges. */
		double weight(int y) {
			if (y <= minY || y >= maxY) return 0;
			double peak = (minY + maxY) / 2.0;
			double half = (maxY - minY) / 2.0;
			return 1 - Math.abs(y - peak) / half;
		}
	}

	/** Overworld ore triangles (the parts below the world bottom are simply never reached). */
	private static final List<Band> OVERWORLD = List.of(
			new Band("Diamond", -144, 16),   // best near the bottom (-59)
			new Band("Redstone", -96, -32),  // best around -64 .. -59
			new Band("Gold", -64, 32),       // best at -16
			new Band("Lapis", -32, 32),      // best at 0
			new Band("Iron", -24, 56),       // best at 16
			new Band("Copper", -16, 112),    // best at 48
			new Band("Coal", 0, 192),        // best at 96
			new Band("Iron", 80, 384),       // mountain iron, best at 232
			new Band("Emerald", -16, 480));  // mountains only, best at 232

	/** Only ores this common (relative to their own peak) are shown. */
	private static final double MIN_WEIGHT = 0.5;
	private static final int MAX_SHOWN = 3;

	private OreHints() {
	}

	/** e.g. "⛏ Ores: Diamond, Redstone", or null if nothing notable at this height. */
	static Component line(ResourceKey<Level> dimension, int y) {
		if (dimension == Level.NETHER) {
			// Ancient debris is most common between Y 8 and 22 (peak 15).
			return y >= 8 && y <= 22
					? Component.literal("⛏ Ancient Debris level").withStyle(ChatFormatting.LIGHT_PURPLE)
					: null;
		}
		if (dimension != Level.OVERWORLD) {
			return null;
		}

		record Hit(String ore, double weight) {
		}
		List<Hit> hits = new ArrayList<>();
		for (Band band : OVERWORLD) {
			double w = band.weight(y);
			if (w >= MIN_WEIGHT && hits.stream().noneMatch(h -> h.ore().equals(band.ore()))) {
				hits.add(new Hit(band.ore(), w));
			}
		}
		if (hits.isEmpty()) {
			return null;
		}
		hits.sort(Comparator.comparingDouble(Hit::weight).reversed());

		StringBuilder text = new StringBuilder("⛏ Ores: ");
		for (int i = 0; i < Math.min(MAX_SHOWN, hits.size()); i++) {
			if (i > 0) text.append(", ");
			text.append(hits.get(i).ore());
		}
		return Component.literal(text.toString()).withStyle(ChatFormatting.GOLD);
	}
}
