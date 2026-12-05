package dev.aclotel.visual.util;

import dev.aclotel.visual.module.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

import java.awt.Color;

/**
 * Общие функции отрисовки: скруглённое "стекло", обводки, цвета, иконка мода.
 */
public final class RenderUtil {
    /** Логотип мода: assets/aclotel/icon.png (256x256). */
    public static final Identifier ICON = Identifier.of("aclotel", "icon.png");
    public static final int ICON_SIZE = 256;

    /** Тёмно-фиолетовый оттенок стекла (RGB, без альфы). */
    public static final int PURPLE = 0x140A2A;
    /** Чуть более светлый фиолетовый для карточек. */
    public static final int PURPLE_CARD = 0x24134A;

    public static final int WHITE = 0xFFFFFFFF;
    public static final int DIM = 0xFFAAB4D0;
    public static final int DARK_DIM = 0xFF7C84A6;

    private RenderUtil() {
    }

    public static TextRenderer tr() {
        return MinecraftClient.getInstance().textRenderer;
    }

    // ------------------------------------------------------------------ цвета

    /** Заменяет альфу цвета (0..255). */
    public static int alpha(int color, int a) {
        return (Math.max(0, Math.min(255, a)) << 24) | (color & 0xFFFFFF);
    }

    /** Умножает альфу цвета на коэффициент. */
    public static int mulAlpha(int color, float f) {
        int a = (color >>> 24);
        return alpha(color, Math.round(a * Math.max(0f, Math.min(1f, f))));
    }

    public static int lerp(int from, int to, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a = (int) (((from >>> 24) & 255) + ((((to >>> 24) & 255) - ((from >>> 24) & 255)) * t));
        int r = (int) (((from >> 16) & 255) + ((((to >> 16) & 255) - ((from >> 16) & 255)) * t));
        int g = (int) (((from >> 8) & 255) + ((((to >> 8) & 255) - ((from >> 8) & 255)) * t));
        int b = (int) ((from & 255) + (((to & 255) - (from & 255)) * t));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int hsb(float h, float s, float b) {
        return 0xFF000000 | (Color.HSBtoRGB(h, s, b) & 0xFFFFFF);
    }

    /** Фон "стекла": альфа берётся из настройки темы (0x75..0x95), цвет — тёмно-фиолетовый. */
    public static int glassBg(Theme theme, int alphaDelta) {
        int a = theme.glassAlpha.get().intValue() + alphaDelta;
        return alpha(PURPLE, a);
    }

    public static int glassCard(Theme theme, int alphaDelta) {
        int a = theme.glassAlpha.get().intValue() + alphaDelta;
        return alpha(PURPLE_CARD, a);
    }

    // ------------------------------------------------------------------ формы

    private static int inset(int r, int i) {
        double dy = r - i - 0.5;
        return r - (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
    }

    /** Закрашенный скруглённый прямоугольник без перекрытий (корректно работает с полупрозрачностью). */
    public static void rect(DrawContext c, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0) {
            c.fill(x, y, x + w, y + h, color);
            return;
        }
        c.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            int in = inset(r, i);
            c.fill(x + in, y + i, x + w - in, y + i + 1, color);
            c.fill(x + in, y + h - 1 - i, x + w - in, y + h - i, color);
        }
    }

    /** Тонкая (1px) скруглённая обводка без перекрытий. */
    public static void border(DrawContext c, int x, int y, int w, int h, int r, int color) {
        if (w <= 1 || h <= 1) {
            return;
        }
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0) {
            c.fill(x, y, x + w, y + 1, color);
            c.fill(x, y + h - 1, x + w, y + h, color);
            c.fill(x, y + 1, x + 1, y + h - 1, color);
            c.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
            return;
        }
        int t = inset(r, 0);
        c.fill(x + t, y, x + w - t, y + 1, color);
        c.fill(x + t, y + h - 1, x + w - t, y + h, color);
        for (int i = 1; i < r; i++) {
            int in = inset(r, i);
            int prev = inset(r, i - 1);
            int end = Math.max(in + 1, prev);
            c.fill(x + in, y + i, x + end, y + i + 1, color);
            c.fill(x + w - end, y + i, x + w - in, y + i + 1, color);
            c.fill(x + in, y + h - 1 - i, x + end, y + h - i, color);
            c.fill(x + w - end, y + h - 1 - i, x + w - in, y + h - i, color);
        }
        int side = inset(r, r - 1);
        c.fill(x + side, y + r, x + side + 1, y + h - r, color);
        c.fill(x + w - side - 1, y + r, x + w - side, y + h - r, color);
    }

    /** Стеклянная плашка: полупрозрачный фон + неоновая обводка + мягкое свечение снаружи. */
    public static void glass(DrawContext c, int x, int y, int w, int h, int r, int bg, int neon) {
        rect(c, x, y, w, h, r, bg);
        border(c, x - 1, y - 1, w + 2, h + 2, r + 1, alpha(neon, (neon >>> 24) / 5));
        border(c, x, y, w, h, r, neon);
    }

    // ------------------------------------------------------------------ текст

    public static int width(String s) {
        return tr().getWidth(s);
    }

    public static void text(DrawContext c, String s, int x, int y, int color) {
        c.drawText(tr(), s, x, y, color, true);
    }

    public static void textCentered(DrawContext c, String s, int cx, int y, int color) {
        c.drawText(tr(), s, cx - tr().getWidth(s) / 2, y, color, true);
    }

    public static void textRight(DrawContext c, String s, int rightX, int y, int color) {
        c.drawText(tr(), s, rightX - tr().getWidth(s), y, color, true);
    }

    // ------------------------------------------------------------------ иконка

    /**
     * Рисует логотип (текстура 256x256) в квадрат size x size.
     * Используется перегрузка drawTexture с regionWidth/regionHeight, чтобы текстура
     * масштабировалась целиком, а не обрезалась до левого верхнего угла.
     */
    public static void drawIcon(DrawContext c, int x, int y, int size) {
        c.drawTexture(RenderPipelines.GUI_TEXTURED, ICON, x, y, 0f, 0f, size, size,
                ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
    }
}
