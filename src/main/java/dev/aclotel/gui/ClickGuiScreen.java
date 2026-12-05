package dev.aclotel.visual.gui;

import dev.aclotel.visual.AcLotelClient;
import dev.aclotel.visual.hud.HudRenderer;
import dev.aclotel.visual.module.Category;
import dev.aclotel.visual.module.HudModule;
import dev.aclotel.visual.module.Keys;
import dev.aclotel.visual.module.Module;
import dev.aclotel.visual.module.ModuleManager;
import dev.aclotel.visual.module.Theme;
import dev.aclotel.visual.module.setting.BooleanSetting;
import dev.aclotel.visual.module.setting.ColorSetting;
import dev.aclotel.visual.module.setting.ModeSetting;
import dev.aclotel.visual.module.setting.NumberSetting;
import dev.aclotel.visual.module.setting.Setting;
import dev.aclotel.visual.util.KeyNames;
import dev.aclotel.visual.util.RenderUtil;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Прозрачный ClickGUI в стиле HappyVisuals: тёмно-фиолетовое стекло (альфа 0x75..0x95 из Theme),
 * неоновая обводка (accent, по умолчанию #3B66FF), лёгкий снегопад внутри окна.
 *
 * ЛКМ по карточке — вкл/выкл, СКМ — бинд, ПКМ — настройки.
 * HUD-элементы можно хватать мышкой и двигать, позиции сохраняются через ConfigManager.save().
 */
public final class ClickGuiScreen extends Screen {
    private static final int HEADER_H = 40;
    private static final int PAD = 10;
    private static final int CARD_H = 28;
    private static final int GAP = 6;

    private static Category lastTab = Category.INTERFACE;

    private interface ClickAction {
        void run(int button, double mouseX);
    }

    private interface DragAction {
        void run(double mouseX);
    }

    private record Hit(int x1, int y1, int x2, int y2, ClickAction click, DragAction drag) {
        boolean contains(double mx, double my) {
            return mx >= x1 && mx < x2 && my >= y1 && my < y2;
        }
    }

    private static final class Flake {
        float x;
        float y;
        float vy;
        float phase;
        int size;
    }

    private final ModuleManager modules = AcLotelClient.modules();
    private final List<Hit> hits = new ArrayList<>();
    private final Map<Object, Float> animations = new HashMap<>();
    private final List<Flake> flakes = new ArrayList<>();
    private final Random random = new Random();

    private Category tab = lastTab;
    private float scroll;
    private float scrollTarget;

    private Module bindingModule;
    private Module hoveredModule;

    private List<Setting<?>> viewSettings;
    private Module viewModule;
    private String viewTitle = "";

    private DragAction activeDrag;
    private HudModule draggedHud;
    private double grabDx;
    private double grabDy;

    private int wx;
    private int wy;
    private int ww;
    private int wh;

    private final long openedAt = System.currentTimeMillis();
    private long lastNanos = System.nanoTime();
    private float frameDt = 0.016f;
    private float time;

    private String toast = "";
    private long toastUntil;

    public ClickGuiScreen() {
        super(Text.literal("AcLoTeL Visual"));
    }

    // ================================================================== жизненный цикл

    @Override
    protected void init() {
        ww = Math.min(540, width - 16);
        wh = Math.min(330, height - 64);
        wx = (width - ww) / 2;
        wy = (height - wh) / 2 + 2;

        flakes.clear();
        int count = Math.max(30, (ww * wh) / 3200);
        for (int i = 0; i < count; i++) {
            Flake f = new Flake();
            f.x = wx + random.nextFloat() * ww;
            f.y = wy + random.nextFloat() * wh;
            f.vy = 10f + random.nextFloat() * 16f;
            f.phase = random.nextFloat() * 6.28f;
            f.size = random.nextFloat() < 0.3f ? 2 : 1;
            flakes.add(f);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    /** Фон не рисуем: игра должна быть видна сквозь окно (никакого размытия и затемнения). */
    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
    }

    @Override
    public void removed() {
        activeDrag = null;
        draggedHud = null;
        AcLotelClient.config().save();
        super.removed();
    }

    // ================================================================== отрисовка

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        frameDt = Math.min(0.1f, (now - lastNanos) / 1_000_000_000f);
        lastNanos = now;
        time += frameDt;

        hits.clear();
        hoveredModule = null;
        Theme theme = modules.theme();
        scroll += (scrollTarget - scroll) * Math.min(1f, frameDt * 14f);

        // рамки вокруг HUD-элементов (их можно таскать)
        HudRenderer.drawEditorOverlay(ctx, mouseX, mouseY, draggedHud);

        // окно: прозрачное стекло + неоновая обводка
        RenderUtil.glass(ctx, wx, wy, ww, wh, 9, RenderUtil.glassBg(theme, 0), theme.accent(215));

        // снегопад внутри окна
        ctx.enableScissor(wx + 1, wy + 1, wx + ww - 1, wy + wh - 1);
        drawSnow(ctx);
        ctx.disableScissor();

        drawHeader(ctx, theme, mouseX, mouseY);
        if (viewSettings == null) {
            drawModules(ctx, theme, mouseX, mouseY);
        } else {
            drawSettingsView(ctx, theme, mouseX, mouseY);
        }
        drawDescription(ctx, theme);
        drawHints(ctx, theme);
    }

    private void drawSnow(DrawContext ctx) {
        for (Flake f : flakes) {
            f.y += f.vy * frameDt;
            f.x += (float) Math.sin(time * 1.3f + f.phase) * 10f * frameDt;
            if (f.y > wy + wh + 2) {
                f.y = wy - 2;
                f.x = wx + random.nextFloat() * ww;
            }
            if (f.x < wx - 2) {
                f.x = wx + ww;
            }
            if (f.x > wx + ww + 2) {
                f.x = wx;
            }
            int a = f.size > 1 ? 0xC8 : 0x96;
            ctx.fill((int) f.x, (int) f.y, (int) f.x + f.size, (int) f.y + f.size, (a << 24) | 0xFFFFFF);
        }
    }

    // ------------------------------------------------------------------ шапка

    private void drawHeader(DrawContext ctx, Theme theme, int mx, int my) {
        // логотип в левом верхнем углу
        RenderUtil.drawIcon(ctx, wx + 8, wy + 6, 28);
        RenderUtil.text(ctx, "AcLoTeL", wx + 42, wy + 10, RenderUtil.lerp(theme.accent(255), RenderUtil.WHITE, 0.35f));
        RenderUtil.text(ctx, "Visual", wx + 42, wy + 21, RenderUtil.DIM);
        ctx.fill(wx + 8, wy + HEADER_H, wx + ww - 8, wy + HEADER_H + 1, theme.accent(70));

        // 4 вкладки сверху по центру
        Category[] cats = Category.values();
        int tabW = Math.max(40, Math.min(64, (ww - 250) / 4));
        int tabGap = 4;
        int total = cats.length * tabW + (cats.length - 1) * tabGap;
        int startX = wx + (ww - total) / 2;
        int ty = wy + 11;
        for (int i = 0; i < cats.length; i++) {
            final Category cat = cats[i];
            int x = startX + i * (tabW + tabGap);
            boolean hov = in(mx, my, x, ty, tabW, 18);
            float a = anim("tab:" + cat.name(), cat == tab ? 1f : (hov ? 0.35f : 0f), 14f);
            RenderUtil.rect(ctx, x, ty, tabW, 18, 5,
                    RenderUtil.lerp(RenderUtil.glassCard(theme, -30), theme.accent(125), a));
            RenderUtil.border(ctx, x, ty, tabW, 18, 5, RenderUtil.lerp(theme.accent(70), theme.accent(255), a));
            RenderUtil.textCentered(ctx, cat.title(), x + tabW / 2, ty + 5, RenderUtil.lerp(RenderUtil.DIM, RenderUtil.WHITE, a));
            hits.add(new Hit(x, ty, x + tabW, ty + 18, (b, m) -> {
                if (b == 0) {
                    tab = cat;
                    lastTab = cat;
                    viewSettings = null;
                    viewModule = null;
                    bindingModule = null;
                    scroll = 0;
                    scrollTarget = 0;
                }
            }, null));
        }

        // справа: кнопка перехода в AltManagerScreen (+ тема)
        int altW = 76;
        int altX = wx + ww - 8 - altW;
        button(ctx, theme, altX, ty, altW, 18, "Alt Manager", in(mx, my, altX, ty, altW, 18), true, (b, m) -> {
            if (b != 0) {
                return;
            }
            Screen alt = AcLotelClient.createAltManager(this);
            if (alt != null) {
                client.setScreen(alt);
            } else {
                toast("Alt Manager подключается в следующей порции");
            }
        });
        int themeW = 44;
        int themeX = altX - 4 - themeW;
        button(ctx, theme, themeX, ty, themeW, 18, "Тема", in(mx, my, themeX, ty, themeW, 18), false, (b, m) -> {
            if (b == 0) {
                openSettings(null, "Тема", theme.settings());
            }
        });
    }

    private void button(DrawContext ctx, Theme theme, int x, int y, int w, int h, String label, boolean hov,
                        boolean strong, ClickAction action) {
        float a = anim("btn:" + label, hov ? 1f : 0f, 14f);
        int bg = RenderUtil.lerp(RenderUtil.glassCard(theme, -15), theme.accent(150), (strong ? 0.3f : 0f) + 0.5f * a);
        RenderUtil.rect(ctx, x, y, w, h, 5, bg);
        RenderUtil.border(ctx, x, y, w, h, 5, RenderUtil.lerp(theme.accent(110), theme.accent(255), a));
        RenderUtil.textCentered(ctx, label, x + w / 2, y + 5, RenderUtil.lerp(RenderUtil.DIM, RenderUtil.WHITE, Math.max(a, strong ? 0.7f : 0f)));
        hits.add(new Hit(x, y, x + w, y + h, action, null));
    }

    // ------------------------------------------------------------------ список модулей

    private int contentX() {
        return wx + PAD;
    }

    private int contentY() {
        return wy + HEADER_H + 6;
    }

    private int contentW() {
        return ww - 2 * PAD;
    }

    private int contentH() {
        return wh - HEADER_H - 6 - PAD;
    }

    private void drawModules(DrawContext ctx, Theme theme, int mx, int my) {
        List<Module> list = modules.byCategory(tab);
        int colW = (contentW() - 8) / 2;
        int rows = (list.size() + 1) / 2;
        int total = Math.max(0, rows * (CARD_H + GAP) - GAP);
        int maxScroll = Math.max(0, total - contentH());
        scrollTarget = Math.max(0, Math.min(scrollTarget, maxScroll));
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        int top = contentY();
        int bottom = top + contentH();
        ctx.enableScissor(contentX() - 3, top, contentX() + contentW() + 3, bottom);
        for (int i = 0; i < list.size(); i++) {
            final Module m = list.get(i);
            int x = contentX() + (i % 2) * (colW + 8);
            int y = top + (i / 2) * (CARD_H + GAP) - Math.round(scroll);
            if (y + CARD_H < top || y > bottom) {
                continue;
            }
            boolean hov = in(mx, my, x, y, colW, CARD_H) && my >= top && my < bottom;
            if (hov) {
                hoveredModule = m;
            }
            float on = anim(m, m.isActive() ? 1f : 0f, 12f);
            float hv = anim("hover:" + m.id(), hov ? 1f : 0f, 14f);

            int bg = RenderUtil.lerp(RenderUtil.glassCard(theme, -18), theme.accent(150), on * 0.45f);
            bg = RenderUtil.lerp(bg, RenderUtil.alpha(RenderUtil.WHITE, 90), hv * 0.12f);
            RenderUtil.rect(ctx, x, y, colW, CARD_H, 6, bg);
            RenderUtil.border(ctx, x, y, colW, CARD_H, 6,
                    RenderUtil.lerp(theme.accent(60), theme.accent(235), Math.max(on, hv * 0.6f)));

            int textY = y + (CARD_H - 9) / 2 + 1;
            if (bindingModule == m) {
                RenderUtil.text(ctx, "Нажмите клавишу...", x + 10, textY, theme.accent(255));
            } else {
                RenderUtil.text(ctx, m.name(), x + 10, textY, RenderUtil.lerp(RenderUtil.DIM, RenderUtil.WHITE, Math.max(on, hv)));
                if (m.key() != Keys.NONE) {
                    RenderUtil.text(ctx, "[" + KeyNames.of(m.key()) + "]",
                            x + 10 + RenderUtil.width(m.name()) + 5, textY, RenderUtil.DARK_DIM);
                }
            }

            // тумблер
            int tx = x + colW - 10 - 26;
            int ty = y + (CARD_H - 12) / 2;
            RenderUtil.rect(ctx, tx, ty, 26, 12, 6, RenderUtil.lerp(0x78000000, theme.accent(255), on));
            RenderUtil.border(ctx, tx, ty, 26, 12, 6, RenderUtil.lerp(RenderUtil.alpha(RenderUtil.WHITE, 60), theme.accent(255), on));
            int kx = tx + 2 + Math.round(on * 14f);
            RenderUtil.rect(ctx, kx, ty + 2, 8, 8, 4, RenderUtil.WHITE);

            int hy1 = Math.max(y, top);
            int hy2 = Math.min(y + CARD_H, bottom);
            hits.add(new Hit(x, hy1, x + colW, hy2, (b, mxx) -> {
                switch (b) {
                    case 0 -> m.toggle();
                    case 1 -> openSettings(m, m.name() + " - настройки", m.settings());
                    case 2 -> bindingModule = m;
                    default -> {
                    }
                }
            }, null));
        }
        ctx.disableScissor();

        if (list.isEmpty()) {
            RenderUtil.textCentered(ctx, "В этой категории пока нет модулей", wx + ww / 2, top + 20, RenderUtil.DIM);
        }
        drawScrollbar(ctx, theme, top, contentH(), total, maxScroll);
    }

    private void drawScrollbar(DrawContext ctx, Theme theme, int top, int viewH, int total, int maxScroll) {
        if (maxScroll <= 0) {
            return;
        }
        int x = wx + ww - 6;
        ctx.fill(x, top, x + 2, top + viewH, 0x40000000);
        int barH = Math.max(14, Math.round(viewH * (viewH / (float) total)));
        int barY = top + Math.round((viewH - barH) * (scroll / maxScroll));
        ctx.fill(x, barY, x + 2, barY + barH, theme.accent(220));
    }

    // ------------------------------------------------------------------ настройки модуля / темы

    private void openSettings(Module module, String title, List<Setting<?>> settings) {
        viewModule = module;
        viewTitle = title;
        viewSettings = settings;
        bindingModule = null;
        scroll = 0;
        scrollTarget = 0;
    }

    private void closeSettings() {
        viewSettings = null;
        viewModule = null;
        scroll = 0;
        scrollTarget = 0;
    }

    private static int rowHeight(Setting<?> s) {
        if (s instanceof NumberSetting) {
            return 32;
        }
        if (s instanceof ColorSetting) {
            return 36;
        }
        return 24;
    }

    private void drawSettingsView(DrawContext ctx, Theme theme, int mx, int my) {
        int x = contentX();
        int w = contentW();
        int top = contentY();

        // строка "назад"
        boolean backHov = in(mx, my, x, top, w, 20);
        float ba = anim("back", backHov ? 1f : 0f, 14f);
        RenderUtil.rect(ctx, x, top, w, 20, 5, RenderUtil.lerp(RenderUtil.glassCard(theme, -25), theme.accent(130), ba * 0.6f));
        RenderUtil.border(ctx, x, top, w, 20, 5, RenderUtil.lerp(theme.accent(80), theme.accent(255), ba));
        RenderUtil.text(ctx, "< Назад", x + 9, top + 6, RenderUtil.lerp(RenderUtil.DIM, RenderUtil.WHITE, ba));
        RenderUtil.textCentered(ctx, viewTitle, x + w / 2, top + 6, RenderUtil.lerp(theme.accent(255), RenderUtil.WHITE, 0.35f));
        hits.add(new Hit(x, top, x + w, top + 20, (b, m) -> {
            if (b == 0 || b == 1) {
                closeSettings();
            }
        }, null));

        if (viewModule != null) {
            hoveredModule = viewModule;
        }

        int listTop = top + 26;
        int listH = contentH() - 26;
        int total = 0;
        for (Setting<?> s : viewSettings) {
            total += rowHeight(s) + 4;
        }
        total = Math.max(0, total - 4);
        int maxScroll = Math.max(0, total - listH);
        scrollTarget = Math.max(0, Math.min(scrollTarget, maxScroll));
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        if (viewSettings.isEmpty()) {
            RenderUtil.textCentered(ctx, "У этого модуля нет настроек", wx + ww / 2, listTop + 16, RenderUtil.DIM);
            return;
        }

        int listBottom = listTop + listH;
        ctx.enableScissor(x - 3, listTop, x + w + 3, listBottom);
        int offset = 0;
        for (Setting<?> s : viewSettings) {
            int h = rowHeight(s);
            int y = listTop + offset - Math.round(scroll);
            offset += h + 4;
            if (y + h < listTop || y > listBottom) {
                continue;
            }
            drawSettingRow(ctx, theme, s, x, y, w, h, mx, my, listTop, listBottom);
        }
        ctx.disableScissor();
        drawScrollbar(ctx, theme, listTop, listH, total, maxScroll);
    }

    private void drawSettingRow(DrawContext ctx, Theme theme, Setting<?> s, int x, int y, int w, int h,
                                int mx, int my, int clipTop, int clipBottom) {
        boolean hov = in(mx, my, x, y, w, h) && my >= clipTop && my < clipBottom;
        float hv = anim("row:" + System.identityHashCode(s), hov ? 1f : 0f, 14f);
        RenderUtil.rect(ctx, x, y, w, h, 5, RenderUtil.lerp(RenderUtil.glassCard(theme, -30), RenderUtil.alpha(RenderUtil.WHITE, 70), hv * 0.1f));
        RenderUtil.border(ctx, x, y, w, h, 5, theme.accent(55 + Math.round(60 * hv)));
        RenderUtil.text(ctx, s.name(), x + 9, y + (s instanceof BooleanSetting || s instanceof ModeSetting ? 8 : 6), RenderUtil.WHITE);

        int hy1 = Math.max(y, clipTop);
        int hy2 = Math.min(y + h, clipBottom);

        if (s instanceof BooleanSetting b) {
            float on = anim(s, b.get() ? 1f : 0f, 12f);
            int tx = x + w - 9 - 26;
            int ty = y + 6;
            RenderUtil.rect(ctx, tx, ty, 26, 12, 6, RenderUtil.lerp(0x78000000, theme.accent(255), on));
            RenderUtil.border(ctx, tx, ty, 26, 12, 6, RenderUtil.lerp(RenderUtil.alpha(RenderUtil.WHITE, 60), theme.accent(255), on));
            RenderUtil.rect(ctx, tx + 2 + Math.round(on * 14f), ty + 2, 8, 8, 4, RenderUtil.WHITE);
            hits.add(new Hit(x, hy1, x + w, hy2, (btn, m) -> {
                if (btn == 0) {
                    b.toggle();
                }
            }, null));
        } else if (s instanceof ModeSetting ms) {
            String val = ms.get();
            int pw = RenderUtil.width(val) + 16;
            int px = x + w - 9 - pw;
            RenderUtil.rect(ctx, px, y + 4, pw, 16, 5, RenderUtil.alpha(RenderUtil.PURPLE, 170));
            RenderUtil.border(ctx, px, y + 4, pw, 16, 5, theme.accent(200));
            RenderUtil.textCentered(ctx, val, px + pw / 2, y + 8, RenderUtil.WHITE);
            hits.add(new Hit(x, hy1, x + w, hy2, (btn, m) -> {
                if (btn == 0 || btn == 1) {
                    ms.cycle();
                }
            }, null));
        } else if (s instanceof NumberSetting n) {
            RenderUtil.textRight(ctx, format(n), x + w - 9, y + 6, theme.accent(255));
            final int sx = x + 9;
            final int sw = w - 18;
            int sy = y + h - 10;
            double t = n.max() > n.min() ? (n.get() - n.min()) / (n.max() - n.min()) : 0.0;
            t = Math.max(0.0, Math.min(1.0, t));
            int filled = (int) Math.round(sw * t);
            RenderUtil.rect(ctx, sx, sy, sw, 4, 2, 0x78000000);
            if (filled > 0) {
                RenderUtil.rect(ctx, sx, sy, Math.max(4, filled), 4, 2, theme.accent(255));
            }
            RenderUtil.rect(ctx, sx + Math.max(0, Math.min(sw - 6, filled - 3)), sy - 2, 6, 8, 3, RenderUtil.WHITE);
            hits.add(new Hit(x, hy1, x + w, hy2, null, mouseX -> applySlider(n, mouseX, sx, sw)));
        } else if (s instanceof ColorSetting c) {
            final int sx = x + 9;
            final int sw = w - 18 - 16;
            int sy = y + 20;
            int segments = Math.max(8, sw / 3);
            for (int i = 0; i < segments; i++) {
                int x0 = sx + i * sw / segments;
                int x1 = sx + (i + 1) * sw / segments;
                ctx.fill(x0, sy, x1, sy + 9, RenderUtil.hsb(i / (float) segments, 0.8f, 1f));
            }
            RenderUtil.border(ctx, sx - 1, sy - 1, sw + 2, 11, 0, RenderUtil.alpha(RenderUtil.WHITE, 90));
            float[] hsb = new float[3];
            int cur = c.get();
            Color.RGBtoHSB((cur >> 16) & 255, (cur >> 8) & 255, cur & 255, hsb);
            int mark = sx + Math.round(hsb[0] * sw);
            ctx.fill(mark - 1, sy - 2, mark + 1, sy + 11, RenderUtil.WHITE);

            // белый цвет + превью текущего
            int wxs = sx + sw + 4;
            RenderUtil.rect(ctx, wxs, sy, 12, 9, 2, RenderUtil.WHITE);
            RenderUtil.rect(ctx, x + w - 9 - 14, y + 5, 14, 9, 3, 0xFF000000 | cur);
            RenderUtil.border(ctx, x + w - 9 - 14, y + 5, 14, 9, 3, RenderUtil.alpha(RenderUtil.WHITE, 120));

            hits.add(new Hit(sx, Math.max(sy - 3, clipTop), sx + sw, Math.min(sy + 12, clipBottom), null, mouseX -> {
                double t = Math.max(0.0, Math.min(1.0, (mouseX - sx) / (double) sw));
                c.set(RenderUtil.hsb((float) t, 0.8f, 1f));
            }));
            hits.add(new Hit(wxs, Math.max(sy - 3, clipTop), wxs + 12, Math.min(sy + 12, clipBottom), (btn, m) -> {
                if (btn == 0) {
                    c.set(0xFFFFFFFF);
                }
            }, null));
        }
    }

    private static void applySlider(NumberSetting n, double mouseX, int sx, int sw) {
        double t = Math.max(0.0, Math.min(1.0, (mouseX - sx) / (double) sw));
        double v = n.min() + t * (n.max() - n.min());
        if (n.step() > 0) {
            v = Math.round((v - n.min()) / n.step()) * n.step() + n.min();
        }
        v = Math.max(n.min(), Math.min(n.max(), v));
        n.set(v);
    }

    private static String format(NumberSetting n) {
        double v = n.get();
        if (n.step() >= 1.0) {
            return String.valueOf(Math.round(v));
        }
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    // ------------------------------------------------------------------ подсказки сверху и снизу

    private void toast(String text) {
        toast = text;
        toastUntil = System.currentTimeMillis() + 3000L;
    }

    private void drawDescription(DrawContext ctx, Theme theme) {
        String text;
        if (bindingModule != null) {
            text = "Нажмите клавишу или боковую кнопку мыши для бинда «" + bindingModule.name()
                    + "» (Esc / Backspace - сбросить)";
        } else if (System.currentTimeMillis() < toastUntil) {
            text = toast;
        } else if (hoveredModule != null) {
            text = hoveredModule.name() + " - " + hoveredModule.description();
        } else {
            text = "Наведите на модуль, чтобы увидеть описание. HUD можно перетаскивать мышкой";
        }
        pill(ctx, theme, text, wy - 19);
    }

    private void drawHints(DrawContext ctx, Theme theme) {
        pill(ctx, theme, "ЛКМ - вкл/выкл  |  СКМ - бинд  |  ПКМ - настройки  |  Right Shift - закрыть", wy + wh + 7);
    }

    private void pill(DrawContext ctx, Theme theme, String text, int y) {
        String shown = textRenderer.trimToWidth(text, Math.max(40, width - 24));
        int w = Math.min(width - 12, RenderUtil.width(shown) + 18);
        int x = (width - w) / 2;
        RenderUtil.rect(ctx, x, y, w, 14, 6, RenderUtil.glassBg(theme, -10));
        RenderUtil.border(ctx, x, y, w, 14, 6, theme.accent(110));
        RenderUtil.textCentered(ctx, shown, width / 2, y + 3, RenderUtil.WHITE);
    }

    // ================================================================== ввод

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x();
        double my = click.y();
        int button = click.button();

        if (bindingModule != null) {
            // боковые/средняя кнопки мыши можно использовать как бинд; ЛКМ/ПКМ просто отменяют
            if (button >= 2) {
                bindingModule.setKey(Keys.mouse(button));
            }
            bindingModule = null;
            return true;
        }

        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!h.contains(mx, my)) {
                continue;
            }
            if (h.drag() != null && button == 0) {
                activeDrag = h.drag();
                h.drag().run(mx);
            }
            if (h.click() != null) {
                h.click().run(button, mx);
            }
            return true;
        }

        if (in(mx, my, wx, wy, ww, wh)) {
            return true;
        }

        // HUD: хватаем элемент мышкой
        if (button == 0) {
            List<HudModule> huds = modules.hudModules();
            for (int i = huds.size() - 1; i >= 0; i--) {
                HudModule m = huds.get(i);
                if (m.isActive() && m.contains(mx, my, width, height)) {
                    draggedHud = m;
                    grabDx = mx - m.x(width);
                    grabDy = my - m.y(height);
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (activeDrag != null) {
            activeDrag.run(click.x());
            return true;
        }
        if (draggedHud != null) {
            draggedHud.moveTo(click.x() - grabDx, click.y() - grabDy, width, height);
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        boolean had = activeDrag != null || draggedHud != null;
        activeDrag = null;
        draggedHud = null;
        if (had) {
            AcLotelClient.config().save();
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scrollTarget = Math.max(0f, scrollTarget - (float) (verticalAmount * 26.0));
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (bindingModule != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) {
                bindingModule.setKey(Keys.NONE);
            } else {
                bindingModule.setKey(key);
            }
            bindingModule = null;
            return true;
        }
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            // защита от автоповтора клавиши, которой окно только что открыли
            if (System.currentTimeMillis() - openedAt > 250L) {
                close();
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && viewSettings != null) {
            closeSettings();
            return true;
        }
        return super.keyPressed(input);
    }

    // ================================================================== утилиты

    private float anim(Object key, float goal, float speed) {
        float v = animations.getOrDefault(key, goal);
        v += (goal - v) * Math.min(1f, frameDt * speed);
        animations.put(key, v);
        return v;
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
