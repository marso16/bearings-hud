package dev.marso16.bearings.config;

import java.util.function.Consumer;

import dev.marso16.bearings.util.Text;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Settings screen. Opened with {@code /bearings config}, the optional settings key,
 * or the gear button on Mod Menu's Mods screen. Changes apply immediately and are saved on close.
 */
public final class BearingsConfigScreen extends Screen {
	private static final int BUTTON_WIDTH = 150;
	private static final int BUTTON_HEIGHT = 20;
	private static final int COLUMN_GAP = 10;
	private static final int ROW_STEP = 22;

	private final Screen parent;
	private final BearingsConfig config;

	private int row;
	private int column;

	public BearingsConfigScreen(Screen parent, BearingsConfig config) {
		super(Component.literal("Bearings HUD Settings"));
		this.parent = parent;
		this.config = config;
	}

	@Override
	protected void init() {
		row = 0;
		column = 0;

		// Appearance
		toggle("HUD visible", config.visible, v -> config.visible = v);
		add(CycleButton.<BearingsConfig.Corner>builder(c -> Component.literal(Text.prettify(c.name().toLowerCase())), config.corner)
				.withValues(BearingsConfig.Corner.values())
				.create(0, 0, BUTTON_WIDTH, BUTTON_HEIGHT, Component.literal("Corner"), (b, v) -> config.corner = v));
		add(CycleButton.<BearingsConfig.TextColor>builder(c -> Component.literal(Text.prettify(c.name().toLowerCase())).withColor(c.argb), config.textColor)
				.withValues(BearingsConfig.TextColor.values())
				.create(0, 0, BUTTON_WIDTH, BUTTON_HEIGHT, Component.literal("Text color"), (b, v) -> config.textColor = v));
		add(new Slider("Size", (config.scale - 0.5) / 1.5, value -> {
			config.scale = (float) (Math.round((0.5 + value * 1.5) * 4) / 4.0); // steps of 0.25
		}, () -> Math.round(config.scale * 100) + "%"));
		add(new Slider("Background", config.backgroundOpacity / 100.0, value -> {
			config.backgroundOpacity = (int) Math.round(value * 20) * 5; // steps of 5%
		}, () -> config.backgroundOpacity + "%"));
		nextRow();

		// Lines
		toggle("Coordinates", config.showCoords, v -> config.showCoords = v);
		toggle("Nether/Overworld", config.showPortalCoords, v -> config.showPortalCoords = v);
		toggle("Facing", config.showFacing, v -> config.showFacing = v);
		toggle("Biome", config.showBiome, v -> config.showBiome = v);

		// Context lines
		toggle("Elytra info", config.showElytra, v -> config.showElytra = v);
		toggle("Mount speed", config.showMountSpeed, v -> config.showMountSpeed = v);
		toggle("Mob spawn warning", config.showSpawnWarning, v -> config.showSpawnWarning = v);
		toggle("Ore hint", config.showOreHint, v -> config.showOreHint = v);
		toggle("Sleep hint", config.showSleepHint, v -> config.showSleepHint = v);

		// Navigation
		toggle("Target arrow", config.showTarget, v -> config.showTarget = v);
		toggle("Auto death point", config.autoDeathPoint, v -> config.autoDeathPoint = v);
		nextRow();

		int doneY = Math.min(height - 28, top() + row * ROW_STEP + 8);
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
				.bounds(width / 2 - 100, doneY, 200, BUTTON_HEIGHT)
				.build());
	}

	private int top() {
		return 32;
	}

	/** Places widgets in two columns, left to right, top to bottom. */
	private <T extends net.minecraft.client.gui.components.AbstractWidget> void add(T widget) {
		int left = width / 2 - BUTTON_WIDTH - COLUMN_GAP / 2;
		widget.setX(left + column * (BUTTON_WIDTH + COLUMN_GAP));
		widget.setY(top() + row * ROW_STEP);
		addRenderableWidget(widget);
		if (++column == 2) {
			column = 0;
			row++;
		}
	}

	/** Finishes a half-filled row so the next section starts on a new line. */
	private void nextRow() {
		if (column != 0) {
			column = 0;
			row++;
		}
	}

	private void toggle(String label, boolean value, Consumer<Boolean> setter) {
		add(CycleButton.onOffBuilder(value)
				.create(0, 0, BUTTON_WIDTH, BUTTON_HEIGHT, Component.literal(label), (b, v) -> setter.accept(v)));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		graphics.centeredText(font, title, width / 2, 12, 0xFFFFFFFF);
	}

	@Override
	public void onClose() {
		config.save();
		minecraft.gui.setScreen(parent);
	}

	/** A 0..1 slider that shows "Label: value". */
	private static final class Slider extends AbstractSliderButton {
		private final String label;
		private final Consumer<Double> onChange;
		private final java.util.function.Supplier<String> valueText;

		Slider(String label, double initial, Consumer<Double> onChange, java.util.function.Supplier<String> valueText) {
			super(0, 0, BUTTON_WIDTH, BUTTON_HEIGHT, Component.empty(), Math.clamp(initial, 0, 1));
			this.label = label;
			this.onChange = onChange;
			this.valueText = valueText;
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			setMessage(Component.literal(label + ": " + valueText.get()));
		}

		@Override
		protected void applyValue() {
			onChange.accept(value);
		}
	}
}
