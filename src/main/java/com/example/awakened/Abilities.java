package com.example.awakened;

import net.minecraft.server.level.ServerPlayer;

public final class Abilities {
    /**
     * variant: 0 Standing, 1 Sneak (hand-built signature moves); 2..6 Sprint/Air/Air+Sneak/Look Up/Look Down (template moves).
     * Returns false if the move fizzled (no cost, no cooldown).
     */
    public static boolean cast(ServerPlayer p, PowerType t, int slot, int variant) {
        if (variant >= 2) return ExtraMoves.cast(p, t, slot, variant);
        int m = slot * 2 + variant;
        return switch (t) {
            case PYRO -> PyroMoves.cast(p, m);
            case STORM -> StormMoves.cast(p, m);
            case VOID -> VoidMoves.cast(p, m);
            case FROST -> FrostMoves.cast(p, m);
            case SHADOW -> ShadowMoves.cast(p, m);
            default -> false;
        };
    }
}
