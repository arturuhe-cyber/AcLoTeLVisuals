package dev.aclotel.visual.hud;

import dev.aclotel.visual.AcLotelClient;
import dev.aclotel.visual.gui.ClickGuiScreen;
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
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.GameOptions;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Внешний HUD мода: Watermark, TargetHud, SpotifyHud, LiveLyrics, Cooldowns, Binds, Potions,
 * ArmorHud, Keystrokes, ArrayList и Crosshair.
 *
 * Позиции берутся из HudModule (относительные координаты), поэтому всё, что двигается мышкой
 * в ClickGUI, сразу попадает в конфиг.
 */
public final class HudRenderer {
    private static final Identifier LAYER = Identifier.of("aclotel", "hud");

    // ---- состояние кадра
    private static DrawContext g;
    private static MinecraftClient mc;
    private static TextRenderer tr;
    private static Theme theme;
    private static int sw;
    private static int sh;
    private static boolean editor;
    private static float dt = 0.016f;
    private static long lastNanos;
    private static final Map<String, Float> ANIMS = new HashMap<>();

    // ---- TargetHud
    private static LivingEntity target;
    private static long targetHitAt;
    private static float targetFade;
    private static float shownHealth = -1f;
    private static int shownTargetId = -1;

    // ---- LiveLyrics
    private static String lyricPrev = "";
    private static float lyricFade = 1f;

    // ---- Crosshair
    private static float crossDyn;
    private static long crossLast;

    private HudRenderer() {
    }

