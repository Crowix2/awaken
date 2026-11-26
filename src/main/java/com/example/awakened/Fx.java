package com.example.awakened;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Consumer;

/** Shared visual + gameplay helpers for all powers. */
public final class Fx {
    private Fx() {}

    // ------------------------------------------------------------ particles
    public static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(new Vector3f(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f), size);
    }

    public static void puff(ServerLevel l, ParticleOptions po, Vec3 v, int n, double spread, double speed) {
        l.sendParticles(po, v.x, v.y, v.z, n, spread, spread, spread, speed);
    }

    public static void ring(ServerLevel l, ParticleOptions po, Vec3 c, double r, int n) {
        for (int k = 0; k < n; k++) {
            double a = k * Math.PI * 2 / n;
            l.sendParticles(po, c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    public static void sphere(ServerLevel l, ParticleOptions po, Vec3 c, double r, int n) {
        double ga = Math.PI * (3 - Math.sqrt(5));
        for (int k = 0; k < n; k++) {
            double y = 1 - 2.0 * (k + 0.5) / n;
            double rad = Math.sqrt(Math.max(0, 1 - y * y));
            double th = ga * k;
            l.sendParticles(po, c.x + Math.cos(th) * rad * r, c.y + y * r, c.z + Math.sin(th) * rad * r, 1, 0, 0, 0, 0);
        }
    }

    public static void helix(ServerLevel l, ParticleOptions po, Vec3 base, double r, double h, double turns, int n) {
        for (int k = 0; k < n; k++) {
            double f = k / (double) n;
            double a = f * turns * Math.PI * 2;
            l.sendParticles(po, base.x + Math.cos(a) * r, base.y + f * h, base.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    public static void line(ServerLevel l, ParticleOptions po, Vec3 a, Vec3 b, double step) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < 1.0E-4) return;
        Vec3 n = d.scale(1 / len);
        for (double s = 0; s <= len; s += step) {
            Vec3 q = a.add(n.scale(s));
            l.sendParticles(po, q.x, q.y, q.z, 1, 0, 0, 0, 0);
        }
    }

    /** Horizontal crescent in front of 'fwd'. */
    public static void arc(ServerLevel l, ParticleOptions po, Vec3 c, Vec3 fwd, double r, double half, int n) {
        double base = Math.atan2(fwd.z, fwd.x);
        for (int k = 0; k < n; k++) {
            double a = base - half + 2 * half * k / Math.max(1, n - 1);
            l.sendParticles(po, c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    public static void shake(ServerLevel l, Vec3 c, float strength, int ticks) {
        Net.CH.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(c.x, c.y, c.z, 48, l.dimension())),
                new Net.ShakePacket(strength, ticks));
    }

    public static void sound(ServerLevel l, Vec3 pos, SoundEvent ev, float vol, float pitch) {
        l.playSound(null, pos.x, pos.y, pos.z, ev, SoundSource.PLAYERS, vol, pitch);
    }

    public static void bolt(ServerLevel l, Vec3 pos) {
        LightningBolt b = EntityType.LIGHTNING_BOLT.create(l);
        if (b == null) return;
        b.moveTo(pos.x, pos.y, pos.z);
        b.setVisualOnly(true);
        l.addFreshEntity(b);
    }

    // ------------------------------------------------------------ gameplay
    public static float dmg(ServerPlayer p, float base) {
        return base * (1f + 0.2f * (PowerData.getLevel(p) - 1)) * PowerData.awakenMult(p);
    }

    public static List<LivingEntity> near(ServerLevel l, ServerPlayer p, Vec3 c, double r) {
        return l.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r),
                e -> e != p && e.isAlive() && !e.isSpectator() && e.distanceToSqr(c) <= r * r
                        && !(e instanceof TamableAnimal t && t.isOwnedBy(p)));
    }

    public static void hit(ServerPlayer p, LivingEntity e, float dmg) {
        e.invulnerableTime = 0;
        if (e.hurt(p.damageSources().playerAttack(p), dmg)) {
            p.serverLevel().sendParticles(ParticleTypes.CRIT, e.getX(), e.getY(0.5), e.getZ(), 8, 0.3, 0.3, 0.3, 0.3);
            PowerData.addAwaken(p, 0.8f);
        }
    }

    public static void knock(LivingEntity e, Vec3 from, double s) {
        Vec3 d = e.position().subtract(from);
        d = new Vec3(d.x, 0, d.z);
        d = d.lengthSqr() < 1.0E-4 ? Vec3.ZERO : d.normalize();
        e.setDeltaMovement(e.getDeltaMovement().add(d.x * s, 0.45, d.z * s));
        e.hurtMarked = true;
    }

    /** Explosion with colored shockwave. Returns the entities that were hit. */
    public static List<LivingEntity> blast(ServerPlayer p, Vec3 pos, double r, float dmg, ParticleOptions main, int rgb) {
        ServerLevel l = p.serverLevel();
        if (PowerData.isAwakened(p)) r *= 1.25;
        puff(l, ParticleTypes.EXPLOSION, pos, 1, 0, 0);
        puff(l, main, pos, (int) (r * 12), r * 0.5, 0.15);
        sphere(l, dust(rgb, 1.6f), pos, r, (int) (r * 18));
        ring(l, dust(rgb, 1.3f), pos.add(0, 0.1, 0), r, (int) (r * 10));
        sound(l, pos, SoundEvents.GENERIC_EXPLODE, 0.9f, 1.2f);
        List<LivingEntity> hits = near(l, p, pos, r);
        for (LivingEntity e : hits) { hit(p, e, dmg); knock(e, pos, 0.8); }
        return hits;
    }

    public static Vec3 aim(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), end = eye.add(look.scale(range));
        BlockHitResult bh = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 best = bh.getType() == HitResult.Type.MISS ? end : bh.getLocation();
        double bd = eye.distanceTo(best);
        EntityHitResult eh = ProjectileUtil.getEntityHitResult(p, eye, best,
                p.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0),
                e -> !e.isSpectator() && e.isPickable(), bd * bd);
        if (eh != null) best = eh.getLocation();
        return best;
    }

    /** Living entity under the crosshair, or the nearest one roughly in front. */
    public static LivingEntity aimEntity(ServerPlayer p, double range) {
        ServerLevel l = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), end = eye.add(look.scale(range));
        EntityHitResult eh = ProjectileUtil.getEntityHitResult(p, eye, end,
                p.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0),
                e -> e instanceof LivingEntity && !e.isSpectator() && e.isPickable(), range * range);
        if (eh != null && eh.getEntity() instanceof LivingEntity le && le.isAlive()) return le;
        LivingEntity best = null;
        double bd = 1e9;
        for (LivingEntity e : near(l, p, eye, range)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double d = to.length();
            if (d > 0.1 && to.scale(1 / d).dot(look) > 0.93 && d < bd) { best = e; bd = d; }
        }
        return best;
    }

    /** Horizontal teleport in look direction, stopping at walls. Returns the destination (feet). */
    public static Vec3 blink(ServerPlayer p, double dist) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 dir = new Vec3(look.x, 0, look.z);
        dir = dir.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : dir.normalize();
        Vec3 start = p.position();
        Vec3 from = start.add(0, 1, 0);
        Vec3 end = from.add(dir.scale(dist));
        BlockHitResult bh = l.clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 dest = bh.getType() == HitResult.Type.MISS ? end : bh.getLocation().subtract(dir.scale(0.7));
        p.teleportTo(dest.x, start.y, dest.z);
        p.fallDistance = 0;
        return new Vec3(dest.x, start.y, dest.z);
    }

    public static double groundY(ServerLevel l, double x, double y, double z) {
        BlockPos bp = BlockPos.containing(x, y + 1, z);
        for (int k = 0; k < 8 && l.getBlockState(bp.below()).isAir(); k++) bp = bp.below();
        return bp.getY();
    }

    /** Flies a point forward, calling trail every tick. onEntity returns true to stop. onEnd fires once at the end point. */
    public static void projectile(ServerPlayer p, Vec3 start, Vec3 dir, double speed, int maxTicks, double radius,
                                  Consumer<Vec3> trail, BiFunction<Vec3, LivingEntity, Boolean> onEntity, Consumer<Vec3> onEnd) {
        ServerLevel l = p.serverLevel();
        Vec3 d = dir.normalize().scale(speed);
        Vec3[] pos = {start};
        boolean[] done = {false};
        Set<LivingEntity> seen = new HashSet<>();
        Scheduler.repeat(maxTicks, t -> {
            if (done[0]) return;
            Vec3 next = pos[0].add(d);
            BlockHitResult bh = l.clip(new ClipContext(pos[0], next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            boolean blocked = bh.getType() != HitResult.Type.MISS;
            if (blocked) next = bh.getLocation();
            pos[0] = next;
            trail.accept(next);
            for (LivingEntity e : near(l, p, next, radius)) {
                if (seen.add(e) && onEntity.apply(next, e)) done[0] = true;
            }
            if (blocked || t == maxTicks - 1) done[0] = true;
            if (done[0]) onEnd.accept(next);
        });
    }

    /** Runs r once when the player touches the ground (checked after a 6 tick grace period). */
    public static void onLand(ServerPlayer p, int maxTicks, Runnable r) {
        boolean[] d = {false};
        Scheduler.repeat(maxTicks, t -> {
            if (d[0] || t < 6) return;
            if (!p.isAlive()) { d[0] = true; return; }
            if (p.onGround()) { d[0] = true; r.run(); }
        });
    }
}
