package com.demonawakening.client;

import com.demonawakening.DemonAwakening;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.SwordItem;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Random;
import java.util.UUID;

/** เอฟเฟกต์ภาพ: ควันแดง, วงเวทที่พื้น (ตามรูป), ดวงตาปีศาจเหนือหัว */
public final class DemonEffects {
	private DemonEffects() {}

	private static final Random RNG = new Random();
	private static final DustParticleEffect MIST = new DustParticleEffect(new Vector3f(0.85f, 0.06f, 0.06f), 0.6f);

	private static final DustParticleEffect BLADE_RED   = new DustParticleEffect(new Vector3f(0.95f, 0.02f, 0.02f), 0.75f);
	private static final DustParticleEffect BLADE_BLACK = new DustParticleEffect(new Vector3f(0.10f, 0.00f, 0.00f), 0.85f);

	// สไตล์ออร่าพลังปีศาจ: เศษเปลวแดงแหลม + เงาดำ + สายฟ้าแดงขาวที่พื้น
	private static final DustParticleEffect FLAME_BRIGHT = new DustParticleEffect(new Vector3f(1.00f, 0.08f, 0.08f), 0.8f);
	private static final DustParticleEffect FLAME_DEEP   = new DustParticleEffect(new Vector3f(0.55f, 0.00f, 0.00f), 0.9f);
	private static final DustParticleEffect SHADOW       = new DustParticleEffect(new Vector3f(0.04f, 0.00f, 0.00f), 1.0f);
	private static final DustParticleEffect BOLT         = new DustParticleEffect(new Vector3f(1.00f, 0.80f, 0.80f), 0.55f);

	private static final Identifier EYE_SMALL = new Identifier(DemonAwakening.MOD_ID, "textures/gui/eye_small.png");
	private static final Identifier CIRCLE    = new Identifier(DemonAwakening.MOD_ID, "textures/gui/magic_circle.png");

	/** ควัน/ไอแดงจางๆ วนรอบตัว */
	public static void aura(ClientWorld w, PlayerEntity p, int t) {
		double px = p.getX(), py = p.getY(), pz = p.getZ();
		for (int i = 0; i < 2; i++) {
			double ang = t * 0.25 + i * Math.PI;
			double hgt = ((t * 0.04 + i * 0.5) % 1.0) * p.getHeight();
			double r = 0.75 + 0.15 * Math.sin(t * 0.1 + i);
			w.addParticle(MIST, px + Math.cos(ang) * r, py + hgt, pz + Math.sin(ang) * r, 0, 0.01, 0);
		}
		if (t % 2 == 0) {
			double a = RNG.nextDouble() * Math.PI * 2;
			w.addParticle(MIST, px + Math.cos(a) * 0.9, py + RNG.nextDouble() * p.getHeight(), pz + Math.sin(a) * 0.9, 0, 0.02, 0);
		}
		energy(w, p, t);
		swordAura(w, p, t);
	}

	/** เส้นหยักแบบสายฟ้า/เศษเปลวแหลม: จุดเรียงตามแนว dir แกว่งซ้ายขวาตามแกน lat */
	private static void jag(ClientWorld w, Vec3d start, Vec3d dir, Vec3d lat, double len, int steps, double zig,
							DustParticleEffect a, DustParticleEffect b) {
		dir = dir.normalize(); lat = lat.normalize();
		for (int i = 0; i <= steps; i++) {
			double off = ((i % 2 == 0) ? 1 : -1) * zig * (0.4 + RNG.nextDouble() * 0.6);
			Vec3d pt = start.add(dir.multiply(len * i / steps)).add(lat.multiply(off));
			w.addParticle((i % 3 == 0) ? b : a, pt.x, pt.y, pt.z, 0, 0, 0);
		}
	}

