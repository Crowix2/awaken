package com.example.awakened;

/** Plain data holder (no client-only imports) so the packets are safe on a dedicated server. */
public final class ClientState {
    public static int power, level, xp, xpNeeded = 100;
    public static float mana, maxMana = 100;
    public static int[] cd = new int[4];
    public static float awkMeter;
    public static int awkTicks, awkTotal = 1;
    public static float shakeStrength;
    public static int shakeTicks;
}