    public static void init() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && entity instanceof LivingEntity living
                    && player == MinecraftClient.getInstance().player) {
                target = living;
                targetHitAt = System.currentTimeMillis();
            }
            return ActionResult.PASS;
        });

        HudElementRegistry.addLast(LAYER, (ctx, tickCounter) -> render(ctx));

        // Подменяем ванильный прицел кастомным, когда модуль Crosshair включён.
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (ctx, tickCounter) -> {
            Module m = AcLotelClient.modules().get("crosshair");
            if (m != null && m.isActive()) {
                renderCrosshair(ctx, m);
            } else {
                original.render(ctx, tickCounter);
            }
        });
    }

    // ================================================================== главный цикл

    private static void render(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) {
            return;
        }
        begin(ctx, client);

        boolean needSpotify = false;
        for (HudModule m : AcLotelClient.modules().hudModules()) {
            if (!m.isActive()) {
                continue;
            }
            switch (m.id()) {
                case "watermark" -> watermark(m);
                case "target_hud" -> targetHud(m);
                case "spotify_hud" -> {
                    needSpotify = true;
                    spotifyHud(m);
                }
                case "live_lyrics" -> {
                    needSpotify = true;
                    liveLyrics(m);
                }
                case "cooldowns" -> cooldowns(m);
                case "binds" -> binds(m);
                case "potions" -> potions(m);
                case "armor_hud" -> armorHud(m);
                case "keystrokes" -> keystrokes(m);
                case "array_list" -> arrayList(m);
                default -> {
                }
            }
        }
        if (needSpotify) {
            SpotifyService.INSTANCE.request();
        }
    }

    private static void begin(DrawContext ctx, MinecraftClient client) {
        g = ctx;
        mc = client;
        tr = client.textRenderer;
        theme = AcLotelClient.modules().theme();
        sw = client.getWindow().getScaledWidth();
        sh = client.getWindow().getScaledHeight();
        editor = client.currentScreen instanceof ClickGuiScreen;
        long now = System.nanoTime();
        dt = lastNanos == 0 ? 0.016f : Math.min(0.1f, (now - lastNanos) / 1_000_000_000f);
        lastNanos = now;
    }

    // ================================================================== редактор HUD

    /** Рамки и подписи вокруг HUD-элементов, пока открыт ClickGUI (их можно перетаскивать мышкой). */
    public static void drawEditorOverlay(DrawContext ctx, int mouseX, int mouseY, HudModule dragging) {
        MinecraftClient client = MinecraftClient.getInstance();
        Theme th = AcLotelClient.modules().theme();
        TextRenderer font = client.textRenderer;
        int w = client.getWindow().getScaledWidth();
        int h = client.getWindow().getScaledHeight();
        for (HudModule m : AcLotelClient.modules().hudModules()) {
            if (!m.isActive()) {
                continue;
            }
            int x = m.x(w);
            int y = m.y(h);
            boolean hover = m == dragging || (dragging == null && m.contains(mouseX, mouseY, w, h));
            RenderUtil.border(ctx, x - 2, y - 2, m.width() + 4, m.height() + 4, 3, th.accent(hover ? 255 : 105));
            int ly = y - 12 >= 1 ? y - 12 : y + m.height() + 4;
            ctx.drawText(font, m.name(), x, ly, hover ? RenderUtil.WHITE : RenderUtil.DIM, true);
        }
    }

    // ================================================================== хелперы

    private static void size(HudModule m, int w, int h) {
        if (m.width() != w || m.height() != h) {
            m.setSize(w, h);
        }
    }

    private static void panel(int x, int y, int w, int h, float fade) {
        RenderUtil.glass(g, x, y, w, h, 5,
                RenderUtil.mulAlpha(RenderUtil.glassBg(theme, 0), fade),
                RenderUtil.mulAlpha(theme.accent(170), fade));
    }

    private static int accentText() {
        return RenderUtil.lerp(theme.accent(255), RenderUtil.WHITE, 0.35f);
    }

    private static float approach(String key, float goal, float speed) {
        float v = ANIMS.getOrDefault(key, goal);
        v += (goal - v) * Math.min(1f, dt * speed);
        ANIMS.put(key, v);
        return v;
    }

    private static boolean bool(Module m, String id, boolean def) {
        try {
            Setting<?> s = m.setting(id);
            return s instanceof BooleanSetting b ? b.get() : def;
        } catch (IllegalArgumentException e) {
            return def;
        }
    }

    private static double num(Module m, String id, double def) {
        try {
            Setting<?> s = m.setting(id);
            return s instanceof NumberSetting n ? n.get() : def;
        } catch (IllegalArgumentException e) {
            return def;
        }
    }

    private static String mode(Module m, String id, String def) {
        try {
            Setting<?> s = m.setting(id);
            return s instanceof ModeSetting ms ? ms.get() : def;
        } catch (IllegalArgumentException e) {
            return def;
        }
    }

    private static int color(Module m, String id, int def) {
        try {
            Setting<?> s = m.setting(id);
            return s instanceof ColorSetting c ? (0xFF000000 | c.get()) : def;
        } catch (IllegalArgumentException e) {
            return def;
        }
    }

    private static String roman(int n) {
        String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n >= 1 && n <= 10 ? r[n] : String.valueOf(n);
    }

    private static String clock(int ticks) {
        int s = Math.max(0, ticks / 20);
        return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }

    // ================================================================== Watermark

    private static void watermark(HudModule m) {
        String brand = "AcLoTeL Visual";
        StringBuilder sb = new StringBuilder(brand);
        if (bool(m, "show_name", true)) {
            sb.append(" | ").append(mc.getSession().getUsername());
        }
        if (bool(m, "show_fps", true)) {
            sb.append(" | ").append(mc.getCurrentFps()).append(" FPS");
        }
        String text = sb.toString();
        int w = 5 + 12 + 5 + tr.getWidth(text) + 7;
        int h = 20;
        size(m, w, h);
        int x = m.x(sw);
        int y = m.y(sh);
        panel(x, y, w, h, 1f);
        RenderUtil.drawIcon(g, x + 5, y + 4, 12);
        int tx = x + 22;
        int ty = y + 6;
        RenderUtil.text(g, brand, tx, ty, accentText());
        RenderUtil.text(g, text.substring(brand.length()), tx + tr.getWidth(brand), ty, RenderUtil.WHITE);
    }

    // ================================================================== TargetHud

    private static void targetHud(HudModule m) {
        long hold = (long) (num(m, "hold_time", 4.0) * 1000.0);
        LivingEntity t = target;
        boolean fresh = t != null && t.isAlive() && !t.isRemoved()
                && System.currentTimeMillis() - targetHitAt < hold;
        float goal = (fresh || editor) ? 1f : 0f;
        targetFade += (goal - targetFade) * Math.min(1f, dt * 10f);
        int w = 140;
        int h = 46;
        size(m, w, h);
        if (targetFade < 0.06f) {
            return;
        }
        LivingEntity e = fresh ? t : mc.player;
        if (e == null) {
            return;
        }
        if (e.getId() != shownTargetId) {
            shownTargetId = e.getId();
            shownHealth = e.getHealth();
        }
        shownHealth += (e.getHealth() - shownHealth) * Math.min(1f, dt * 8f);

        float f = targetFade;
        int x = m.x(sw);
        int y = m.y(sh);
        panel(x, y, w, h, f);

        // аватар-буква (работает и для игроков, и для мобов)
        String name = e.getName().getString();
        int ax = x + 6;
        int ay = y + 7;
        RenderUtil.rect(g, ax, ay, 32, 32, 4, RenderUtil.mulAlpha(RenderUtil.alpha(RenderUtil.PURPLE_CARD, 210), f));
        RenderUtil.border(g, ax, ay, 32, 32, 4, RenderUtil.mulAlpha(theme.accent(120), f));
        String letter = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT);
        var ms = g.getMatrices();
        ms.pushMatrix();
        ms.translate(ax + 16 - tr.getWidth(letter), ay + 7);
        ms.scale(2f, 2f);
        g.drawText(tr, letter, 0, 0, RenderUtil.mulAlpha(RenderUtil.WHITE, f), true);
        ms.popMatrix();

        // имя
        g.drawText(tr, tr.trimToWidth(name, w - 52), x + 44, y + 8, RenderUtil.mulAlpha(RenderUtil.WHITE, f), true);

        // полоса здоровья
        float max = Math.max(1f, e.getMaxHealth());
        float frac = Math.max(0f, Math.min(1f, shownHealth / max));
        int bx = x + 44;
        int by = y + 22;
        int bw = w - 52;
        RenderUtil.rect(g, bx, by, bw, 5, 2, RenderUtil.mulAlpha(0x80000000, f));
        if (frac > 0.001f) {
            int fw = Math.max(4, Math.round(bw * frac));
            int col = RenderUtil.lerp(0xFFFF4D4D, 0xFF4DFF88, frac);
            RenderUtil.rect(g, bx, by, fw, 5, 2, RenderUtil.mulAlpha(col, f));
        }

        float absorb = e.getAbsorptionAmount();
        String hp = String.format(Locale.ROOT, "%.1f HP", e.getHealth() + absorb);
        int hpColor = absorb > 0f ? 0xFFFFD24D : RenderUtil.DIM;
        g.drawText(tr, hp, bx, y + 31, RenderUtil.mulAlpha(hpColor, f), true);
    }

    // ================================================================== SpotifyHud

    private static void spotifyHud(HudModule m) {
        SpotifyService.Snapshot s = SpotifyService.INSTANCE.snapshot();
        String l1;
        String l2;
        if (!SpotifyService.isSupported()) {
            l1 = "Spotify";
            l2 = "Только Windows";
        } else if (!s.hasTrack()) {
            l1 = "Spotify";
            l2 = editor ? "Здесь будет трек" : "Ничего не играет";
        } else {
            l1 = s.title();
            l2 = s.playing() ? s.artist() : s.artist() + " (пауза)";
        }
        int w = Math.max(120, Math.min(210, Math.max(tr.getWidth(l1), tr.getWidth(l2)) + 34));
        int h = 30;
        size(m, w, h);
        int x = m.x(sw);
        int y = m.y(sh);
        panel(x, y, w, h, 1f);

        // мини-эквалайзер
        boolean live = s.hasTrack() && s.playing();
        double time = System.nanoTime() / 1_000_000_000.0;
        for (int i = 0; i < 3; i++) {
            int bh = live ? 4 + (int) Math.round(10 * (0.5 + 0.5 * Math.sin(time * (3.0 + i * 1.3) + i * 2.0))) : 4;
            int bx = x + 7 + i * 5;
            g.fill(bx, y + 21 - bh, bx + 3, y + 21, theme.accent(live ? 255 : 120));
        }

        int tx = x + 26;
        int maxW = w - 32;
        g.drawText(tr, tr.trimToWidth(l1, maxW), tx, y + 4, RenderUtil.WHITE, true);
        g.drawText(tr, tr.trimToWidth(l2, maxW), tx, y + 14, RenderUtil.DIM, true);

        if (s.hasTrack() && s.durationMs() > 0) {
            float p = Math.max(0f, Math.min(1f, s.positionMs() / (float) s.durationMs()));
            int px = tx;
            int pw = w - 32;
            g.fill(px, y + 25, px + pw, y + 27, 0x66000000);
            g.fill(px, y + 25, px + Math.round(pw * p), y + 27, theme.accent(255));
        }
    }

    // ================================================================== LiveLyrics

    private static void liveLyrics(HudModule m) {
        int w = 220;
        int h = 36;
        size(m, w, h);
        SpotifyService.Snapshot s = SpotifyService.INSTANCE.snapshot();
        String cur;
        String next = "";
        if (!SpotifyService.isSupported()) {
            cur = "LiveLyrics работает только на Windows";
        } else if (!s.hasTrack()) {
            if (!editor) {
                return;
            }
            cur = "Здесь будет текст песни";
            next = "LiveLyrics";
        } else {
            switch (s.lyricsState()) {
                case SpotifyService.STATE_LOADING -> cur = "Загрузка текста...";
                case SpotifyService.STATE_OK -> {
                    long pos = s.positionMs() + (long) (num(m, "offset", 0.0) * 1000.0);
                    int i = s.lineIndex(pos);
                    cur = i >= 0 ? s.lyrics().get(i).text() : "...";
                    if (cur.isEmpty()) {
                        cur = "...";
                    }
                    if (i + 1 < s.lyrics().size()) {
                        next = s.lyrics().get(i + 1).text();
                    }
                }
                default -> cur = "Текст не найден";
            }
        }

        if (!cur.equals(lyricPrev)) {
            lyricPrev = cur;
            lyricFade = 0f;
        }
        lyricFade = Math.min(1f, lyricFade + dt * 6f);

        int x = m.x(sw);
        int y = m.y(sh);
        panel(x, y, w, h, 1f);
        int cx = x + w / 2;
        String shownCur = tr.trimToWidth(cur, w - 16);
        RenderUtil.textCentered(g, shownCur, cx, y + 7, RenderUtil.mulAlpha(RenderUtil.WHITE, 0.3f + 0.7f * lyricFade));
        if (!next.isEmpty()) {
            RenderUtil.textCentered(g, tr.trimToWidth(next, w - 16), cx, y + 21, RenderUtil.DARK_DIM);
        }
    }

    // ================================================================== Cooldowns

    private record CooldownRow(ItemStack stack, float progress) {
    }

    private static void cooldowns(HudModule m) {
        List<CooldownRow> rows = new ArrayList<>();
        Set<Item> seen = new HashSet<>();
        var manager = mc.player.getItemCooldownManager();
        PlayerInventory inv = mc.player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack st = inv.getStack(i);
            if (st.isEmpty() || !seen.add(st.getItem())) {
                continue;
            }
            float p = manager.getCooldownProgress(st, 0f);
            if (p > 0f) {
                rows.add(new CooldownRow(st, p));
            }
        }
        int w = 124;
        if (rows.isEmpty()) {
            size(m, 100, 24);
            if (!editor) {
                return;
            }
            int x = m.x(sw);
            int y = m.y(sh);
            panel(x, y, 100, 24, 1f);
            RenderUtil.text(g, "Нет кулдаунов", x + 8, y + 8, RenderUtil.DIM);
            return;
        }
        int h = 16 + rows.size() * 18 + 2;
        size(m, w, h);
        int x = m.x(sw);
        int y = m.y(sh);
        panel(x, y, w, h, 1f);
        RenderUtil.text(g, "Cooldowns", x + 7, y + 5, accentText());
        g.fill(x + 6, y + 15, x + w - 6, y + 16, theme.accent(60));
        for (int i = 0; i < rows.size(); i++) {
            CooldownRow r = rows.get(i);
            int iy = y + 17 + i * 18;
            g.drawItem(r.stack(), x + 6, iy);
            String pct = Math.round(r.progress() * 100f) + "%";
            RenderUtil.textRight(g, pct, x + w - 7, iy + 1, RenderUtil.DIM);
            g.drawText(tr, tr.trimToWidth(r.stack().getName().getString(), w - 28 - tr.getWidth(pct) - 6),
                    x + 26, iy + 1, RenderUtil.WHITE, true);
            int bw = w - 34;
            g.fill(x + 26, iy + 12, x + 26 + bw, iy + 14, 0x66000000);
            g.fill(x + 26, iy + 12, x + 26 + Math.round(bw * r.progress()), iy + 14, theme.accent(255));
        }
    }

    // ================================================================== Binds

    private static void binds(HudModule m) {
        List<Module> bound = new ArrayList<>();
        for (Module mod : AcLotelClient.modules().all()) {
            if (mod.key() != Keys.NONE) {
                bound.add(mod);
            }
        }
        bound.sort(Comparator.comparing(Module::name));
        if (bound.isEmpty()) {
            size(m, 100, 24);
            if (!editor) {
                return;
            }
            int x = m.x(sw);
            int y = m.y(sh);
            panel(x, y, 100, 24, 1f);
            RenderUtil.text(g, "Нет биндов", x + 8, y + 8, RenderUtil.DIM);
            return;
        }
        int maxW = tr.getWidth("Binds");
        for (Module mod : bound) {
            maxW = Math.max(maxW, tr.getWidth(mod.name()) + 10 + tr.getWidth(KeyNames.of(mod.key())));
        }
        int w = Math.max(100, maxW + 16);
        int h = 17 + bound.size() * 12 + 3;
        size(m, w, h);
        int x = m.x(sw);
        int y = m.y(sh);
        panel(x, y, w, h, 1f);
        RenderUtil.text(g, "Binds", x + 7, y + 5, accentText());
        g.fill(x + 6, y + 15, x + w - 6, y + 16, theme.accent(60));
        for (int i = 0; i < bound.size(); i++) {
            Module mod = bound.get(i);
            int ry = y + 19 + i * 12;
            boolean on = mod.isActive();
            RenderUtil.text(g, mod.name(), x + 7, ry, on ? RenderUtil.WHITE : RenderUtil.DARK_DIM);
            RenderUtil.textRight(g, KeyNames.of(mod.key()), x + w - 7, ry, on ? theme.accent(255) : RenderUtil.DARK_DIM);
        }
    }

    // ================================================================== Potions

    private static void potions(HudModule m) {
        List<StatusEffectInstance> effects = new ArrayList<>(mc.player.getStatusEffects());
        effects.sort(Comparator.comparingInt((StatusEffectInstance e) -> e.isInfinite() ? Integer.MAX_VALUE : e.getDuration())
                .reversed());
        if (effects.isEmpty()) {
            size(m, 110, 24);
            if (!editor) {
                return;
            }
            int x = m.x(sw);
            int y = m.y(sh);
            panel(x, y, 110, 24, 1f);
            RenderUtil.text(g, "Нет эффектов", x + 8, y + 8, RenderUtil.DIM);
            return;
        }
        int maxW = tr.getWidth("Potions");
        List<String> names = new ArrayList<>();
        List<String> times = new ArrayList<>();
        for (StatusEffectInstance e : effects) {
            String n = e.getEffectType().value().getName().getString() + " " + roman(e.getAmplifier() + 1);
            String t = e.isInfinite() ? "--:--" : clock(e.getDuration());
            names.add(n);
            times.add(t);
            maxW = Math.max(maxW, 18 + tr.getWidth(n) + 10 + tr.getWidth(t));
        }
        int w = Math.max(110, maxW + 14);
        int h = 17 + effects.size() * 16 + 3;
        size(m, w, h);
        int x = m.x(sw);
        int y = m.y(sh);
        panel(x, y, w, h, 1f);
        RenderUtil.text(g, "Potions", x + 7, y + 5, accentText());
        g.fill(x + 6, y + 15, x + w - 6, y + 16, theme.accent(60));
        for (int i = 0; i < effects.size(); i++) {
            StatusEffectInstance e = effects.get(i);
            int ry = y + 18 + i * 16;
            Identifier id = e.getEffectType().getKey().map(k -> k.getValue()).orElse(null);
            if (id != null) {
                g.drawGuiTexture(RenderPipelines.GUI_TEXTURED,
                        Identifier.of(id.getNamespace(), "mob_effect/" + id.getPath()), x + 6, ry, 14, 14);
            }
            boolean low = !e.isInfinite() && e.getDuration() < 200;
            RenderUtil.text(g, names.get(i), x + 24, ry + 3, RenderUtil.WHITE);
            RenderUtil.textRight(g, times.get(i), x + w - 7, ry + 3, low ? 0xFFFF6B6B : RenderUtil.DIM);
        }
    }

    // ================================================================== ArmorHud

    private static void armorHud(HudModule m) {
        String d = mode(m, "durability", "");
        boolean bar = "Полоска".equals(d);
        boolean pct = "Проценты".equals(d);
        int w = 76;
        int h = pct ? 27 : (bar ? 22 : 20);
        size(m, w, h);
        int x = m.x(sw);
        int y = m.y(sh);
        panel(x, y, w, h, 1f);
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < slots.length; i++) {
            int sx = x + 4 + i * 18;
            ItemStack st = mc.player.getEquippedStack(slots[i]);
            if (st.isEmpty()) {
                RenderUtil.border(g, sx + 1, y + 2, 16, 16, 2, RenderUtil.alpha(RenderUtil.WHITE, 40));
                continue;
            }
            g.drawItem(st, sx + 1, y + 2);
            if (st.isDamageable() && st.getMaxDamage() > 0 && (bar || pct)) {
                float f = 1f - st.getDamage() / (float) st.getMaxDamage();
                f = Math.max(0f, Math.min(1f, f));
                int col = RenderUtil.lerp(0xFFFF4D4D, 0xFF4DFF88, f);
                if (bar) {
                    g.fill(sx + 1, y + 19, sx + 17, y + 21, 0x80000000);
                    g.fill(sx + 1, y + 19, sx + 1 + Math.round(16 * f), y + 21, col);
                } else {
                    String s = Math.round(f * 100f) + "%";
                    var ms = g.getMatrices();
                    ms.pushMatrix();
                    ms.translate(sx + 9 - tr.getWidth(s) * 0.25f, y + 19);
                    ms.scale(0.5f, 0.5f);
                    g.drawText(tr, s, 0, 0, col, true);
                    ms.popMatrix();
                }
            }
        }
    }

    // ================================================================== Keystrokes

    private static void keystrokes(HudModule m) {
        size(m, 64, 64);
        int x = m.x(sw);
        int y = m.y(sh);
        GameOptions o = mc.options;
        keyTile("W", o.forwardKey.isPressed(), x + 22, y, 20, 20);
        keyTile("A", o.leftKey.isPressed(), x, y + 22, 20, 20);
        keyTile("S", o.backKey.isPressed(), x + 22, y + 22, 20, 20);
        keyTile("D", o.rightKey.isPressed(), x + 44, y + 22, 20, 20);
        keyTile("ЛКМ", o.attackKey.isPressed(), x, y + 44, 31, 20);
        keyTile("ПКМ", o.useKey.isPressed(), x + 33, y + 44, 31, 20);
    }

    private static void keyTile(String label, boolean down, int x, int y, int w, int h) {
        float a = approach("ks:" + label, down ? 1f : 0f, 14f);
        int bg = RenderUtil.lerp(RenderUtil.glassBg(theme, -10), theme.accent(190), a);
        RenderUtil.rect(g, x, y, w, h, 4, bg);
        RenderUtil.border(g, x, y, w, h, 4, RenderUtil.lerp(theme.accent(110), theme.accent(255), a));
        RenderUtil.textCentered(g, label, x + w / 2, y + (h - 9) / 2 + 1, RenderUtil.lerp(RenderUtil.DIM, RenderUtil.WHITE, a));
    }

    // ================================================================== ArrayList

    private static void arrayList(HudModule m) {
        boolean sort = bool(m, "sort", true);
        List<Module> mods = new ArrayList<>();
        Map<Module, Float> alpha = new HashMap<>();
        for (Module mod : AcLotelClient.modules().all()) {
            if (mod.category() == Category.INTERFACE) {
                continue;
            }
            float a = approach("al:" + mod.id(), mod.isActive() ? 1f : 0f, 12f);
            if (a > 0.04f) {
                mods.add(mod);
                alpha.put(mod, a);
            }
        }
        if (mods.isEmpty()) {
            size(m, 90, 80);
            if (!editor) {
                return;
            }
            int x = m.x(sw);
            int y = m.y(sh);
            panel(x, y, 90, 20, 1f);
            RenderUtil.text(g, "ArrayList", x + 8, y + 6, RenderUtil.DIM);
            return;
        }
        if (sort) {
            mods.sort(Comparator.comparingInt((Module mod) -> -tr.getWidth(mod.name())));
        }
        int maxW = 0;
        for (Module mod : mods) {
            maxW = Math.max(maxW, tr.getWidth(mod.name()));
        }
        int w = maxW + 10;
        int rowH = 11;
        int h = mods.size() * rowH;
        size(m, w, h);
        int x = m.x(sw);
        int y = m.y(sh);
        int textColor = accentText();
        for (int i = 0; i < mods.size(); i++) {
            Module mod = mods.get(i);
            float a = alpha.get(mod);
            int tw = tr.getWidth(mod.name());
            int slide = Math.round((1f - a) * 12f);
            int ry = y + i * rowH;
            int left = x + w - tw - 8 + slide;
            g.fill(left, ry, x + w + slide, ry + rowH, RenderUtil.mulAlpha(RenderUtil.glassBg(theme, -15), a));
            g.fill(x + w - 2 + slide, ry, x + w + slide, ry + rowH, RenderUtil.mulAlpha(theme.accent(255), a));
            g.drawText(tr, mod.name(), left + 3, ry + 1, RenderUtil.mulAlpha(textColor, Math.max(a, 0.1f)), true);
        }
    }

    // ================================================================== Crosshair

    private static void renderCrosshair(DrawContext ctx, Module m) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || !client.options.getPerspective().isFirstPerson()) {
            return;
        }
        long now = System.nanoTime();
        float step = crossLast == 0 ? 0.016f : Math.min(0.1f, (now - crossLast) / 1_000_000_000f);
        crossLast = now;

        int size = (int) Math.round(num(m, "size", 6.0));
        int gap = (int) Math.round(num(m, "gap", 3.0));
        if (bool(m, "dynamic", true)) {
            Vec3d v = client.player.getVelocity();
            double horizontal = Math.sqrt(v.x * v.x + v.z * v.z);
            float goal = (float) Math.min(6.0, horizontal * 18.0) + (client.player.isOnGround() ? 0f : 2f);
            crossDyn += (goal - crossDyn) * Math.min(1f, step * 12f);
        } else {
            crossDyn = 0f;
        }
        int g2 = gap + Math.round(crossDyn);
        int col = color(m, "color", 0xFFFFFFFF);

        // центр совпадает с ванильным прицелом
        int cx = (client.getWindow().getScaledWidth() - 1) / 2;
        int cy = (client.getWindow().getScaledHeight() - 1) / 2;

        int[][] bars = {
                {cx, cy - g2 - size, cx + 1, cy - g2},
                {cx, cy + 1 + g2, cx + 1, cy + 1 + g2 + size},
                {cx - g2 - size, cy, cx - g2, cy + 1},
                {cx + 1 + g2, cy, cx + 1 + g2 + size, cy + 1}
        };
        for (int[] b : bars) {
            ctx.fill(b[0] - 1, b[1] - 1, b[2] + 1, b[3] + 1, 0x90000000);
        }
        for (int[] b : bars) {
            ctx.fill(b[0], b[1], b[2], b[3], col);
        }
    }
}
