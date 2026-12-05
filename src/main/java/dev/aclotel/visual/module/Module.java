package dev.aclotel;

import org.lwjgl.glfw.GLFW;

public final class Module {
    public final String name;
    public final String category;
    public final String description;
    public boolean enabled;
    public int bindKey = GLFW.GLFW_KEY_UNKNOWN;

    public Module(String name, String category, String description, boolean enabled) {
        this.name = name;
        this.category = category;
        this.description = description;
        this.enabled = enabled;
    }

    public String getBindName() {
        if (bindKey == GLFW.GLFW_KEY_UNKNOWN) return "";
        String keyName = GLFW.glfwGetKeyName(bindKey, 0);
        if (keyName != null) return keyName.toUpperCase();
        return switch (bindKey) {
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LSHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCTRL";
            case GLFW.GLFW_KEY_LEFT_ALT -> "LALT";
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_TAB -> "TAB";
            default -> "K" + bindKey;
        };
    }
}
