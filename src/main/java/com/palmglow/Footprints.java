package com.palmglow;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.texture.OverlayTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import java.util.*;

public class Footprints {
	static final Identifier TEX = Identifier.of("palmglow", "textures/entity/footprint.png");
	record Print(double x, double y, double z, float yaw, boolean left, long born) {}
	static final List<Print> prints = new ArrayList<>();
	static Vec3d last = null;
	static boolean nextLeft = false;

	public static void tick(MinecraftClient mc) {
		if (mc.player == null || mc.world == null) { prints.clear(); last = null; return; }
		long now = System.currentTimeMillis();
		long life = Cfg.I.printFadeSeconds * 1000L;
		prints.removeIf(p -> now - p.born > life);
		if (!Cfg.I.printsEnabled || !mc.player.isOnGround()) return;
		Vec3d pos = mc.player.getPos();
		if (last == null) last = pos;
		if (pos.squaredDistanceTo(last) < 0.55 * 0.55) return;
		last = pos;
		nextLeft = !nextLeft;
		float yaw = mc.player.getBodyYaw() * (float) Math.PI / 180f;
		double side = nextLeft ? 1 : -1;
		double rx = -Math.cos(yaw), rz = -Math.sin(yaw); // player's right
		double px = pos.x - rx * 0.14 * side, pz = pos.z - rz * 0.14 * side;
		double py = Math.floor(pos.y * 16 + 0.001) / 16.0 + 0.012; // sit on block/slab top
		prints.add(new Print(px, py, pz, yaw, nextLeft, now));
	}

	public static void render(WorldRenderContext ctx) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (!Cfg.I.printsEnabled || prints.isEmpty() || mc.player == null) return;
		Vec3d cam = mc.player.getCameraPosVec(mc.getRenderTickCounter().getTickProgress(false));
		VertexConsumerProvider vcp = ctx.consumers();
		RenderLayer layer = RenderLayer.getEntityTranslucent(TEX);
		VertexConsumer buf = vcp.getBuffer(layer);
		MatrixStack m = ctx.matrices();
		long now = System.currentTimeMillis();
		float life = Cfg.I.printFadeSeconds * 1000f;

		for (Print p : prints) {
			float age = (now - p.born) / life;                       // 0 -> 1
			int col = Cfg.lerp(Cfg.I.printColor, Cfg.I.printColor2, age);
			int alpha = (int) (200 * (1f - age) * (1f - age * 0.3f));
			if (alpha <= 2) continue;
			col = Cfg.withAlpha(col, alpha);

			double fx = -Math.sin(p.yaw), fz = Math.cos(p.yaw);   // forward
			double rx = -Math.cos(p.yaw), rz = -Math.sin(p.yaw);  // right
			double hl = 0.22, hw = 0.12;
			m.push();
			m.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
			MatrixStack.Entry e = m.peek();
			float u0 = p.left ? 0f : 1f, u1 = p.left ? 1f : 0f;
			// front-left, front-right, back-right, back-left
			quad(buf, e, col, fx*hl - rx*hw, fz*hl - rz*hw, u0, 0,  fx*hl + rx*hw, fz*hl + rz*hw, u1, 0,
				-fx*hl + rx*hw, -fz*hl + rz*hw, u1, 1,  -fx*hl - rx*hw, -fz*hl - rz*hw, u0, 1);
			m.pop();
		}
		if (vcp instanceof VertexConsumerProvider.Immediate imm) imm.draw(layer);
	}

	static void vtx(VertexConsumer b, MatrixStack.Entry e, double x, double z, float u, float v, int col) {
		b.vertex(e, (float) x, 0f, (float) z).color(col).texture(u, v)
			.overlay(OverlayTexture.DEFAULT_UV).light(15728880).normal(e, 0f, 1f, 0f);
	}

	static void quad(VertexConsumer b, MatrixStack.Entry e, int col,
			double x1, double z1, float u1, float v1, double x2, double z2, float u2, float v2,
			double x3, double z3, float u3, float v3, double x4, double z4, float u4, float v4) {
		// both windings so it is visible whichever way culling goes
		vtx(b,e,x1,z1,u1,v1,col); vtx(b,e,x2,z2,u2,v2,col); vtx(b,e,x3,z3,u3,v3,col); vtx(b,e,x4,z4,u4,v4,col);
		vtx(b,e,x4,z4,u4,v4,col); vtx(b,e,x3,z3,u3,v3,col); vtx(b,e,x2,z2,u2,v2,col); vtx(b,e,x1,z1,u1,v1,col);
	}
}
