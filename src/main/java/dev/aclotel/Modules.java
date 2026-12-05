package dev.aclotel;

import java.util.List;

public final class Modules {
    // --- ВКЛЮЧЕНЫ (true) — основные визуалы и HUD ---
    public static final Module UI_MODULE = new Module("UI", "Render", "Главный переключатель интерфейса", true);
    public static final Module WATERMARK = new Module("Watermark", "Hud", "Плашка AcLoTeL Visual с ником и аксолотлем", true);
    public static final Module TARGET_HUD = new Module("TargetHud", "Hud", "Карточка с HP и скином цели при наведении", true);
    public static final Module TARGET_ESP = new Module("TargetEsp", "Render", "Вращающееся 3D-кольцо вокруг цели", true);
    public static final Module JUMP_CIRCLE = new Module("JumpCircle", "Render", "Светящиеся круги под ногами при прыжке", true);
    public static final Module TRAILS = new Module("Trails", "Utility", "Неоновый 3D-шлейф за игроком", true);
    public static final Module HIT_PARTICLES = new Module("HitParticles", "Utility", "Снежинки при ударе по сущности", true);
    public static final Module SPOTIFY_HUD = new Module("SpotifyHud", "Hud", "Виджет текущего трека из Spotify", true);
    public static final Module LYRICS = new Module("LiveLyrics", "Hud", "Живой текст песни в виджете Spotify", true);
    public static final Module SNOW_EFFECT = new Module("MenuSnow", "Theme", "Снегопад в окне с аксолотлем", true);
    public static final Module GLOW_ACCENT = new Module("NeonGlow", "Theme", "Неоновая подсветка рамок", true);
    public static final Module NO_RENDER = new Module("NoRender", "Render", "Убирает тошноту и слепоту с экрана", true);

    // --- ВЫКЛЮЧЕНЫ (false) — включай по желанию ---
    public static final Module ARRAY_LIST = new Module("ArrayList", "Hud", "Список включённых функций справа сверху", false);
    public static final Module FULLBRIGHT = new Module("Fullbright", "Render", "Ночное зрение в темноте", false);
    public static final Module AUTO_SPRINT = new Module("AutoSprint", "Utility", "Автоматический бег", false);
    public static final Module CROSSHAIR = new Module("Crosshair", "Render", "Кастомный прицел", false);
    public static final Module CHINA_HAT = new Module("ChinaHat", "Render", "Неоновая шляпа над головой (видно в F5)", false);
    public static final Module CUSTOM_HITBOX = new Module("CustomHitBox", "Render", "Неоновые рамки вокруг мобов и игроков", false);
    public static final Module VIEW_MODEL = new Module("ViewModel", "Render", "Смещение рук", false);
    public static final Module ASPECT_RATIO = new Module("Aspect Ratio", "Render", "Растяг экрана", false);
    public static final Module ITEM_PHYSICS = new Module("ItemPhysics", "Utility", "Физика предметов", false);

    public static final List<Module> ALL = List.of(
            NO_RENDER, FULLBRIGHT, CROSSHAIR, VIEW_MODEL, TARGET_ESP,
            UI_MODULE, ASPECT_RATIO, CUSTOM_HITBOX, CHINA_HAT, JUMP_CIRCLE,
            WATERMARK, TARGET_HUD, ARRAY_LIST, SPOTIFY_HUD, LYRICS,
            ITEM_PHYSICS, TRAILS, HIT_PARTICLES, AUTO_SPRINT,
            SNOW_EFFECT, GLOW_ACCENT
    );

    // Настройки эффектов и цвета
    public static float snowDensity = 90f;
    public static float ringSpeed = 1.2f;
    public static float aspectValue = 1.33f;
    public static int accentColor = 0xFF3B66FF; // Сине-фиолетовый неон

    private Modules() {}
}
