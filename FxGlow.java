package pl.szczury.szczurfx;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Animowane świecące kształty rysowane w świecie: pierścienie, helisy, promienie,
 * słupy światła, obrotowe runy i pierścienie zwrócone do kamery.
 */
public final class FxGlow {
    private FxGlow() {}

    public enum Type { RING, HELIX, RAYS, PILLAR, RUNE, BRING }

    private static final class G {
        Type type; Vec3d pos; long start, dur; float r0, r1, height, width; float cr, cg, cb; long seed; int n;
    }

    private static final List<G> LIST = new ArrayList<>();
    private static final Random SEEDS = new Random();

    public static boolean isEmpty() { return LIST.isEmpty(); }

    public static void prune(long now) { LIST.removeIf(g -> now - g.start > g.dur); }

    public static void add(Type type, double x, double y, double z, int delayMs, int durMs,
                           float r0, float r1, float height, float width, int rgb, int n) {
        G g = new G();
        g.type = type; g.pos = new Vec3d(x, y, z);
        g.start = System.currentTimeMillis() + delayMs; g.dur = durMs;
        g.r0 = r0; g.r1 = r1; g.height = height; g.width = width;
        g.cr = ((rgb >> 16) & 255) / 255f; g.cg = ((rgb >> 8) & 255) / 255f; g.cb = (rgb & 255) / 255f;
        g.seed = SEEDS.nextLong(); g.n = n;
        LIST.add(g);
    }

    public static void drawAll(VertexConsumer vc, Matrix4f m, Vec3d cam, long now) {
        for (G g : LIST) {
            if (now < g.start) continue;
            float t = (now - g.start) / (float) g.dur;
            // warstwa poświaty (szeroka, słaba) + rdzeń (wąski, jasny, wybielony)
            shape(g, t, vc, m, cam, 3.2f, g.cr, g.cg, g.cb, 0.20f);
            shape(g, t, vc, m, cam, 1.0f, g.cr + (1 - g.cr) * 0.55f, g.cg + (1 - g.cg) * 0.55f, g.cb + (1 - g.cb) * 0.55f, 0.95f);
        }
    }

    private static void seg(VertexConsumer vc, Matrix4f m, Vec3d cam, Vec3d a, Vec3d b, float w1, float w2,
                            float r, float g, float bl, float al) {
        if (al <= 0.003f) return;
        FxBolt.ribbon(vc, m, cam, a, b, w1, w2, r, g, bl, al);
    }

