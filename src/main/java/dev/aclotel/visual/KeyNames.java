package dev.aclotel.visual.util;

import dev.aclotel.visual.module.Keys;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/**
 * Короткие читаемые названия клавиш и кнопок мыши для биндов.
 */
public final class KeyNames {
    private KeyNames() {
    }

    public static String of(int key) {
        if (key == Keys.NONE) {
            return "NONE";
        }
        if (Keys.isMouse(key)) {
            int b = Keys.mouseButton(key);
            return switch (b) {
                case 0 -> "ЛКМ";
                case 1 -> "ПКМ";
                case 2 -> "СКМ";
                default -> "M" + (b + 1);
            };
        }
        if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F25) {
            return "F" + (key - GLFW.GLFW_KEY_F1 + 1);
        }
        switch (key) {
            case GLFW.GLFW_KEY_SPACE:
                return "SPACE";
            case GLFW.GLFW_KEY_LEFT_SHIFT:
                return "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT:
                return "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL:
                return "LCTRL";
            case GLFW.GLFW_KEY_RIGHT_CONTROL:
                return "RCTRL";
            case GLFW.GLFW_KEY_LEFT_ALT:
                return "LALT";
            case GLFW.GLFW_KEY_RIGHT_ALT:
                return "RALT";
            case GLFW.GLFW_KEY_TAB:
                return "TAB";
            case GLFW.GLFW_KEY_CAPS_LOCK:
                return "CAPS";
            case GLFW.GLFW_KEY_ENTER:
                return "ENTER";
            case GLFW.GLFW_KEY_BACKSPACE:
                return "BACK";
            case GLFW.GLFW_KEY_INSERT:
                return "INS";
            case GLFW.GLFW_KEY_DELETE:
                return "DEL";
            case GLFW.GLFW_KEY_HOME:
                return "HOME";
            case GLFW.GLFW_KEY_END:
                return "END";
            case GLFW.GLFW_KEY_PAGE_UP:
                return "PGUP";
            case GLFW.GLFW_KEY_PAGE_DOWN:
                return "PGDN";
            case GLFW.GLFW_KEY_UP:
                return "UP";
            case GLFW.GLFW_KEY_DOWN:
                return "DOWN";
            case GLFW.GLFW_KEY_LEFT:
                return "LEFT";
            case GLFW.GLFW_KEY_RIGHT:
                return "RIGHT";
            default:
                break;
        }
        String name = GLFW.glfwGetKeyName(key, 0);
        if (name != null && !name.isEmpty()) {
            return name.toUpperCase(Locale.ROOT);
        }
        return "K" + key;
    }
}
