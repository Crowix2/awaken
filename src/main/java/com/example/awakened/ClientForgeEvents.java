package com.example.awakened;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = AwakenedMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClientForgeEvents {
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        for (int i = 0; i < ClientKeys.KEYS.length; i++) {
            while (ClientKeys.KEYS[i].consumeClick()) {
                if (mc.player != null && mc.screen == null && ClientState.power != 0) {
                    Net.CH.sendToServer(new Net.CastPacket(i));
                }
            }
        }
        for (int i = 0; i < PowerData.SLOTS; i++) if (ClientState.cd[i] > 0) ClientState.cd[i]--;
        if (ClientState.shakeTicks > 0) ClientState.shakeTicks--;
        if (ClientState.awkTicks > 0) ClientState.awkTicks--;
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles e) {
        if (ClientState.shakeTicks <= 0) return;
        float s = ClientState.shakeStrength * Math.min(1f, ClientState.shakeTicks / 8f);
        e.setPitch(e.getPitch() + (float) (Math.random() - 0.5) * 2f * s);
        e.setYaw(e.getYaw() + (float) (Math.random() - 0.5) * 2f * s);
        e.setRoll(e.getRoll() + (float) (Math.random() - 0.5) * 3f * s);
    }
}
