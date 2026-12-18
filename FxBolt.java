package pl.szczury.szczurfx;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Animowany, niebieski piorun rysowany w świecie (kilka warstw poświaty + rozgałęzienia). */
public final class FxBolt {
    private FxBolt() {}

    private static final class Bolt {
        final Vec3d base; final long start, dur; final double height; final long seed; final float width;
        Bolt(Vec3d b, long s, long d, double h, long sd, float w) { base = b; start = s; dur = d; height = h; seed = sd; width = w; }
    }

    private static final List<Bolt> BOLTS = new ArrayList<>();
    private static final Random SEEDS = new Random();

    public static void init() {
        WorldRenderEvents.AFTER_ENTITIES.register(FxBolt::render);
    }

    public static void add(double x, double y, double z, double height, int delayMs, int durMs, float width) {
        BOLTS.add(new Bolt(new Vec3d(x, y, z), System.currentTimeMillis() + delayMs, durMs, height, SEEDS.nextLong(), width));
    }

    private static void render(WorldRenderContext ctx) {
        if (BOLTS.isEmpty() && FxGlow.isEmpty()) return;
        long now = System.currentTimeMillis();
        BOLTS.removeIf(b -> now - b.start > b.dur);
        FxGlow.prune(now);
        if (BOLTS.isEmpty() && FxGlow.isEmpty()) return;

        MatrixStack ms = ctx.matrixStack();
        VertexConsumerProvider vcp = ctx.consumers();
        if (ms == null || vcp == null) return;

        Vec3d cam = ctx.camera().getPos();
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getLightning());
        ms.push();
        ms.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = ms.peek().getPositionMatrix();
        for (Bolt b : BOLTS) {
            if (now >= b.start) draw(vc, m, cam, b, now);
        }
        FxGlow.drawAll(vc, m, cam, now);
        ms.pop();
    }

    private static void draw(VertexConsumer vc, Matrix4f m, Vec3d cam, Bolt b, long now) {
        float t = (now - b.start) / (float) b.dur;
        float fade = (float) Math.pow(1.0 - t, 1.3);
        long frame = (now - b.start) / 55;           // co ~55 ms nowy kształt = animacja migotania
        Random r = new Random(b.seed * 31 + frame);
        float a = fade * (0.7f + r.nextFloat() * 0.3f);

        int n = Math.max(6, (int) (b.height / 1.3));
        double step = b.height / n;
        Vec3d[] pts = new Vec3d[n + 1];
        double ox = 0, oz = 0;
        pts[0] = b.base;
        for (int i = 1; i <= n; i++) {
            ox += (r.nextDouble() - 0.5) * 1.0;
            oz += (r.nextDouble() - 0.5) * 1.0;
            ox *= 0.92; oz *= 0.92;
            pts[i] = new Vec3d(b.base.x + ox, b.base.y + i * step, b.base.z + oz);
        }

        // rozgałęzienia
        List<Vec3d[]> branches = new ArrayList<>();
        int bc = 3;
        for (int k = 0; k < bc; k++) {
            int idx = n / 5 + r.nextInt(Math.max(1, n * 3 / 5));
            Vec3d p = pts[idx];
            double ang = r.nextDouble() * Math.PI * 2;
            Vec3d[] br = new Vec3d[6];
            br[0] = p;
            for (int j = 1; j < 6; j++) {
                p = p.add(Math.cos(ang) * 0.9 + (r.nextDouble() - 0.5) * 0.6, -0.75 - r.nextDouble() * 0.3,
                        Math.sin(ang) * 0.9 + (r.nextDouble() - 0.5) * 0.6);
                br[j] = p;
            }
            branches.add(br);
        }

        // [mnożnik szerokości, R, G, B, mnożnik alfy]
        float[][] passes = {
                {3.4f, 0.20f, 0.50f, 1.00f, 0.10f},
                {1.5f, 0.35f, 0.70f, 1.00f, 0.30f},
                {0.55f, 0.88f, 0.96f, 1.00f, 1.00f}
        };
        for (float[] ps : passes) {
            float w = b.width * ps[0];
            for (int i = 0; i < n; i++) {
                float k0 = 1f - 0.45f * i / n, k1 = 1f - 0.45f * (i + 1) / n;
                ribbon(vc, m, cam, pts[i], pts[i + 1], w * k0, w * k1, ps[1], ps[2], ps[3], a * ps[4]);
            }
            for (Vec3d[] br : branches) {
                for (int j = 0; j < br.length - 1; j++) {
                    ribbon(vc, m, cam, br[j], br[j + 1], w * 0.45f, w * 0.3f, ps[1], ps[2], ps[3], a * ps[4]);
                }
            }
        }
    }

    static void ribbon(VertexConsumer vc, Matrix4f m, Vec3d cam, Vec3d A, Vec3d B,
                               float w1, float w2, float cr, float cg, float cb, float ca) {
        Vec3d dir = B.subtract(A);
        Vec3d mid = A.add(B).multiply(0.5);
        Vec3d side = dir.crossProduct(cam.subtract(mid));
        double len = side.length();
        if (len < 1e-4) {
            side = dir.crossProduct(new Vec3d(0, 1, 0));
            len = side.length();
            if (len < 1e-4) return;
        }
        side = side.multiply(1.0 / len);
        Vec3d a1 = A.add(side.multiply(w1 / 2.0)), a2 = A.subtract(side.multiply(w1 / 2.0));
        Vec3d b1 = B.add(side.multiply(w2 / 2.0)), b2 = B.subtract(side.multiply(w2 / 2.0));
        v(vc, m, a1, cr, cg, cb, ca);
        v(vc, m, b1, cr, cg, cb, ca);
        v(vc, m, b2, cr, cg, cb, ca);
        v(vc, m, a2, cr, cg, cb, ca);
    }

    private static void v(VertexConsumer vc, Matrix4f m, Vec3d p, float r, float g, float b, float a) {
        vc.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(r, g, b, a);
    }
}
