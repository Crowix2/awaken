package com.example.awakened;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public final class Net {
    private static final String VER = "3";
    public static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(AwakenedMod.MODID, "main"), () -> VER, VER::equals, VER::equals);

    public static void register() {
        int id = 0;
        CH.registerMessage(id++, CastPacket.class, CastPacket::encode, CastPacket::decode, CastPacket::handle);
        CH.registerMessage(id++, SyncPacket.class, SyncPacket::encode, SyncPacket::decode, SyncPacket::handle);
        CH.registerMessage(id++, ShakePacket.class, ShakePacket::encode, ShakePacket::decode, ShakePacket::handle);
    }

    /** Client -> Server: cast ability slot (sneak state is read server-side). */
    public record CastPacket(int slot) {
        public static void encode(CastPacket p, FriendlyByteBuf b) { b.writeVarInt(p.slot); }
        public static CastPacket decode(FriendlyByteBuf b) { return new CastPacket(b.readVarInt()); }
        public static void handle(CastPacket p, Supplier<NetworkEvent.Context> sup) {
            NetworkEvent.Context ctx = sup.get();
            ctx.enqueueWork(() -> {
                ServerPlayer sp = ctx.getSender();
                if (sp != null) PowerData.cast(sp, p.slot);
            });
            ctx.setPacketHandled(true);
        }
    }

    /** Server -> Client: HUD state. */
    public record SyncPacket(int power, int level, int xp, int xpNeeded, float mana, float maxMana, int[] cd,
                             float awkMeter, int awkTicks, int awkTotal) {
        public static void encode(SyncPacket p, FriendlyByteBuf b) {
            b.writeVarInt(p.power); b.writeVarInt(p.level); b.writeVarInt(p.xp); b.writeVarInt(p.xpNeeded);
            b.writeFloat(p.mana); b.writeFloat(p.maxMana);
            for (int i = 0; i < PowerData.SLOTS; i++) b.writeVarInt(p.cd[i]);
            b.writeFloat(p.awkMeter); b.writeVarInt(p.awkTicks); b.writeVarInt(p.awkTotal);
        }
        public static SyncPacket decode(FriendlyByteBuf b) {
            int power = b.readVarInt(), level = b.readVarInt(), xp = b.readVarInt(), need = b.readVarInt();
            float mana = b.readFloat(), max = b.readFloat();
            int[] cd = new int[PowerData.SLOTS];
            for (int i = 0; i < PowerData.SLOTS; i++) cd[i] = b.readVarInt();
            float am = b.readFloat();
            int at = b.readVarInt(), atot = b.readVarInt();
            return new SyncPacket(power, level, xp, need, mana, max, cd, am, at, atot);
        }
        public static void handle(SyncPacket p, Supplier<NetworkEvent.Context> sup) {
            NetworkEvent.Context ctx = sup.get();
            ctx.enqueueWork(() -> {
                ClientState.power = p.power; ClientState.level = p.level; ClientState.xp = p.xp;
                ClientState.xpNeeded = p.xpNeeded; ClientState.mana = p.mana; ClientState.maxMana = p.maxMana;
                ClientState.cd = p.cd;
                ClientState.awkMeter = p.awkMeter; ClientState.awkTicks = p.awkTicks; ClientState.awkTotal = Math.max(1, p.awkTotal);
            });
            ctx.setPacketHandled(true);
        }
    }

    /** Server -> Client: camera shake. */
    public record ShakePacket(float strength, int ticks) {
        public static void encode(ShakePacket p, FriendlyByteBuf b) { b.writeFloat(p.strength); b.writeVarInt(p.ticks); }
        public static ShakePacket decode(FriendlyByteBuf b) { return new ShakePacket(b.readFloat(), b.readVarInt()); }
        public static void handle(ShakePacket p, Supplier<NetworkEvent.Context> sup) {
            NetworkEvent.Context ctx = sup.get();
            ctx.enqueueWork(() -> {
                if (p.strength >= ClientState.shakeStrength || ClientState.shakeTicks <= 0) {
                    ClientState.shakeStrength = p.strength;
                    ClientState.shakeTicks = p.ticks;
                }
            });
            ctx.setPacketHandled(true);
        }
    }
}
