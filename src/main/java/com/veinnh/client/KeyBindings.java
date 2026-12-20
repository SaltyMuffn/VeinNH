package com.veinnh.client;

import net.minecraft.client.settings.KeyBinding;

import org.lwjgl.input.Keyboard;

public final class KeyBindings {

    public static final String CATEGORY = "key.categories.veinnh";
    public static final KeyBinding ACTIVATE = new KeyBinding("key.veinnh.activate", Keyboard.KEY_GRAVE, CATEGORY);
    public static final KeyBinding SETTINGS = new KeyBinding("key.veinnh.settings", Keyboard.KEY_NONE, CATEGORY);
    public static final KeyBinding CYCLE_SHAPE = new KeyBinding("key.veinnh.cycleshape", Keyboard.KEY_NONE, CATEGORY);

    private KeyBindings() {}
}
