package dev.marso16.bearings;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;

/**
 * Collects the information shown on the HUD. Updated once per client tick,
 * and only rebuilds the lines when something actually changed.
 */
final class HudInfo {
	/** Overworld blocks per Nether block. */
	private static final int NETHER_SCALE = 8;

	private final BearingsConfig config;
	private List<Component> lines = List.of();

	// Last values used to build the lines, so unchanged ticks cost almost nothing.
	private BlockPos lastPos;
	private Direction lastFacing;
	private Identifier lastBiome;
	private ResourceKey<Level> lastDimension;

	HudInfo(BearingsConfig config) {
		this.config = config;
	}

	List<Component> lines() {
		return lines;
	}

	/** Forces the lines to be rebuilt on the next update (e.g. after a setting changed). */
	void invalidate() {
		lastPos = null;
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
		ResourceKey<Level> dimension = mc.level.dimension();
		Identifier biome = mc.level.getBiome(pos.getX(), pos.getY(), pos.getZ())
				.unwrapKey()
				.map(ResourceKey::identifier)
				.orElse(null);

		if (pos.equals(lastPos) && facing == lastFacing
				&& dimension == lastDimension && Objects.equals(biome, lastBiome)) {
			return;
		}
		lastPos = pos;
		lastFacing = facing;
		lastDimension = dimension;
		lastBiome = biome;

		List<Component> newLines = new ArrayList<>(4);
		newLines.add(Component.literal("XYZ: " + xyz(pos.getX(), pos.getY(), pos.getZ())));
		if (config.showPortalCoords) {
			Component portal = portalLine(pos, dimension);
			if (portal != null) {
				newLines.add(portal);
			}
		}
		newLines.add(Component.literal("Facing: " + facingText(facing)));
		newLines.add(Component.literal("Biome: ").append(biomeName(biome)));
		lines = List.copyOf(newLines);
	}

	/**
	 * The matching position in the other dimension: Overworld coordinates divided by 8 in the
	 * Nether, Nether coordinates multiplied by 8 in the Overworld. Y stays the same, since portals
	 * search near the same height. Returns null where it doesn't apply (the End, modded dimensions).
	 */
	private static Component portalLine(BlockPos pos, ResourceKey<Level> dimension) {
		if (dimension == Level.OVERWORLD) {
			return Component.literal("Nether: " + xyz(
					Math.floorDiv(pos.getX(), NETHER_SCALE), pos.getY(), Math.floorDiv(pos.getZ(), NETHER_SCALE)));
		}
		if (dimension == Level.NETHER) {
			return Component.literal("Overworld: " + xyz(
					pos.getX() * NETHER_SCALE, pos.getY(), pos.getZ() * NETHER_SCALE));
		}
		return null;
	}

	private static String xyz(int x, int y, int z) {
		return x + " / " + y + " / " + z;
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
