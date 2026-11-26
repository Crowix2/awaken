package com.example.awakened;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class CommonEvents {

    @SubscribeEvent
    public void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer sp) PowerData.tick(sp);
    }

    @SubscribeEvent
    public void serverTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) Scheduler.tick();
    }

    @SubscribeEvent
    public void kill(LivingDeathEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer sp
                && PowerData.getPower(sp) != PowerType.NONE
                && !(e.getEntity() instanceof Player)) {
            float hp = e.getEntity().getMaxHealth();
            int xp = Math.max(5, (int) (hp / 2f * (e.getEntity() instanceof Enemy ? 1.5f : 0.5f)));
            PowerData.addXp(sp, xp);
            PowerData.addAwaken(sp, 3f);
        }
    }

    @SubscribeEvent
    public void clone(PlayerEvent.Clone e) { PowerData.copy(e.getOriginal(), e.getEntity()); }

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer sp) PowerData.sync(sp); }

    @SubscribeEvent
    public void respawn(PlayerEvent.PlayerRespawnEvent e) { if (e.getEntity() instanceof ServerPlayer sp) PowerData.sync(sp); }

    @SubscribeEvent
    public void dim(PlayerEvent.PlayerChangedDimensionEvent e) { if (e.getEntity() instanceof ServerPlayer sp) PowerData.sync(sp); }

    @SubscribeEvent
    public void commands(RegisterCommandsEvent e) {
        CommandDispatcher<CommandSourceStack> d = e.getDispatcher();
        d.register(Commands.literal("power")
                .then(Commands.literal("moves").executes(c -> moves(c.getSource())))
                .then(Commands.literal("set").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("pyro").executes(c -> set(c.getSource(), PowerType.PYRO)))
                        .then(Commands.literal("storm").executes(c -> set(c.getSource(), PowerType.STORM)))
                        .then(Commands.literal("void").executes(c -> set(c.getSource(), PowerType.VOID)))
                        .then(Commands.literal("frost").executes(c -> set(c.getSource(), PowerType.FROST)))
                        .then(Commands.literal("shadow").executes(c -> set(c.getSource(), PowerType.SHADOW))))
                .then(Commands.literal("level").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("n", IntegerArgumentType.integer(1, PowerData.MAX_LEVEL))
                                .executes(c -> {
                                    ServerPlayer p = c.getSource().getPlayerOrException();
                                    PowerData.setLevel(p, IntegerArgumentType.getInteger(c, "n"));
                                    return 1;
                                })))
                .then(Commands.literal("reset").requires(s -> s.hasPermission(2))
                        .executes(c -> set(c.getSource(), PowerType.NONE)))
                .then(Commands.literal("awaken").requires(s -> s.hasPermission(2))
                        .executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            return PowerData.tryAwaken(p, true) ? 1 : 0;
                        }))
                .then(Commands.literal("cooldowns").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("on").executes(c -> flag(c.getSource(), "nocd", false, "Cooldowns enabled")))
                        .then(Commands.literal("off").executes(c -> flag(c.getSource(), "nocd", true, "Cooldowns disabled"))))
                .then(Commands.literal("energy").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("normal").executes(c -> flag(c.getSource(), "infenergy", false, "Energy cost enabled")))
                        .then(Commands.literal("infinite").executes(c -> flag(c.getSource(), "infenergy", true, "Infinite energy enabled")))));
    }

    private static int flag(CommandSourceStack s, String key, boolean v, String msg) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        PowerData.setFlag(p, key, v);
        s.sendSuccess(() -> Component.literal(msg), false);
        return 1;
    }

    private static int moves(CommandSourceStack s) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        PowerType t = PowerData.getPower(p);
        if (t == PowerType.NONE) {
            s.sendFailure(Component.literal("You have no power yet. Use an Awakening Crystal."));
            return 0;
        }
        String keys = "ZXCV";
        s.sendSuccess(() -> Component.literal("=== " + t.display + " moves ===").withStyle(st -> st.withColor(t.color).withBold(true)), false);
        for (int i = 0; i < PowerData.SLOTS; i++) {
            StringBuilder sb = new StringBuilder("[" + keys.charAt(i) + "] (Lv" + PowerData.UNLOCK[i] + ") ");
            for (int v = 0; v < 7; v++) sb.append(MoveContext.NAMES[v]).append(": ").append(t.moves[i][v]).append(v < 6 ? " | " : "");
            String line = sb.toString();
            s.sendSuccess(() -> Component.literal(line), false);
        }
        s.sendSuccess(() -> Component.literal("[G] Awaken (level " + PowerData.AWAKEN_MIN_LEVEL + "+, fill the gauge by landing hits)"), false);
        return 1;
    }

    private static int set(CommandSourceStack s, PowerType t) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        PowerData.awaken(p, t);
        s.sendSuccess(() -> Component.literal("Power set to " + t.display), false);
        return 1;
    }
}
