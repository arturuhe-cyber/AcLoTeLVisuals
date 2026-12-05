package dev.aclotel.util;

/** Цвета «Зимняя ночь»: индиго-фон, ледяной/фиолетовый неон. */
public final class Theme {
    public static final int BG        = 0xAA121635; // стеклянная панель
    public static final int BG_LIGHT  = 0x66202a66;
    public static final int BORDER    = 0xFF9fdcff;  // ледяная обводка
    public static final int ICE       = 0xFF9fdcff;
    public static final int VIOLET    = 0xFF8a7dff;
    public static final int TEXT      = 0xFFe8f4ff;
    public static final int TEXT_DIM  = 0xAAc7d8f0;
    public static final int HP_GOOD   = 0xFF7ad0ff;
    public static final int HP_LOW    = 0xFFff6b6b;

    public static int withAlpha(int rgb, int a) {
        return (a << 24) | (rgb & 0x00FFFFFF);
    }

    public static int lerpColor(int a, int b, float t) {
        int aa = (a >> 24) & 0xFF, ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int ba = (b >> 24) & 0xFF, br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int ra = (int) (aa + (ba - aa) * t), rr = (int) (ar + (br - ar) * t);
        int rg = (int) (ag + (bg - ag) * t), rb = (int) (ab + (bb - ab) * t);
        return (ra << 24) | (rr << 16) | (rg << 8) | rb;
    }

    private Theme() {}
}
