package com.example.awakened;

import net.minecraft.world.entity.player.Player;

/** Which of the 7 moves of a slot is used depends on how the player is moving when pressing the key. */
public final class MoveContext {
    public static final String[] NAMES = {"Standing", "Sneak", "Sprint", "Air", "Air+Sneak", "Look Up", "Look Down"};

    public static int variant(Player p) {
        boolean air = !p.onGround();
        boolean sneak = p.isShiftKeyDown();
        if (air && sneak) return 4;
        if (air) return 3;
        if (sneak) return 1;
        if (p.isSprinting()) return 2;
        float pitch = p.getXRot();
        if (pitch < -55f) return 5;
        if (pitch > 55f) return 6;
        return 0;
    }
}
