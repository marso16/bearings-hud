package dev.marso16.bearings;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import net.fabricmc.loader.api.FabricLoader;

/**
 * User settings, stored as JSON in {@code config/bearings-hud.json} inside the game folder.
 * Add new settings as fields with a default value; older config files simply keep the default.
 */
public final class BearingsConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve(BearingsHud.MOD_ID + ".json");

	/** Whether the HUD is shown (toggled with the H key by default). */
	public boolean visible = true;

	/** Show the matching coordinates in the other dimension (Overworld <-> Nether). */
	public boolean showPortalCoords = true;

	/** Whether the one-time "how to use" chat tip has been shown. */
	public boolean welcomeShown = false;

	public static BearingsConfig load() {
		if (Files.exists(FILE)) {
			try (Reader reader = Files.newBufferedReader(FILE)) {
				BearingsConfig config = GSON.fromJson(reader, BearingsConfig.class);
				if (config != null) {
					return config;
				}
			} catch (IOException | JsonParseException e) {
				BearingsHud.LOGGER.warn("Could not read {}, using defaults", FILE, e);
			}
		}
		BearingsConfig config = new BearingsConfig();
		config.save(); // write the defaults so the file is easy to find and edit
		return config;
	}

	public void save() {
		try {
			Files.createDirectories(FILE.getParent());
			try (Writer writer = Files.newBufferedWriter(FILE)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException e) {
			BearingsHud.LOGGER.warn("Could not save {}", FILE, e);
		}
	}
}
