package dev.marso16.bearings;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Client entrypoint for Bearings HUD.
 *
 * <p>The HUD text is rebuilt at most once per game tick (20x per second) by {@link HudInfo},
 * and the renderer only draws the cached text each frame, so the per-frame cost stays tiny.
 */
public class BearingsHud implements ClientModInitializer {
	public static final String MOD_ID = "bearings-hud";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final KeyMapping.Category KEY_CATEGORY = KeyMapping.Category.register(id("main"));

	private BearingsConfig config;
	private HudInfo info;
	private KeyMapping toggleKey;

	@Override
	public void onInitializeClient() {
		config = BearingsConfig.load();
		info = new HudInfo(config);

		toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.bearings-hud.toggle", InputConstants.KEY_H, KEY_CATEGORY));

		ClientTickEvents.END_CLIENT_TICK.register(this::onEndTick);
		HudElementRegistry.addLast(id("info"), new HudRenderer(config, info));
	}

	private void onEndTick(Minecraft mc) {
		while (toggleKey.consumeClick()) {
			config.visible = !config.visible;
			config.save();
			info.invalidate();
		}

		// When the HUD is hidden, skip all work.
		if (config.visible) {
			info.update(mc);
		}
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
