package com.example.awakened;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.phys.Vec3;

import static com.example.awakened.Fx.*;

public final class ShadowMoves {
    static final int PURPLE = 0x8E44FF, DARK = 0x1A0A2A, LIGHT = 0xCFA8FF;

    static boolean cast(ServerPlayer p, int m) {
        switch (m) {
            case 0 -> { return shadowStrike(p); }
            case 1 -> darkCombo(p);
            case 2 -> vanish(p);
            case 3 -> smokeLeap(p);
            case 4 -> shadowSpikes(p);
            case 5 -> { return soulDrain(p); }
            case 6 -> eclipse(p);
            default -> { return execution(p); }
        }
        return true;
    }

    static Vec3 flat(Vec3 v) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return f.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : f.normalize();
    }

    static void slash(ServerLevel l, Vec3 c, Vec3 dir, double r) {
        arc(l, dust(PURPLE, 2f), c, dir, r, 1.1, (int) (r * 10));
        arc(l, dust(LIGHT, 1.2f), c.add(0, 0.25, 0), dir, r, 1.0, (int) (r * 6));
        arc(l, ParticleTypes.SMOKE, c, dir, r, 1.1, (int) (r * 4));
        puff(l, ParticleTypes.SWEEP_ATTACK, c.add(dir.scale(r * 0.8)), 2, 0.5, 0);
    }

    static float yawTo(Vec3 from, Vec3 to) {
        return (float) (Mth.atan2(to.z - from.z, to.x - from.x) * (180.0 / Math.PI)) - 90f;
    }

    static boolean shadowStrike(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        LivingEntity t = aimEntity(p, 16);
        Vec3 from = p.position().add(0, 1, 0);
        if (t == null) {
            Vec3 dest = blink(p, 7);
            line(l, dust(PURPLE, 1.5f), from, dest.add(0, 1, 0), 0.4);
            puff(l, ParticleTypes.SMOKE, dest.add(0, 1, 0), 25, 0.4, 0.05);
            return true;
        }
        Vec3 back = flat(t.getLookAngle());
        Vec3 dest = t.position().subtract(back.scale(1.6));
        line(l, dust(PURPLE, 1.6f), from, dest.add(0, 1, 0), 0.35);
        puff(l, ParticleTypes.SMOKE, from, 30, 0.4, 0.05);
        p.connection.teleport(dest.x, t.getY(), dest.z, yawTo(dest, t.position()), 0f);
        Vec3 c = t.getBoundingBox().getCenter();
        slash(l, c, flat(t.position().subtract(dest)), 2.2);
        sound(l, c, SoundEvents.PLAYER_ATTACK_CRIT, 1.4f, 0.6f);
        sound(l, c, SoundEvents.ENDERMAN_TELEPORT, 1f, 1.5f);
        hit(p, t, dmg(p, 14));
        shake(l, c, 0.35f, 6);
        return true;
    }

    static void darkCombo(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Scheduler.repeat(15, t -> {
            if (!p.isAlive() || t % 5 != 0) return;
            int idx = t / 5;
            Vec3 dir = flat(p.getLookAngle());
            Vec3 c = p.position().add(0, 1.1 + idx * 0.1, 0);
            sound(l, c, SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 0.7f + idx * 0.25f);
            slash(l, c, dir, 3.2);
            slash(l, c, dir, 2.2);
            p.setDeltaMovement(dir.x * 0.5, p.getDeltaMovement().y, dir.z * 0.5);
            p.hurtMarked = true;
            for (LivingEntity e : near(l, p, c, 4)) {
                if (e.getBoundingBox().getCenter().subtract(c).normalize().dot(dir) > 0.3) {
                    hit(p, e, dmg(p, 7 + idx * 2));
                    knock(e, c, idx == 2 ? 1.4 : 0.3);
                }
            }
            if (idx == 2) shake(l, c, 0.5f, 8);
        });
    }

    static void vanish(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 c = p.position().add(0, 1, 0);
        sphere(l, dust(DARK, 3f), c, 2.5, 60);
        puff(l, ParticleTypes.LARGE_SMOKE, c, 40, 1.2, 0.05);
        sound(l, c, SoundEvents.ENDERMAN_TELEPORT, 1f, 0.5f);
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0, true, false));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 2, true, false));
        for (LivingEntity e : near(l, p, c, 5)) e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
    }

    static void smokeLeap(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 dir = flat(p.getLookAngle());
        Vec3 c = p.position().add(0, 1, 0);
        sphere(l, dust(DARK, 3f), c, 4, 90);
        puff(l, ParticleTypes.LARGE_SMOKE, c, 60, 2, 0.05);
        ring(l, dust(PURPLE, 1.5f), p.position().add(0, 0.2, 0), 3, 30);
        sound(l, c, SoundEvents.ENDERMAN_TELEPORT, 1f, 0.8f);
        for (LivingEntity e : near(l, p, c, 5)) {
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
        }
        p.setDeltaMovement(-dir.x * 1.6, 0.9, -dir.z * 1.6);
        p.hurtMarked = true;
        p.fallDistance = 0;
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, true, false));
    }

    static void shadowSpikes(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 dir = flat(p.getLookAngle());
        Vec3 origin = p.position();
        float yaw = (float) (Mth.atan2(dir.z, dir.x) * (180.0 / Math.PI));
        sound(l, origin, SoundEvents.EVOKER_PREPARE_ATTACK, 1.4f, 0.6f);
        Scheduler.repeat(26, t -> {
            if (t % 2 != 0) return;
            int i = t / 2;
            Vec3 pos = origin.add(dir.scale(1.5 + i * 1.2));
            double gy = groundY(l, pos.x, origin.y, pos.z);
            Vec3 g = new Vec3(pos.x, gy, pos.z);
            l.addFreshEntity(new EvokerFangs(l, g.x, g.y, g.z, yaw, 0, p));
            for (double y = 0; y < 3; y += 0.4) {
                puff(l, dust(PURPLE, 1.8f), g.add(0, y, 0), 3, 0.35, 0);
                puff(l, ParticleTypes.SOUL_FIRE_FLAME, g.add(0, y, 0), 1, 0.25, 0.02);
            }
            ring(l, dust(DARK, 1.6f), g.add(0, 0.1, 0), 1.2, 14);
            for (LivingEntity e : near(l, p, g.add(0, 1, 0), 1.7)) {
                hit(p, e, dmg(p, 8));
                e.setDeltaMovement(e.getDeltaMovement().add(0, 0.8, 0));
                e.hurtMarked = true;
            }
            shake(l, g, 0.2f, 4);
        });
    }

    static boolean soulDrain(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        LivingEntity target = aimEntity(p, 14);
        if (target == null) {
            p.displayClientMessage(Component.literal("No target in sight"), true);
            return false;
        }
        sound(l, target.position(), SoundEvents.SOUL_ESCAPE, 1.5f, 0.6f);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 2));
        Scheduler.repeat(40, t -> {
            if (!p.isAlive() || !target.isAlive() || target.distanceTo(p) > 20) return;
            Vec3 a = target.getBoundingBox().getCenter(), b = p.position().add(0, 1.2, 0);
            line(l, ParticleTypes.SOUL, a, b, 0.5);
            line(l, dust(PURPLE, 1.4f), a, b, 0.6);
            puff(l, ParticleTypes.SOUL_FIRE_FLAME, a, 4, 0.4, 0.03);
            if (t % 5 == 0) {
                hit(p, target, dmg(p, 3.5f));
                p.heal(1.5f);
                puff(l, ParticleTypes.HEART, b.add(0, 0.5, 0), 1, 0.3, 0);
            }
        });
        return true;
    }

    static void eclipse(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        sound(l, p.position(), SoundEvents.END_PORTAL_SPAWN, 2f, 0.5f);
        sound(l, p.position(), SoundEvents.WITHER_SPAWN, 0.8f, 1.4f);
        shake(l, p.position(), 0.9f, 16);
        Scheduler.repeat(160, t -> {
            if (!p.isAlive()) return;
            Vec3 c = p.position().add(0, 1, 0);
            if (t % 4 == 0) {
                sphere(l, dust(DARK, 3.5f), c, 12, 160);
                sphere(l, dust(PURPLE, 1.4f), c, 12, 60);
            }
            puff(l, ParticleTypes.SMOKE, c, 10, 6, 0.02);
            if (t % 20 == 0) {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 2, true, false));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 1, true, false));
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, true, false));
            }
            if (t % 10 == 0) {
                for (LivingEntity e : near(l, p, c, 12)) {
                    hit(p, e, dmg(p, 4));
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1));
                    line(l, ParticleTypes.SOUL_FIRE_FLAME, c, e.getBoundingBox().getCenter(), 0.6);
                }
            }
        });
    }

    static boolean execution(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        LivingEntity target = aimEntity(p, 24);
        if (target == null) {
            p.displayClientMessage(Component.literal("No target in sight"), true);
            return false;
        }
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 3, true, false));
        sound(l, p.position(), SoundEvents.WITHER_SHOOT, 1.5f, 0.5f);
        Scheduler.repeat(34, t -> {
            if (!p.isAlive() || !target.isAlive()) return;
            Vec3 tc = target.getBoundingBox().getCenter();
            if (t % 5 == 0 && t < 30) {
                double ang = t * 1.7;
                Vec3 spot = target.position().add(Math.cos(ang) * 2.2, 0, Math.sin(ang) * 2.2);
                puff(l, ParticleTypes.SMOKE, p.position().add(0, 1, 0), 20, 0.4, 0.05);
                p.connection.teleport(spot.x, target.getY(), spot.z, yawTo(spot, target.position()), 0f);
                slash(l, tc, flat(tc.subtract(spot)), 2.4);
                sound(l, tc, SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 0.8f + t * 0.02f);
                hit(p, target, dmg(p, 5));
            }
            if (t == 30) {
                blast(p, tc, 4, 0f, ParticleTypes.SMOKE, PURPLE);
                sphere(l, dust(DARK, 3f), tc, 3, 80);
                puff(l, ParticleTypes.SOUL_FIRE_FLAME, tc, 60, 1.2, 0.2);
                puff(l, ParticleTypes.FLASH, tc, 1, 0, 0);
                sound(l, tc, SoundEvents.GENERIC_EXPLODE, 1.4f, 0.6f);
                hit(p, target, dmg(p, 22));
                shake(l, tc, 1.0f, 16);
            }
        });
        return true;
    }
}
