package dev.aclotel;

import java.util.List;

public final class Modules {
    // Вкладка Render
    public static final Module NO_RENDER = new Module("NoRender", "Render", "Убирает лишние эффекты огня, тряски и тумана", true);
    public static final Module FULLBRIGHT = new Module("Fullbright", "Render", "Максимальная яркость в темноте и пещерах", false);
    public static final Module CROSSHAIR = new Module("Crosshair", "Render", "Кастомный динамический прицел по центру экрана", false);
    public static final Module VIEW_MODEL = new Module("ViewModel", "Render", "Изменяет положение и размер рук в кадре", false);
    public static final Module TARGET_ESP = new Module("TargetEsp", "Render", "Отображает вращающееся кольцо вокруг цели", true);
    public static final Module UI_MODULE = new Module("UI", "Render", "Включает отображение клиентского интерфейса", true);
    public static final Module ASPECT_RATIO = new Module("Aspect Ratio", "Render", "Меняет соотношение сторон экрана (растяг)", true);
    public static final Module CUSTOM_HITBOX = new Module("CustomHitBox", "Render", "Красивая неоновая обводка хитбоксов сущностей", false);
    public static final Module CHINA_HAT = new Module("ChinaHat", "Render", "Добавляет стильную неоновую шляпу над головой", false);
    public static final Module JUMP_CIRCLE = new Module("JumpCircle", "Render", "Рисует светящиеся круги под ногами при прыжке", false);

    // Вкладка Hud
    public static final Module WATERMARK = new Module("Watermark", "Hud", "Плашка AcLoTeL Visual с ником и аксолотлем", true);
    public static final Module TARGET_HUD = new Module("TargetHud", "Hud", "Карточка с HP, броней и скином выбранной цели", true);
    public static final Module ARRAY_LIST = new Module("ArrayList", "Hud", "Список всех включённых модулей в углу экрана", true);
    public static final Module SPOTIFY_HUD = new Module("SpotifyHud", "Hud", "Музыкальный виджет с живым текстом песни", true);
    public static final Module LYRICS = new Module("LiveLyrics", "Hud", "Синхронизированный текст трека в Spotify-виджете", true);

    // Вкладка Utility
    public static final Module ITEM_PHYSICS = new Module("ItemPhysics", "Utility", "Добавляет физику предметам при падении на землю", true);
    public static final Module TRAILS = new Module("Trails", "Utility", "Оставляет плавный неоновый шлейф за игроком", true);
    public static final Module HIT_PARTICLES = new Module("HitParticles", "Utility", "Создаёт частицы-снежинки при ударе по цели", true);
    public static final Module AUTO_SPRINT = new Module("AutoSprint", "Utility", "Автоматически включает бег при движении вперёд", false);

    // Вкладка Theme
    public static final Module SNOW_EFFECT = new Module("MenuSnow", "Theme", "Плавный снегопад внутри меню и на фоне", true);
    public static final Module GLOW_ACCENT = new Module("NeonGlow", "Theme", "Мягкое фиолетово-синее свечение панелей", true);

    public static final List<Module> ALL = List.of(
            NO_RENDER, FULLBRIGHT, CROSSHAIR, VIEW_MODEL, TARGET_ESP,
            UI_MODULE, ASPECT_RATIO, CUSTOM_HITBOX, CHINA_HAT, JUMP_CIRCLE,
            WATERMARK, TARGET_HUD, ARRAY_LIST, SPOTIFY_HUD, LYRICS,
            ITEM_PHYSICS, TRAILS, HIT_PARTICLES, AUTO_SPRINT,
            SNOW_EFFECT, GLOW_ACCENT
    );

    // Настройки ползунков
    public static float snowDensity = 90f;
    public static float ringSpeed = 1.2f;
    public static float aspectValue = 1.77f;
    public static int accentColor = 0xFF3B66FF; // Сине-фиолетовый акцент

    private Modules() {}
}
