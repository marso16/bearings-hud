package dev.marso16.bearings.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import dev.marso16.bearings.BearingsHud;
import net.fabricmc.loader.api.FabricLoader;

/**
 * User settings, stored as JSON in {@code config/bearings-hud.json} inside the game folder.
 * Add new settings as fields with a default value; older config files simply keep the default.
 */
public final class BearingsConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve(BearingsHud.MOD_ID + ".json");

	public enum Corner { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

	/** Text colour presets (ARGB). */
	public enum TextColor {
		WHITE(0xFFFFFFFF), YELLOW(0xFFFFFF55), AQUA(0xFF55FFFF), GREEN(0xFF55FF55), GOLD(0xFFFFAA00);

		public final int argb;

		TextColor(int argb) {
			this.argb = argb;
		}
	}

	// --- HUD ---

	/** Whether the HUD is shown (toggled with the H key by default). */
	public boolean visible = true;
	public Corner corner = Corner.TOP_LEFT;
	/** HUD size multiplier, 0.5 to 2.0. */
	public float scale = 1.0f;
	public TextColor textColor = TextColor.WHITE;
	/** Background panel opacity in percent, 0 (none) to 100. */
	public int backgroundOpacity = 55;

	// --- Lines ---

	public boolean showCoords = true;
	/** Show the matching coordinates in the other dimension (Overworld <-> Nether). */
	public boolean showPortalCoords = true;
	public boolean showFacing = true;
	public boolean showBiome = true;

	// --- Context lines (only appear when relevant) ---

	/** Speed, altitude and a ground warning while flying with an elytra. */
	public boolean showElytra = true;
	/** Speed while riding a horse, boat, etc. */
	public boolean showMountSpeed = true;
	/** Warning when standing where hostile mobs can spawn (Overworld). */
	public boolean showSpawnWarning = true;
	/** Which ores are most common at your Y level, while underground. */
	public boolean showOreHint = true;
	/** Tells you when you can sleep (Overworld). */
	public boolean showSleepHint = true;

	// --- Navigation ---

	/** Show the arrow, distance and ETA to the active target. */
	public boolean showTarget = true;
	/** Save your death point automatically and point to it after respawning. */
	public boolean autoDeathPoint = true;

	// --- Internal ---

	/** Whether the one-time "how to use" chat tip has been shown. */
	public boolean welcomeShown = false;

	public static BearingsConfig load() {
		if (Files.exists(FILE)) {
			try (Reader reader = Files.newBufferedReader(FILE)) {
				BearingsConfig config = GSON.fromJson(reader, BearingsConfig.class);
				if (config != null) {
					config.sanitize();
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

	/** Repairs hand-edited values that are missing or out of range. */
	private void sanitize() {
		if (corner == null) corner = Corner.TOP_LEFT;
		if (textColor == null) textColor = TextColor.WHITE;
		if (!(scale >= 0.5f && scale <= 2.0f)) scale = 1.0f;
		backgroundOpacity = Math.clamp(backgroundOpacity, 0, 100);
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