    private static void shape(G g, float t, VertexConsumer vc, Matrix4f m, Vec3d cam, float wm,
                              float r, float gc, float b, float am) {
        float e = 1f - (1f - t) * (1f - t) * (1f - t);
        float fade = (float) Math.pow(1.0 - t, 1.4);
        Vec3d p = g.pos;

        switch (g.type) {
            case RING -> {
                double rad = g.r0 + (g.r1 - g.r0) * e;
                float w = g.width * wm * (1f - t * 0.6f);
                int N = 56;
                for (int i = 0; i < N; i++) {
                    double a0 = Math.PI * 2 * i / N, a1 = Math.PI * 2 * (i + 1) / N;
                    Vec3d p0 = new Vec3d(p.x + Math.cos(a0) * rad, p.y + 0.06, p.z + Math.sin(a0) * rad);
                    Vec3d p1 = new Vec3d(p.x + Math.cos(a1) * rad, p.y + 0.06, p.z + Math.sin(a1) * rad);
                    seg(vc, m, cam, p0, p1, w, w, r, gc, b, fade * am);
                }
            }
            case BRING -> {
                Vec3d dir = p.subtract(cam);
                if (dir.length() < 1e-3) return;
                dir = dir.normalize();
                Vec3d u = new Vec3d(0, 1, 0).crossProduct(dir);
                if (u.length() < 1e-3) u = new Vec3d(1, 0, 0);
                u = u.normalize();
                Vec3d v = dir.crossProduct(u).normalize();
                double rad = g.r0 + (g.r1 - g.r0) * e;
                float w = g.width * wm * (1f - t * 0.6f);
                int N = 44;
                for (int i = 0; i < N; i++) {
                    double a0 = Math.PI * 2 * i / N, a1 = Math.PI * 2 * (i + 1) / N;
                    Vec3d p0 = p.add(u.multiply(Math.cos(a0) * rad)).add(v.multiply(Math.sin(a0) * rad));
                    Vec3d p1 = p.add(u.multiply(Math.cos(a1) * rad)).add(v.multiply(Math.sin(a1) * rad));
                    seg(vc, m, cam, p0, p1, w, w, r, gc, b, fade * am);
                }
            }
            case HELIX -> {
                double prog = Math.max(0.02, e);
                int N = 44;
                for (int strand = 0; strand < 2; strand++) {
                    for (int i = 0; i < N; i++) {
                        double s0 = i / (double) N, s1 = (i + 1) / (double) N;
                        if (s0 > prog) break;
                        double a0 = s0 * Math.PI * 2 * 2.5 + strand * Math.PI + t * 9;
                        double a1 = s1 * Math.PI * 2 * 2.5 + strand * Math.PI + t * 9;
                        double r0 = g.r0 * (1.0 - 0.3 * s0), r1 = g.r0 * (1.0 - 0.3 * s1);
                        Vec3d p0 = new Vec3d(p.x + Math.cos(a0) * r0, p.y + s0 * g.height, p.z + Math.sin(a0) * r0);
                        Vec3d p1 = new Vec3d(p.x + Math.cos(a1) * r1, p.y + s1 * g.height, p.z + Math.sin(a1) * r1);
                        float al = fade * (float) (0.25 + 0.75 * (s0 / prog)) * am;
                        float w = g.width * wm;
                        seg(vc, m, cam, p0, p1, w, w, r, gc, b, al);
                    }
                }
            }
            case RAYS -> {
                Random rn = new Random(g.seed);
                float len = g.r1 * e;
                for (int k = 0; k < g.n; k++) {
                    Vec3d d = new Vec3d(rn.nextGaussian(), rn.nextGaussian(), rn.nextGaussian());
                    if (d.length() < 1e-3) continue;
                    d = d.normalize();
                    double lm = 0.6 + rn.nextDouble() * 0.4;
                    Vec3d a = p.add(d.multiply(len * lm * 0.3));
                    Vec3d bb = p.add(d.multiply(len * lm));
                    float w = g.width * wm * (1f - t);
                    seg(vc, m, cam, a, bb, w, w * 0.2f, r, gc, b, fade * am);
                }
            }
            case PILLAR -> {
                float w = g.width * wm * (1f - e * 0.7f);
                Vec3d top = p.add(0, g.height, 0);
                seg(vc, m, cam, p, top, w, w * 0.6f, r, gc, b, fade * am);
            }
            case RUNE -> {
                float al = (float) Math.sin(Math.PI * t) * am;
                double rot = t * 3.2;
                double R = g.r1;
                float w = g.width * wm;
                int N = 44;
                for (int i = 0; i < N; i++) {
                    double a0 = Math.PI * 2 * i / N, a1 = Math.PI * 2 * (i + 1) / N;
                    seg(vc, m, cam, ground(p, a0 + rot, R), ground(p, a1 + rot, R), w, w, r, gc, b, al);
                    seg(vc, m, cam, ground(p, a0 - rot, R * 0.62), ground(p, a1 - rot, R * 0.62), w, w, r, gc, b, al * 0.8f);
                }
                for (int k = 0; k < 5; k++) {
                    double a0 = rot + k * Math.PI * 2 / 5, a1 = rot + ((k + 2) % 5) * Math.PI * 2 / 5;
                    seg(vc, m, cam, ground(p, a0, R), ground(p, a1, R), w, w, r, gc, b, al);
                }
            }
        }
    }

    private static Vec3d ground(Vec3d c, double ang, double rad) {
        return new Vec3d(c.x + Math.cos(ang) * rad, c.y + 0.07, c.z + Math.sin(ang) * rad);
    }
}
