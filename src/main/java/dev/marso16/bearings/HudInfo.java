package dev.marso16.bearings;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/**
 * Collects the information shown on the HUD. Updated once per client tick,
 * and only rebuilds the lines when something actually changed.
 */
final class HudInfo {
	private List<Component> lines = List.of();

	// Last values used to build the lines, so unchanged ticks cost almost nothing.
	private BlockPos lastPos;
	private Direction lastFacing;
	private Identifier lastBiome;

	List<Component> lines() {
		return lines;
	}

	void update(Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null) {
			lines = List.of();
			lastPos = null;
			return;
		}

		BlockPos pos = player.blockPosition();
		Direction facing = player.getDirection();
		Identifier biome = mc.level.getBiome(pos.getX(), pos.getY(), pos.getZ())
				.unwrapKey()
				.map(key -> key.identifier())
				.orElse(null);

		if (pos.equals(lastPos) && facing == lastFacing && java.util.Objects.equals(biome, lastBiome)) {
			return;
		}
		lastPos = pos;
		lastFacing = facing;
		lastBiome = biome;

		lines = List.of(
				Component.literal("XYZ: " + pos.getX() + " / " + pos.getY() + " / " + pos.getZ()),
				Component.literal("Facing: " + facingText(facing)),
				Component.literal("Biome: ").append(biomeName(biome))
		);
	}

	/** e.g. "North (-Z)" */
	private static String facingText(Direction facing) {
		String name = facing.getName();
		String pretty = Character.toUpperCase(name.charAt(0)) + name.substring(1);
		String axis = switch (facing) {
			case NORTH -> "-Z";
			case SOUTH -> "+Z";
			case WEST -> "-X";
			case EAST -> "+X";
			default -> "";
		};
		return pretty + " (" + axis + ")";
	}

	/** Uses the game's translated biome name, e.g. "Dark Forest"; modded biomes fall back to a tidied id. */
	private static Component biomeName(Identifier biome) {
		if (biome == null) {
			return Component.literal("Unknown");
		}
		String fallback = prettify(biome.getPath());
		return Component.translatableWithFallback(Util.makeDescriptionId("biome", biome), fallback);
	}

	private static String prettify(String path) {
		StringBuilder out = new StringBuilder();
		for (String word : path.split("_")) {
			if (word.isEmpty()) continue;
			if (!out.isEmpty()) out.append(' ');
			out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
		}
		return out.toString();
	}
}
