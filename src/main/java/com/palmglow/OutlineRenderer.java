package com.palmglow;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.block.ShapeContext;

public class OutlineRenderer {
	public static void render(WorldRenderContext ctx) {
		Cfg g = Cfg.I;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (!g.outlineEnabled || mc.world == null || mc.player == null) return;
		if (!(mc.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;

		BlockPos p = hit.getBlockPos();
		VoxelShape shape = mc.world.getBlockState(p).getOutlineShape(mc.world, p, ShapeContext.of(mc.player));
		if (shape.isEmpty()) return;
		Vec3d cam = mc.player.getCameraPosVec(mc.getRenderTickCounter().getTickProgress(false));
		Box b = shape.getBoundingBox();

		float t = g.outlineAnimated ? (float) (Math.sin(System.currentTimeMillis() / 450.0) * 0.5 + 0.5) : 0f;
		int main = Cfg.lerp(g.outlineColor, g.outlineColor2, t);

		MatrixStack m = ctx.matrices();
		VertexConsumerProvider vcp = ctx.consumers();
		m.push();
		m.translate(p.getX() - cam.x, p.getY() - cam.y, p.getZ() - cam.z);
		MatrixStack.Entry e = m.peek();

		// soft glow shells (bigger + fainter each layer)
		VertexConsumer fill = vcp.getBuffer(RenderLayer.getDebugFilledBox());
		if (g.outlineFill) box(fill, e, b.expand(0.002), g.fillColor);
		for (int i = 1; i <= 4; i++)
			box(fill, e, b.expand(0.002 + i * 0.012), Cfg.withAlpha(main, 38 - i * 8));
		if (vcp instanceof VertexConsumerProvider.Immediate imm) imm.draw(RenderLayer.getDebugFilledBox());

		// crisp outline
		VertexConsumer lines = vcp.getBuffer(RenderLayer.getLines());
		shape.forEachEdge((x1, y1, z1, x2, y2, z2) -> {
			float dx = (float) (x2 - x1), dy = (float) (y2 - y1), dz = (float) (z2 - z1);
			float len = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);
			if (len == 0) return;
			dx /= len; dy /= len; dz /= len;
			lines.vertex(e, (float) x1, (float) y1, (float) z1).color(main).normal(e, dx, dy, dz);
			lines.vertex(e, (float) x2, (float) y2, (float) z2).color(main).normal(e, dx, dy, dz);
		});
		if (vcp instanceof VertexConsumerProvider.Immediate imm) imm.draw(RenderLayer.getLines());
		m.pop();
	}

	static void v(VertexConsumer c, MatrixStack.Entry e, double x, double y, double z, int col) {
		c.vertex(e, (float) x, (float) y, (float) z).color(col);
	}

	static void box(VertexConsumer c, MatrixStack.Entry e, Box b, int col) {
		double x1 = b.minX, y1 = b.minY, z1 = b.minZ, x2 = b.maxX, y2 = b.maxY, z2 = b.maxZ;
		v(c,e,x1,y1,z1,col); v(c,e,x2,y1,z1,col); v(c,e,x2,y1,z2,col); v(c,e,x1,y1,z2,col); // bottom
		v(c,e,x1,y2,z1,col); v(c,e,x1,y2,z2,col); v(c,e,x2,y2,z2,col); v(c,e,x2,y2,z1,col); // top
		v(c,e,x1,y1,z1,col); v(c,e,x1,y2,z1,col); v(c,e,x2,y2,z1,col); v(c,e,x2,y1,z1,col); // north
		v(c,e,x1,y1,z2,col); v(c,e,x2,y1,z2,col); v(c,e,x2,y2,z2,col); v(c,e,x1,y2,z2,col); // south
		v(c,e,x1,y1,z1,col); v(c,e,x1,y1,z2,col); v(c,e,x1,y2,z2,col); v(c,e,x1,y2,z1,col); // west
		v(c,e,x2,y1,z1,col); v(c,e,x2,y2,z1,col); v(c,e,x2,y2,z2,col); v(c,e,x2,y1,z2,col); // east
	}
}
