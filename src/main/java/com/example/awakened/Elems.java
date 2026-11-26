package com.example.awakened;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.Consumer;

/** Element flavour (visuals, sound, on-hit status) used by the shared move templates. */
public final class Elems {
    public record Elem(ParticleOptions main, ParticleOptions accent, int rgb, SoundEvent snd, Consumer<LivingEntity> fx) {}

    public static final Elem PYRO = new Elem(ParticleTypes.FLAME, ParticleTypes.LAVA, 0xFF8A1A,
            SoundEvents.BLAZE_SHOOT, e -> e.setSecondsOnFire(5));
    public static final Elem STORM = new Elem(ParticleTypes.ELECTRIC_SPARK, ParticleTypes.END_ROD, 0x55CCFF,
            SoundEvents.LIGHTNING_BOLT_IMPACT, e -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 3)));
    public static final Elem VOID = new Elem(ParticleTypes.REVERSE_PORTAL, ParticleTypes.DRAGON_BREATH, 0xB04DFF,
            SoundEvents.ENDERMAN_TELEPORT, e -> {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50, 0));
            });
    public static final Elem FROST = new Elem(ParticleTypes.SNOWFLAKE, ParticleTypes.CLOUD, 0x9AE8FF,
            SoundEvents.GLASS_BREAK, e -> FrostMoves.freeze(e, 70, 2));
    public static final Elem SHADOW = new Elem(ParticleTypes.SMOKE, ParticleTypes.SOUL_FIRE_FLAME, 0x8E44FF,
            SoundEvents.WITHER_SHOOT, e -> {
                e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50, 0));
            });
}
