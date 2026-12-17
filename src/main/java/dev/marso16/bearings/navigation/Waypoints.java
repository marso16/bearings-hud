package dev.marso16.bearings.navigation;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import dev.marso16.bearings.BearingsHud;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Saved navigation targets ("bearings") for one world or server, plus which one is active.
 * Stored in {@code config/bearings-hud/waypoints/<world>.json}.
 */
public final class Waypoints {
	/** Name of the automatic death point. */
	public static final String DEATH = "death";

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path DIR = FabricLoader.getInstance().getConfigDir()
			.resolve(BearingsHud.MOD_ID).resolve("waypoints");

	/** A saved position. {@code dimension} is an id like {@code minecraft:overworld}. */
	public record Point(String name, String dimension, int x, int y, int z) {
	}

	/** The JSON file contents. */
	private static final class Data {
		String active;
		List<Point> points = new ArrayList<>();
	}

	private final Path file;
	private final Data data;

	private Waypoints(Path file, Data data) {
		this.file = file;
		this.data = data;
	}

	/** Loads the waypoints for the world or server you're currently in. */
	public static Waypoints forCurrentWorld(Minecraft mc) {
		Path file = DIR.resolve(worldId(mc) + ".json");
		Data data = null;
		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file)) {
				data = GSON.fromJson(reader, Data.class);
			} catch (IOException | JsonParseException e) {
				BearingsHud.LOGGER.warn("Could not read {}", file, e);
			}
		}
		if (data == null) data = new Data();
		if (data.points == null) data.points = new ArrayList<>();
		data.points.removeIf(p -> p == null || p.name() == null || p.dimension() == null);
		return new Waypoints(file, data);
	}

	/** A file-name-safe id: "sp_<save folder>" in singleplayer, "mp_<address>" on a server. */
	private static String worldId(Minecraft mc) {
		String id;
		IntegratedServer server = mc.getSingleplayerServer();
		ServerData serverData = mc.getCurrentServer();
		if (server != null) {
			Path root = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
			id = "sp_" + root.getFileName();
		} else if (serverData != null) {
			id = "mp_" + serverData.ip;
		} else {
			id = "unknown";
		}
		return id.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
	}

	public List<Point> all() {
		return List.copyOf(data.points);
	}

	public Optional<Point> get(String name) {
		String key = normalize(name);
		return data.points.stream().filter(p -> p.name().equals(key)).findFirst();
	}

	/** Adds or replaces a waypoint. Returns the stored point. */
	public Point set(String name, String dimension, int x, int y, int z) {
		Point point = new Point(normalize(name), dimension, x, y, z);
		data.points.removeIf(p -> p.name().equals(point.name()));
		data.points.add(point);
		save();
		return point;
	}

	public boolean delete(String name) {
		String key = normalize(name);
		boolean removed = data.points.removeIf(p -> p.name().equals(key));
		if (key.equals(data.active)) data.active = null;
		if (removed) save();
		return removed;
	}

	public Optional<Point> active() {
		return data.active == null ? Optional.empty() : get(data.active);
	}

	public void setActive(String name) {
		data.active = name == null ? null : normalize(name);
		save();
	}

	public static String normalize(String name) {
		return name.toLowerCase(Locale.ROOT);
	}

	private void save() {
		try {
			Files.createDirectories(file.getParent());
			try (Writer writer = Files.newBufferedWriter(file)) {
				GSON.toJson(data, writer);
			}
		} catch (IOException e) {
			BearingsHud.LOGGER.warn("Could not save {}", file, e);
		}
	}
}
