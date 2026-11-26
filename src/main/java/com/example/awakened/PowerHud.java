package com.example.awakened;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;

public final class PowerHud {
    public static void render(ForgeGui gui, GuiGraphics g, float partialTick, int w, int h) {
        if (ClientState.power <= 0 || ClientState.power >= PowerType.values().length) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        PowerType t = PowerType.values()[ClientState.power];
        boolean awakened = ClientState.awkTicks > 0;
        int rgb = 0xFF000000 | t.color;
        int accent = awakened ? 0xFFFFE066 : rgb;
        Font f = mc.font;
        int variant = MoveContext.variant(mc.player);
        int x = 10, y = h - 124;

        String title = t.display + "  Lv." + ClientState.level + (awakened ? "  AWAKENED" : "");
        g.drawString(f, title, x, y - 22, accent, true);
        g.drawString(f, "Stance: " + MoveContext.NAMES[variant], x, y - 11, 0xFFAAAAAA, true);

        int bw = 160;
        // energy
        g.fill(x - 1, y - 1, x + bw + 1, y + 9, 0xFF000000);
        int fw = (int) (bw * Math.min(1f, ClientState.mana / Math.max(1f, ClientState.maxMana)));
        g.fill(x, y, x + fw, y + 8, rgb);
        g.drawString(f, (int) ClientState.mana + "/" + (int) ClientState.maxMana, x + 3, y, 0xFFFFFFFF, true);
        // xp
        int yx = y + 11;
        g.fill(x - 1, yx - 1, x + bw + 1, yx + 4, 0xFF000000);
        float frac = ClientState.level >= PowerData.MAX_LEVEL ? 1f : ClientState.xp / (float) Math.max(1, ClientState.xpNeeded);
        g.fill(x, yx, x + (int) (bw * frac), yx + 3, 0xFFFFD84D);
        // awakening gauge / timer
        int ya = y + 18;
        g.fill(x - 1, ya - 1, x + bw + 1, ya + 7, 0xFF000000);
        if (awakened) {
            float rem = ClientState.awkTicks / (float) Math.max(1, ClientState.awkTotal);
            g.fill(x, ya, x + (int) (bw * rem), ya + 6, 0xFFFFE066);
            g.drawString(f, String.format("%.0fs", ClientState.awkTicks / 20f), x + bw + 4, ya - 1, 0xFFFFE066, true);
        } else {
            boolean full = ClientState.awkMeter >= 100f;
            boolean flash = full && (mc.player.tickCount / 5) % 2 == 0;
            g.fill(x, ya, x + (int) (bw * Math.min(1f, ClientState.awkMeter / 100f)), ya + 6, flash ? 0xFFFFFFFF : 0xFFE0A030);
            String key = ClientKeys.KEYS[4].getTranslatedKeyMessage().getString();
            String txt = full ? (ClientState.level >= PowerData.AWAKEN_MIN_LEVEL ? "AWAKEN [" + key + "]" : "Lv" + PowerData.AWAKEN_MIN_LEVEL)
                    : (int) ClientState.awkMeter + "%";
            g.drawString(f, txt, x + bw + 4, ya - 1, full ? 0xFFFFFFFF : 0xFFE0A030, true);
        }

        for (int i = 0; i < PowerData.SLOTS; i++) {
            int ly = y + 30 + i * 13;
            g.fill(x - 1, ly - 2, x + bw + 1, ly + 10, 0x90000000);
            String key = "[" + ClientKeys.KEYS[i].getTranslatedKeyMessage().getString() + "]";
            String name = t.moves[i][variant];
            boolean locked = ClientState.level < PowerData.UNLOCK[i];
            boolean cooling = ClientState.cd[i] > 0;
            int cur = locked ? 0xFF555555 : (cooling ? 0xFFAA6666 : 0xFFFFFFFF);
            g.drawString(f, key, x + 2, ly, locked ? 0xFF555555 : accent, false);
            g.drawString(f, name, x + 22, ly, cur, false);
            String right = locked ? "Lv" + PowerData.UNLOCK[i]
                    : cooling ? String.format("%.1fs", ClientState.cd[i] / 20f)
                    : PowerData.COST[i] + "";
            int rc = locked ? 0xFF888888 : cooling ? 0xFFFF6666 : (ClientState.mana >= PowerData.COST[i] ? 0xFF66CCFF : 0xFF886666);
            g.drawString(f, right, x + bw - f.width(right) - 2, ly, rc, false);
        }
        g.drawString(f, "Shift / Sprint / Air / Look up-down change moves", x, y + 30 + 4 * 13 + 1, 0xFF777777, false);
    }
}