	/** ออร่าแบบพลังปีศาจ: เศษเปลวแดง-ดำพุ่งขึ้นรอบตัว, รอยแตกเรืองแดง และสายฟ้าสีแดงขาวที่พื้น */
	private static void energy(ClientWorld w, PlayerEntity p, int t) {
		double px = p.getX(), py = p.getY(), pz = p.getZ();

		// เศษเปลวแดงแหลมพุ่งขึ้น (ขอบดำ แกนแดง) กระพริบทุกเฟรม
		for (int k = 0; k < 4; k++) {
			double a = RNG.nextDouble() * Math.PI * 2, r = 0.4 + RNG.nextDouble() * 0.9;
			Vec3d start = new Vec3d(px + Math.cos(a) * r, py + 0.05, pz + Math.sin(a) * r);
			double h = 1.0 + RNG.nextDouble() * 1.8;
			Vec3d dir = new Vec3d(Math.cos(a) * 0.35, 1.0, Math.sin(a) * 0.35);
			Vec3d lat = new Vec3d(-Math.sin(a), 0, Math.cos(a));
			jag(w, start, dir, lat, h, (int) (h / 0.17), 0.09, k % 2 == 0 ? FLAME_BRIGHT : FLAME_DEEP, SHADOW);
		}

		// รอยแตกพื้นเรืองแดง
		if (t % 4 == 0) {
			double a = RNG.nextDouble() * Math.PI * 2;
			Vec3d start = new Vec3d(px + Math.cos(a) * 0.5, py + 0.06, pz + Math.sin(a) * 0.5);
			jag(w, start, new Vec3d(Math.cos(a), 0, Math.sin(a)), new Vec3d(-Math.sin(a), 0, Math.cos(a)),
				1.6 + RNG.nextDouble() * 1.6, 14, 0.12, FLAME_BRIGHT, FLAME_DEEP);
		}

		// สายฟ้าแดงขาวแลบที่พื้น + ประกายไฟฟ้า
		if (t % 3 == 0) {
			double a = RNG.nextDouble() * Math.PI * 2, len = 1.0 + RNG.nextDouble() * 1.8;
			Vec3d dir = new Vec3d(Math.cos(a), 0.05, Math.sin(a));
			Vec3d start = new Vec3d(px, py + 0.1, pz);
			jag(w, start, dir, new Vec3d(-Math.sin(a), 0, Math.cos(a)), len, 10, 0.16, BOLT, FLAME_BRIGHT);
			Vec3d end = start.add(dir.normalize().multiply(len));
			w.addParticle(ParticleTypes.ELECTRIC_SPARK, end.x, end.y, end.z, (RNG.nextDouble() - 0.5) * 0.3, 0.1, (RNG.nextDouble() - 0.5) * 0.3);
		}
	}

	/** ออร่าดาบ: ถือดาบแล้วมีไฟแดง-ดำลุกตามใบดาบ และแรงขึ้นตอนฟัน */
	private static void swordAura(ClientWorld w, PlayerEntity p, int t) {
		if (!(p.getMainHandStack().getItem() instanceof SwordItem)) return;
		double yaw = Math.toRadians(p.getYaw());
		double side = p.getMainArm() == Arm.RIGHT ? 1 : -1;
		Vec3d look = p.getRotationVec(1f);
		Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
		Vec3d base = new Vec3d(p.getX(), p.getEyeY() - 0.45, p.getZ()).add(right.multiply(0.35 * side)).add(look.multiply(0.5));
		Vec3d dir = look.add(0, 0.6, 0).normalize();
		boolean swing = p.handSwinging;
		int n = swing ? 16 : 9;
		double len = swing ? 1.5 : 1.0;
		for (int k = 0; k < n; k++) {
			double d = len * k / (n - 1);
			double j = swing ? 0.12 : 0.04;
			Vec3d pt = base.add(dir.multiply(d));
			w.addParticle((k + t) % 2 == 0 ? BLADE_RED : BLADE_BLACK,
				pt.x + (RNG.nextDouble() - 0.5) * j, pt.y + (RNG.nextDouble() - 0.5) * j, pt.z + (RNG.nextDouble() - 0.5) * j,
				0, 0.01, 0);
		}
		if (t % 2 == 0) {   // เปลวไฟแดงลอยขึ้นจากปลายดาบ
			Vec3d tip = base.add(dir.multiply(len));
			w.addParticle(MIST, tip.x, tip.y, tip.z, 0, 0.03, 0);
		}
		// เศษเปลวแหลมสีแดง-ดำพุ่งออกจากใบดาบ + ประกายสายฟ้า
		double at = RNG.nextDouble() * len;
		Vec3d from = base.add(dir.multiply(at));
		Vec3d flick = new Vec3d(RNG.nextDouble() - 0.5, 0.8 + RNG.nextDouble() * 0.6, RNG.nextDouble() - 0.5);
		jag(w, from, flick, right, 0.5 + RNG.nextDouble() * 0.5, 4, 0.06, FLAME_BRIGHT, SHADOW);
		if (swing || t % 3 == 0)
			w.addParticle(ParticleTypes.ELECTRIC_SPARK, from.x, from.y, from.z, (RNG.nextDouble() - 0.5) * 0.2, 0.05, (RNG.nextDouble() - 0.5) * 0.2);
	}

