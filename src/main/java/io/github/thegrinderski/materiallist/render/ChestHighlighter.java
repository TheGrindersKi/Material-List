package io.github.thegrinderski.materiallist.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.thegrinderski.materiallist.ContainerTracker;
import io.github.thegrinderski.materiallist.ModState;
import io.github.thegrinderski.materiallist.core.ChestRef;
import io.github.thegrinderski.materiallist.core.MaterialProject;
import io.github.thegrinderski.materiallist.core.ProjectStore;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Zeichnet halbtransparente Boxen um die Sammelkisten der aktiven Liste. */
public final class ChestHighlighter {
	private static final double MAX_DIST_SQ = 96 * 96;

	private ChestHighlighter() {
	}

	public static void render(LevelRenderContext context) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) {
			return;
		}
		ProjectStore store = ModState.store();
		if (!store.highlightChests) {
			return;
		}
		MaterialProject p = store.active();
		if (p == null || p.chests.isEmpty()) {
			return;
		}
		String dim = ContainerTracker.dimensionOf(mc.level);
		Vec3 cam = context.levelState().cameraRenderState.pos;
		boolean done = p.progress() >= 0.999;
		int color = done ? 0x5544DD66 : 0x5555C2F0;
		PoseStack pose = context.poseStack();
		pose.pushPose();
		pose.translate(-cam.x, -cam.y, -cam.z);
		for (ChestRef c : p.chests) {
			if (!dim.equals(c.dimension)) {
				continue;
			}
			AABB box = new AABB(c.x, c.y, c.z, c.x + 1, c.y + 1, c.z + 1);
			if (c.partner != null && c.partner.length == 3) {
				box = box.minmax(new AABB(c.partner[0], c.partner[1], c.partner[2], c.partner[0] + 1, c.partner[1] + 1, c.partner[2] + 1));
			}
			if (box.getCenter().distanceToSqr(cam) > MAX_DIST_SQ) {
				continue;
			}
			AABB drawn = box.inflate(0.03);
			context.submitNodeCollector().submitCustomGeometry(pose, RenderTypes.debugFilledBox(), (pp, buffer) -> drawBox(pp, buffer, drawn, color));
		}
		pose.popPose();
	}

	private static void drawBox(PoseStack.Pose pose, VertexConsumer v, AABB b, int color) {
		float x0 = (float) b.minX;
		float y0 = (float) b.minY;
		float z0 = (float) b.minZ;
		float x1 = (float) b.maxX;
		float y1 = (float) b.maxY;
		float z1 = (float) b.maxZ;
		quad(pose, v, color, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0);
		quad(pose, v, color, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1);
		quad(pose, v, color, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1);
		quad(pose, v, color, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0);
		quad(pose, v, color, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1);
		quad(pose, v, color, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0);
	}

	private static void quad(PoseStack.Pose pose, VertexConsumer v, int color,
			float ax, float ay, float az, float bx, float by, float bz,
			float cx, float cy, float cz, float dx, float dy, float dz) {
		v.addVertex(pose, ax, ay, az).setColor(color);
		v.addVertex(pose, bx, by, bz).setColor(color);
		v.addVertex(pose, cx, cy, cz).setColor(color);
		v.addVertex(pose, dx, dy, dz).setColor(color);
	}
}
