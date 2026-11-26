package com.example.awakened;

import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class ClientKeys {
    public static final KeyMapping[] KEYS = {
            new KeyMapping("key.awakened.ability1", GLFW.GLFW_KEY_Z, "key.categories.awakened"),
            new KeyMapping("key.awakened.ability2", GLFW.GLFW_KEY_X, "key.categories.awakened"),
            new KeyMapping("key.awakened.ability3", GLFW.GLFW_KEY_C, "key.categories.awakened"),
            new KeyMapping("key.awakened.ability4", GLFW.GLFW_KEY_V, "key.categories.awakened"),
            new KeyMapping("key.awakened.awaken", GLFW.GLFW_KEY_G, "key.categories.awakened")
    };
}
