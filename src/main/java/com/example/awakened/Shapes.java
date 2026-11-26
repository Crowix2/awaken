package com.example.awakened;

import com.example.awakened.Elems.Elem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.example.awakened.Fx.*;

/** Reusable move templates. Each takes an Elem so the same shape looks and behaves differently per power. */
public final class Shapes {
    private Shapes() {}

    // ------------------------------------------------------------ helpers
    static Vec3 here(ServerPlayer p) { return p.position(); }

    static Vec3 flat(Vec3 v) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return f.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : f.normalize();
    }

    static Vec3 front(ServerPlayer p, double dist) {
        Vec3 t = p.position().add(flat(p.getLookAngle()).scale(dist));
        return new Vec3(t.x, groundY(p.serverLevel(), t.x, p.getY(), t.z), t.z);
    }

    static void vis(ServerPlayer p, Elem E, Vec3 pos, int n, double s) {
        ServerLevel l = p.serverLevel();
        boolean aw = PowerData.isAwakened(p);
        int k = aw ? (int) (n * 1.6) : n;
        puff(l, E.main(), pos, k, s, 0.04);
        puff(l, E.accent(), pos, Math.max(1, k / 3), s, 0.02);
        puff(l, dust(E.rgb(), aw ? 2.0f : 1.5f), pos, Math.max(1, k / 2), s, 0);
        if (aw) puff(l, ParticleTypes.END_ROD, pos, Math.max(1, k / 6), s, 0.05);
    }

    static void strike(ServerPlayer p, Elem E, LivingEntity e, float d) {
        hit(p, e, dmg(p, d));
        E.fx().accept(e);
    }

    static void slash(ServerPlayer p, Elem E, Vec3 c, Vec3 dir, double r) {
        ServerLevel l = p.serverLevel();
        arc(l, dust(E.rgb(), 2f), c, dir, r, 1.1, (int) (r * 10));
        arc(l, E.main(), c, dir, r, 1.1, (int) (r * 5));
        puff(l, ParticleTypes.SWEEP_ATTACK, c.add(dir.scale(r * 0.8)), 2, 0.5, 0);
    }

    // ------------------------------------------------------------ ranged
    static void cone(ServerPlayer p, Elem E, double range, float d) {
        ServerLevel l = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        sound(l, p.position(), E.snd(), 1.3f, 0.8f);
        for (int i = 1; i <= range; i++) vis(p, E, eye.add(look.scale(i)).add(0, -0.3, 0), 6 + i, 0.15 + i * 0.09);
        shake(l, p.position(), 0.2f, 5);
        for (LivingEntity e : near(l, p, eye, range + 1)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() <= range && to.normalize().dot(look) > 0.8) strike(p, E, e, d);
        }
    }

    static void beam(ServerPlayer p, Elem E, double max, double width, float d) {
        ServerLevel l = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        BlockHitResult bh = l.clip(new ClipContext(eye, eye.add(look.scale(max)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        double len = bh.getType() == HitResult.Type.MISS ? max : eye.distanceTo(bh.getLocation());
        sound(l, p.position(), E.snd(), 1.4f, 0.6f);
        shake(l, p.position(), 0.35f, 8);
        Set<LivingEntity> done = new HashSet<>();
        for (double s = 1; s <= len; s += 0.7) {
            Vec3 pt = eye.add(look.scale(s)).add(0, -0.2, 0);
            vis(p, E, pt, 3, width * 0.2);
            puff(l, dust(E.rgb(), (float) (width * 1.6)), pt, 2, width * 0.15, 0);
            for (LivingEntity e : near(l, p, pt, width + 0.5)) if (done.add(e)) strike(p, E, e, d);
        }
        vis(p, E, eye.add(look.scale(len)), 30, 0.6);
    }

    static void fan(ServerPlayer p, Elem E, int n, double deg, double speed, float d) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 eye = p.getEyePosition().add(look.scale(0.8));
        sound(l, p.position(), E.snd(), 1.3f, 1.3f);
        double step = n > 1 ? deg / (n - 1) : 0;
        for (int i = 0; i < n; i++) {
            Vec3 dir = look.yRot((float) Math.toRadians(-deg / 2 + i * step));
            projectile(p, eye, dir, speed, 22, 1.1,
                    pos -> vis(p, E, pos, 3, 0.1),
                    (pos, e) -> { strike(p, E, e, d); return true; },
                    pos -> vis(p, E, pos, 14, 0.4));
        }
    }

    static void orb(ServerPlayer p, Elem E, float d, double r, int linger) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        sound(l, p.position(), E.snd(), 1.5f, 0.5f);
        projectile(p, p.getEyePosition().add(look), look, 1.3, 40, 1.3,
                pos -> { vis(p, E, pos, 8, 0.25); puff(l, ParticleTypes.SMOKE, pos, 2, 0.2, 0.02); },
                (pos, e) -> true,
                pos -> {
                    for (LivingEntity e : blast(p, pos, r, dmg(p, d), E.main(), E.rgb())) E.fx().accept(e);
                    shake(l, pos, 0.6f, 10);
                    if (linger > 0) zoneAt(p, E, pos, r * 0.7, linger, d * 0.15f);
                });
    }

    static void seekers(ServerPlayer p, Elem E, int count, float d) {
        ServerLevel l = p.serverLevel();
        List<LivingEntity> ts = new ArrayList<>(near(l, p, p.position(), 24));
        ts.sort(Comparator.comparingDouble(x -> x.distanceToSqr(p)));
        if (ts.isEmpty()) { fan(p, E, count, 40, 1.6, d); return; }
        sound(l, p.position(), E.snd(), 1.3f, 1.5f);
        for (int i = 0; i < count; i++) {
            LivingEntity tg = ts.get(i % ts.size());
            Vec3[] pos = {p.getEyePosition()};
            Vec3[] vel = {new Vec3((p.getRandom().nextDouble() - 0.5) * 1.2, 0.7, (p.getRandom().nextDouble() - 0.5) * 1.2)};
            boolean[] done = {false};
            Scheduler.repeat(45, t -> {
                if (done[0]) return;
                if (!tg.isAlive()) { done[0] = true; return; }
                Vec3 to = tg.getBoundingBox().getCenter().subtract(pos[0]);
                if (to.length() < 1.3) {
                    done[0] = true;
                    strike(p, E, tg, d);
                    vis(p, E, pos[0], 25, 0.5);
                    puff(l, ParticleTypes.FLASH, pos[0], 1, 0, 0);
                    sound(l, pos[0], SoundEvents.GENERIC_EXPLODE, 0.4f, 1.5f);
                    return;
                }
                Vec3 nv = vel[0].scale(0.82).add(to.normalize().scale(t < 8 ? 0.1 : 0.7));
                double sp = nv.length();
                if (sp > 1.7) nv = nv.scale(1.7 / sp);
                vel[0] = nv;
                pos[0] = pos[0].add(nv);
                vis(p, E, pos[0], 4, 0.08);
            });
        }
    }

    static void mark(ServerPlayer p, Elem E, float d) {
        ServerLevel l = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        List<LivingEntity> all = new ArrayList<>();
        for (LivingEntity e : near(l, p, eye, 26)) {
            if (e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) > 0.75) all.add(e);
        }
        all.sort(Comparator.comparingDouble(x -> x.distanceToSqr(p)));
        List<LivingEntity> marked = new ArrayList<>(all.subList(0, Math.min(all.size(), 6)));
        if (marked.isEmpty()) { cone(p, E, 12, d * 0.6f); return; }
        for (LivingEntity e : marked) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0));
        sound(l, p.position(), SoundEvents.WITHER_SHOOT, 1.2f, 1.4f);
        Scheduler.repeat(34, t -> {
            for (LivingEntity e : marked) {
                if (!e.isAlive()) continue;
                if (t % 3 == 0) {
                    ring(l, dust(E.rgb(), 1.5f), e.position().add(0, 2.3, 0), 0.6, 10);
                    helix(l, E.main(), e.position(), 0.7, 2.5, 2, 12);
                }
                if (t == 30) {
                    for (LivingEntity v : blast(p, e.position().add(0, 1, 0), 3.5, dmg(p, d), E.main(), E.rgb())) E.fx().accept(v);
                    shake(l, e.position(), 0.4f, 6);
                }
            }
        });
    }

    // ------------------------------------------------------------ area
    static void zoneAt(ServerPlayer p, Elem E, Vec3 c, double r, int ticks, float tickD) {
        ServerLevel l = p.serverLevel();
        sound(l, c, E.snd(), 1.0f, 0.7f);
        Scheduler.repeat(ticks, t -> {
            ring(l, dust(E.rgb(), 1.5f), c.add(0, 0.15, 0), r * (0.75 + 0.25 * Math.sin(t * 0.3)), (int) (r * 8));
            puff(l, E.main(), c.add(0, 0.4, 0), 3, r * 0.5, 0.03);
            if (t % 10 == 0) for (LivingEntity e : near(l, p, c, r)) strike(p, E, e, tickD);
        });
    }

    /** Like zoneAt but follows the player. */
    static void zone(ServerPlayer p, Elem E, double r, int ticks, float tickD) {
        ServerLevel l = p.serverLevel();
        sound(l, p.position(), SoundEvents.BEACON_ACTIVATE, 1.3f, 1.4f);
        Scheduler.repeat(ticks, t -> {
            if (!p.isAlive()) return;
            Vec3 c = p.position().add(0, 1, 0);
            if (t % 3 == 0) sphere(l, dust(E.rgb(), 1.2f), c, r, 80);
            puff(l, E.main(), c, 6, r * 0.5, 0.05);
            if (t % 10 == 0) for (LivingEntity e : near(l, p, c, r)) strike(p, E, e, tickD);
        });
    }

    static void nova(ServerPlayer p, Elem E, double r, float d) {
        ServerLevel l = p.serverLevel();
        Vec3 c = p.position().add(0, 0.2, 0);
        sound(l, c, SoundEvents.GENERIC_EXPLODE, 1.4f, 0.7f);
        sound(l, c, E.snd(), 1.4f, 0.6f);
        puff(l, ParticleTypes.FLASH, c.add(0, 1, 0), 1, 0, 0);
        shake(l, c, 0.7f, 12);
        int steps = Math.max(6, (int) Math.ceil(r));
        double per = r / steps;
        Set<LivingEntity> done = new HashSet<>();
        Scheduler.repeat(steps, t -> {
            double rr = per * (t + 1);
            int n = (int) (rr * 14);
            ring(l, dust(E.rgb(), 1.8f), c, rr, n);
            ring(l, E.main(), c.add(0, 0.3, 0), rr, n / 2);
            ring(l, E.accent(), c.add(0, 0.6, 0), rr, n / 3);
            for (LivingEntity e : near(l, p, c, rr + 1)) if (done.add(e)) { strike(p, E, e, d); knock(e, c, 1.4); }
        });
    }

    static void repulse(ServerPlayer p, Elem E, double r, float d) {
        ServerLevel l = p.serverLevel();
        Vec3 c = p.position().add(0, 1, 0);
        sound(l, c, SoundEvents.WARDEN_SONIC_BOOM, 1.2f, 1.2f);
        shake(l, c, 0.6f, 10);
        Scheduler.repeat(8, t -> {
            double rr = r * (t + 1) / 8.0;
            sphere(l, dust(E.rgb(), 1.5f), c, rr, (int) (rr * 24));
            sphere(l, E.main(), c, rr, (int) (rr * 8));
            if (t == 2) for (LivingEntity e : near(l, p, c, r)) { strike(p, E, e, d); knock(e, c, 1.8); }
        });
    }

    static void pillar(ServerPlayer p, Elem E, Vec3 at, double r, float d, int pulses) {
        ServerLevel l = p.serverLevel();
        Scheduler.repeat(pulses * 10, k -> {
            if (k % 10 != 0) return;
            sound(l, at, E.snd(), 1f, 0.8f);
            for (double y = 0; y <= 11; y += 0.5) vis(p, E, at.add(0, y, 0), 3, r * 0.2);
            ring(l, dust(E.rgb(), 1.6f), at.add(0, 0.2, 0), r, (int) (r * 10));
            shake(l, at, 0.5f, 8);
            for (LivingEntity e : near(l, p, at, r + 0.4)) {
                strike(p, E, e, d);
                e.setDeltaMovement(e.getDeltaMovement().add(0, 1.0, 0));
                e.hurtMarked = true;
            }
        });
    }

    static void vortex(ServerPlayer p, Elem E, Vec3 at, double r, int ticks, double pull, float d) {
        ServerLevel l = p.serverLevel();
        sound(l, at, SoundEvents.BEACON_ACTIVATE, 1.3f, 0.6f);
        Scheduler.repeat(ticks, t -> {
            for (int j = 1; j <= 8; j++) {
                double rr = r * j / 8.0, a = t * 0.35 + j * 0.8;
                for (int arm = 0; arm < 3; arm++) {
                    double aa = a + arm * Math.PI * 2 / 3;
                    double x = at.x + Math.cos(aa) * rr, z = at.z + Math.sin(aa) * rr;
                    l.sendParticles(E.main(), x, at.y + 0.5, z, 1, 0, 0.2, 0, 0);
                    if (j % 2 == 0) l.sendParticles(dust(E.rgb(), 1.4f), x, at.y + 0.5, z, 1, 0, 0.1, 0, 0);
                }
            }
            for (LivingEntity e : near(l, p, at, r)) {
                Vec3 to = at.subtract(e.position());
                double dd = Math.max(to.length(), 0.5);
                e.setDeltaMovement(e.getDeltaMovement().scale(0.6).add(to.normalize().scale(Math.min(pull, dd))));
                e.hurtMarked = true;
                if (t % 10 == 0) strike(p, E, e, d);
            }
        });
    }

    static void meteors(ServerPlayer p, Elem E, Vec3 at, int count, double r, float d) {
        ServerLevel l = p.serverLevel();
        sound(l, at, SoundEvents.ELDER_GUARDIAN_CURSE, 1.0f, 1.3f);
        Scheduler.repeat(count * 3 + 2, t -> {
            if (t % 3 != 0 || t / 3 >= count) return;
            double x = at.x + (p.getRandom().nextDouble() - 0.5) * 9, z = at.z + (p.getRandom().nextDouble() - 0.5) * 9;
            Vec3 tgt = new Vec3(x, groundY(l, x, at.y + 3, z), z);
            Vec3 start = tgt.add(6, 30, 6);
            projectile(p, start, tgt.subtract(start), 2.6, 30, 1.2,
                    q -> vis(p, E, q, 8, 0.3),
                    (q, e) -> true,
                    q -> {
                        for (LivingEntity e : blast(p, q, r, dmg(p, d), E.main(), E.rgb())) E.fx().accept(e);
                        shake(l, q, 0.3f, 6);
                    });
        });
    }

    static void trap(ServerPlayer p, Elem E, Vec3 at, double r, float d) {
        ServerLevel l = p.serverLevel();
        boolean[] done = {false};
        sound(l, at, E.snd(), 0.8f, 1.6f);
        Scheduler.repeat(160, t -> {
            if (done[0]) return;
            if (t % 5 == 0) {
                ring(l, dust(E.rgb(), 1.3f), at.add(0, 0.15, 0), r * 0.9, 16);
                puff(l, E.main(), at.add(0, 0.3, 0), 2, r * 0.4, 0.01);
            }
            if (t >= 15 && (t == 159 || !near(l, p, at, r).isEmpty())) {
                done[0] = true;
                for (LivingEntity e : blast(p, at.add(0, 0.5, 0), r + 1.5, dmg(p, d), E.main(), E.rgb())) E.fx().accept(e);
                puff(l, ParticleTypes.FLASH, at.add(0, 1, 0), 1, 0, 0);
                shake(l, at, 0.5f, 8);
            }
        });
    }

    static void trail(ServerPlayer p, Elem E, int ticks, float d) {
        ServerLevel l = p.serverLevel();
        List<Vec3> pods = new ArrayList<>();
        List<Integer> expiry = new ArrayList<>();
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 1, true, false));
        sound(l, p.position(), E.snd(), 1.2f, 0.9f);
        Scheduler.repeat(ticks + 40, t -> {
            if (t < ticks && t % 2 == 0 && p.isAlive()) { pods.add(p.position()); expiry.add(t + 40); }
            for (int i = 0; i < pods.size(); i++) {
                if (expiry.get(i) <= t) continue;
                Vec3 c = pods.get(i);
                ring(l, dust(E.rgb(), 1.2f), c.add(0, 0.15, 0), 1.3, 10);
                puff(l, E.main(), c.add(0, 0.3, 0), 2, 0.4, 0.02);
                if (t % 10 == 0) for (LivingEntity e : near(l, p, c, 1.8)) strike(p, E, e, d);
            }
        });
    }

    static void whirl(ServerPlayer p, Elem E, double r, int ticks, float d) {
        ServerLevel l = p.serverLevel();
        sound(l, p.position(), E.snd(), 1.3f, 0.8f);
        Scheduler.repeat(ticks, t -> {
            if (!p.isAlive()) return;
            Vec3 b = p.position();
            p.fallDistance = 0;
            helix(l, E.main(), b, r * 0.6, 3, 3, 30);
            helix(l, dust(E.rgb(), 1.8f), b, r, 3, 2, 36);
            ring(l, dust(E.rgb(), 1.3f), b.add(0, 0.3, 0), r, 24);
            if (t % 4 == 0) for (LivingEntity e : near(l, p, b.add(0, 1, 0), r + 0.5)) { strike(p, E, e, d); knock(e, b, 0.7); }
        });
    }

    static void wave(ServerPlayer p, Elem E, double len, float d) {
        ServerLevel l = p.serverLevel();
        Vec3 dir = flat(p.getLookAngle());
        Vec3 origin = p.position();
        Set<LivingEntity> done = new HashSet<>();
        sound(l, origin, E.snd(), 1.3f, 0.6f);
        Scheduler.repeat((int) (len / 1.5), t -> {
            Vec3 pos = origin.add(dir.scale(2 + t * 1.5));
            Vec3 g = new Vec3(pos.x, groundY(l, pos.x, origin.y, pos.z), pos.z);
            ring(l, dust(E.rgb(), 1.7f), g.add(0, 0.2, 0), 1.6, 16);
            for (double y = 0; y < 2.4; y += 0.5) vis(p, E, g.add(0, y, 0), 3, 0.6);
            shake(l, g, 0.15f, 3);
            for (LivingEntity e : near(l, p, g.add(0, 1, 0), 2.2)) {
                if (done.add(e)) {
                    strike(p, E, e, d);
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 0.7, 0));
                    e.hurtMarked = true;
                }
            }
        });
    }

    static void sweep(ServerPlayer p, Elem E, double len, float d) {
        ServerLevel l = p.serverLevel();
        Vec3 base = flat(p.getLookAngle());
        Set<LivingEntity> done = new HashSet<>();
        sound(l, p.position(), SoundEvents.WARDEN_SONIC_BOOM, 1.2f, 1.4f);
        Scheduler.repeat(12, t -> {
            if (!p.isAlive()) return;
            Vec3 dir = base.yRot((float) Math.toRadians(-60 + t * 10));
            Vec3 o = p.position().add(0, 1.2, 0);
            for (double s = 1; s <= len; s += 0.8) {
                Vec3 pt = o.add(dir.scale(s));
                vis(p, E, pt, 3, 0.25);
                for (LivingEntity e : near(l, p, pt, 1.6)) if (done.add(e)) { strike(p, E, e, d); knock(e, o, 0.8); }
            }
            shake(l, o, 0.25f, 3);
        });
    }

    // ------------------------------------------------------------ movement
    static void dash(ServerPlayer p, Elem E, double speed, float d) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        p.setDeltaMovement(look.x * speed, look.y * speed * 0.6 + 0.15, look.z * speed);
        p.hurtMarked = true;
        p.fallDistance = 0;
        sound(l, p.position(), E.snd(), 1.4f, 0.7f);
        Set<LivingEntity> done = new HashSet<>();
        Scheduler.repeat(10, t -> {
            if (!p.isAlive()) return;
            Vec3 pos = p.position().add(0, 1, 0);
            vis(p, E, pos, 18, 0.4);
            ring(l, dust(E.rgb(), 1.4f), pos.subtract(0, 0.9, 0), 1.0 + t * 0.15, 14);
            p.fallDistance = 0;
            for (LivingEntity e : near(l, p, pos, 2.5)) if (done.add(e)) { strike(p, E, e, d); knock(e, pos, 1.0); }
        });
    }

    static void leap(ServerPlayer p, Elem E, float d, double r) {
        ServerLevel l = p.serverLevel();
        Vec3 f = flat(p.getLookAngle());
        ring(l, dust(E.rgb(), 1.6f), p.position().add(0, 0.2, 0), 2.5, 28);
        vis(p, E, p.position().add(0, 0.5, 0), 30, 1);
        p.setDeltaMovement(f.x * 1.3, 1.2, f.z * 1.3);
        p.hurtMarked = true;
        p.fallDistance = 0;
        sound(l, p.position(), E.snd(), 1.2f, 1.2f);
        Scheduler.repeat(60, t -> {
            if (!p.isAlive()) return;
            p.fallDistance = 0;
            vis(p, E, p.position().add(0, 0.5, 0), 8, 0.3);
        });
        onLand(p, 70, () -> {
            Vec3 c = p.position().add(0, 0.5, 0);
            for (LivingEntity e : blast(p, c, r, dmg(p, d), E.main(), E.rgb())) E.fx().accept(e);
            for (int k = 2; k <= r; k += 2) ring(l, dust(E.rgb(), 1.4f), c.subtract(0, 0.3, 0), k, k * 9);
            shake(l, c, 0.7f, 10);
        });
    }

    static void slam(ServerPlayer p, Elem E, float d, double r, int linger) {
        ServerLevel l = p.serverLevel();
        p.setDeltaMovement(0, -3.2, 0);
        p.hurtMarked = true;
        p.fallDistance = 0;
        sound(l, p.position(), E.snd(), 1.4f, 0.6f);
        Scheduler.repeat(50, t -> {
            if (!p.isAlive()) return;
            p.fallDistance = 0;
            Vec3 pos = p.position().add(0, 1, 0);
            vis(p, E, pos, 12, 0.4);
            line(p.serverLevel(), dust(E.rgb(), 2f), pos.add(0, 5, 0), pos, 0.5);
        });
        onLand(p, 60, () -> {
            Vec3 c = p.position().add(0, 0.5, 0);
            for (LivingEntity e : blast(p, c, r, dmg(p, d), E.main(), E.rgb())) E.fx().accept(e);
            for (int k = 2; k <= r; k += 2) ring(l, dust(E.rgb(), 1.5f), c.subtract(0, 0.3, 0), k, k * 9);
            puff(l, ParticleTypes.EXPLOSION_EMITTER, c, 1, 0, 0);
            shake(l, c, 1.0f, 14);
            if (linger > 0) zoneAt(p, E, c, r * 0.7, linger, d * 0.12f);
        });
    }

    static void ascend(ServerPlayer p, Elem E, double power, float d) {
        ServerLevel l = p.serverLevel();
        sound(l, p.position(), E.snd(), 1.5f, 0.5f);
        for (LivingEntity e : blast(p, p.position().add(0, 0.5, 0), 4.5, dmg(p, d), E.main(), E.rgb())) E.fx().accept(e);
        p.setDeltaMovement(p.getDeltaMovement().x * 0.5, power, p.getDeltaMovement().z * 0.5);
        p.hurtMarked = true;
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, true, false));
        Scheduler.repeat(22, t -> {
            if (!p.isAlive()) return;
            Vec3 b = p.position();
            helix(l, E.main(), b, 1.2, 3, 2, 26);
            helix(l, dust(E.rgb(), 1.6f), b, 1.6, 3, 2, 24);
            p.fallDistance = 0;
        });
    }

    static void blinkStrike(ServerPlayer p, Elem E, float d) {
        ServerLevel l = p.serverLevel();
        LivingEntity tg = aimEntity(p, 18);
        if (tg == null) { dash(p, E, 1.8, d); return; }
        Vec3 from = p.position().add(0, 1, 0);
        Vec3 dest = tg.position().subtract(flat(tg.getLookAngle()).scale(1.6));
        line(l, dust(E.rgb(), 1.6f), from, dest.add(0, 1, 0), 0.35);
        vis(p, E, from, 25, 0.4);
        float yaw = (float) (Mth.atan2(tg.getZ() - dest.z, tg.getX() - dest.x) * (180.0 / Math.PI)) - 90f;
        p.connection.teleport(dest.x, tg.getY(), dest.z, yaw, 0f);
        sound(l, tg.position(), SoundEvents.ENDERMAN_TELEPORT, 1.2f, 1.4f);
        Scheduler.repeat(10, k -> {
            if (k % 3 != 0 || !tg.isAlive()) return;
            Vec3 c = tg.getBoundingBox().getCenter();
            slash(p, E, c, flat(c.subtract(p.position())), 2.3);
            strike(p, E, tg, d * 0.4f);
        });
    }

    static void uppercut(ServerPlayer p, Elem E, float d) {
        ServerLevel l = p.serverLevel();
        Vec3 c = p.position().add(0, 1, 0).add(flat(p.getLookAngle()).scale(1.5));
        List<LivingEntity> ts = new ArrayList<>();
        sound(l, c, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.4f, 0.7f);
        for (LivingEntity e : near(l, p, c, 3.5)) {
            strike(p, E, e, d);
            e.setDeltaMovement(0, 1.3, 0);
            e.hurtMarked = true;
            ts.add(e);
            helix(l, E.main(), e.position(), 0.8, 3, 2, 20);
        }
        p.setDeltaMovement(p.getDeltaMovement().x, 0.7, p.getDeltaMovement().z);
        p.hurtMarked = true;
        shake(l, c, 0.5f, 8);
        Scheduler.repeat(14, t -> {
            if (t != 10) return;
            for (LivingEntity e : ts) {
                if (!e.isAlive()) continue;
                strike(p, E, e, d * 0.8f);
                e.setDeltaMovement(0, -2.5, 0);
                e.hurtMarked = true;
                vis(p, E, e.position().add(0, 1, 0), 20, 0.5);
            }
        });
    }

    // ------------------------------------------------------------ self buffs
    static void aura(ServerPlayer p, Elem E, int ticks, int speedAmp, int strAmp) {
        ServerLevel l = p.serverLevel();
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, speedAmp, true, false));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, ticks, strAmp, true, false));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 0, true, false));
        sound(l, p.position(), SoundEvents.BEACON_ACTIVATE, 1.4f, 1.2f);
        shake(l, p.position(), 0.4f, 8);
        Scheduler.repeat(ticks, t -> {
            if (!p.isAlive()) return;
            Vec3 b = p.position();
            helix(l, dust(E.rgb(), 1.5f), b, 0.9, 2.4, 2, 18);
            if (t % 4 == 0) vis(p, E, b.add(0, 1, 0), 6, 0.5);
        });
    }

    static void barrier(ServerPlayer p, Elem E, int ticks) {
        ServerLevel l = p.serverLevel();
        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, ticks, 3, true, false));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 1, true, false));
        sound(l, p.position(), SoundEvents.BEACON_POWER_SELECT, 1.4f, 1.3f);
        Scheduler.repeat(ticks, t -> {
            if (!p.isAlive()) return;
            Vec3 c = p.position().add(0, 1, 0);
            if (t % 4 == 0) sphere(l, dust(E.rgb(), 1.3f), c, 1.8, 50);
            if (t == ticks - 1) {
                sphere(l, E.main(), c, 2, 60);
                sound(l, c, SoundEvents.GLASS_BREAK, 1.2f, 1.0f);
            }
        });
    }
}
