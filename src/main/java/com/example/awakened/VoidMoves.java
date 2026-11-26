package com.example.awakened;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.example.awakened.Fx.*;

public final class VoidMoves {
    static final int PURPLE = 0xB04DFF, DARK = 0x3B0A5E, LIGHT = 0xE0B0FF;

    static boolean cast(ServerPlayer p, int m) {
        switch (m) {
            case 0 -> voidLance(p);
            case 1 -> riftSlash(p);
            case 2 -> well(p, aim(p, 20), 30, 8, 0.2, 1.5f, 0, false);
            case 3 -> phaseEcho(p);
            case 4 -> well(p, aim(p, 30), 100, 14, 0.35, 2f, 18f, true);
            case 5 -> eventHorizon(p);
            case 6 -> annihilate(p);
            default -> darkGravity(p);
        }
        return true;
    }

    static void voidLance(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        Vec3 end = eye.add(look.scale(30));
        BlockHitResult bh = l.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        double len = bh.getType() == HitResult.Type.MISS ? 30 : eye.distanceTo(bh.getLocation());
        sound(l, p.position(), SoundEvents.WARDEN_SONIC_BOOM, 1.2f, 1.2f);
        shake(l, p.position(), 0.4f, 8);
        Set<LivingEntity> done = new HashSet<>();
        for (double d = 1; d <= len; d += 0.8) {
            Vec3 pt = eye.add(look.scale(d)).add(0, -0.2, 0);
            puff(l, ParticleTypes.REVERSE_PORTAL, pt, 8, 0.25, 0.05);
            puff(l, dust(PURPLE, 1.8f), pt, 4, 0.2, 0);
            puff(l, ParticleTypes.DRAGON_BREATH, pt, 2, 0.15, 0.01);
            if (((int) d) % 4 == 0) puff(l, ParticleTypes.SONIC_BOOM, pt, 1, 0, 0);
            for (LivingEntity e : near(l, p, pt, 1.4)) {
                if (done.add(e)) { hit(p, e, dmg(p, 10)); e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2)); }
            }
        }
    }

    static void riftSlash(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 c = p.position().add(0, 1.1, 0);
        sound(l, c, SoundEvents.PLAYER_ATTACK_SWEEP, 1.5f, 0.5f);
        sound(l, c, SoundEvents.WARDEN_ATTACK_IMPACT, 0.8f, 1.4f);
        for (double r = 2; r <= 5.5; r += 1.25) {
            arc(l, dust(PURPLE, 2f), c, flat, r, 1.1, (int) (r * 10));
            arc(l, ParticleTypes.REVERSE_PORTAL, c, flat, r, 1.1, (int) (r * 6));
            arc(l, dust(LIGHT, 1.2f), c.add(0, 0.3, 0), flat, r, 1.0, (int) (r * 6));
        }
        puff(l, ParticleTypes.SWEEP_ATTACK, c.add(flat.scale(2.5)), 3, 1.0, 0);
        shake(l, c, 0.4f, 6);
        for (LivingEntity e : near(l, p, c, 6)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(c);
            if (to.normalize().dot(flat) > 0.25) {
                hit(p, e, dmg(p, 9));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
                knock(e, c, 0.6);
            }
        }
    }

    static void well(ServerPlayer p, Vec3 c, int ticks, double radius, double pull, float tickDmg, float finalDmg, boolean big) {
        ServerLevel l = p.serverLevel();
        sound(l, c, SoundEvents.BEACON_ACTIVATE, 1.5f, 0.5f);
        Scheduler.repeat(ticks, t -> {
            for (int j = 1; j <= 8; j++) {
                double r = radius * j / 8.0;
                double a = t * 0.35 + j * 0.8;
                for (int arm = 0; arm < 3; arm++) {
                    double aa = a + arm * Math.PI * 2 / 3;
                    double x = c.x + Math.cos(aa) * r, z = c.z + Math.sin(aa) * r;
                    l.sendParticles(ParticleTypes.REVERSE_PORTAL, x, c.y + 0.5, z, 1, 0, 0.2, 0, 0.0);
                    if (j % 2 == 0) l.sendParticles(dust(PURPLE, 1.4f), x, c.y + 0.5, z, 1, 0, 0.1, 0, 0);
                }
            }
            puff(l, dust(DARK, big ? 4f : 2.5f), c.add(0, 0.5, 0), 6, big ? 0.8 : 0.4, 0);
            puff(l, ParticleTypes.LARGE_SMOKE, c.add(0, 0.5, 0), 2, 0.3, 0.01);
            if (big && t % 6 == 0) shake(l, c, 0.15f, 5);
            for (LivingEntity e : near(l, p, c, radius)) {
                Vec3 to = c.subtract(e.position());
                double d = Math.max(to.length(), 0.5);
                Vec3 v = to.normalize().scale(Math.min(pull, d));
                e.setDeltaMovement(e.getDeltaMovement().scale(0.6).add(v));
                e.hurtMarked = true;
                if (t % 10 == 0) hit(p, e, dmg(p, tickDmg));
            }
            if (t == ticks - 1 && finalDmg > 0) {
                puff(l, ParticleTypes.EXPLOSION_EMITTER, c.add(0, 1, 0), 1, 0, 0);
                puff(l, ParticleTypes.END_ROD, c.add(0, 1, 0), 200, 2.5, 0.5);
                puff(l, ParticleTypes.FLASH, c.add(0, 1, 0), 1, 0, 0);
                blast(p, c.add(0, 1, 0), radius, dmg(p, finalDmg), ParticleTypes.REVERSE_PORTAL, PURPLE);
                shake(l, c, 1.2f, 20);
            }
        });
    }

    static void phaseEcho(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 start = p.position();
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, true, false));
        puff(l, ParticleTypes.REVERSE_PORTAL, start.add(0, 1, 0), 40, 0.5, 0.2);
        Vec3 dest = blink(p, 9);
        line(l, dust(PURPLE, 1.5f), start.add(0, 1, 0), dest.add(0, 1, 0), 0.4);
        puff(l, ParticleTypes.REVERSE_PORTAL, dest.add(0, 1, 0), 40, 0.5, 0.2);
        sound(l, dest, SoundEvents.ENDERMAN_TELEPORT, 1.2f, 0.7f);
        Scheduler.repeat(28, t -> {
            if (t < 25) {
                if (t % 3 == 0) {
                    ring(l, dust(PURPLE, 1.4f), start.add(0, 0.2, 0), Math.max(0.5, 4 - t * 0.15), 24);
                    puff(l, ParticleTypes.REVERSE_PORTAL, start.add(0, 1, 0), 6, 0.5, 0.05);
                }
            } else if (t == 25) {
                blast(p, start.add(0, 1, 0), 5.5, dmg(p, 11), ParticleTypes.REVERSE_PORTAL, PURPLE);
                shake(l, start, 0.5f, 8);
            }
        });
    }

    static void eventHorizon(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 2, true, false));
        Scheduler.repeat(24, t -> {
            if (!p.isAlive()) return;
            Vec3 c = p.position().add(0, 1, 0);
            double r = 1.5 + (t % 8) * 1.0;
            if (t % 2 == 0) {
                sphere(l, dust(PURPLE, 1.5f), c, r, (int) (r * 28));
                sphere(l, ParticleTypes.REVERSE_PORTAL, c, r, (int) (r * 10));
            }
            if (t % 8 == 0) {
                sound(l, c, SoundEvents.WARDEN_SONIC_BOOM, 0.8f, 0.8f);
                shake(l, c, 0.5f, 8);
                for (LivingEntity e : near(l, p, c, 9)) {
                    hit(p, e, dmg(p, 6));
                    knock(e, c, 1.4);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                }
            }
        });
    }

    static void annihilate(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        sound(l, p.position(), SoundEvents.BEACON_POWER_SELECT, 2f, 0.5f);
        Set<LivingEntity> done = new HashSet<>();
        Scheduler.repeat(12, t -> {
            if (!p.isAlive()) return;
            Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
            if (t < 8) {
                Vec3 front = eye.add(look.scale(1.8));
                sphere(l, dust(PURPLE, 1.6f), front, 1.6 - t * 0.17, 30);
                puff(l, ParticleTypes.REVERSE_PORTAL, front, 8, 0.8, 0.1);
                if (t % 3 == 0) shake(l, eye, 0.2f, 4);
            } else if (t == 8) {
                Vec3 end = eye.add(look.scale(40));
                BlockHitResult bh = l.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                double len = bh.getType() == HitResult.Type.MISS ? 40 : eye.distanceTo(bh.getLocation());
                sound(l, eye, SoundEvents.WARDEN_SONIC_BOOM, 2f, 0.7f);
                shake(l, eye, 1.2f, 16);
                for (double d = 1; d <= len; d += 0.6) {
                    Vec3 pt = eye.add(look.scale(d)).add(0, -0.2, 0);
                    puff(l, dust(PURPLE, 3f), pt, 6, 0.5, 0);
                    puff(l, ParticleTypes.REVERSE_PORTAL, pt, 4, 0.5, 0.1);
                    puff(l, ParticleTypes.DRAGON_BREATH, pt, 2, 0.4, 0.02);
                    if (((int) d) % 4 == 0) puff(l, ParticleTypes.SONIC_BOOM, pt, 1, 0, 0);
                    for (LivingEntity e : near(l, p, pt, 2.6)) if (done.add(e)) { hit(p, e, dmg(p, 30)); knock(e, eye, 1.2); }
                }
            }
        });
    }

    static void darkGravity(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        sound(l, p.position(), SoundEvents.END_PORTAL_SPAWN, 1.5f, 0.5f);
        List<LivingEntity> targets = new ArrayList<>();
        Scheduler.repeat(45, t -> {
            if (!p.isAlive()) return;
            Vec3 c = p.position().add(0, 1, 0);
            if (t == 0) {
                targets.addAll(near(l, p, p.position(), 14));
                for (LivingEntity e : targets) e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 42, 1, true, false));
                shake(l, c, 0.5f, 10);
            }
            if (t % 3 == 0) ring(l, dust(PURPLE, 1.6f), c.subtract(0, 0.8, 0), 14 - t * 0.2, 60);
            for (LivingEntity e : targets) {
                if (!e.isAlive()) continue;
                helix(l, ParticleTypes.REVERSE_PORTAL, e.position(), 0.9, 2, 2, 12);
                if (t % 4 == 0) puff(l, dust(DARK, 2f), e.getBoundingBox().getCenter(), 3, 0.4, 0);
            }
            if (t == 40) {
                for (LivingEntity e : targets) {
                    if (!e.isAlive()) continue;
                    e.removeEffect(MobEffects.LEVITATION);
                    e.setDeltaMovement(0, -3.0, 0);
                    e.hurtMarked = true;
                    hit(p, e, dmg(p, 22));
                    puff(l, ParticleTypes.EXPLOSION, e.position(), 1, 0, 0);
                    ring(l, dust(PURPLE, 1.6f), e.position().add(0, 0.2, 0), 2.5, 24);
                }
                sound(l, c, SoundEvents.GENERIC_EXPLODE, 1.5f, 0.6f);
                shake(l, c, 1.0f, 14);
            }
        });
    }
}
