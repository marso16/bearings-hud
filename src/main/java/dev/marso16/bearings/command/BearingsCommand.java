package dev.marso16.bearings.command;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

import java.net.URI;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import dev.marso16.bearings.BearingsHud;
import dev.marso16.bearings.navigation.ShareLocation;
import dev.marso16.bearings.navigation.Waypoints;
import dev.marso16.bearings.util.Dimensions;
import dev.marso16.bearings.util.Text;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

/**
 * The client-side {@code /bearings} command: in-game help, settings and navigation targets.
 * Client commands run only on your machine, so this works on any server.
 */
public final class BearingsCommand {
	static final String README_URL = "https://github.com/marso16/bearings-hud#readme";

	private final BearingsHud mod;

	public BearingsCommand(BearingsHud mod) {
		this.mod = mod;
	}

	public void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		dispatcher.register(literal("bearings")
				.executes(this::help)
				.then(literal("help").executes(this::help))
				.then(literal("toggle").executes(this::toggle))
				.then(literal("config").executes(this::config))
				.then(literal("share").executes(this::share))
				.then(literal("portal")
						.executes(this::portalStatus)
						.then(literal("on").executes(ctx -> setPortal(ctx, true)))
						.then(literal("off").executes(ctx -> setPortal(ctx, false))))
				.then(literal("mark")
						.then(argument("name", StringArgumentType.word()).executes(this::mark)))
				.then(literal("goto")
						.then(argument("name", StringArgumentType.word()).suggests(this::suggestWaypoints).executes(this::goTo)))
				.then(literal("stop").executes(this::stop))
				.then(literal("list").executes(this::list))
				.then(literal("delete")
						.then(argument("name", StringArgumentType.word()).suggests(this::suggestWaypoints).executes(this::delete))));
	}

	// ------------------------------------------------------------------- help

	private int help(CommandContext<FabricClientCommandSource> ctx) {
		FabricClientCommandSource source = ctx.getSource();
		source.sendFeedback(Component.literal("── Bearings HUD " + BearingsHud.version() + " ──")
				.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));

		source.sendFeedback(heading("HUD lines"));
		source.sendFeedback(entry("XYZ / Facing / Biome", "where you are and which way you look"));
		source.sendFeedback(entry("Nether / Overworld", "matching spot in the other dimension (÷8 / ×8)"));
		source.sendFeedback(entry("Context", "elytra speed & altitude, mount speed, mob-spawn warning, ore level, sleep hint: shown only when relevant"));
		source.sendFeedback(entry("Target", "arrow, distance and ETA to your active bearing"));

		source.sendFeedback(heading("Navigation"));
		source.sendFeedback(command("/bearings mark home", "save this spot as \"home\""));
		source.sendFeedback(command("/bearings goto home", "point the HUD at it"));
		source.sendFeedback(command("/bearings list", "saved spots (click to go / delete)"));
		source.sendFeedback(command("/bearings stop", "stop pointing"));
		source.sendFeedback(Component.literal(" Your death point is saved automatically as \"death\".").withStyle(ChatFormatting.GRAY));

		source.sendFeedback(heading("Other"));
		source.sendFeedback(Component.literal(" [")
				.append(Component.keybind("key.bearings-hud.toggle").withStyle(ChatFormatting.AQUA))
				.append("] show/hide the HUD (rebind in Options → Controls → Key Binds)")
				.withStyle(ChatFormatting.GRAY));
		source.sendFeedback(command("/bearings config", "settings: corner, size, colors, lines"));
		source.sendFeedback(command("/bearings share", "copy your location to share it"));
		source.sendFeedback(command("/bearings portal off", "hide the Nether/Overworld line"));

		source.sendFeedback(Component.literal(" Full guide: ").withStyle(ChatFormatting.GRAY)
				.append(Component.literal("GitHub README").withStyle(style -> style
						.withColor(ChatFormatting.AQUA)
						.withUnderlined(true)
						.withClickEvent(new ClickEvent.OpenUrl(URI.create(README_URL)))
						.withHoverEvent(new HoverEvent.ShowText(Component.literal(README_URL))))));
		return 1;
	}

	// --------------------------------------------------------------- settings

	private int toggle(CommandContext<FabricClientCommandSource> ctx) {
		boolean visible = mod.toggleVisible();
		ctx.getSource().sendFeedback(Text.prefix().append(visible ? "HUD shown" : "HUD hidden"));
		return 1;
	}

	private int config(CommandContext<FabricClientCommandSource> ctx) {
		mod.openSettingsNextTick(ctx.getSource().getClient());
		return 1;
	}

	private int share(CommandContext<FabricClientCommandSource> ctx) {
		ShareLocation.share(ctx.getSource().getPlayer());
		return 1;
	}

	private int portalStatus(CommandContext<FabricClientCommandSource> ctx) {
		ctx.getSource().sendFeedback(Text.prefix()
				.append("Nether/Overworld line is " + (BearingsHud.config().showPortalCoords ? "on" : "off") + ". Use ")
				.append(suggest("/bearings portal on"))
				.append(" or ")
				.append(suggest("/bearings portal off")));
		return 1;
	}

	private int setPortal(CommandContext<FabricClientCommandSource> ctx, boolean on) {
		BearingsHud.config().showPortalCoords = on;
		BearingsHud.config().save();
		ctx.getSource().sendFeedback(Text.prefix().append("Nether/Overworld line " + (on ? "on" : "off")));
		return 1;
	}

	// ------------------------------------------------------------- navigation

	private int mark(CommandContext<FabricClientCommandSource> ctx) {
		Waypoints waypoints = waypoints(ctx);
		if (waypoints == null) return 0;
		String name = StringArgumentType.getString(ctx, "name");
		BlockPos pos = ctx.getSource().getPlayer().blockPosition();
		String dimension = Dimensions.id(ctx.getSource().getLevel().dimension());
		Waypoints.Point point = waypoints.set(name, dimension, pos.getX(), pos.getY(), pos.getZ());
		ctx.getSource().sendFeedback(Text.prefix()
				.append("Saved \"" + point.name() + "\" at " + Text.xyz(point.x(), point.y(), point.z()) + ". ")
				.append(suggest("/bearings goto " + point.name())));
		return 1;
	}

	private int goTo(CommandContext<FabricClientCommandSource> ctx) {
		Waypoints waypoints = waypoints(ctx);
		if (waypoints == null) return 0;
		String name = StringArgumentType.getString(ctx, "name");
		if (waypoints.get(name).isEmpty()) {
			ctx.getSource().sendError(Component.literal("No saved spot called \"" + name + "\". See /bearings list"));
			return 0;
		}
		waypoints.setActive(name);
		ctx.getSource().sendFeedback(Text.prefix().append("Pointing to \"" + Waypoints.normalize(name) + "\""));
		return 1;
	}

	private int stop(CommandContext<FabricClientCommandSource> ctx) {
		Waypoints waypoints = waypoints(ctx);
		if (waypoints == null) return 0;
		waypoints.setActive(null);
		ctx.getSource().sendFeedback(Text.prefix().append("Stopped pointing"));
		return 1;
	}

	private int list(CommandContext<FabricClientCommandSource> ctx) {
		Waypoints waypoints = waypoints(ctx);
		if (waypoints == null) return 0;
		List<Waypoints.Point> points = waypoints.all();
		if (points.isEmpty()) {
			ctx.getSource().sendFeedback(Text.prefix().append("No saved spots yet. Try ")
					.append(suggest("/bearings mark home")));
			return 1;
		}
		String active = waypoints.active().map(Waypoints.Point::name).orElse(null);
		ctx.getSource().sendFeedback(Text.prefix().append("Saved spots in this world:"));
		for (Waypoints.Point p : points) {
			MutableComponent line = Component.literal(p.name().equals(active) ? " ➤ " : "   ")
					.withStyle(ChatFormatting.GREEN)
					.append(Component.literal(p.name()).withStyle(ChatFormatting.WHITE))
					.append(Component.literal("  " + Text.xyz(p.x(), p.y(), p.z())
							+ " (" + Dimensions.displayName(p.dimension()) + ")  ").withStyle(ChatFormatting.GRAY))
					.append(clickable("[go]", "/bearings goto " + p.name(), ChatFormatting.AQUA))
					.append(" ")
					.append(clickable("[delete]", "/bearings delete " + p.name(), ChatFormatting.RED));
			ctx.getSource().sendFeedback(line);
		}
		return 1;
	}

	private int delete(CommandContext<FabricClientCommandSource> ctx) {
		Waypoints waypoints = waypoints(ctx);
		if (waypoints == null) return 0;
		String name = StringArgumentType.getString(ctx, "name");
		if (!waypoints.delete(name)) {
			ctx.getSource().sendError(Component.literal("No saved spot called \"" + name + "\""));
			return 0;
		}
		ctx.getSource().sendFeedback(Text.prefix().append("Deleted \"" + Waypoints.normalize(name) + "\""));
		return 1;
	}

	private Waypoints waypoints(CommandContext<FabricClientCommandSource> ctx) {
		Waypoints waypoints = mod.navigator().waypoints();
		if (waypoints == null) {
			ctx.getSource().sendError(Component.literal("Join a world first"));
		}
		return waypoints;
	}

	private CompletableFuture<Suggestions> suggestWaypoints(CommandContext<FabricClientCommandSource> ctx, SuggestionsBuilder builder) {
		Waypoints waypoints = mod.navigator().waypoints();
		if (waypoints != null) {
			String typed = builder.getRemainingLowerCase();
			for (Waypoints.Point p : waypoints.all()) {
				if (p.name().startsWith(typed)) builder.suggest(p.name());
			}
		}
		return builder.buildFuture();
	}

	// --------------------------------------------------------- formatting

	private static Component heading(String text) {
		return Component.literal(text).withStyle(ChatFormatting.GOLD);
	}

	private static Component entry(String name, String description) {
		return Component.literal(" " + name).withStyle(ChatFormatting.AQUA)
				.append(Component.literal(" – " + description).withStyle(ChatFormatting.GRAY));
	}

	/** A help line whose command is clickable: clicking puts it in the chat box, ready to send. */
	private static Component command(String command, String description) {
		return Component.literal(" ").append(suggest(command))
				.append(Component.literal(" – " + description).withStyle(ChatFormatting.GRAY));
	}

	private static MutableComponent suggest(String command) {
		return clickable(command, command, ChatFormatting.AQUA);
	}

	private static MutableComponent clickable(String label, String command, ChatFormatting color) {
		return Component.literal(label).withStyle(style -> style
				.withColor(color)
				.withClickEvent(new ClickEvent.SuggestCommand(command))
				.withHoverEvent(new HoverEvent.ShowText(Component.literal("Click to put \"" + command + "\" in chat"))));
	}
}
