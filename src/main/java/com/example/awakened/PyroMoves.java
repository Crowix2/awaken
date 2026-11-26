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

public final class PyroMoves {
    static final int ORANGE = 0xFF8A1A, RED = 0xFF3300, GOLD = 0xFFD27A;

    static boolean cast(ServerPlayer p, int m) {
        switch (m) {
            case 0 -> flameBurst(p);
            case 1 -> emberBarrage(p);
            case 2 -> infernoDash(p);
            case 3 -> phoenixRise(p);
            case 4 -> fireball(p);
            case 5 -> magmaPillar(p);
            case 6 -> solarNova(p);
            default -> supernova(p);
        }
        return true;
    }

    static void flameBurst(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        sound(l, p.position(), SoundEvents.BLAZE_SHOOT, 1.4f, 0.7f);
        for (int i = 1; i <= 14; i++) {
            Vec3 c = eye.add(look.scale(i)).add(0, -0.3, 0);
            double w = 0.15 + i * 0.1;
            puff(l, ParticleTypes.FLAME, c, 6 + i, w, 0.04);
            puff(l, dust(i % 2 == 0 ? ORANGE : RED, 1.8f), c, 4, w, 0);
            if (i % 2 == 0) puff(l, ParticleTypes.LAVA, c, 2, w, 0);
            if (i % 3 == 0) puff(l, ParticleTypes.LARGE_SMOKE, c, 2, w, 0.01);
        }
        shake(l, p.position(), 0.25f, 6);
        for (LivingEntity e : near(l, p, eye, 15)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() <= 14 && to.normalize().dot(look) > 0.8) { hit(p, e, dmg(p, 7)); e.setSecondsOnFire(5); }
        }
    }

    static void emberBarrage(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 eye = p.getEyePosition().add(look.scale(0.8));
        sound(l, p.position(), SoundEvents.BLAZE_SHOOT, 1.4f, 1.4f);
        for (int i = -2; i <= 2; i++) {
            Vec3 dir = look.yRot((float) Math.toRadians(i * 9));
            projectile(p, eye, dir, 1.5, 22, 1.1,
                    pos -> {
                        puff(l, ParticleTypes.FLAME, pos, 5, 0.12, 0.01);
                        puff(l, dust(ORANGE, 1.5f), pos, 3, 0.1, 0);
                        puff(l, ParticleTypes.SMOKE, pos, 1, 0.05, 0.01);
                    },
                    (pos, e) -> { hit(p, e, dmg(p, 6)); e.setSecondsOnFire(4); return true; },
                    pos -> { for (LivingEntity e : blast(p, pos, 2.6, dmg(p, 3), ParticleTypes.FLAME, ORANGE)) e.setSecondsOnFire(3); });
        }
    }

    static void infernoDash(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        p.setDeltaMovement(look.x * 2.0, look.y * 1.2 + 0.15, look.z * 2.0);
        p.hurtMarked = true;
        p.fallDistance = 0;
        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0, true, false));
        sound(l, p.position(), SoundEvents.FIRECHARGE_USE, 1.5f, 0.6f);
        Set<LivingEntity> done = new HashSet<>();
        Scheduler.repeat(10, t -> {
            if (!p.isAlive()) return;
            Vec3 pos = p.position().add(0, 1, 0);
            puff(l, ParticleTypes.FLAME, pos, 25, 0.4, 0.05);
            puff(l, dust(RED, 2f), pos, 10, 0.5, 0);
            puff(l, ParticleTypes.LAVA, pos, 3, 0.3, 0);
            ring(l, dust(ORANGE, 1.4f), pos.subtract(0, 0.9, 0), 1.0 + t * 0.15, 14);
            p.fallDistance = 0;
            for (LivingEntity e : near(l, p, pos, 2.5)) {
                if (done.add(e)) { hit(p, e, dmg(p, 9)); e.setSecondsOnFire(6); knock(e, pos, 1.0); }
            }
        });
    }

    static void phoenixRise(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        sound(l, p.position(), SoundEvents.FIRECHARGE_USE, 1.5f, 0.5f);
        for (LivingEntity e : blast(p, p.position().add(0, 0.5, 0), 5, dmg(p, 8), ParticleTypes.FLAME, ORANGE)) e.setSecondsOnFire(5);
        p.setDeltaMovement(p.getDeltaMovement().x * 0.5, 1.7, p.getDeltaMovement().z * 0.5);
        p.hurtMarked = true;
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, true, false));
        shake(l, p.position(), 0.5f, 10);
        Scheduler.repeat(24, t -> {
            if (!p.isAlive()) return;
            Vec3 b = p.position();
            helix(l, ParticleTypes.FLAME, b, 1.2, 3, 2, 30);
            helix(l, dust(GOLD, 1.6f), b.add(0, 0, 0), 1.6, 3, 2, 24);
            ring(l, dust(ORANGE, 1.4f), b.add(0, 1, 0), 1.5 + t * 0.1, 16);
            p.fallDistance = 0;
        });
    }

    static void fireball(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        sound(l, p.position(), SoundEvents.BLAZE_SHOOT, 1.6f, 0.5f);
        projectile(p, p.getEyePosition().add(look), look, 1.3, 40, 1.3,
                pos -> {
                    puff(l, ParticleTypes.FLAME, pos, 10, 0.25, 0.02);
                    puff(l, dust(ORANGE, 2.2f), pos, 6, 0.3, 0);
                    puff(l, ParticleTypes.LAVA, pos, 1, 0.2, 0);
                    puff(l, ParticleTypes.SMOKE, pos, 3, 0.2, 0.02);
                },
                (pos, e) -> true,
                pos -> {
                    for (LivingEntity e : blast(p, pos, 5, dmg(p, 16), ParticleTypes.FLAME, RED)) e.setSecondsOnFire(8);
                    shake(l, pos, 0.6f, 10);
                    Scheduler.repeat(60, t -> {
                        ring(l, ParticleTypes.FLAME, pos.add(0, 0.2, 0), 3.5 * (0.6 + 0.4 * Math.sin(t * 0.3)), 24);
                        puff(l, ParticleTypes.LAVA, pos.add(0, 0.3, 0), 1, 2.5, 0);
                        if (t % 10 == 0) for (LivingEntity e : near(l, p, pos, 3.5)) { hit(p, e, dmg(p, 2)); e.setSecondsOnFire(4); }
                    });
                });
    }

    static void magmaPillar(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 target = aim(p, 25);
        Scheduler.repeat(36, k -> {
            if (k % 12 != 0) return;
            sound(l, target, SoundEvents.GENERIC_EXPLODE, 0.8f, 1.3f);
            for (double y = 0; y <= 11; y += 0.5) {
                Vec3 c = target.add(0, y, 0);
                puff(l, ParticleTypes.FLAME, c, 6, 0.7, 0.05);
                puff(l, dust(k == 24 ? RED : ORANGE, 2f), c, 3, 0.6, 0);
                if (((int) (y * 2)) % 4 == 0) puff(l, ParticleTypes.LAVA, c, 1, 0.5, 0);
            }
            ring(l, dust(ORANGE, 1.6f), target.add(0, 0.2, 0), 3.2, 36);
            ring(l, dust(GOLD, 1.4f), target.add(0, 0.2, 0), 1.6, 20);
            shake(l, target, 0.5f, 8);
            for (LivingEntity e : near(l, p, target, 3.4)) {
                hit(p, e, dmg(p, 9));
                e.setSecondsOnFire(5);
                e.setDeltaMovement(e.getDeltaMovement().add(0, 1.0, 0));
                e.hurtMarked = true;
            }
        });
    }

    static void solarNova(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 c = p.position().add(0, 0.2, 0);
        sound(l, c, SoundEvents.GENERIC_EXPLODE, 1.6f, 0.6f);
        sound(l, c, SoundEvents.BLAZE_SHOOT, 1.6f, 0.5f);
        puff(l, ParticleTypes.EXPLOSION_EMITTER, c.add(0, 1, 0), 1, 0, 0);
        puff(l, ParticleTypes.FLASH, c.add(0, 1, 0), 1, 0, 0);
        shake(l, c, 0.9f, 14);
        Set<LivingEntity> done = new HashSet<>();
        Scheduler.repeat(10, t -> {
            double r = t + 1.5;
            int n = (int) (r * 14);
            for (int k = 0; k < n; k++) {
                double a = k * Math.PI * 2 / n;
                double x = c.x + Math.cos(a) * r, z = c.z + Math.sin(a) * r;
                l.sendParticles(ParticleTypes.FLAME, x, c.y + 0.2, z, 2, 0.1, 0.4, 0.1, 0.02);
                if (k % 3 == 0) l.sendParticles(ParticleTypes.LAVA, x, c.y + 0.3, z, 1, 0, 0, 0, 0);
                if (k % 2 == 0) l.sendParticles(dust(t % 2 == 0 ? ORANGE : GOLD, 1.8f), x, c.y + 0.4, z, 1, 0.1, 0.5, 0.1, 0);
            }
            for (LivingEntity e : near(l, p, c, r + 1)) {
                if (done.add(e)) { hit(p, e, dmg(p, 14)); e.setSecondsOnFire(8); knock(e, c, 1.6); }
            }
        });
    }

    static void supernova(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 50, 3, true, false));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3, true, false));
        sound(l, p.position(), SoundEvents.BEACON_ACTIVATE, 2f, 0.5f);
        Scheduler.repeat(45, t -> {
            if (!p.isAlive()) return;
            Vec3 c = p.position().add(0, 1, 0);
            if (t < 30) {
                double r = 9 - t * 0.26;
                sphere(l, dust(t % 2 == 0 ? ORANGE : GOLD, 1.4f), c, r, 60);
                helix(l, ParticleTypes.FLAME, p.position(), 1.0 + t * 0.02, 3 + t * 0.1, 2, 24);
                if (t % 5 == 0) shake(l, c, 0.15f + t * 0.02f, 6);
            } else if (t == 30) {
                for (LivingEntity e : blast(p, c, 16, dmg(p, 30), ParticleTypes.FLAME, ORANGE)) e.setSecondsOnFire(10);
                puff(l, ParticleTypes.EXPLOSION_EMITTER, c, 1, 0, 0);
                puff(l, ParticleTypes.FLASH, c, 1, 0, 0);
                sound(l, c, SoundEvents.GENERIC_EXPLODE, 2f, 0.5f);
                shake(l, c, 1.6f, 25);
            } else if (t <= 36) {
                double r = (t - 30) * 3;
                ring(l, dust(ORANGE, 2f), c.subtract(0, 0.8, 0), r, (int) (r * 12));
                ring(l, ParticleTypes.FLAME, c.subtract(0, 0.8, 0), r, (int) (r * 8));
            }
        });
    }
}
