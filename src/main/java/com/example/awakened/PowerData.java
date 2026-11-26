package com.example.awakened;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** All player power state lives in the player's persistent NBT, so it survives death and relogs. */
public final class PowerData {
    public static final String ROOT = "awakened_power";
    public static final int MAX_LEVEL = 10;
    public static final int SLOTS = 4;
    public static final int AWAKEN_SLOT = 4;          // 5th key
    public static final int AWAKEN_MIN_LEVEL = 5;
    public static final int[] UNLOCK = {1, 3, 5, 8};
    public static final int[] COST = {15, 30, 50, 100};
    public static final int[] COOLDOWN = {30, 100, 240, 700}; // ticks

    private static final Map<UUID, long[]> CDS = new HashMap<>();

    private static CompoundTag tag(Player p) {
        CompoundTag persisted = p.getPersistentData();
        if (!persisted.contains(Player.PERSISTED_NBT_TAG)) persisted.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        CompoundTag pt = persisted.getCompound(Player.PERSISTED_NBT_TAG);
        if (!pt.contains(ROOT)) pt.put(ROOT, new CompoundTag());
        return pt.getCompound(ROOT);
    }

    public static PowerType getPower(Player p) { return PowerType.byName(tag(p).getString("power")); }
    public static int getLevel(Player p) { return tag(p).getInt("level"); }
    public static int getXp(Player p) { return tag(p).getInt("xp"); }
    public static float getMana(Player p) { return tag(p).getFloat("mana"); }
    private static void setMana(Player p, float m) { tag(p).putFloat("mana", m); }
    public static int xpNeeded(int level) { return 100 * Math.max(1, level); }
    public static float maxMana(int level) { return 100f + 15f * Math.max(0, level - 1); }

    // ------------------------------------------------------------ test flags
    public static void setFlag(ServerPlayer p, String key, boolean v) { tag(p).putBoolean(key, v); }
    public static boolean flag(Player p, String key) { return tag(p).getBoolean(key); }

    // ------------------------------------------------------------ awakening
    public static boolean isAwakened(Player p) { return tag(p).getInt("awk_ticks") > 0; }
    public static float awakenMult(Player p) { return isAwakened(p) ? 1.6f : 1f; }
    public static int awakenTotal(int level) { return 400 + 40 * level; }

