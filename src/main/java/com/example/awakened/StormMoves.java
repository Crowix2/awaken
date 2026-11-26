package com.example.awakened;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.example.awakened.Fx.*;

public final class StormMoves {
    static final int BLUE = 0x55CCFF, YEL = 0xFFF27A, WHITE = 0xFFFFFF;

    static boolean cast(ServerPlayer p, int m) {
        switch (m) {
            case 0 -> lightningBolt(p);
            case 1 -> chainLightning(p);
            case 2 -> thunderStep(p);
            case 3 -> lightningRush(p);
            case 4 -> tempest(p);
            case 5 -> staticField(p);
            case 6 -> thunderGod(p);
            default -> skyfall(p);
        }
        return true;
    }

    static void lightningBolt(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 target = aim(p, 40);
        bolt(l, target);
        line(l, dust(WHITE, 1.5f), target.add(0, 25, 0), target, 0.5);
        puff(l, ParticleTypes.ELECTRIC_SPARK, target.add(0, 1, 0), 60, 1.2, 0.3);
        ring(l, dust(BLUE, 1.5f), target.add(0, 0.2, 0), 3.5, 30);
        shake(l, target, 0.5f, 8);
        for (LivingEntity e : near(l, p, target, 3.5)) { hit(p, e, dmg(p, 12)); e.setSecondsOnFire(3); }
    }

    static void chainLightning(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        LivingEntity first = aimEntity(p, 30);
        if (first == null) { lightningBolt(p); return; }
        LivingEntity[] cur = {first};
        Vec3[] from = {p.getEyePosition().add(p.getLookAngle())};
        Set<LivingEntity> seen = new HashSet<>();
        sound(l, p.position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6f, 2f);
        Scheduler.repeat(16, t -> {
            if (t % 2 != 0 || cur[0] == null) return;
            LivingEntity tg = cur[0];
            seen.add(tg);
            Vec3 to = tg.getBoundingBox().getCenter();
            line(l, ParticleTypes.ELECTRIC_SPARK, from[0], to, 0.3);
            line(l, dust(YEL, 1.3f), from[0], to, 0.5);
            puff(l, ParticleTypes.FLASH, to, 1, 0, 0);
            puff(l, ParticleTypes.ELECTRIC_SPARK, to, 25, 0.5, 0.2);
            sound(l, to, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.5f, 1.8f);
            hit(p, tg, dmg(p, Math.max(5f, 11f - t * 0.4f)));
            from[0] = to;
            LivingEntity next = null;
            double bd = 1e9;
            for (LivingEntity e : near(l, p, tg.position(), 9)) {
                if (!seen.contains(e) && e.distanceToSqr(tg) < bd) { next = e; bd = e.distanceToSqr(tg); }
            }
            cur[0] = next;
        });
    }

    static void thunderStep(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 start = p.position();
        bolt(l, start);
        Vec3 dest = blink(p, 14);
        Vec3 dir = dest.subtract(start);
        double dist = dir.length();
        if (dist > 0.1) {
            Vec3 n = dir.scale(1 / dist);
            Set<LivingEntity> done = new HashSet<>();
            for (double d = 0; d <= dist; d += 1.0) {
                Vec3 pt = start.add(n.scale(d)).add(0, 1, 0);
                puff(l, ParticleTypes.ELECTRIC_SPARK, pt, 12, 0.4, 0.2);
                puff(l, dust(BLUE, 1.6f), pt, 5, 0.3, 0);
                puff(l, ParticleTypes.END_ROD, pt, 2, 0.1, 0.02);
                for (LivingEntity e : near(l, p, pt, 2.0)) if (done.add(e)) hit(p, e, dmg(p, 8));
            }
        }
        bolt(l, dest);
        puff(l, ParticleTypes.FLASH, dest.add(0, 1, 0), 1, 0, 0);
        sound(l, dest, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f, 1.6f);
        shake(l, dest, 0.4f, 6);
    }

