package dev.marso16.bearings.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import dev.marso16.bearings.config.BearingsConfig;
import dev.marso16.bearings.navigation.Waypoints;
import dev.marso16.bearings.util.Dimensions;
import dev.marso16.bearings.util.Text;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Builds the HUD lines once per client tick (20x per second). The renderer only draws
 * the cached result, so the per-frame cost stays tiny.
 */
public final class HudInfo {
	/** How far down to look for the ground while flying. */
	private static final int MAX_GROUND_SCAN = 256;
	/** How far away the terrain is sampled to decide whether you're underground. */
	private static final int SURFACE_SAMPLE_DISTANCE = 8;
	/** Count as underground once this many blocks below the surrounding surface... */
	private static final int UNDERGROUND_ENTER_DEPTH = 3;
	/** ...and stop once back within this many blocks of it (prevents flicker at the boundary). */
	private static final int UNDERGROUND_EXIT_DEPTH = 1;
	/** Moves bigger than this in one tick are teleports, not speed. */
	private static final double TELEPORT_DISTANCE = 20;

	private final BearingsConfig config;
	private List<Component> lines = List.of();

	// Speed tracking (blocks per second, smoothed).
	private Vec3 lastEntityPos;
	private double horizontalSpeed;
	private double verticalSpeed;
	private double totalSpeed;

	/** Whether you were underground last tick (for hysteresis). */
	private boolean underground;

	public HudInfo(BearingsConfig config) {
		this.config = config;
	}

	public List<Component> lines() {
		return lines;
	}

	/** Horizontal speed in blocks per second (smoothed), used for ETAs. */
	public double horizontalSpeed() {
		return horizontalSpeed;
	}

	public void update(Minecraft mc, Waypoints waypoints) {
		LocalPlayer player = mc.player;
		ClientLevel level = mc.level;
		if (player == null || level == null) {
			lines = List.of();
			lastEntityPos = null;
			return;
		}

		Entity moving = player.getVehicle() != null ? player.getVehicle() : player;
		updateSpeed(moving.position());

		BlockPos pos = player.blockPosition();
		ResourceKey<Level> dimension = level.dimension();
		List<Component> out = new ArrayList<>(10);

		// --- Always-on lines ---
		if (config.showCoords) {
			out.add(Component.literal("XYZ: " + Text.xyz(pos.getX(), pos.getY(), pos.getZ())));
		}
		if (config.showPortalCoords) {
			Component portal = portalLine(pos, dimension);
			if (portal != null) out.add(portal);
		}
		if (config.showFacing) {
			out.add(Component.literal("Facing: " + facingText(player.getDirection())));
		}
		if (config.showBiome) {
			Identifier biome = level.getBiome(pos.getX(), pos.getY(), pos.getZ())
					.unwrapKey().map(ResourceKey::identifier).orElse(null);
			out.add(Component.literal("Biome: ").append(biomeName(biome)));
		}

		// --- Context lines: only when they matter ---
		if (config.showElytra && player.isFallFlying()) {
			addElytraLines(out, level, player);
		} else if (config.showMountSpeed && player.getVehicle() != null) {
			out.add(Component.empty().append(player.getVehicle().getName())
					.append(": " + speedText(horizontalSpeed)));
		}
		// Only while standing on the ground (or riding something that is): mobs can't spawn in mid-air.
		if (config.showSpawnWarning && dimension == Level.OVERWORLD && !player.isSpectator() && moving.onGround()) {
			int blockLight = level.getBrightness(LightLayer.BLOCK, pos);
			// Hostile mobs need block light 0 and dim sky light (night, caves, deep shade).
			if (blockLight == 0 && level.getMaxLocalRawBrightness(pos) <= 7) {
				out.add(Component.literal("⚠ Mobs can spawn here (light 0)").withStyle(ChatFormatting.YELLOW));
			}
		}
		if (config.showOreHint && isUnderground(level, pos)) {
			Component ores = OreHints.line(dimension, pos.getY());
			if (ores != null) out.add(ores);
		}
		if (config.showSleepHint && dimension == Level.OVERWORLD
				&& (level.isDarkOutside() || level.isThundering())) {
			out.add(Component.literal("☾ You can sleep now").withStyle(ChatFormatting.AQUA));
		}

		// --- Navigation target ---
		if (config.showTarget && waypoints != null) {
			waypoints.active().ifPresent(target -> out.add(targetLine(target, player.position(), dimension)));
		}

		lines = List.copyOf(out);
	}

