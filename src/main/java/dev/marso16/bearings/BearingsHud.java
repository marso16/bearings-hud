package dev.marso16.bearings;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.blaze3d.platform.InputConstants;

import dev.marso16.bearings.command.BearingsCommand;
import dev.marso16.bearings.config.BearingsConfig;
import dev.marso16.bearings.config.BearingsConfigScreen;
import dev.marso16.bearings.hud.HudInfo;
import dev.marso16.bearings.hud.HudRenderer;
import dev.marso16.bearings.navigation.Navigator;
import dev.marso16.bearings.navigation.ShareLocation;
import dev.marso16.bearings.util.Text;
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
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Client entrypoint for Bearings HUD. Wires everything together: keys, commands,
 * events and the HUD element, and runs the per-tick work.
 *
 * <p>Packages:
 * <ul>
 *   <li>{@code command}: the {@code /bearings} chat command</li>
 *   <li>{@code config}: settings file, settings screen, Mod Menu integration</li>
 *   <li>{@code hud}: building and drawing the HUD lines</li>
 *   <li>{@code navigation}: saved spots, death point, arrival, sharing your location</li>
 *   <li>{@code util}: shared text and dimension helpers</li>
 * </ul>
 */
public class BearingsHud implements ClientModInitializer {
	public static final String MOD_ID = "bearings-hud";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final KeyMapping.Category KEY_CATEGORY = KeyMapping.Category.register(id("main"));

	private static BearingsConfig config;

	private HudInfo hud;
	private Navigator navigator;

	private KeyMapping toggleKey;
	private KeyMapping settingsKey;
	private KeyMapping shareKey;

	/** Set when joining a world; handled on the next tick once the player exists. */
	private volatile boolean joinPending;
	/** A screen to open on the next tick (commands run while the chat screen is closing). */
	private Screen pendingScreen;

	@Override
	public void onInitializeClient() {
		config = BearingsConfig.load();
		hud = new HudInfo(config);
		navigator = new Navigator(config);

		toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.bearings-hud.toggle", InputConstants.KEY_H, KEY_CATEGORY));
		// Unbound by default to avoid clashing with other mods; bind them in Controls.
		settingsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.bearings-hud.settings", InputConstants.UNKNOWN.getValue(), KEY_CATEGORY));
		shareKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.bearings-hud.share", InputConstants.UNKNOWN.getValue(), KEY_CATEGORY));

		BearingsCommand command = new BearingsCommand(this);
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> command.register(dispatcher));

		ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> joinPending = true);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> mc.execute(navigator::onDisconnect));
		ClientTickEvents.END_CLIENT_TICK.register(this::onEndTick);
		HudElementRegistry.addLast(id("info"), new HudRenderer(config, hud));
	}

	private void onEndTick(Minecraft mc) {
		if (pendingScreen != null) {
			mc.gui.setScreen(pendingScreen);
			pendingScreen = null;
		}

		LocalPlayer player = mc.player;
		if (player == null) {
			return;
		}

		if (joinPending) {
			joinPending = false;
			navigator.onJoin(mc);
			if (!config.welcomeShown) {
				showWelcome(player);
			}
		}

		while (toggleKey.consumeClick()) {
			toggleVisible();
		}
		while (settingsKey.consumeClick()) {
			openSettingsNextTick(mc);
		}
		while (shareKey.consumeClick()) {
			ShareLocation.share(player);
		}

		navigator.tick(player);

		// When the HUD is hidden, skip building it.
		if (config.visible) {
			hud.update(mc, navigator.waypoints());
		}
	}

	/** Flips HUD visibility, saves it, and returns the new state. */
	public boolean toggleVisible() {
		config.visible = !config.visible;
		config.save();
		return config.visible;
	}

	/** Opens the settings screen on the next tick, returning to the current screen when closed. */
	public void openSettingsNextTick(Minecraft mc) {
		pendingScreen = new BearingsConfigScreen(mc.gui.screen(), config);
	}

	/** One-time chat tip, shown the first time you join a world with the mod installed. */
	private void showWelcome(LocalPlayer player) {
		player.sendSystemMessage(Text.prefix()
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

	public static BearingsConfig config() {
		return config;
	}

	public Navigator navigator() {
		return navigator;
	}

	/** This mod's version, e.g. "1.4.0". */
	public static String version() {
		return FabricLoader.getInstance().getModContainer(MOD_ID)
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString())
				.orElse("?");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
