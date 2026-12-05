package dev.aclotel.visual.module;

import dev.aclotel.visual.AcLotelClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import java.util.HashMap;
import java.util.Map;

public final class KeybindHandler {
    private static final Map<String, Boolean> PREV = new HashMap<>();

    public static void tick(MinecraftClient client) {
        if (client.currentScreen != null || client.getWindow() == null) return;
        var win = client.getWindow();
        long handle = win.getHandle();
        for (Module m : AcLotelClient.modules().all()) {
            int k = m.key();
            if (k == Keys.NONE) continue;
            boolean down = Keys.isMouse(k)
                    ? GLFW.glfwGetMouseButton(handle, Keys.mouseButton(k)) == GLFW.GLFW_PRESS
                    : InputUtil.isKeyPressed(win, k);
            if (down && !PREV.getOrDefault(m.id(), false)) {
                m.toggle();
            }
            PREV.put(m.id(), down);
        }
    }

    private KeybindHandler() {}
}
