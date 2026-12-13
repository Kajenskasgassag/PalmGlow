package com.palmglow;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;
import java.util.function.*;

public class MenuScreen extends Screen {
	static int tab = 0;
	static final String[] TABS = {"Block Outline", "Glow & Palms", "Footprints"};
	static final int W = 372;
	int left, top;
	final java.util.List<int[]> swatches = new java.util.ArrayList<>();
	final java.util.List<Supplier<Integer>> swatchColors = new java.util.ArrayList<>();
	final java.util.List<String> labels = new java.util.ArrayList<>();

	public MenuScreen() { super(Text.literal("Palm Glow")); }

	/** slider with integer range */
	static class Sl extends SliderWidget {
		final String name; final int min, max; final IntConsumer set;
		Sl(int x, int y, int w, String name, int min, int max, int cur, IntConsumer set) {
			super(x, y, w, 20, Text.empty(), (cur - min) / (double) (max - min));
			this.name = name; this.min = min; this.max = max; this.set = set;
			updateMessage();
		}
		int val() { return min + (int) Math.round(value * (max - min)); }
		@Override protected void updateMessage() { if (name != null) setMessage(Text.literal(name + " " + val())); }
		@Override protected void applyValue() { set.accept(val()); Cfg.save(); }
	}

	void colorRow(int y, String label, IntSupplier get, IntConsumer set) {
		int x = left + 96;
		String[] n = {"R", "G", "B", "A"}; int[] sh = {16, 8, 0, 24};
		for (int i = 0; i < 4; i++) {
			final int s = sh[i];
			addDrawableChild(new Sl(x + i * 56, y, 54, n[i], 0, 255, (get.getAsInt() >> s) & 255,
				v -> set.accept((get.getAsInt() & ~(255 << s)) | (v << s))));
		}
		labels.add(label); swatches.add(new int[]{left + 8, y});
		swatchColors.add(get::getAsInt);
	}

	void toggle(int y, int x, String label, BooleanSupplier get, Consumer<Boolean> set) {
		addDrawableChild(ButtonWidget.builder(txt(label, get.getAsBoolean()), b -> {
			set.accept(!get.getAsBoolean()); Cfg.save(); b.setMessage(txt(label, get.getAsBoolean()));
		}).dimensions(x, y, 170, 20).build());
	}
	static Text txt(String l, boolean on) { return Text.literal(l + ": " + (on ? "ON" : "OFF")); }

	@Override protected void init() {
		swatches.clear(); swatchColors.clear(); labels.clear();
		left = (width - W) / 2; top = Math.max(10, height / 2 - 95);
		Cfg g = Cfg.I;
		for (int i = 0; i < TABS.length; i++) {
			final int idx = i;
			addDrawableChild(ButtonWidget.builder(Text.literal(TABS[i]), b -> { tab = idx; clearAndInit(); })
				.dimensions(left + i * 125, top, 122, 20).build());
		}
		int y = top + 30;
		if (tab == 0) {
			toggle(y, left, "Custom outline", () -> g.outlineEnabled, v -> g.outlineEnabled = v);
			toggle(y, left + 180, "Fill", () -> g.outlineFill, v -> g.outlineFill = v);
			toggle(y + 24, left, "Pulse between colours", () -> g.outlineAnimated, v -> g.outlineAnimated = v);
			colorRow(y + 56, "Outline A", () -> g.outlineColor, v -> { g.outlineColor = v; Cfg.save(); });
			colorRow(y + 82, "Outline B", () -> g.outlineColor2, v -> { g.outlineColor2 = v; Cfg.save(); });
			colorRow(y + 108, "Fill", () -> g.fillColor, v -> { g.fillColor = v; Cfg.save(); });
		} else if (tab == 1) {
			toggle(y, left, "Item glow", () -> g.glowEnabled, v -> g.glowEnabled = v);
			toggle(y, left + 180, "Palm trees", () -> g.palmEnabled, v -> g.palmEnabled = v);
			colorRow(y + 32, "Glow", () -> g.glowColor, v -> { g.glowColor = v; Cfg.save(); });
		} else {
			toggle(y, left, "Footprints", () -> g.printsEnabled, v -> g.printsEnabled = v);
			addDrawableChild(new Sl(left + 180, y, 170, "Fade (sec)", 1, 30, g.printFadeSeconds, v -> g.printFadeSeconds = v));
			colorRow(y + 32, "Fresh", () -> g.printColor, v -> { g.printColor = v; Cfg.save(); });
			colorRow(y + 58, "Fading to", () -> g.printColor2, v -> { g.printColor2 = v; Cfg.save(); });
		}
		addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
			.dimensions(left + W / 2 - 50, top + 175, 100, 20).build());
	}

	@Override public void render(DrawContext c, int mx, int my, float d) {
		c.fill(left - 8, top - 8, left + W + 8, top + 203, 0xC0101018);
		super.render(c, mx, my, d);
		for (int i = 0; i < swatches.size(); i++) {
			int[] s = swatches.get(i);
			c.fill(s[0], s[1], s[0] + 16, s[1] + 20, 0xFF000000);
			c.fill(s[0] + 1, s[1] + 1, s[0] + 15, s[1] + 19, swatchColors.get(i).get() | 0xFF000000);
			c.drawTextWithShadow(textRenderer, labels.get(i), s[0] + 20, s[1] + 6, 0xFFFFFFFF);
		}
	}

	@Override public boolean shouldPause() { return false; }
}
