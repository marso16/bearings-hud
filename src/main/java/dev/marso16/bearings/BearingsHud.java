package dev.marso16.bearings;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Client entrypoint for Bearings HUD.
 *
 * <p>The HUD text is rebuilt once per game tick (20x per second) by {@link HudInfo},
 * and the renderer only draws the cached text each frame, so the per-frame cost stays tiny.
 */
public class BearingsHud implements ClientModInitializer {
	public static final String MOD_ID = "bearings-hud";

	private final HudInfo info = new HudInfo();

	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(info::update);
		HudElementRegistry.addLast(id("info"), new HudRenderer(info));
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	/** Shared by the tick updater and renderer, both of which run on the client thread. */
	static Minecraft mc() {
		return Minecraft.getInstance();
	}
}
