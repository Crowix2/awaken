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

public final class FrostMoves {
    static final int ICE = 0x9AE8FF, WHITE = 0xFFFFFF, DEEP = 0x4AA8E8;

    static void freeze(LivingEntity e, int ticks, int amp) {
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, amp));
        e.setTicksFrozen(e.getTicksRequiredToFreeze() + ticks / 2);
    }

    static boolean cast(ServerPlayer p, int m) {
        switch (m) {
            case 0 -> frostBeam(p);
            case 1 -> iceShards(p);
            case 2 -> glacialSlide(p);
            case 3 -> frostLeap(p);
            case 4 -> blizzard(p);
            case 5 -> icePrison(p);
            case 6 -> absoluteZero(p);
            default -> frozenComet(p);
        }
        return true;
    }

    static void frostBeam(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        Vec3 end = eye.add(look.scale(26));
        BlockHitResult bh = l.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        double len = bh.getType() == HitResult.Type.MISS ? 26 : eye.distanceTo(bh.getLocation());
        sound(l, p.position(), SoundEvents.GLASS_BREAK, 1.2f, 0.6f);
        sound(l, p.position(), SoundEvents.PLAYER_HURT_FREEZE, 1.4f, 0.8f);
        shake(l, p.position(), 0.25f, 6);
        Set<LivingEntity> done = new HashSet<>();
        for (double d = 1; d <= len; d += 0.7) {
            Vec3 pt = eye.add(look.scale(d)).add(0, -0.2, 0);
            puff(l, ParticleTypes.SNOWFLAKE, pt, 6, 0.25, 0.03);
            puff(l, dust(ICE, 1.7f), pt, 4, 0.2, 0);
            puff(l, dust(WHITE, 1.1f), pt, 2, 0.3, 0);
            for (LivingEntity e : near(l, p, pt, 1.5)) if (done.add(e)) { hit(p, e, dmg(p, 8)); freeze(e, 80, 3); }
        }
    }

    static void iceShards(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 eye = p.getEyePosition().add(look.scale(0.8));
        sound(l, p.position(), SoundEvents.GLASS_BREAK, 1.2f, 1.6f);
        for (int i = -3; i <= 3; i++) {
            Vec3 dir = look.yRot((float) Math.toRadians(i * 6));
            projectile(p, eye, dir, 1.8, 18, 1.0,
                    pos -> {
                        puff(l, ParticleTypes.SNOWFLAKE, pos, 3, 0.1, 0.01);
                        puff(l, dust(ICE, 1.4f), pos, 3, 0.08, 0);
                        puff(l, ParticleTypes.END_ROD, pos, 1, 0.02, 0);
                    },
                    (pos, e) -> { hit(p, e, dmg(p, 5)); freeze(e, 60, 1); return true; },
                    pos -> puff(l, ParticleTypes.SNOWFLAKE, pos, 14, 0.4, 0.12));
        }
    }

    static void glacialSlide(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        p.setDeltaMovement(look.x * 2.2, 0.1, look.z * 2.2);
        p.hurtMarked = true;
        sound(l, p.position(), SoundEvents.PLAYER_HURT_FREEZE, 1.2f, 1.5f);
        Set<LivingEntity> done = new HashSet<>();
        Scheduler.repeat(18, t -> {
            if (!p.isAlive()) return;
            Vec3 pos = p.position();
            p.fallDistance = 0;
            ring(l, dust(ICE, 1.5f), pos.add(0, 0.15, 0), 1.3, 16);
            ring(l, ParticleTypes.SNOWFLAKE, pos.add(0, 0.2, 0), 0.8, 8);
            puff(l, ParticleTypes.SNOWFLAKE, pos.add(0, 1, 0), 8, 0.5, 0.05);
            for (LivingEntity e : near(l, p, pos.add(0, 1, 0), 2.2)) {
                if (done.add(e)) { hit(p, e, dmg(p, 6)); freeze(e, 60, 2); knock(e, pos, 0.8); }
            }
        });
    }

    static void frostLeap(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1.0E-4 ? Vec3.ZERO : flat.normalize();
        ring(l, dust(ICE, 1.6f), p.position().add(0, 0.2, 0), 2.5, 28);
        puff(l, ParticleTypes.SNOWFLAKE, p.position().add(0, 0.5, 0), 30, 1, 0.1);
        p.setDeltaMovement(flat.x * 1.3, 1.2, flat.z * 1.3);
        p.hurtMarked = true;
        p.fallDistance = 0;
        sound(l, p.position(), SoundEvents.PLAYER_HURT_FREEZE, 1.2f, 1.2f);
        Scheduler.repeat(60, t -> {
            if (!p.isAlive()) return;
            p.fallDistance = 0;
            puff(l, ParticleTypes.SNOWFLAKE, p.position().add(0, 0.5, 0), 6, 0.3, 0.02);
            puff(l, dust(ICE, 1.4f), p.position().add(0, 0.5, 0), 3, 0.3, 0);
        });
        onLand(p, 70, () -> {
            Vec3 c = p.position().add(0, 0.5, 0);
            for (LivingEntity e : blast(p, c, 6, dmg(p, 10), ParticleTypes.SNOWFLAKE, ICE)) freeze(e, 70, 3);
            for (int r = 2; r <= 6; r += 2) ring(l, dust(WHITE, 1.4f), c.subtract(0, 0.3, 0), r, r * 9);
            sound(l, c, SoundEvents.GLASS_BREAK, 1.5f, 0.5f);
            shake(l, c, 0.7f, 10);
        });
    }

    static void blizzard(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 c = p.position();
        sound(l, c, SoundEvents.ELDER_GUARDIAN_CURSE, 0.8f, 1.6f);
        Scheduler.repeat(100, t -> {
            puff(l, ParticleTypes.SNOWFLAKE, c.add(0, 3, 0), 40, 4.5, 0.08);
            puff(l, dust(WHITE, 1.2f), c.add(0, 2, 0), 8, 4.5, 0);
            helix(l, dust(ICE, 1.6f), c, 4 + Math.sin(t * 0.2) * 3, 5, 3, 40);
            if (t % 10 == 0) {
                for (LivingEntity e : near(l, p, c, 9)) { hit(p, e, dmg(p, 3)); freeze(e, 50, 3); }
                shake(l, c, 0.15f, 5);
            }
        });
    }

    static void icePrison(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 c = aim(p, 20).add(0, 1, 0);
        sound(l, c, SoundEvents.GLASS_BREAK, 1.5f, 0.5f);
        List<LivingEntity> caught = new ArrayList<>();
        Scheduler.repeat(60, t -> {
            if (t == 0) {
                for (LivingEntity e : near(l, p, c, 3.5)) {
                    caught.add(e);
                    hit(p, e, dmg(p, 6));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 6));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 70, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.JUMP, 70, 128));
                }
            }
            if (t % 3 == 0 && t < 58) {
                sphere(l, dust(ICE, 1.5f), c, 3, 120);
                sphere(l, ParticleTypes.SNOWFLAKE, c, 3, 30);
            }
            if (t == 59) {
                puff(l, ParticleTypes.EXPLOSION, c, 1, 0, 0);
                puff(l, ParticleTypes.SNOWFLAKE, c, 120, 3, 0.3);
                sphere(l, dust(WHITE, 2f), c, 3.2, 100);
                sound(l, c, SoundEvents.GLASS_BREAK, 2f, 0.8f);
                shake(l, c, 0.6f, 10);
                for (LivingEntity e : caught) if (e.isAlive()) hit(p, e, dmg(p, 8));
            }
        });
    }

    static void absoluteZero(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 c = p.position().add(0, 0.2, 0);
        sound(l, c, SoundEvents.ELDER_GUARDIAN_CURSE, 1.5f, 0.6f);
        sound(l, c, SoundEvents.GLASS_BREAK, 2f, 0.5f);
        puff(l, ParticleTypes.FLASH, c.add(0, 1, 0), 1, 0, 0);
        shake(l, c, 1.2f, 20);
        Set<LivingEntity> done = new HashSet<>();
        Scheduler.repeat(60, t -> {
            if (t < 14) {
                double r = t * 1.2 + 1.5;
                ring(l, dust(ICE, 2f), c, r, (int) (r * 12));
                ring(l, ParticleTypes.SNOWFLAKE, c.add(0, 0.5, 0), r, (int) (r * 8));
                sphere(l, dust(WHITE, 1.2f), c.add(0, 1, 0), r, (int) (r * 6));
                for (LivingEntity e : near(l, p, c, r + 1)) {
                    if (done.add(e)) { hit(p, e, dmg(p, 22)); freeze(e, 120, 5); knock(e, c, 0.8); }
                }
            }
            puff(l, ParticleTypes.SNOWFLAKE, c.add(0, 6, 0), 30, 9, 0.05);
        });
    }

    static void frozenComet(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 target = aim(p, 40);
        Vec3 start = target.add(8, 28, 8);
        sound(l, target, SoundEvents.ELDER_GUARDIAN_CURSE, 1.2f, 1.2f);
        projectile(p, start, target.subtract(start), 2.2, 40, 1.8,
                pos -> {
                    puff(l, ParticleTypes.SNOWFLAKE, pos, 12, 0.5, 0.05);
                    puff(l, dust(ICE, 3f), pos, 8, 0.6, 0);
                    puff(l, ParticleTypes.END_ROD, pos, 3, 0.4, 0.05);
                    puff(l, ParticleTypes.CLOUD, pos, 3, 0.4, 0.02);
                },
                (pos, e) -> true,
                pos -> {
                    for (LivingEntity e : blast(p, pos, 8, dmg(p, 28), ParticleTypes.SNOWFLAKE, ICE)) freeze(e, 100, 4);
                    puff(l, ParticleTypes.EXPLOSION_EMITTER, pos, 1, 0, 0);
                    puff(l, ParticleTypes.FLASH, pos, 1, 0, 0);
                    sound(l, pos, SoundEvents.GLASS_BREAK, 2f, 0.5f);
                    shake(l, pos, 1.5f, 22);
                });
    }
}
