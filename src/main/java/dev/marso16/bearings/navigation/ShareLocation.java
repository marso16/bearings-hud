package dev.marso16.bearings.navigation;

import dev.marso16.bearings.util.Dimensions;
import dev.marso16.bearings.util.Text;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;

/** Copies your location to the clipboard, for sharing with friends. */
public final class ShareLocation {
	private ShareLocation() {
	}

	/** Copies "123 64 -456 (Overworld)" to the clipboard and offers to put it in chat. */
	public static void share(LocalPlayer player) {
		BlockPos pos = player.blockPosition();
		String dimension = Dimensions.shortName(Dimensions.id(player.level().dimension()));
		String text = pos.getX() + " " + pos.getY() + " " + pos.getZ() + " (" + dimension + ")";

		Minecraft.getInstance().keyboardHandler.setClipboard(text);
		player.sendSystemMessage(Text.prefix()
				.append(Component.literal("Copied ").withStyle(ChatFormatting.GRAY))
				.append(Component.literal(text).withStyle(ChatFormatting.WHITE))
				.append(Component.literal("  "))
				.append(Component.literal("[Put in chat]").withStyle(style -> style
						.withColor(ChatFormatting.AQUA)
						.withClickEvent(new ClickEvent.SuggestCommand(text))
						.withHoverEvent(new HoverEvent.ShowText(Component.literal("Puts it in your chat box, ready to send"))))));
	}
}
