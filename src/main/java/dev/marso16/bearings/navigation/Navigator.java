package dev.marso16.bearings.navigation;

import dev.marso16.bearings.config.BearingsConfig;
import dev.marso16.bearings.util.Dimensions;
import dev.marso16.bearings.util.Text;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * Owns the saved spots for the current world, records the death point,
 * and clears the active target once you arrive.
 */
public final class Navigator {
	/** You've "arrived" at a target within this many blocks horizontally... */
	private static final double ARRIVAL_DISTANCE = 3.0;
	/** ...and this many blocks vertically. */
	private static final double ARRIVAL_HEIGHT = 4.0;

	private final BearingsConfig config;

	/** Saved spots for the current world/server; null while not in a world. */
	private Waypoints waypoints;
	/** Tracks the death transition so the death point is saved once per death. */
	private boolean wasDead;

	public Navigator(BearingsConfig config) {
		this.config = config;
	}

	/** Null while not in a world. */
	public Waypoints waypoints() {
		return waypoints;
	}

	public void onJoin(Minecraft mc) {
		waypoints = Waypoints.forCurrentWorld(mc);
		wasDead = false;
	}

	public void onDisconnect() {
		waypoints = null;
	}

	public void tick(LocalPlayer player) {
		if (waypoints == null) return;
		checkDeath(player);
		checkArrival(player);
	}

	/** Saves the death point once per death and makes it the active target. */
	private void checkDeath(LocalPlayer player) {
		boolean dead = player.isDeadOrDying();
		if (dead && !wasDead && config.autoDeathPoint) {
			BlockPos pos = player.blockPosition();
			String dimension = Dimensions.id(player.level().dimension());
			waypoints.set(Waypoints.DEATH, dimension, pos.getX(), pos.getY(), pos.getZ());
			waypoints.setActive(Waypoints.DEATH);
			player.sendSystemMessage(Text.prefix().append(Component.literal("Death point saved at "
					+ Text.xyz(pos.getX(), pos.getY(), pos.getZ()) + " in " + Dimensions.displayName(dimension)
					+ ". The HUD will point you back to it.").withStyle(ChatFormatting.GRAY)));
		}
		wasDead = dead;
	}

	/** Clears the active target once you reach it (same dimension, within a few blocks). */
	private void checkArrival(LocalPlayer player) {
		if (player.isDeadOrDying()) return;
		waypoints.active().ifPresent(target -> {
			if (!target.dimension().equals(Dimensions.id(player.level().dimension()))) return;
			double dx = target.x() + 0.5 - player.getX();
			double dz = target.z() + 0.5 - player.getZ();
			double dy = target.y() - player.getY();
			if (Math.hypot(dx, dz) <= ARRIVAL_DISTANCE && Math.abs(dy) <= ARRIVAL_HEIGHT) {
				waypoints.setActive(null);
				player.sendSystemMessage(Text.prefix().append(Component.literal("Arrived at "
						+ Text.capitalize(target.name()) + ".").withStyle(ChatFormatting.GREEN)));
			}
		});
	}
}