    static void lightningRush(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50, 4, true, false));
        sound(l, p.position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f, 1.5f);
        Vec3[] last = {p.position().add(0, 1, 0)};
        Set<LivingEntity> done = new HashSet<>();
        Scheduler.repeat(50, t -> {
            if (!p.isAlive()) return;
            Vec3 now = p.position().add(0, 1, 0);
            line(l, dust(BLUE, 1.4f), last[0], now, 0.4);
            line(l, ParticleTypes.ELECTRIC_SPARK, last[0], now, 0.6);
            puff(l, ParticleTypes.ELECTRIC_SPARK, now, 10, 0.4, 0.1);
            if (t % 8 == 0) bolt(l, p.position().subtract(p.getLookAngle().scale(2)));
            for (LivingEntity e : near(l, p, now, 2.4)) {
                if (done.add(e)) { hit(p, e, dmg(p, 7)); knock(e, now, 1.0); }
            }
            last[0] = now;
        });
    }

    static void tempest(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 2, true, false));
        sound(l, p.position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 2f, 0.7f);
        shake(l, p.position(), 0.6f, 12);
        Scheduler.repeat(36, t -> {
            if (!p.isAlive() || t % 3 != 0) return;
            List<LivingEntity> es = near(l, p, p.position(), 18);
            Vec3 pos;
            if (es.isEmpty()) {
                double x = p.getX() + (p.getRandom().nextDouble() - 0.5) * 24;
                double z = p.getZ() + (p.getRandom().nextDouble() - 0.5) * 24;
                pos = new Vec3(x, l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)), z);
            } else {
                LivingEntity e = es.get(p.getRandom().nextInt(es.size()));
                pos = e.position();
                hit(p, e, dmg(p, 10));
                e.setSecondsOnFire(3);
            }
            bolt(l, pos);
            ring(l, dust(BLUE, 1.5f), pos.add(0, 0.2, 0), 2.5, 24);
            puff(l, ParticleTypes.ELECTRIC_SPARK, pos.add(0, 1, 0), 40, 1.0, 0.3);
        });
    }

    static void staticField(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        sound(l, p.position(), SoundEvents.BEACON_ACTIVATE, 1.5f, 2f);
        Scheduler.repeat(100, t -> {
            if (!p.isAlive()) return;
            Vec3 c = p.position().add(0, 1, 0);
            if (t % 3 == 0) sphere(l, dust(t % 6 == 0 ? BLUE : YEL, 1.2f), c, 6, 90);
            puff(l, ParticleTypes.ELECTRIC_SPARK, c, 8, 3.0, 0.15);
            if (t % 10 == 0) {
                sound(l, c, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.4f, 2f);
                for (LivingEntity e : near(l, p, c, 6)) {
                    hit(p, e, dmg(p, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2));
                    line(l, ParticleTypes.ELECTRIC_SPARK, c, e.getBoundingBox().getCenter(), 0.4);
                }
            }
        });
    }

    static void thunderGod(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 target = aim(p, 40);
        sound(l, target, SoundEvents.LIGHTNING_BOLT_THUNDER, 2f, 0.5f);
        Scheduler.repeat(32, t -> {
            if (t % 6 == 0 && t < 30) {
                Vec3 pos = target.add((p.getRandom().nextDouble() - 0.5) * 6, 0, (p.getRandom().nextDouble() - 0.5) * 6);
                bolt(l, pos);
                line(l, dust(WHITE, 2f), pos.add(0, 30, 0), pos, 0.5);
                blast(p, pos.add(0, 0.5, 0), 4, dmg(p, 8), ParticleTypes.ELECTRIC_SPARK, BLUE);
                shake(l, pos, 0.5f, 8);
            }
            if (t == 30) {
                bolt(l, target);
                helix(l, ParticleTypes.ELECTRIC_SPARK, target, 2, 25, 6, 120);
                puff(l, ParticleTypes.FLASH, target.add(0, 1, 0), 1, 0, 0);
                for (LivingEntity e : blast(p, target.add(0, 0.5, 0), 10, dmg(p, 25), ParticleTypes.ELECTRIC_SPARK, YEL)) e.setSecondsOnFire(5);
                shake(l, target, 1.5f, 25);
            }
        });
    }

    static void skyfall(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        bolt(l, p.position());
        p.setDeltaMovement(look.x * 0.8, 2.2, look.z * 0.8);
        p.hurtMarked = true;
        sound(l, p.position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 1f, 1.5f);
        Scheduler.repeat(70, t -> {
            if (!p.isAlive()) return;
            Vec3 pos = p.position().add(0, 1, 0);
            p.fallDistance = 0;
            puff(l, ParticleTypes.ELECTRIC_SPARK, pos, 10, 0.4, 0.1);
            puff(l, dust(BLUE, 1.6f), pos, 6, 0.4, 0);
            if (t == 14) {
                p.setDeltaMovement(p.getDeltaMovement().x * 0.2, -3.0, p.getDeltaMovement().z * 0.2);
                p.hurtMarked = true;
            }
            if (t > 14) line(l, dust(WHITE, 2f), pos.add(0, 6, 0), pos, 0.5);
        });
        onLand(p, 90, () -> {
            Vec3 c = p.position();
            bolt(l, c);
            for (LivingEntity e : blast(p, c.add(0, 0.5, 0), 9, dmg(p, 20), ParticleTypes.ELECTRIC_SPARK, BLUE)) e.setSecondsOnFire(3);
            for (int r = 2; r <= 9; r += 2) ring(l, dust(WHITE, 1.6f), c.add(0, 0.2, 0), r, r * 10);
            shake(l, c, 1.2f, 18);
        });
    }
}
