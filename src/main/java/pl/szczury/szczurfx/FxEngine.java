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
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Vec3d;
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
        // zadania opóźnione
        if (!INCOMING.isEmpty()) { TASKS.addAll(INCOMING); INCOMING.clear(); }
        for (Iterator<Task> it = TASKS.iterator(); it.hasNext(); ) {
            Task t = it.next();
            if (t.delay-- <= 0) { t.run.run(); it.remove(); }
        }

        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) { pending = null; return; }

        // skok
        boolean ground = p.isOnGround();
        if (wasOnGround && !ground && p.getVelocity().y > 0.2
                && !p.isTouchingWater() && !p.isClimbing() && !p.getAbilities().flying) {
            onJump(p);
        }
        wasOnGround = ground;

        // zabicie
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
        play(FxConfig.I.critSound);
    }

    private static void onKill(LivingEntity target) {
        killEffect(target.getX(), target.getY() + target.getHeight() * 0.5, target.getZ());
        play(FxConfig.I.killSound);
    }

    /** Przycisk "Test" w menu. */
    public static void test() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        ClientPlayerEntity p = mc.player;
        jumpEffect(p.getX(), p.getY(), p.getZ());
        Vec3d f = p.getRotationVec(1f).multiply(2.5, 0, 2.5);
        double x = p.getX() + f.x, y = p.getY() + 1.0, z = p.getZ() + f.z;
        later(10, () -> { critEffect(x, y, z); play(FxConfig.I.critSound); });
        later(30, () -> { killEffect(x, y, z); play(FxConfig.I.killSound); });
    }

    // ---------------------------------------------------------------- dźwięk

    private static void play(Snd s) {
        if (s == null || s.event == null) return;
        MinecraftClient.getInstance().getSoundManager()
                .play(PositionedSoundInstance.master(s.event, s.pitch, s.volume));
    }

    // ---------------------------------------------------------------- cząsteczki

    private static ParticleEffect dust() {
        return new DustParticleEffect(FxConfig.I.color.rgb, 1.2f);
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

    // ---------------------------------------------------------------- efekty

    private static void jumpEffect(double x, double y, double z) {
        switch (FxConfig.I.jump) {
            case NONE -> {}
            case RING -> {
                for (int t = 0; t < 7; t++) {
                    final double r = 0.35 + 0.3 * t;
                    later(t, () -> ring(dust(), x, y + 0.05, z, r, 22, 0, 0));
                }
            }
            case SPIRAL -> {
                for (int i = 0; i < 28; i++) {
                    final int k = i;
                    later(k / 2, () -> {
                        double a = k * 0.6;
                        spawn(dust(), x + Math.cos(a) * 0.7, y + k * 0.07, z + Math.sin(a) * 0.7, 0, 0, 0);
                        spawn(dust(), x - Math.cos(a) * 0.7, y + k * 0.07, z - Math.sin(a) * 0.7, 0, 0, 0);
                    });
                }
            }
            case FLAME -> ring(ParticleTypes.FLAME, x, y + 0.1, z, 0.4, 24, 0.12, 0.02);
            case HEARTS -> {
                for (int i = 0; i < 6; i++) {
                    double a = Math.PI * 2 * i / 6;
                    spawn(ParticleTypes.HEART, x + Math.cos(a) * 0.5, y + 0.2, z + Math.sin(a) * 0.5, 0, 0.05, 0);
                }
            }
            case NOTES -> {
                for (int i = 0; i < 6; i++) {
                    double a = Math.PI * 2 * i / 6;
                    spawn(ParticleTypes.NOTE, x + Math.cos(a) * 0.5, y + 0.3, z + Math.sin(a) * 0.5, RNG.nextDouble(), 0, 0);
                }
            }
            case CLOUD -> ring(ParticleTypes.CLOUD, x, y + 0.1, z, 0.3, 20, 0.1, 0.0);
        }
    }

    private static void critEffect(double x, double y, double z) {
        switch (FxConfig.I.crit) {
            case NONE -> {}
            case STARS -> sphere(ParticleTypes.ENCHANTED_HIT, x, y, z, 30, 0.5);
            case FLAME -> sphere(ParticleTypes.FLAME, x, y, z, 25, 0.15);
            case SPARKS -> sphere(ParticleTypes.ELECTRIC_SPARK, x, y, z, 30, 0.5);
            case HEARTS -> sphere(ParticleTypes.HEART, x, y, z, 8, 0.1);
            case NOTES -> { for (int i = 0; i < 8; i++) spawn(ParticleTypes.NOTE, x + RNG.nextGaussian() * 0.3, y + RNG.nextDouble() * 0.5, z + RNG.nextGaussian() * 0.3, RNG.nextDouble(), 0, 0); }
            case BURST -> sphere(dust(), x, y, z, 40, 0.25);
        }
    }

    private static void killEffect(double x, double y, double z) {
        switch (FxConfig.I.kill) {
            case NONE -> {}
            case BURST -> { sphere(ParticleTypes.POOF, x, y, z, 25, 0.25); spawn(ParticleTypes.EXPLOSION, x, y, z, 0, 0, 0); }
            case TOTEM -> sphere(ParticleTypes.TOTEM_OF_UNDYING, x, y, z, 45, 0.6);
            case SOULS -> {
                sphere(ParticleTypes.SOUL, x, y, z, 20, 0.1);
                sphere(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 20, 0.12);
            }
            case FLAME -> { sphere(ParticleTypes.FLAME, x, y, z, 40, 0.2); sphere(ParticleTypes.SMOKE, x, y, z, 15, 0.1); }
            case FIREWORK -> sphere(ParticleTypes.FIREWORK, x, y, z, 50, 0.4);
            case HEARTS -> sphere(ParticleTypes.HEART, x, y, z, 12, 0.15);
            case BOLT -> {
                for (int i = 0; i < 12; i++) {
                    final int k = i;
                    later(k / 2, () -> {
                        for (int j = 0; j < 4; j++)
                            spawn(ParticleTypes.ELECTRIC_SPARK, x + RNG.nextGaussian() * 0.1, y + k * 0.5, z + RNG.nextGaussian() * 0.1, 0, 0, 0);
                    });
                }
                ring(dust(), x, y - 0.5, z, 0.8, 24, 0.0, 0.0);
            }
            case COLOR -> sphere(dust(), x, y, z, 70, 0.35);
        }
    }
}
