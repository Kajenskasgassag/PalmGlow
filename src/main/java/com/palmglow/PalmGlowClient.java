package com.palmglow;

import com.palmglow.mixin.HandledScreenAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class PalmGlowClient implements ClientModInitializer {
	public static final Identifier PALM = Identifier.of("palmglow", "textures/gui/palm.png");
	public static KeyBinding openKey;

	@Override
	public void onInitializeClient() {
		Cfg.load();
		// Shows up in Options > Controls > Key Binds under "Palm Glow" so you can rebind it
		KeyBinding.Category cat = KeyBinding.Category.create(Identifier.of("palmglow", "main"));
		openKey = KeyBindingHelper.registerKeyBinding(
			new KeyBinding("key.palmglow.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_BACKSLASH, cat));

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (openKey.wasPressed()) mc.setScreen(new MenuScreen());
			Footprints.tick(mc);
		});

		// Hotbar items
		HudRenderCallback.EVENT.register((ctx, tc) -> {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc.player == null || mc.options.hudHidden) return;
			int cx = ctx.getScaledWindowWidth() / 2, y = ctx.getScaledWindowHeight() - 19;
			for (int i = 0; i < 9; i++) {
				ItemStack s = mc.player.getInventory().getStack(i);
				if (!s.isEmpty()) decorate(ctx, cx - 88 + i * 20, y);
			}
		});

		// Inventory / chest / armor slots
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof HandledScreen<?> hs) {
				ScreenEvents.afterRender(screen).register((s, ctx, mx, my, d) -> {
					int ox = ((HandledScreenAccessor) hs).palmglow$getX();
					int oy = ((HandledScreenAccessor) hs).palmglow$getY();
					for (Slot slot : hs.getScreenHandler().slots)
						if (slot.hasStack()) decorate(ctx, ox + slot.x, oy + slot.y);
				});
			}
		});

		WorldRenderEvents.BLOCK_OUTLINE.register((c, o) -> !Cfg.I.outlineEnabled); // hide vanilla outline
		WorldRenderEvents.AFTER_ENTITIES.register(ctx -> {
			OutlineRenderer.render(ctx);
			Footprints.render(ctx);
		});
	}

	/** glow border + tiny palm on a 16x16 item slot */
	static void decorate(DrawContext c, int x, int y) {
		Cfg g = Cfg.I;
		if (g.glowEnabled) {
			c.drawBorder(x - 1, y - 1, 18, 18, Cfg.withAlpha(g.glowColor, 255));
			c.drawBorder(x - 2, y - 2, 20, 20, Cfg.withAlpha(g.glowColor, 110));
			c.drawBorder(x - 3, y - 3, 22, 22, Cfg.withAlpha(g.glowColor, 45));
		}
		if (g.palmEnabled) c.drawTexture(RenderPipelines.GUI_TEXTURED, PALM, x, y, 0f, 0f, 8, 8, 8, 8);
	}
}
