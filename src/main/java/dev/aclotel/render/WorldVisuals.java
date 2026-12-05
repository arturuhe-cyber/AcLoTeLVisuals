package dev.aclotel.render;

import dev.aclotel.Modules;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public final class WorldVisuals {

    private record RingFx(Vec3d pos, long start, float life) {}
    private record Particle(Vec3d pos, Vec3d vel, long start) {}

    private final List<RingFx> jumpRings = new ArrayList<>();
    private final List<Particle> hitParticles = new ArrayList<>();
    private final List<Vec3d> trailPoints = new ArrayList<>();
    private long lastTrailSample = 0;

    public void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(this::onRenderWorld);
    }

    public void onJump(PlayerEntity player) {
        if (!Modules.JUMP_CIRCLE.enabled) return;
        jumpRings.add(new RingFx(player.getEntityPos(), System.currentTimeMillis(), 750));
    }

    public void onPlayerAttack() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.crosshairTarget == null || mc.crosshairTarget.getType() != HitResult.Type.ENTITY) return;
        Entity target = ((EntityHitResult) mc.crosshairTarget).getEntity();
        if (!Modules.HIT_PARTICLES.enabled) return;
        java.util.Random r = new java.util.Random();
        Vec3d base = target.getEntityPos().add(0, target.getHeight() / 2, 0);
        for (int i = 0; i < 18; i++) {
            Vec3d vel = new Vec3d((r.nextDouble() - 0.5) * 0.35, r.nextDouble() * 0.28, (r.nextDouble() - 0.5) * 0.35);
            hitParticles.add(new Particle(base, vel, System.currentTimeMillis()));
        }
    }

    private void onRenderWorld(WorldRenderContext ctx) {
        try {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.world == null || !Modules.UI_MODULE.enabled) return;

            MatrixStack matrices = ctx.matrices();
            VertexConsumerProvider consumers = ctx.consumers();
            if (matrices == null || consumers == null) return;

            Camera camera = mc.gameRenderer.getCamera();
            Vec3d camPos = camera.getCameraPos();
            long now = System.currentTimeMillis();

            RenderLayer lineLayer = RenderLayers.lines();
            VertexConsumer vc = consumers.getBuffer(lineLayer);

            // 1. TargetEsp — двойное вращающееся 3D-кольцо вокруг цели под прицелом
            if (Modules.TARGET_ESP.enabled && mc.crosshairTarget != null && mc.crosshairTarget.getType() == HitResult.Type.ENTITY) {
                Entity target = ((EntityHitResult) mc.crosshairTarget).getEntity();
                if (target instanceof LivingEntity) {
                    double spin = (now % 2500) / 2500.0 * 360.0 * Modules.ringSpeed;
                    double waveY = Math.sin(now / 350.0) * (target.getHeight() * 0.35);
                    Vec3d c = target.getEntityPos().add(0, target.getHeight() * 0.5 + waveY, 0).subtract(camPos);
                    drawRing(matrices, vc, c, 0.85, spin, Modules.accentColor);
                    drawRing(matrices, vc, c.add(0, 0.12, 0), 0.65, -spin, 0xFF9FDCFF);
                }
            }

            // 2. JumpCircle — расширяющиеся круги под ногами при прыжке
            if (Modules.JUMP_CIRCLE.enabled) {
                jumpRings.removeIf(fx -> now - fx.start() > fx.life());
                for (RingFx fx : jumpRings) {
                    float t = (now - fx.start()) / fx.life();
                    double r = MathHelper.lerp(t, 0.15, 1.55);
                    int alpha = (int) (255 * (1f - t));
                    Vec3d c = fx.pos().subtract(camPos).add(0, 0.04, 0);
                    int col = (alpha << 24) | (Modules.accentColor & 0x00FFFFFF);
                    drawRing(matrices, vc, c, r, t * 180.0, col);
                    drawRing(matrices, vc, c, r * 0.7, -t * 180.0, (alpha << 24) | 0x9FDCFF);
                }
            }

            // 3. HitParticles — неоновые снежинки при ударе по сущности
            if (Modules.HIT_PARTICLES.enabled) {
                hitParticles.removeIf(p -> now - p.start() > 900);
                for (Particle p : hitParticles) {
                    float t = (now - p.start()) / 900f;
                    Vec3d pos = p.pos().add(p.vel().multiply(t * 18)).subtract(camPos);
                    int alpha = (int) (255 * (1f - t));
                    drawStar(matrices, vc, pos, 0.07, (alpha << 24) | 0xDFF3FF);
                }
            }

            // 4. Trails — плавный 3D-шлейф за игроком
            if (Modules.TRAILS.enabled && mc.player != null) {
                if (now - lastTrailSample > 25) {
                    trailPoints.add(mc.player.getEntityPos().add(0, 0.25, 0));
                    lastTrailSample = now;
                }
                if (trailPoints.size() > 45) trailPoints.remove(0);
                for (int i = 1; i < trailPoints.size(); i++) {
                    float k = (float) i / trailPoints.size();
                    int alpha = (int) (220 * k);
                    Vec3d a = trailPoints.get(i - 1).subtract(camPos);
                    Vec3d b = trailPoints.get(i).subtract(camPos);
                    int col = (alpha << 24) | (Modules.accentColor & 0x00FFFFFF);
                    drawLine(matrices, vc, a, b, col);
                    drawLine(matrices, vc, a.add(0, 0.35, 0), b.add(0, 0.35, 0), (alpha << 24) | 0x9FDCFF);
                }
            }

            // 5. ChinaHat — неоновый конус-шляпа над головой игрока (видно от 3-го лица)
            if (Modules.CHINA_HAT.enabled && mc.player != null && !mc.options.getPerspective().isFirstPerson()) {
                Vec3d headTop = mc.player.getEntityPos().add(0, mc.player.getHeight() + 0.08, 0).subtract(camPos);
                drawHat(matrices, vc, headTop, 0.58, 0.28, Modules.accentColor, 0xFF9FDCFF);
            }

            // 6. CustomHitBox — неоновая рамка вокруг всех живых сущностей рядом
            if (Modules.CUSTOM_HITBOX.enabled) {
                for (Entity e : mc.world.getEntities()) {
                    if (e == mc.player || !(e instanceof LivingEntity)) continue;
                    if (mc.player != null && e.distanceTo(mc.player) > 32) continue;
                    Box box = e.getBoundingBox().offset(-camPos.x, -camPos.y, -camPos.z);
                    drawBox(matrices, vc, box, Modules.accentColor);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private void drawRing(MatrixStack matrices, VertexConsumer vc, Vec3d center, double radius, double rotDeg, int argb) {
        int segments = 48;
        double rotRad = Math.toRadians(rotDeg);
        for (int i = 0; i < segments; i++) {
            double a1 = rotRad + (Math.PI * 2 * i) / segments;
            double a2 = rotRad + (Math.PI * 2 * (i + 1)) / segments;
            Vec3d p1 = center.add(Math.cos(a1) * radius, 0, Math.sin(a1) * radius);
            Vec3d p2 = center.add(Math.cos(a2) * radius, 0, Math.sin(a2) * radius);
            drawLine(matrices, vc, p1, p2, argb);
        }
    }

    private void drawHat(MatrixStack matrices, VertexConsumer vc, Vec3d baseCenter, double radius, double height, int colRim, int colTip) {
        int segments = 36;
        Vec3d tip = baseCenter.add(0, height, 0);
        for (int i = 0; i < segments; i++) {
            double a1 = (Math.PI * 2 * i) / segments;
            double a2 = (Math.PI * 2 * (i + 1)) / segments;
            Vec3d p1 = baseCenter.add(Math.cos(a1) * radius, 0, Math.sin(a1) * radius);
            Vec3d p2 = baseCenter.add(Math.cos(a2) * radius, 0, Math.sin(a2) * radius);
            drawLine(matrices, vc, p1, p2, colRim);
            if (i % 2 == 0) {
                drawLine(matrices, vc, p1, tip, colTip);
            }
        }
    }

    private void drawStar(MatrixStack matrices, VertexConsumer vc, Vec3d pos, double s, int argb) {
        drawLine(matrices, vc, pos.add(-s, 0, 0), pos.add(s, 0, 0), argb);
        drawLine(matrices, vc, pos.add(0, -s, 0), pos.add(0, s, 0), argb);
        drawLine(matrices, vc, pos.add(0, 0, -s), pos.add(0, 0, s), argb);
    }

    private void drawBox(MatrixStack matrices, VertexConsumer vc, Box b, int argb) {
        Vec3d p000 = new Vec3d(b.minX, b.minY, b.minZ);
        Vec3d p100 = new Vec3d(b.maxX, b.minY, b.minZ);
        Vec3d p101 = new Vec3d(b.maxX, b.minY, b.maxZ);
        Vec3d p001 = new Vec3d(b.minX, b.minY, b.maxZ);
        Vec3d p010 = new Vec3d(b.minX, b.maxY, b.minZ);
        Vec3d p110 = new Vec3d(b.maxX, b.maxY, b.minZ);
        Vec3d p111 = new Vec3d(b.maxX, b.maxY, b.maxZ);
        Vec3d p011 = new Vec3d(b.minX, b.maxY, b.maxZ);

        drawLine(matrices, vc, p000, p100, argb);
        drawLine(matrices, vc, p100, p101, argb);
        drawLine(matrices, vc, p101, p001, argb);
        drawLine(matrices, vc, p001, p000, argb);

        drawLine(matrices, vc, p010, p110, argb);
        drawLine(matrices, vc, p110, p111, argb);
        drawLine(matrices, vc, p111, p011, argb);
        drawLine(matrices, vc, p011, p010, argb);

        drawLine(matrices, vc, p000, p010, argb);
        drawLine(matrices, vc, p100, p110, argb);
        drawLine(matrices, vc, p101, p111, argb);
drawLine(matrices, vc, p001, p011, argb);
}
private void drawLine(MatrixStack matrices, VertexConsumer vc, Vec3d a, Vec3d b, int argb) {
Matrix4f mat = matrices.peek().getPositionMatrix();
int alpha = (argb >> 24) & 0xFF;
if (alpha == 0) alpha = 255;
int red = (argb >> 16) & 0xFF;
int green = (argb >> 8) & 0xFF;
int blue = argb & 0xFF;
float dx = (float) (b.x - a.x);
float dy = (float) (b.y - a.y);
float dz = (float) (b.z - a.z);
float len = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);
if (len < 1e-5f) return;
dx /= len;
dy /= len;
dz /= len;
vc.vertex(mat, (float) a.x, (float) a.y, (float) a.z)
.color(red, green, blue, alpha)
.normal(matrices.peek(), dx, dy, dz)
.lineWidth(2.2f);
vc.vertex(mat, (float) b.x, (float) b.y, (float) b.z)
.color(red, green, blue, alpha)
.normal(matrices.peek(), dx, dy, dz)
.lineWidth(2.2f);
}
}