	// ------------------------------------------------------------------ speed

	private void updateSpeed(Vec3 now) {
		if (lastEntityPos != null) {
			Vec3 d = now.subtract(lastEntityPos);
			if (d.length() < TELEPORT_DISTANCE) {
				// Exponential smoothing so the numbers don't jitter every tick.
				double h = Math.hypot(d.x, d.z) * 20;
				double v = d.y * 20;
				horizontalSpeed += (h - horizontalSpeed) * 0.3;
				verticalSpeed += (v - verticalSpeed) * 0.3;
				totalSpeed += (d.length() * 20 - totalSpeed) * 0.3;
			}
		}
		lastEntityPos = now;
	}

	private static String speedText(double blocksPerSecond) {
		return String.format(Locale.ROOT, "%.1f b/s", blocksPerSecond);
	}

	// ------------------------------------------------------------ underground

	/**
	 * Whether you're underground, judged by the terrain around you rather than the column
	 * you're standing in, so digging your own shaft (open to the sky) doesn't matter.
	 * Samples the surface height a few blocks away in four directions and compares your
	 * Y level to the lowest of them, with a small dead zone so the result doesn't flicker.
	 */
	private boolean isUnderground(ClientLevel level, BlockPos pos) {
		int surface = Integer.MAX_VALUE;
		int d = SURFACE_SAMPLE_DISTANCE;
		int[][] offsets = {{d, 0}, {-d, 0}, {0, d}, {0, -d}};
		for (int[] o : offsets) {
			int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX() + o[0], pos.getZ() + o[1]);
			surface = Math.min(surface, h);
		}
		int depth = surface - pos.getY();
		underground = underground ? depth > UNDERGROUND_EXIT_DEPTH : depth >= UNDERGROUND_ENTER_DEPTH;
		return underground;
	}

	// ----------------------------------------------------------------- elytra

	private void addElytraLines(List<Component> out, ClientLevel level, LocalPlayer player) {
		int altitude = altitudeAboveGround(level, player);
		String alt = altitude < 0 ? ">" + MAX_GROUND_SCAN : String.valueOf(altitude);
		out.add(Component.literal("Elytra: " + speedText(totalSpeed) + "  Alt " + alt));

		// Warn when the ground is less than ~2.5 seconds away at the current sink rate.
		if (altitude >= 0 && verticalSpeed < -5 && altitude / -verticalSpeed < 2.5) {
			out.add(Component.literal("⚠ PULL UP!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
		}
	}

	/** Blocks between the player's feet and the first non-air block below, or -1 if too far. */
	private static int altitudeAboveGround(ClientLevel level, LocalPlayer player) {
		BlockPos.MutableBlockPos cursor = player.blockPosition().mutable();
		int startY = cursor.getY();
		for (int i = 0; i < MAX_GROUND_SCAN && cursor.getY() > level.getMinY(); i++) {
			cursor.move(Direction.DOWN);
			if (!level.isEmptyBlock(cursor)) {
				return startY - cursor.getY() - 1;
			}
		}
		return -1;
	}

	// -------------------------------------------------------------- targeting

	private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

	/**
	 * "↗ Home 152 m (y +12) ETA 0:21". Targets in the paired dimension (Overworld <-> Nether)
	 * are converted, so you can travel through the Nether to reach an Overworld target.
	 */
	private Component targetLine(Waypoints.Point target, Vec3 me, ResourceKey<Level> dimension) {
		String myDim = Dimensions.id(dimension);
		String name = Text.capitalize(target.name());
		double tx = target.x() + 0.5;
		double tz = target.z() + 0.5;
		String via = null;

		if (!target.dimension().equals(myDim)) {
			boolean targetOverworld = target.dimension().equals(Dimensions.OVERWORLD);
			boolean targetNether = target.dimension().equals(Dimensions.NETHER);
			if (targetOverworld && dimension == Level.NETHER) {
				tx /= Dimensions.NETHER_SCALE;
				tz /= Dimensions.NETHER_SCALE;
				via = "via Nether";
			} else if (targetNether && dimension == Level.OVERWORLD) {
				tx *= Dimensions.NETHER_SCALE;
				tz *= Dimensions.NETHER_SCALE;
				via = "via Overworld";
			} else {
				return Component.literal("◆ " + name + ": in " + Dimensions.displayName(target.dimension()))
						.withStyle(ChatFormatting.GRAY);
			}
		}

		double dx = tx - me.x;
		double dz = tz - me.z;
		double distance = Math.hypot(dx, dz);

		MutableComponent line = Component.literal(arrow(dx, dz, distance) + " " + name + " ")
				.withStyle(ChatFormatting.GREEN)
				.append(Component.literal(Math.round(distance) + " m").withStyle(ChatFormatting.WHITE));
		if (via == null) {
			int dy = target.y() - (int) Math.floor(me.y);
			if (Math.abs(dy) >= 3) {
				line.append(Component.literal(" (y " + (dy > 0 ? "+" : "") + dy + ")").withStyle(ChatFormatting.GRAY));
			}
		} else {
			line.append(Component.literal(" " + via).withStyle(ChatFormatting.GRAY));
		}
		if (horizontalSpeed >= 1.0 && distance >= 3) {
			line.append(Component.literal(" ETA " + duration(distance / horizontalSpeed)).withStyle(ChatFormatting.GRAY));
		}
		return line;
	}

	/** An arrow relative to where the player is looking: ↑ means straight ahead. */
	private static String arrow(double dx, double dz, double distance) {
		if (distance < 1.5) return "●";
		LocalPlayer player = Minecraft.getInstance().player;
		// Minecraft yaw: 0 = south (+Z), 90 = west (-X); increasing yaw turns right.
		double targetYaw = Math.toDegrees(Math.atan2(dz, dx)) - 90;
		double relative = wrapDegrees(targetYaw - player.getYRot());
		int index = Math.floorMod((int) Math.round(relative / 45.0), 8);
		return ARROWS[index];
	}

	private static double wrapDegrees(double degrees) {
		double d = degrees % 360;
		if (d >= 180) d -= 360;
		if (d < -180) d += 360;
		return d;
	}

	private static String duration(double seconds) {
		long s = Math.round(seconds);
		if (s >= 3600) return String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60);
		return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
	}

	// ------------------------------------------------------------ basic lines

	/**
	 * The matching position in the other dimension: Overworld coordinates divided by 8 in the
	 * Nether, Nether coordinates multiplied by 8 in the Overworld. Y stays the same, since portals
	 * search near the same height. Returns null where it doesn't apply (the End, modded dimensions).
	 */
	private static Component portalLine(BlockPos pos, ResourceKey<Level> dimension) {
		if (dimension == Level.OVERWORLD) {
			return Component.literal("Nether: " + Text.xyz(
					Math.floorDiv(pos.getX(), Dimensions.NETHER_SCALE), pos.getY(), Math.floorDiv(pos.getZ(), Dimensions.NETHER_SCALE)));
		}
		if (dimension == Level.NETHER) {
			return Component.literal("Overworld: " + Text.xyz(
					pos.getX() * Dimensions.NETHER_SCALE, pos.getY(), pos.getZ() * Dimensions.NETHER_SCALE));
		}
		return null;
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
		String fallback = Text.prettify(biome.getPath());
		return Component.translatableWithFallback(Util.makeDescriptionId("biome", biome), fallback);
	}
}
