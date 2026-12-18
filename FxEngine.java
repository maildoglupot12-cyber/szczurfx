package pl.szczury.szczurfx;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import pl.szczury.szczurfx.FxData.Layer;
import pl.szczury.szczurfx.FxData.Snd;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public final class FxEngine {
    private FxEngine() {}

    private static final Random RNG = new Random();

    private static final class Task {
        int delay; final Runnable run;
        Task(int d, Runnable r) { delay = d; run = r; }
    }

    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Task> INCOMING = new ArrayList<>();

    public static long popupStart = 0;
    public static String popupName = "";

    private static boolean wasOnGround = true;
    private static LivingEntity pending;
    private static int pendingAge;

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(FxEngine::tick);
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && player == MinecraftClient.getInstance().player) {
                onAttack(player, entity);
            }
            return ActionResult.PASS;
        });
    }

    // ---------------------------------------------------------------- tick

    private static void tick(MinecraftClient mc) {
        if (!INCOMING.isEmpty()) { TASKS.addAll(INCOMING); INCOMING.clear(); }
        for (Iterator<Task> it = TASKS.iterator(); it.hasNext(); ) {
            Task t = it.next();
            if (t.delay-- <= 0) { t.run.run(); it.remove(); }
        }

        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) { pending = null; return; }

        boolean ground = p.isOnGround();
        if (wasOnGround && !ground && p.getVelocity().y > 0.2
                && !p.isTouchingWater() && !p.isClimbing() && !p.getAbilities().flying) {
            onJump(p);
        }
        wasOnGround = ground;

        if (pending != null) {
            pendingAge++;
            if (pending.isDead() || pending.getHealth() <= 0) {
                onKill(pending);
                pending = null;
            } else if (pendingAge > 60 || pending.isRemoved()) {
                pending = null;
            }
        }
    }

    private static void later(int delay, Runnable r) { INCOMING.add(new Task(delay, r)); }

    // ---------------------------------------------------------------- zdarzenia

    private static void onAttack(PlayerEntity p, Entity target) {
        if (!(target instanceof LivingEntity living)) return;
        pending = living;
        pendingAge = 0;

        boolean crit = p.getAttackCooldownProgress(0.5f) > 0.9f
                && p.fallDistance > 0.0f && !p.isOnGround() && !p.isClimbing()
                && !p.isTouchingWater() && !p.hasStatusEffect(StatusEffects.BLINDNESS)
                && !p.hasVehicle() && !p.isSprinting();
        if (crit) onCrit(living);
    }

    private static void onJump(PlayerEntity p) {
        jumpEffect(p.getX(), p.getY(), p.getZ());
    }

    private static void onCrit(LivingEntity target) {
        critEffect(target.getX(), target.getY() + target.getHeight() * 0.6, target.getZ());
        playSound(FxConfig.I.critSound);
    }

    private static void onKill(LivingEntity target) {
        if (FxConfig.I.popup) {
            popupStart = System.currentTimeMillis();
            popupName = target.getName().getString();
        }
        killEffect(target.getX(), target.getY() + target.getHeight() * 0.5, target.getZ());
        playSound(FxConfig.I.killSound);
    }

    /** Przycisk "Test" w menu. */
    public static void test() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        ClientPlayerEntity p = mc.player;
        jumpEffect(p.getX(), p.getY(), p.getZ());
        Vec3d f = p.getRotationVec(1f).multiply(3.5, 0, 3.5);
        double x = p.getX() + f.x, y = p.getY() + 1.0, z = p.getZ() + f.z;
        later(16, () -> { critEffect(x, y, z); playSound(FxConfig.I.critSound); });
        later(46, () -> {
            killEffect(x, y, z);
            playSound(FxConfig.I.killSound);
            if (FxConfig.I.popup) { popupStart = System.currentTimeMillis(); popupName = "Test"; }
        });
    }

    // ---------------------------------------------------------------- dźwięk

    /** Odtwarza dźwięk złożony z warstw (np. dzwon + echo, arpeggio). */
    public static void playSound(Snd s) {
        if (s == null) return;
        for (Layer l : s.layers) {
            if (l.delay() <= 0) playLayer(l);
            else later(l.delay(), () -> playLayer(l));
        }
    }

    private static void playLayer(Layer l) {
        SoundEvent e = Registries.SOUND_EVENT.get(Identifier.of("minecraft", l.id()));
        if (e == null) return;
        MinecraftClient.getInstance().getSoundManager()
                .play(PositionedSoundInstance.master(e, l.pitch(), l.vol()));
    }

    // ---------------------------------------------------------------- cząsteczki

    private static int pal() { return FxConfig.I.color.rgb; }

    private static ParticleEffect dust() {
        return new DustParticleEffect(pal(), 1.2f);
    }

    private static ParticleEffect blue() {
        return new DustParticleEffect(0x4FB4FF, 1.5f);
    }

    private static void spawn(ParticleEffect e, double x, double y, double z, double vx, double vy, double vz) {
        ClientWorld w = MinecraftClient.getInstance().world;
        if (w != null) w.addParticle(e, x, y, z, vx, vy, vz);
    }

    private static void ring(ParticleEffect e, double cx, double cy, double cz, double r, int n, double outward, double up) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            double c = Math.cos(a), s = Math.sin(a);
            spawn(e, cx + c * r, cy, cz + s * r, c * outward, up, s * outward);
        }
    }

    private static void sphere(ParticleEffect e, double x, double y, double z, int n, double speed) {
        for (int i = 0; i < n; i++) {
            double vx = RNG.nextGaussian(), vy = RNG.nextGaussian(), vz = RNG.nextGaussian();
            double len = Math.max(0.0001, Math.sqrt(vx * vx + vy * vy + vz * vz));
            double sp = speed * (0.5 + RNG.nextDouble() * 0.5);
            spawn(e, x, y, z, vx / len * sp, vy / len * sp, vz / len * sp);
        }
    }

    // ---------------------------------------------------------------- skróty do animowanych kształtów

    private static void gRing(double x, double y, double z, int delay, int dur, float r0, float r1, float w, int rgb) {
        FxGlow.add(FxGlow.Type.RING, x, y, z, delay, dur, r0, r1, 0f, w, rgb, 0);
    }
    private static void gBRing(double x, double y, double z, int delay, int dur, float r0, float r1, float w, int rgb) {
        FxGlow.add(FxGlow.Type.BRING, x, y, z, delay, dur, r0, r1, 0f, w, rgb, 0);
    }
    private static void gHelix(double x, double y, double z, int delay, int dur, float rad, float h, float w, int rgb) {
        FxGlow.add(FxGlow.Type.HELIX, x, y, z, delay, dur, rad, rad, h, w, rgb, 0);
    }
    private static void gRays(double x, double y, double z, int delay, int dur, float rmax, float w, int rgb, int n) {
        FxGlow.add(FxGlow.Type.RAYS, x, y, z, delay, dur, 0f, rmax, 0f, w, rgb, n);
    }
    private static void gPillar(double x, double y, double z, int delay, int dur, float h, float w, int rgb) {
        FxGlow.add(FxGlow.Type.PILLAR, x, y, z, delay, dur, 0f, 0f, h, w, rgb, 0);
    }
    private static void gRune(double x, double y, double z, int delay, int dur, float r, float w, int rgb) {
        FxGlow.add(FxGlow.Type.RUNE, x, y, z, delay, dur, 0f, r, 0f, w, rgb, 0);
    }

    // ---------------------------------------------------------------- efekty

    private static void jumpEffect(double x, double y, double z) {
        int c = pal();
        switch (FxConfig.I.jump) {
            case NONE -> {}
            case RING -> {
                gRing(x, y, z, 0, 650, 0.3f, 2.4f, 0.09f, c);
                gRing(x, y, z, 120, 600, 0.2f, 1.7f, 0.07f, c);
                gRing(x, y, z, 240, 550, 0.2f, 1.1f, 0.05f, 0xFFFFFF);
                ring(dust(), x, y + 0.05, z, 0.5, 18, 0.05, 0.02);
            }
            case SPIRAL -> {
                gHelix(x, y, z, 0, 800, 0.8f, 2.6f, 0.06f, c);
                gRing(x, y, z, 0, 600, 0.3f, 1.8f, 0.08f, c);
            }
            case FLAME -> {
                gRing(x, y, z, 0, 600, 0.3f, 2.0f, 0.1f, 0xFF8A2A);
                gRing(x, y, z, 120, 500, 0.2f, 1.3f, 0.07f, 0xFFD060);
                ring(ParticleTypes.FLAME, x, y + 0.1, z, 0.4, 24, 0.12, 0.02);
            }
            case HEARTS -> {
                gRing(x, y, z, 0, 650, 0.3f, 1.9f, 0.08f, 0xFF5CA8);
                for (int i = 0; i < 6; i++) {
                    double a = Math.PI * 2 * i / 6;
                    spawn(ParticleTypes.HEART, x + Math.cos(a) * 0.5, y + 0.2, z + Math.sin(a) * 0.5, 0, 0.05, 0);
                }
            }
            case NOTES -> {
                gRing(x, y, z, 0, 650, 0.3f, 1.9f, 0.08f, c);
                for (int i = 0; i < 6; i++) {
                    double a = Math.PI * 2 * i / 6;
                    spawn(ParticleTypes.NOTE, x + Math.cos(a) * 0.5, y + 0.3, z + Math.sin(a) * 0.5, RNG.nextDouble(), 0, 0);
                }
            }
            case CLOUD -> {
                gRing(x, y, z, 0, 600, 0.3f, 2.0f, 0.1f, 0xE8F0FF);
                ring(ParticleTypes.CLOUD, x, y + 0.1, z, 0.3, 20, 0.1, 0.0);
            }
            case ELECTRIC -> {
                gRing(x, y, z, 0, 600, 0.3f, 2.2f, 0.09f, 0x4FB4FF);
                gRing(x, y, z, 100, 500, 0.2f, 1.5f, 0.06f, 0xBFE6FF);
                for (int i = 0; i < 3; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2, rr = 0.9 + RNG.nextDouble() * 0.5;
                    FxBolt.add(x + Math.cos(a) * rr, y, z + Math.sin(a) * rr, 2.8, i * 70, 260, 0.05f);
                }
                for (int t = 0; t < 6; t++) {
                    final double r = 0.3 + 0.3 * t;
                    later(t, () -> ring(ParticleTypes.ELECTRIC_SPARK, x, y + 0.05, z, r, 14, 0.03, 0.0));
                }
            }
        }
    }

    private static void critEffect(double x, double y, double z) {
        int c = pal();
        switch (FxConfig.I.crit) {
            case NONE -> {}
            case STARS -> {
                gRays(x, y, z, 0, 420, 2.0f, 0.06f, 0xFFE98A, 16);
                gBRing(x, y, z, 0, 420, 0.1f, 1.4f, 0.07f, 0xFFF2B0);
                sphere(ParticleTypes.ENCHANTED_HIT, x, y, z, 30, 0.5);
            }
            case FLAME -> {
                gRays(x, y, z, 0, 420, 2.0f, 0.07f, 0xFF8A2A, 14);
                gBRing(x, y, z, 0, 420, 0.1f, 1.3f, 0.08f, 0xFFB050);
                sphere(ParticleTypes.FLAME, x, y, z, 25, 0.15);
            }
            case SPARKS -> {
                gRays(x, y, z, 0, 380, 2.2f, 0.05f, 0x7CC8FF, 18);
                gBRing(x, y, z, 0, 380, 0.1f, 1.2f, 0.06f, 0xBFE6FF);
                sphere(ParticleTypes.ELECTRIC_SPARK, x, y, z, 30, 0.5);
            }
            case HEARTS -> {
                gBRing(x, y, z, 0, 500, 0.1f, 1.3f, 0.08f, 0xFF5CA8);
                sphere(ParticleTypes.HEART, x, y, z, 8, 0.1);
            }
            case NOTES -> {
                gBRing(x, y, z, 0, 500, 0.1f, 1.3f, 0.08f, c);
                for (int i = 0; i < 8; i++)
                    spawn(ParticleTypes.NOTE, x + RNG.nextGaussian() * 0.3, y + RNG.nextDouble() * 0.5, z + RNG.nextGaussian() * 0.3, RNG.nextDouble(), 0, 0);
            }
            case BURST -> {
                gRays(x, y, z, 0, 450, 2.2f, 0.07f, c, 18);
                gBRing(x, y, z, 0, 450, 0.1f, 1.5f, 0.08f, c);
                sphere(dust(), x, y, z, 40, 0.25);
            }
            case MINI_BOLT -> {
                FxBolt.add(x, y - 0.7, z, 6.5, 0, 320, 0.09f);
                gRays(x, y, z, 0, 380, 2.0f, 0.05f, 0x7CC8FF, 12);
                gBRing(x, y, z, 0, 400, 0.1f, 1.4f, 0.07f, 0x4FB4FF);
                sphere(ParticleTypes.ELECTRIC_SPARK, x, y, z, 25, 0.45);
                sphere(blue(), x, y, z, 20, 0.2);
            }
        }
    }

    private static void killEffect(double x, double y, double z) {
        int c = pal();
        final double fy = y - 0.9;
        switch (FxConfig.I.kill) {
            case NONE -> {}
            case BLUE_BOLT -> {
                FxBolt.add(x, fy, z, 28, 0, 750, 0.22f);
                FxBolt.add(x, fy, z, 28, 130, 520, 0.15f);
                gPillar(x, fy, z, 0, 520, 30f, 0.35f, 0x4FB4FF);
                gRing(x, fy, z, 0, 900, 0.3f, 6.0f, 0.14f, 0x4FB4FF);
                gRing(x, fy, z, 160, 850, 0.2f, 4.2f, 0.09f, 0x9AD8FF);
                gRune(x, fy, z, 0, 1400, 2.5f, 0.05f, 0x7CC8FF);
                gRays(x, fy + 1.0, z, 0, 650, 4.0f, 0.07f, 0xBFE6FF, 18);
                gHelix(x, fy, z, 60, 950, 1.1f, 6.0f, 0.05f, 0x9AD8FF);
                sphere(ParticleTypes.ELECTRIC_SPARK, x, fy + 0.3, z, 45, 0.6);
                sphere(ParticleTypes.SOUL_FIRE_FLAME, x, fy + 0.3, z, 25, 0.25);
                for (int t = 0; t < 6; t++) {
                    final double r = 0.3 + 0.35 * t;
                    later(t, () -> ring(blue(), x, fy + 0.1, z, r, 26, 0.0, 0.0));
                }
                for (int t = 0; t < 9; t++) {
                    final int k = t;
                    later(t, () -> {
                        for (int j = 0; j < 3; j++)
                            spawn(ParticleTypes.ELECTRIC_SPARK, x + RNG.nextGaussian() * 0.15, fy + k * 0.5, z + RNG.nextGaussian() * 0.15, 0, 0, 0);
                    });
                }
            }
            case BURST -> {
                gRing(x, fy, z, 0, 700, 0.3f, 4.0f, 0.12f, 0xE8E8F0);
                gBRing(x, y, z, 0, 600, 0.2f, 2.4f, 0.1f, 0xFFFFFF);
                sphere(ParticleTypes.POOF, x, y, z, 25, 0.25);
                spawn(ParticleTypes.EXPLOSION, x, y, z, 0, 0, 0);
            }
            case TOTEM -> {
                gRune(x, fy, z, 0, 1300, 2.3f, 0.05f, 0xFFD24A);
                gHelix(x, fy, z, 0, 1000, 1.0f, 5.0f, 0.06f, 0xFFE070);
                gRing(x, fy, z, 0, 800, 0.3f, 4.5f, 0.1f, 0xFFD24A);
                sphere(ParticleTypes.TOTEM_OF_UNDYING, x, y, z, 45, 0.6);
            }
            case SOULS -> {
                gHelix(x, fy, z, 0, 1200, 0.9f, 5.5f, 0.06f, 0x7FE8FF);
                gPillar(x, fy, z, 0, 900, 12f, 0.25f, 0x7FE8FF);
                gRing(x, fy, z, 0, 900, 0.3f, 3.5f, 0.09f, 0x7FE8FF);
                sphere(ParticleTypes.SOUL, x, y, z, 20, 0.1);
                sphere(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 20, 0.12);
            }
            case FLAME -> {
                gRing(x, fy, z, 0, 800, 0.3f, 4.5f, 0.13f, 0xFF8A2A);
                gRing(x, fy, z, 140, 700, 0.2f, 3.0f, 0.09f, 0xFFD060);
                gPillar(x, fy, z, 0, 600, 8f, 0.5f, 0xFF8A2A);
                gRays(x, y, z, 0, 600, 3.0f, 0.07f, 0xFFB050, 16);
                sphere(ParticleTypes.FLAME, x, y, z, 40, 0.2);
                sphere(ParticleTypes.SMOKE, x, y, z, 15, 0.1);
            }
            case FIREWORK -> {
                gRays(x, y, z, 0, 700, 4.0f, 0.07f, 0xFF5C5C, 14);
                gRays(x, y, z, 60, 700, 3.4f, 0.07f, 0xFFE070, 14);
                gRays(x, y, z, 120, 700, 3.0f, 0.07f, 0x7CC8FF, 14);
                gBRing(x, y, z, 0, 700, 0.2f, 3.0f, 0.09f, 0xFFFFFF);
                sphere(ParticleTypes.FIREWORK, x, y, z, 50, 0.4);
            }
            case HEARTS -> {
                gBRing(x, y, z, 0, 800, 0.2f, 2.4f, 0.1f, 0xFF5CA8);
                gRing(x, fy, z, 0, 800, 0.3f, 3.5f, 0.1f, 0xFF5CA8);
                sphere(ParticleTypes.HEART, x, y, z, 12, 0.15);
            }
            case BOLT -> {
                for (int i = 0; i < 4; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2, rr = RNG.nextDouble() * 1.2;
                    FxBolt.add(x + Math.cos(a) * rr, fy, z + Math.sin(a) * rr, 14, i * 90, 300, 0.1f);
                }
                gRing(x, fy, z, 0, 700, 0.3f, 3.5f, 0.09f, 0x7CC8FF);
                for (int i = 0; i < 12; i++) {
                    final int k = i;
                    later(k / 2, () -> {
                        for (int j = 0; j < 4; j++)
                            spawn(ParticleTypes.ELECTRIC_SPARK, x + RNG.nextGaussian() * 0.1, y + k * 0.5, z + RNG.nextGaussian() * 0.1, 0, 0, 0);
                    });
                }
            }
            case COLOR -> {
                gRing(x, fy, z, 0, 800, 0.3f, 5.0f, 0.12f, c);
                gRays(x, y, z, 0, 650, 3.5f, 0.07f, c, 18);
                gBRing(x, y, z, 0, 650, 0.2f, 2.6f, 0.09f, c);
                sphere(dust(), x, y, z, 70, 0.35);
            }
        }
    }
}