    public static void addAwaken(ServerPlayer p, float amount) {
        if (getPower(p) == PowerType.NONE || isAwakened(p)) return;
        CompoundTag c = tag(p);
        float prev = c.getFloat("awk_meter");
        float m = Math.min(100f, prev + amount);
        c.putFloat("awk_meter", m);
        if (prev < 100f && m >= 100f) {
            PowerType t = getPower(p);
            String msg = getLevel(p) >= AWAKEN_MIN_LEVEL ? "AWAKENING READY - press G" : "Awakening gauge full - unlocks at level " + AWAKEN_MIN_LEVEL;
            p.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.5f, 1.4f);
            Fx.ring(p.serverLevel(), Fx.dust(t.color, 1.6f), p.position().add(0, 0.2, 0), 2.5, 30);
        }
    }

    public static boolean tryAwaken(ServerPlayer p, boolean force) {
        PowerType t = getPower(p);
        if (t == PowerType.NONE) return false;
        CompoundTag c = tag(p);
        int lvl = getLevel(p);
        if (isAwakened(p)) {
            p.displayClientMessage(Component.literal("Already awakened").withStyle(ChatFormatting.RED), true);
            return false;
        }
        if (!force) {
            if (lvl < AWAKEN_MIN_LEVEL) {
                p.displayClientMessage(Component.literal("Awakening unlocks at level " + AWAKEN_MIN_LEVEL).withStyle(ChatFormatting.RED), true);
                return false;
            }
            if (c.getFloat("awk_meter") < 100f) {
                p.displayClientMessage(Component.literal("Awakening gauge: " + (int) c.getFloat("awk_meter") + "% - land hits to fill it").withStyle(ChatFormatting.RED), true);
                return false;
            }
        }
        c.putInt("awk_ticks", awakenTotal(lvl));
        c.putFloat("awk_meter", 0f);
        c.putFloat("mana", maxMana(lvl));

        ServerLevel l = p.serverLevel();
        Vec3 pos = p.position();
        Fx.bolt(l, pos);
        Fx.shake(l, pos, 1.5f, 25);
        l.playSound(null, p.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 1.0f, 1.6f);
        l.playSound(null, p.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.5f, 1.0f);
        Fx.puff(l, ParticleTypes.FLASH, pos.add(0, 1, 0), 1, 0, 0);
        Fx.sphere(l, Fx.dust(t.color, 2.5f), pos.add(0, 1, 0), 3, 120);
        Fx.helix(l, Fx.dust(t.color, 2.0f), pos, 1.5, 6, 4, 100);
        Fx.helix(l, ParticleTypes.END_ROD, pos, 1.0, 6, 5, 80);
        for (int r = 2; r <= 10; r += 2) Fx.ring(l, Fx.dust(t.color, 2f), pos.add(0, 0.2, 0), r, r * 10);
        p.sendSystemMessage(Component.literal(t.display.toUpperCase() + " AWAKENED!")
                .withStyle(s -> s.withColor(t.color).withBold(true)));
        sync(p);
        return true;
    }

    private static void awakenTick(ServerPlayer p, PowerType t, int lvl) {
        CompoundTag c = tag(p);
        int ticks = c.getInt("awk_ticks") - 1;
        c.putInt("awk_ticks", ticks);
        ServerLevel l = p.serverLevel();
        Vec3 b = p.position();
        if (p.tickCount % 2 == 0) Fx.helix(l, Fx.dust(t.color, 2.0f), b, 0.9, 2.6, 3, 20);
        if (p.tickCount % 5 == 0) {
            Fx.puff(l, ParticleTypes.END_ROD, b.add(0, 1, 0), 4, 0.6, 0.05);
            Fx.ring(l, Fx.dust(t.color, 1.4f), b.add(0, 0.1, 0), 1.2, 14);
        }
        if (p.tickCount % 20 == 0) {
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1, true, false));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1, true, false));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, true, false));
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false));
        }
        if (ticks <= 0) {
            Fx.sphere(l, Fx.dust(t.color, 2f), b.add(0, 1, 0), 2.5, 80);
            Fx.puff(l, ParticleTypes.POOF, b.add(0, 1, 0), 30, 0.6, 0.1);
            l.playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.5f, 0.8f);
            p.displayClientMessage(Component.literal("Awakening faded").withStyle(ChatFormatting.GRAY), true);
        }
    }

    // ------------------------------------------------------------ core
    public static void awaken(ServerPlayer p, PowerType t) {
        CompoundTag c = tag(p);
        c.putString("power", t.name());
        c.putInt("level", t == PowerType.NONE ? 0 : 1);
        c.putInt("xp", 0);
        c.putFloat("mana", maxMana(1));
        c.putFloat("awk_meter", 0f);
        c.putInt("awk_ticks", 0);
        CDS.remove(p.getUUID());
        sync(p);
    }

    public static void setLevel(ServerPlayer p, int level) {
        CompoundTag c = tag(p);
        c.putInt("level", Math.max(1, Math.min(MAX_LEVEL, level)));
        c.putInt("xp", 0);
        c.putFloat("mana", maxMana(c.getInt("level")));
        CDS.remove(p.getUUID());
        sync(p);
    }

    public static void addXp(ServerPlayer p, int amount) {
        if (getPower(p) == PowerType.NONE) return;
        CompoundTag c = tag(p);
        int lvl = c.getInt("level");
        if (lvl >= MAX_LEVEL) return;
        int xp = c.getInt("xp") + amount;
        boolean leveled = false;
        while (lvl < MAX_LEVEL && xp >= xpNeeded(lvl)) {
            xp -= xpNeeded(lvl);
            lvl++;
            leveled = true;
            levelUpFx(p, lvl);
        }
        if (lvl >= MAX_LEVEL) xp = 0;
        c.putInt("level", lvl);
        c.putInt("xp", xp);
        if (leveled) c.putFloat("mana", maxMana(lvl));
    }

    private static void levelUpFx(ServerPlayer p, int newLevel) {
        ServerLevel l = p.serverLevel();
        PowerType t = getPower(p);
        l.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 80, 0.6, 1.0, 0.6, 0.4);
        l.sendParticles(ParticleTypes.FLASH, p.getX(), p.getY() + 1, p.getZ(), 1, 0, 0, 0, 0);
        Fx.helix(l, Fx.dust(t.color, 1.6f), p.position(), 1.2, 3, 3, 60);
        Fx.ring(l, Fx.dust(t.color, 1.6f), p.position().add(0, 0.2, 0), 2.5, 30);
        l.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.5f, 0.8f);
        l.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 1f);
        String extra = "";
        for (int i = 0; i < SLOTS; i++) if (UNLOCK[i] == newLevel && newLevel > 1) extra = " - Unlocked ability " + (i + 1) + " (7 moves)!";
        if (newLevel == AWAKEN_MIN_LEVEL) extra += " Awakening unlocked (G)!";
        p.displayClientMessage(Component.literal(t.display + " reached level " + newLevel + extra)
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
    }

    public static void cast(ServerPlayer p, int idx) {
        PowerType t = getPower(p);
        if (t == PowerType.NONE) return;
        if (idx == AWAKEN_SLOT) { tryAwaken(p, false); return; }
        if (idx < 0 || idx >= SLOTS) return;
        int lvl = getLevel(p);
        if (lvl < UNLOCK[idx]) {
            p.displayClientMessage(Component.literal("Unlocks at level " + UNLOCK[idx]).withStyle(ChatFormatting.RED), true);
            return;
        }
        boolean noCd = flag(p, "nocd"), infinite = flag(p, "infenergy"), aw = isAwakened(p);
        long now = p.serverLevel().getGameTime();
        long[] cds = CDS.computeIfAbsent(p.getUUID(), k -> new long[SLOTS]);
        if (!noCd && cds[idx] > now) return;
        float cost = COST[idx] * (aw ? 0.7f : 1f);
        if (!infinite && getMana(p) < cost) {
            p.displayClientMessage(Component.literal("Not enough energy").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!Abilities.cast(p, t, idx, MoveContext.variant(p))) return; // fizzled: no cost
        if (!infinite) setMana(p, getMana(p) - cost);
        if (!noCd) cds[idx] = now + (long) (COOLDOWN[idx] * (1.0 - 0.03 * (lvl - 1)) * (aw ? 0.5 : 1.0));
        addXp(p, 2 + idx * 2);
        sync(p);
    }

    public static void tick(ServerPlayer p) {
        PowerType t = getPower(p);
        if (t == PowerType.NONE) return;
        int lvl = getLevel(p);
        boolean aw = isAwakened(p);
        float max = maxMana(lvl);
        float m = getMana(p);
        if (m < max) setMana(p, Math.min(max, m + (0.15f + 0.02f * lvl) * (aw ? 3f : 1f)));
        if (aw) awakenTick(p, t, lvl);

        if (p.tickCount % 20 == 0) passives(p, t, lvl);
        if (p.tickCount % 4 == 0) {
            ParticleOptions po = switch (t) {
                case PYRO -> ParticleTypes.FLAME;
                case STORM -> ParticleTypes.ELECTRIC_SPARK;
                case FROST -> ParticleTypes.SNOWFLAKE;
                case SHADOW -> ParticleTypes.SMOKE;
                default -> ParticleTypes.REVERSE_PORTAL;
            };
            p.serverLevel().sendParticles(po, p.getX(), p.getY() + 1, p.getZ(), 1 + lvl / 3, 0.4, 0.7, 0.4, 0.02);
            if (lvl >= 5) p.serverLevel().sendParticles(Fx.dust(t.color, 1.0f), p.getX(), p.getY() + 1, p.getZ(), 2, 0.4, 0.8, 0.4, 0);
        }
        if (p.tickCount % 5 == 0) sync(p);
    }

    private static void passives(ServerPlayer p, PowerType t, int lvl) {
        switch (t) {
            case PYRO -> {
                p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false));
                if (lvl >= 5) p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, lvl >= 9 ? 1 : 0, true, false));
            }
            case STORM -> {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, lvl >= 6 ? 1 : 0, true, false));
                if (lvl >= 8) p.addEffect(new MobEffectInstance(MobEffects.JUMP, 60, 1, true, false));
            }
            case VOID -> {
                p.addEffect(new MobEffectInstance(MobEffects.JUMP, 60, 0, true, false));
                if (lvl >= 5) p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, true, false));
                if (lvl >= 8) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, true, false));
            }
            case FROST -> {
                p.setTicksFrozen(0);
                BlockState below = p.level().getBlockState(p.blockPosition().below());
                if (below.is(BlockTags.ICE) || below.is(Blocks.SNOW_BLOCK) || below.is(Blocks.SNOW))
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1, true, false));
                if (lvl >= 5) p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, true, false));
            }
            case SHADOW -> {
                if (p.level().getMaxLocalRawBrightness(p.blockPosition()) < 7) {
                    p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, true, false));
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, lvl >= 5 ? 1 : 0, true, false));
                    if (lvl >= 8) p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0, true, false));
                }
            }
            default -> {}
        }
    }

    public static void sync(ServerPlayer p) {
        long now = p.serverLevel().getGameTime();
        long[] c = CDS.getOrDefault(p.getUUID(), new long[SLOTS]);
        int[] rem = new int[SLOTS];
        for (int i = 0; i < SLOTS; i++) rem[i] = (int) Math.max(0, c[i] - now);
        int lvl = getLevel(p);
        CompoundTag tg = tag(p);
        Net.CH.send(PacketDistributor.PLAYER.with(() -> p),
                new Net.SyncPacket(getPower(p).ordinal(), lvl, getXp(p), xpNeeded(lvl), getMana(p), maxMana(lvl), rem,
                        tg.getFloat("awk_meter"), tg.getInt("awk_ticks"), awakenTotal(lvl)));
    }

    public static void copy(Player from, Player to) {
        CompoundTag old = from.getPersistentData();
        if (old.contains(Player.PERSISTED_NBT_TAG)) {
            to.getPersistentData().put(Player.PERSISTED_NBT_TAG, old.getCompound(Player.PERSISTED_NBT_TAG).copy());
        }
    }
}
