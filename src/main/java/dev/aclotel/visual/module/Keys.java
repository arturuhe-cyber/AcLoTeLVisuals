package dev.aclotel.visual.module;

public final class Keys {
    public static final int NONE = -1;

    public static int mouse(int button) {
        return -100 - button;
    }

    public static boolean isMouse(int key) {
        return key <= -100;
    }

    public static int mouseButton(int key) {
        return -100 - key;
    }

    private Keys() {}
}
