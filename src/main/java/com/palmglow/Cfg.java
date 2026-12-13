package com.palmglow;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;

public class Cfg {
	public static Cfg I = new Cfg();
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("palmglow.json"); }

	// colours are 0xAARRGGBB
	public boolean outlineEnabled = true, outlineFill = true, outlineAnimated = true;
	public int outlineColor = 0xFF22E6FF, outlineColor2 = 0xFFFFFFFF, fillColor = 0x4022E6FF;
	public boolean glowEnabled = true, palmEnabled = true;
	public int glowColor = 0xFF22E6FF;
	public boolean printsEnabled = true;
	public int printColor = 0xFFFFFFFF, printColor2 = 0xFFB066FF;
	public int printFadeSeconds = 6;

	public static void load() {
		try { if (Files.exists(file())) I = GSON.fromJson(Files.readString(file()), Cfg.class); } catch (Exception e) { I = new Cfg(); }
		if (I == null) I = new Cfg();
	}
	public static void save() {
		try { Files.writeString(file(), GSON.toJson(I)); } catch (Exception ignored) {}
	}
	public static int withAlpha(int argb, int a) { return (argb & 0xFFFFFF) | (a << 24); }
	public static int lerp(int a, int b, float t) {
		int r = 0;
		for (int s = 0; s <= 24; s += 8) {
			int x = (a >> s) & 255, y = (b >> s) & 255;
			r |= ((int) (x + (y - x) * t) & 255) << s;
		}
		return r;
	}
}
