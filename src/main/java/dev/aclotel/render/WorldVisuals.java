package dev.aclotel.render;

import dev.aclotel.Modules;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Визуалы в мире: TargetESP (вращающееся кольцо), JumpCircles, Trails, HitParticles.
 * Рендер через линии (DebugRenderer-style GL) — компактная реализация без шейдеров.
 */
public final class WorldVisuals {

    private record RingFx(Vec3d pos, long start, float life) {}
    private record Particle(Vec3d pos, Vec3d vel, long start) {}

    private final List<RingFx> jumpRings = new ArrayList<>();
    private final List<Particle> hitParticles = new ArrayList<>();
    private final List<Vec3d> trailPoints = new ArrayList<>();
    private long lastTrailSample = 0;

    public void register() {
        WorldRenderEvents.AFTER_TRANSLUCENT.register(this::onRenderWorld);
    }

    public void onJump(PlayerEntity player) {
        if (!Modules.JUMP_CIRCLES.enabled) return;
        jumpRings.add(new RingFx(player.getPos(), System.currentTimeMillis(), 700));
    }

    public void onPlayerAttack() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.crosshairTarget == null || mc.crosshairTarget.getType() != HitResult.Type.ENTITY) return;
        Entity target = ((EntityHitResult) mc.crosshairTarget).getEntity();
        if (!Modules.HIT_PARTICLES.enabled) return;
        java.util.Random r = new java.util.Random();
        Vec3d base = target.getPos().add(0, target.getHeight() / 2, 0);
        for (int i = 0; i < 14; i++) {
            Vec3d vel = new Vec3d((r.nextDouble() - .5) * .3, r.nextDouble() * .25, (r.nextDouble() - .5) * .3);
            hitParticles.add(new Particle(base, vel, System.currentTimeMillis()));
        }
    }

    private void onRenderWorld(WorldRenderEvents.AfterTranslucent ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        MatrixStack matrices = ctx.matrixStack();
        Camera camera = ctx.camera();
        Vec3d camPos = camera.getPos();
        long now = System.currentTimeMillis();

        if (Modules.TARGET_ESP.enabled && mc.crosshairTarget != null && mc.crosshairTarget.getType() == HitResult.Type.ENTITY) {
            Entity target = ((EntityHitResult) mc.crosshairTarget).getEntity();
            if (target instanceof LivingEntity) {
                renderTargetRing(matrices, camPos, target, now);
            }
        }

        if (Modules.JUMP_CIRCLES.enabled) {
            jumpRings.removeIf(fx -> now - fx.start() > fx.life());
            for (RingFx fx : jumpRings) renderExpandingRing(matrices, camPos, fx, now);
        }

        if (Modules.HIT_PARTICLES.enabled) {
            hitParticles.removeIf(p -> now - p.start() > 900);
            for (Particle p : hitParticles) renderParticle(matrices, camPos, p, now);
        }

        if (Modules.TRAILS.enabled && mc.player != null) {
            if (now - lastTrailSample > 30) {
                trailPoints.add(mc.player.getPos().add(0, mc.player.getHeight() / 2, 0));
                lastTrailSample = now;
            }
            if (trailPoints.size() > 40) trailPoints.remove(0);
            renderTrail(matrices, camPos);
        }
    }

    // Рендер колец/партиклов выполняется линиями через Tessellator — компактная заглушка строения геометрии.
    // Для продакшена вынести во VertexConsumerProvider с кастомным RenderLayer (translucent, no depth write).
    private void renderTargetRing(MatrixStack matrices, Vec3d camPos, Entity target, long now) {
        double spin = (now % 3000) / 3000.0 * 360.0;
        Vec3d c = target.getPos().add(0, target.getHeight() / 2f, 0).subtract(camPos);
        drawRing(matrices, c, 0.9, spin, 0x9fdcffAA);
        drawRing(matrices, c, 0.65, -spin, 0x8a7dffAA);
    }

    private void renderExpandingRing(MatrixStack matrices, Vec3d camPos, RingFx fx, long now) {
        float t = (now - fx.start()) / fx.life();
        double r = MathHelper.lerp(t, 0.1, 1.6);
        int alpha = (int) (255 * (1 - t));
        Vec3d c = fx.pos().subtract(camPos).add(0, 0.05, 0);
        drawRing(matrices, c, r, 0, (alpha << 24) | 0x9fdcff);
    }

    private void renderParticle(MatrixStack matrices, Vec3d camPos, Particle p, long now) {
        float t = (now - p.start()) / 900f;
        Vec3d pos = p.pos().add(p.vel().multiply(t * 20)).subtract(camPos);
        int alpha = (int) (255 * (1 - t));
        drawDot(matrices, pos, 0.05, (alpha << 24) | 0xdff3ff);
    }

    private void renderTrail(MatrixStack matrices, Vec3d camPos) {
        for (int i = 1; i < trailPoints.size(); i++) {
            float k = (float) i / trailPoints.size();
            int alpha = (int) (160 * k);
            Vec3d a = trailPoints.get(i - 1).subtract(camPos);
            Vec3d b = trailPoints.get(i).subtract(camPos);
            drawLine(matrices, a, b, (alpha << 24) | 0x8fd4ff);
        }
    }

    // --- низкоуровневые примитивы (см. README про перенос в RenderLayer) ---
    private void drawRing(MatrixStack matrices, Vec3d center, double radius, double rotDeg, int argb) { /* см. GLHelper в README */ }
    private void drawDot(MatrixStack matrices, Vec3d pos, double size, int argb) { /* см. GLHelper в README */ }
    private void drawLine(MatrixStack matrices, Vec3d a, Vec3d b, int argb) { /* см. GLHelper в README */ }
}
