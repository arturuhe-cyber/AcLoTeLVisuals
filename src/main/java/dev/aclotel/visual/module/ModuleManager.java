package dev.aclotel.visual.module;

import dev.aclotel.visual.module.setting.BooleanSetting;
import dev.aclotel.visual.module.setting.ColorSetting;
import dev.aclotel.visual.module.setting.ModeSetting;
import dev.aclotel.visual.module.setting.NumberSetting;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ModuleManager {
    private final Map<String, Module> modules = new LinkedHashMap<>();
    private final List<HudModule> hudModules = new ArrayList<>();
    private final Theme theme = new Theme();

    public ModuleManager() {
        // --- INTERFACE (HUD) ---
        HudModule wm = addHud(new HudModule("watermark", "Watermark", "Плашка AcLoTeL Visual с ником, FPS и логотипом", true, 0.01, 0.015));
        wm.add(new BooleanSetting("show_name", "Показывать ник", true));
        wm.add(new BooleanSetting("show_fps", "Показывать FPS", true));

        HudModule th = addHud(new HudModule("target_hud", "TargetHud", "Карточка с HP и именем выбранной цели", true, 0.56, 0.42));
        th.add(new NumberSetting("hold_time", "Время удержания (сек)", 4.0, 1.0, 10.0, 0.5));

        addHud(new HudModule("spotify_hud", "SpotifyHud", "Виджет текущего трека из Spotify", true, 0.01, 0.78));
        HudModule lyrics = addHud(new HudModule("live_lyrics", "LiveLyrics", "Синхронизированный текст песни Spotify", true, 0.01, 0.86));
        lyrics.add(new NumberSetting("offset", "Сдвиг текста (сек)", 0.0, -5.0, 5.0, 0.2));

        addHud(new HudModule("cooldowns", "Cooldowns", "Таймеры кулдаунов предметов (пёрл, яблоко, щит)", true, 0.01, 0.35));
        addHud(new HudModule("binds", "Binds", "Список активных забинженных модулей", true, 0.01, 0.48));
        addHud(new HudModule("potions", "Potions", "Активные эффекты зелий с таймерами", true, 0.01, 0.60));

        HudModule armor = addHud(new HudModule("armor_hud", "ArmorHud", "Надетая броня и индикатор прочности", true, 0.58, 0.92));
        armor.add(new ModeSetting("durability", "Прочность", "Полоска", "Полоска", "Проценты", "Выкл"));

        addHud(new HudModule("keystrokes", "Keystrokes", "Отображение нажатий клавиш WASD и ЛКМ/ПКМ", true, 0.01, 0.12));

        HudModule al = addHud(new HudModule("array_list", "ArrayList", "Список включённых функций в углу экрана", true, 0.88, 0.015));
        al.add(new BooleanSetting("sort", "Сортировать по длине", true));

        Module ch = add(new Module("crosshair", "Crosshair", Category.INTERFACE, "Кастомный динамический прицел по центру", false));
        ch.add(new NumberSetting("size", "Длина линий", 6.0, 2.0, 14.0, 1.0));
        ch.add(new NumberSetting("gap", "Зазор в центре", 3.0, 0.0, 10.0, 1.0));
        ch.add(new BooleanSetting("dynamic", "Динамический при движении", true));
        ch.add(new ColorSetting("color", "Цвет прицела", 0xFFFFFF));

        // --- VISUALS ---
        add(new Module("target_esp", "TargetEsp", Category.VISUALS, "Вращающееся неоновое кольцо вокруг цели", true));
        add(new Module("jump_circle", "JumpCircle", Category.VISUALS, "Светящиеся круги под ногами при прыжке", true));
        add(new Module("trails", "Trails", Category.VISUALS, "Плавный неоновый 3D-шлейф за игроком", true));
        add(new Module("hit_particles", "HitParticles", Category.VISUALS, "Частицы-снежинки при ударе по сущности", true));
        add(new Module("china_hat", "ChinaHat", Category.VISUALS, "Неоновая шляпа над головой (видно в F5)", false));
        add(new Module("custom_hitbox", "CustomHitBox", Category.VISUALS, "Неоновые 3D-рамки вокруг сущностей", false));

        // --- WORLD ---
        add(new Module("fullbright", "Fullbright", Category.WORLD, "Максимальная яркость в темноте и пещерах", true));
        add(new Module("no_render", "NoRender", Category.WORLD, "Убирает тошноту, слепоту и темноту", true));

        // --- HELPER ---
        add(new Module("auto_sprint", "AutoSprint", Category.HELPER, "Автоматический спринт при движении вперёд", true));
        add(new Module("optimization", "Optimization", Category.HELPER, "Оптимизация FPS: отключает лишние частицы и эффекты", true));
    }

    private Module add(Module m) {
        modules.put(m.id(), m);
        return m;
    }

    private HudModule addHud(HudModule m) {
        modules.put(m.id(), m);
        hudModules.add(m);
        return m;
    }

    public Theme theme() { return theme; }
    public Module get(String id) { return modules.get(id); }
    public List<Module> all() { return new ArrayList<>(modules.values()); }
    public List<HudModule> hudModules() { return hudModules; }

    public List<Module> byCategory(Category cat) {
        List<Module> res = new ArrayList<>();
        for (Module m : modules.values()) {
            if (m.category() == cat) res.add(m);
        }
        return res;
    }
}