	/** วาดวงเวทที่พื้นใต้เท้า + ดวงตาลอยเหนือหัว ให้ผู้เล่นทุกคนที่มีพลัง */
	public static void renderEyes(WorldRenderContext ctx) {
		if (ctx.world() == null || DemonAwakeningClient.ACTIVE.isEmpty() || ctx.consumers() == null) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		Camera cam = ctx.camera();
		Vec3d cp = cam.getPos();
		float td = ctx.tickDelta();

		for (UUID id : DemonAwakeningClient.ACTIVE) {
			PlayerEntity p = ctx.world().getPlayerByUuid(id);
			if (p == null) continue;
			float time = p.age + td;
			Vec3d feet = p.getLerpedPos(td);
			MatrixStack m = ctx.matrixStack();

			// ---- วงเวทที่พื้น (หมุนช้าๆ + เต้นเป็นจังหวะ) ----
			float size = 1.9f * (1f + 0.04f * (float) Math.sin(time * 0.15));
			m.push();
			m.translate(feet.x - cp.x, feet.y + 0.03 - cp.y, feet.z - cp.z);
			m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 1.2f));
			VertexConsumer cvc = ctx.consumers().getBuffer(RenderLayer.getEntityTranslucentEmissive(CIRCLE));
			MatrixStack.Entry ce = m.peek();
			flat(cvc, ce.getPositionMatrix(), ce.getNormalMatrix(), size);
			m.pop();

			// ---- ดวงตาเหนือหัว ----
			if (p == mc.player && !cam.isThirdPerson()) continue;   // มุมมองบุคคลที่ 1 ไม่วาดบังหน้าจอ
			Vec3d pos = feet.add(0, p.getHeight() + 0.8 + 0.08 * Math.sin(time * 0.15), 0);
			float half = 0.45f * (1f + 0.08f * (float) Math.sin(time * 0.3));
			m.push();
			m.translate(pos.x - cp.x, pos.y - cp.y, pos.z - cp.z);
			m.multiply(cam.getRotation());
			VertexConsumer vc = ctx.consumers().getBuffer(RenderLayer.getEntityTranslucentEmissive(EYE_SMALL));
			MatrixStack.Entry e = m.peek();
			Matrix4f pm = e.getPositionMatrix();
			Matrix3f nm = e.getNormalMatrix();
			vtx(vc, pm, nm, -half, -half, 0f, 1f, 1f);
			vtx(vc, pm, nm, -half,  half, 0f, 1f, 0f);
			vtx(vc, pm, nm,  half,  half, 0f, 0f, 0f);
			vtx(vc, pm, nm,  half, -half, 0f, 0f, 1f);
			m.pop();
		}
	}

	/** สี่เหลี่ยมแนวนอน (แกน XZ) ครอบคลุม -s..s */
	private static void flat(VertexConsumer vc, Matrix4f pm, Matrix3f nm, float s) {
		vtx3(vc, pm, nm, -s, 0, -s, 0f, 0f);
		vtx3(vc, pm, nm, -s, 0,  s, 0f, 1f);
		vtx3(vc, pm, nm,  s, 0,  s, 1f, 1f);
		vtx3(vc, pm, nm,  s, 0, -s, 1f, 0f);
	}

	private static void vtx(VertexConsumer vc, Matrix4f pm, Matrix3f nm, float x, float y, float z, float u, float v) {
		vtx3(vc, pm, nm, x, y, z, u, v);
	}

	private static void vtx3(VertexConsumer vc, Matrix4f pm, Matrix3f nm, float x, float y, float z, float u, float v) {
		vc.vertex(pm, x, y, z).color(255, 255, 255, 255).texture(u, v)
			.overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nm, 0f, 1f, 0f).next();
	}
}
