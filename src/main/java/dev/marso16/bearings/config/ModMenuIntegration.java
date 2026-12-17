package dev.marso16.bearings.config;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

import dev.marso16.bearings.BearingsHud;

/**
 * Adds a settings (gear) button for Bearings HUD on Mod Menu's Mods screen.
 * Only loaded when Mod Menu is installed; the mod works fine without it.
 */
public final class ModMenuIntegration implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return parent -> new BearingsConfigScreen(parent, BearingsHud.config());
	}
}
