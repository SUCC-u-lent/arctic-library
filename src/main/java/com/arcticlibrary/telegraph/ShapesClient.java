//Human Made, AI Edited (0 created, 1 deleted, 3 modified)
package com.arcticlibrary.telegraph;

import com.arcticlibrary.ArcticLibrary;
import foundry.veil.api.client.render.rendertype.VeilRenderType;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public final class ShapesClient {
    private ShapesClient() {}

    public interface ShapeRenderer {
        void render(Context ctx);
    }

    public static final class Context {
        public final ShapeSpec spec;
        public final Vec3d start;
        public final Vec3d end;
        public final float age;
        public final float progress;
        public final float partial;
        private final VertexConsumer vc;
        private final Matrix4f matrix;

        private Context(ShapeSpec spec, Vec3d start, Vec3d end, float age, float partial, VertexConsumer vc, Matrix4f matrix) {
            this.spec = spec;
            this.start = start;
            this.end = end;
            this.age = age;
            this.progress = MathHelper.clamp(age / Math.max(1, spec.ticks()), 0f, 1f);
            this.partial = partial;
            this.vc = vc;
            this.matrix = matrix;
        }

        public float fade() {
            return switch (spec.fade()) {
                case NONE -> 1f;
                case IN -> progress;
                case OUT -> 1f - progress;
                case PULSE -> 0.6f + 0.4f * MathHelper.sin(age * 0.9f);
            };
        }

        public void box(Vec3d from, Vec3d to, float halfWidth, float r, float g, float b, float a) {
            Vec3d dir = to.subtract(from);
            if (dir.lengthSquared() < 1.0E-6) return;
            dir = dir.normalize();

            Vec3d ref = Math.abs(dir.y) > 0.99 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0);
            Vec3d u = dir.crossProduct(ref).normalize().multiply(halfWidth);
            Vec3d v = dir.crossProduct(u).normalize().multiply(halfWidth);

            Vec3d[] s = ring(from, u, v);
            Vec3d[] e = ring(to, u, v);

            for (int k = 0; k < 4; k++) {
                int n = (k + 1) % 4;
                quad(s[k], s[n], e[n], e[k], r, g, b, a);
            }
            quad(s[0], s[1], s[2], s[3], r, g, b, a);
            quad(e[0], e[1], e[2], e[3], r, g, b, a);
        }

        public void quad(Vec3d p0, Vec3d p1, Vec3d p2, Vec3d p3, float r, float g, float b, float a) {
            vertex(p0, r, g, b, a);
            vertex(p1, r, g, b, a);
            vertex(p2, r, g, b, a);
            vertex(p3, r, g, b, a);
            vertex(p3, r, g, b, a);
            vertex(p2, r, g, b, a);
            vertex(p1, r, g, b, a);
            vertex(p0, r, g, b, a);
        }

        private void vertex(Vec3d p, float r, float g, float b, float a) {
            vc.vertex(matrix, (float) p.x, (float) p.y, (float) p.z).color(r, g, b, a);
        }

        private static Vec3d[] ring(Vec3d c, Vec3d u, Vec3d v) {
            return new Vec3d[]{
                    c.add(u).add(v),
                    c.subtract(u).add(v),
                    c.subtract(u).subtract(v),
                    c.add(u).subtract(v)
            };
        }
    }

    private record Active(ShapeSpec spec, long startTick) {}

    private static final Map<Identifier, ShapeRenderer> RENDERERS = new HashMap<>();
    private static final List<Active> ACTIVE = new ArrayList<>();

    public static void register(Identifier type, ShapeRenderer renderer) {
        RENDERERS.put(type, renderer);
    }

    public static void init() {
        register(Shapes.BOX, ShapesClient::renderBox);
        register(Shapes.BEAM, ShapesClient::renderBeam);

        ClientPlayNetworking.registerGlobalReceiver(ShapePayload.ID, (payload, context) -> {
            ClientWorld world = context.client().world;
            if (world == null) return;
            ShapeSpec spec = payload.spec();
            if (spec.key() != 0) {
                ACTIVE.removeIf(a -> a.spec().key() == spec.key() && a.spec().type().equals(spec.type()));
            }
            if (spec.ticks() > 0) {
                ACTIVE.add(new Active(spec, world.getTime()));
            }
        });

        WorldRenderEvents.AFTER_TRANSLUCENT.register(ShapesClient::render);
    }

    private static void render(WorldRenderContext ctx) {
        ClientWorld world = MinecraftClient.getInstance().world;
        if (world == null || ACTIVE.isEmpty()) return;

        float partial = ctx.tickCounter().getTickDelta(false);
        long now = world.getTime();
        Vec3d cam = ctx.camera().getPos();
        Matrix4f matrix = ctx.matrixStack().peek().getPositionMatrix();
        VertexConsumerProvider consumers = ctx.consumers();

        Iterator<Active> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Active active = it.next();
            ShapeSpec spec = active.spec();
            float age = (now - active.startTick()) + partial;
            if (age > spec.ticks()) {
                it.remove();
                continue;
            }

            Vec3d start = resolve(world, spec.startEntity(), spec.start(), partial);
            Vec3d end = resolve(world, spec.endEntity(), spec.end(), partial);
            if (start == null || end == null) {
                it.remove();
                continue;
            }

            ShapeRenderer renderer = RENDERERS.get(spec.type());
            if (renderer == null || consumers == null) continue;
            RenderLayer renderLayer;
            if (spec.shader().getPath().equals("unidentifieddddddd"))
                renderLayer = RenderLayer.getDebugQuads();
            else {
                try{
                    renderLayer = VeilRenderType.get(spec.shader());
                }catch (Exception e) {
                    ArcticLibrary.LOGGER.warn("Failed to get veil render layer",e);
                    renderLayer = RenderLayer.getDebugQuads();
                }
            }
            VertexConsumer vc = consumers.getBuffer(renderLayer);
            renderer.render(new Context(spec, start.subtract(cam), end.subtract(cam), age, partial, vc, matrix));
        }

        if (consumers instanceof VertexConsumerProvider.Immediate immediate) {
            immediate.draw(RenderLayer.getDebugQuads());
        }
    }

    private static Vec3d resolve(ClientWorld world, int entityId, Vec3d offset, float partial) {
        if (entityId < 0) return offset;
        Entity entity = world.getEntityById(entityId);
        if (entity == null) return null;
        return entity.getLerpedPos(partial).add(0, entity.getHeight() * 0.5, 0).add(offset);
    }

    private static void renderBox(Context c) {
        c.box(c.start, c.end, c.spec.size() * 0.5f, c.spec.r(), c.spec.g(), c.spec.b(), c.spec.a() * c.fade());
    }

    private static void renderBeam(Context c) {
        ShapeSpec s = c.spec;
        float f = c.fade();
        float flicker = 1f + 0.12f * MathHelper.sin(c.age * 2.5f);
        float w = s.size() * 0.5f * flicker;

        c.box(c.start, c.end, w, s.r(), s.g(), s.b(), s.a() * 0.25f * f);
        c.box(c.start, c.end, w * 0.45f, s.r(), s.g(), s.b(), s.a() * 0.5f * f);
        c.box(c.start, c.end, w * 0.18f,
                MathHelper.lerp(0.7f, s.r(), 1f),
                MathHelper.lerp(0.7f, s.g(), 1f),
                MathHelper.lerp(0.7f, s.b(), 1f),
                s.a() * f);
    }
}