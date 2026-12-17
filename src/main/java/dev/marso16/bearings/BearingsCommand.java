package dev.marso16.bearings;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

import java.net.URI;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

/**
 * The client-side {@code /bearings} command: in-game help and quick settings.
 * Client commands run only on your machine, so this works on any server.
 *
 * <pre>
 * /bearings                  show help
 * /bearings help             show help
 * /bearings toggle           show/hide the HUD (same as the toggle key)
 * /bearings portal on|off    show/hide the Nether/Overworld line
 * </pre>
 */
final class BearingsCommand {
	static final String README_URL = "https://github.com/marso16/bearings-hud#readme";

	private final BearingsConfig config;
	private final HudInfo info;

	BearingsCommand(BearingsConfig config, HudInfo info) {
		this.config = config;
		this.info = info;
	}

	void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		dispatcher.register(literal("bearings")
				.executes(this::help)
				.then(literal("help").executes(this::help))
				.then(literal("toggle").executes(this::toggle))
				.then(literal("portal")
						.executes(this::portalStatus)
						.then(literal("on").executes(ctx -> setPortal(ctx, true)))
						.then(literal("off").executes(ctx -> setPortal(ctx, false)))));
	}

	private int help(CommandContext<FabricClientCommandSource> ctx) {
		FabricClientCommandSource source = ctx.getSource();
		source.sendFeedback(Component.literal("── Bearings HUD " + BearingsHud.version() + " ──")
				.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));

		source.sendFeedback(entry("XYZ", "the block you're standing on"));
		source.sendFeedback(entry("Nether / Overworld", "matching spot in the other dimension (÷8 / ×8), for linking portals"));
		source.sendFeedback(entry("Facing", "direction you're looking, with the axis that increases"));
		source.sendFeedback(entry("Biome", "biome at your position"));

		source.sendFeedback(Component.literal("Controls").withStyle(ChatFormatting.GOLD));
		source.sendFeedback(Component.literal(" [")
				.append(Component.keybind("key.bearings-hud.toggle").withStyle(ChatFormatting.AQUA))
				.append("] show/hide the HUD  (rebind: Options → Controls → Key Binds)")
				.withStyle(ChatFormatting.GRAY));
		source.sendFeedback(command("/bearings toggle", "show/hide the HUD"));
		source.sendFeedback(command("/bearings portal on", "show the Nether/Overworld line"));
		source.sendFeedback(command("/bearings portal off", "hide the Nether/Overworld line"));

		source.sendFeedback(Component.literal(" Full guide: ").withStyle(ChatFormatting.GRAY)
				.append(Component.literal("GitHub README").withStyle(style -> style
						.withColor(ChatFormatting.AQUA)
						.withUnderlined(true)
						.withClickEvent(new ClickEvent.OpenUrl(URI.create(README_URL)))
						.withHoverEvent(new HoverEvent.ShowText(Component.literal(README_URL))))));
		return 1;
	}

	private int toggle(CommandContext<FabricClientCommandSource> ctx) {
		boolean visible = BearingsHud.toggleVisible(config, info);
		ctx.getSource().sendFeedback(prefix().append(visible ? "HUD shown" : "HUD hidden"));
		return 1;
	}

	private int portalStatus(CommandContext<FabricClientCommandSource> ctx) {
		ctx.getSource().sendFeedback(prefix()
				.append("Nether/Overworld line is " + (config.showPortalCoords ? "on" : "off") + ". Use ")
				.append(suggest("/bearings portal on"))
				.append(" or ")
				.append(suggest("/bearings portal off")));
		return 1;
	}

	private int setPortal(CommandContext<FabricClientCommandSource> ctx, boolean on) {
		config.showPortalCoords = on;
		config.save();
		info.invalidate();
		ctx.getSource().sendFeedback(prefix().append("Nether/Overworld line " + (on ? "on" : "off")));
		return 1;
	}

	// --- formatting helpers ---

	static MutableComponent prefix() {
		return Component.literal("[Bearings] ").withStyle(ChatFormatting.GOLD);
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
		return Component.literal(command).withStyle(style -> style
				.withColor(ChatFormatting.AQUA)
				.withClickEvent(new ClickEvent.SuggestCommand(command))
				.withHoverEvent(new HoverEvent.ShowText(Component.literal("Click to put in chat"))));
	}
}
