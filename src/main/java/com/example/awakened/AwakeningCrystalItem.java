package com.example.awakened;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class AwakeningCrystalItem extends Item {
    public AwakeningCrystalItem(Properties props) { super(props); }

    @Override
    public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        ServerPlayer sp = (ServerPlayer) player;
        if (PowerData.getPower(sp) != PowerType.NONE) {
            sp.displayClientMessage(Component.literal("You have already awakened.").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        PowerType[] pool = {PowerType.PYRO, PowerType.STORM, PowerType.VOID, PowerType.FROST, PowerType.SHADOW};
        PowerType t = pool[level.random.nextInt(pool.length)];
        PowerData.awaken(sp, t);

        ServerLevel sl = sp.serverLevel();
        LightningBolt b = EntityType.LIGHTNING_BOLT.create(sl);
        if (b != null) { b.moveTo(sp.getX(), sp.getY(), sp.getZ()); b.setVisualOnly(true); sl.addFreshEntity(b); }
        sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, sp.getX(), sp.getY() + 1, sp.getZ(), 150, 0.8, 1.2, 0.8, 0.6);
        sl.sendParticles(ParticleTypes.FLASH, sp.getX(), sp.getY() + 1, sp.getZ(), 1, 0, 0, 0, 0);
        sl.playSound(null, sp.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1f, 1.2f);
        sp.sendSystemMessage(Component.literal("You have awakened the power of " + t.display + "!")
                .withStyle(s -> s.withColor(t.color).withBold(true)));
        sp.sendSystemMessage(Component.literal("Use Z / X / C / V to cast (hold SHIFT for alt moves). Kill monsters and cast abilities to level up.")
                .withStyle(ChatFormatting.GRAY));
        if (!sp.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }
}
