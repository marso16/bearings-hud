package dev.marso16.bearings;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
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

	/** Set when joining a world; the first-time tip is sent once the player exists. */
	private volatile boolean welcomePending;

	@Override
	public void onInitializeClient() {
		config = BearingsConfig.load();
		info = new HudInfo(config);

		toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.bearings-hud.toggle", InputConstants.KEY_H, KEY_CATEGORY));

		BearingsCommand command = new BearingsCommand(config, info);
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> command.register(dispatcher));

		ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> welcomePending = !config.welcomeShown);
		ClientTickEvents.END_CLIENT_TICK.register(this::onEndTick);
		HudElementRegistry.addLast(id("info"), new HudRenderer(config, info));
	}

	private void onEndTick(Minecraft mc) {
		while (toggleKey.consumeClick()) {
			toggleVisible(config, info);
		}

		if (welcomePending && mc.player != null) {
			welcomePending = false;
			showWelcome(mc);
		}

		// When the HUD is hidden, skip all work.
		if (config.visible) {
			info.update(mc);
		}
	}

	/** Flips HUD visibility, saves it, and returns the new state. Used by the key and the command. */
	static boolean toggleVisible(BearingsConfig config, HudInfo info) {
		config.visible = !config.visible;
		config.save();
		info.invalidate();
		return config.visible;
	}

	/** One-time chat tip, shown the first time you join a world with the mod installed. */
	private void showWelcome(Minecraft mc) {
		mc.player.sendSystemMessage(BearingsCommand.prefix()
				.append(Component.literal("Press [").withStyle(ChatFormatting.GRAY))
				.append(Component.keybind("key.bearings-hud.toggle").withStyle(ChatFormatting.AQUA))
				.append(Component.literal("] to show/hide the HUD, or type ").withStyle(ChatFormatting.GRAY))
				.append(Component.literal("/bearings help").withStyle(style -> style
						.withColor(ChatFormatting.AQUA)
						.withClickEvent(new ClickEvent.SuggestCommand("/bearings help"))))
				.append(Component.literal(" for more.").withStyle(ChatFormatting.GRAY)));
		config.welcomeShown = true;
		config.save();
	}

	/** This mod's version, e.g. "1.2.0". */
	static String version() {
		return FabricLoader.getInstance().getModContainer(MOD_ID)
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString())
				.orElse("?");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
