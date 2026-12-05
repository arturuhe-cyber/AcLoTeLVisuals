package dev.aclotel;

import java.util.List;

public final class Modules {
    // Вкладка Interface (весь HUD и виджеты)
    public static final Module UI_MODULE = new Module("UI", "Interface", "Главный переключатель клиентского интерфейса", true);
    public static final Module WATERMARK = new Module("Watermark", "Interface", "Плашка AcLoTeL Visual с ником и аксолотлем", true);
    public static final Module TARGET_HUD = new Module("TargetHud", "Interface", "Карточка с HP и скином выбранной цели", true);
    public static final Module ARRAY_LIST = new Module("ArrayList", "Interface", "Список всех включённых модулей справа сверху", true);
    public static final Module SPOTIFY_HUD = new Module("SpotifyHud", "Interface", "Виджет текущего трека из Spotify", true);
    public static final Module LYRICS = new Module("LiveLyrics", "Interface", "Живой текст песни в виджете Spotify", true);
    public static final Module ARMOR_HUD = new Module("ArmorHud", "Interface", "Отображение надетой брони и прочности", true);
    public static final Module POTIONS_HUD = new Module("PotionsHud", "Interface", "Список активных эффектов зелий и таймеров", true);
    public static final Module KEYSTROKES = new Module("Keystrokes", "Interface", "Отображение нажатий клавиш WASD, ЛКМ и ПКМ", true);
    public static final Module CROSSHAIR = new Module("Crosshair", "Interface", "Кастомный динамический прицел по центру экрана", false);

    // Вкладка Visuals (3D-эффекты в мире)
    public static final Module TARGET_ESP = new Module("TargetEsp", "Visuals", "Двойное вращающееся 3D-кольцо вокруг цели", true);
    public static final Module JUMP_CIRCLE = new Module("JumpCircle", "Visuals", "Светящиеся круги под ногами при прыжке", true);
    public static final Module TRAILS = new Module("Trails", "Visuals", "Неоновый 3D-шлейф за игроком при движении", true);
    public static final Module HIT_PARTICLES = new Module("HitParticles", "Visuals", "Снежинки-частицы при ударе по сущности", true);
    public static final Module CHINA_HAT = new Module("ChinaHat", "Visuals", "Неоновая конусная шляпа над головой (видно в F5)", false);
    public static final Module CUSTOM_HITBOX = new Module("CustomHitBox", "Visuals", "Неоновые 3D-рамки вокруг игроков и мобов", false);

    // Вкладка Helper (помощники в игре)
    public static final Module FULLBRIGHT = new Module("Fullbright", "Helper", "Максимальная яркость в темноте и пещерах", true);
    public static final Module AUTO_SPRINT = new Module("AutoSprint", "Helper", "Автоматический бег при движении вперёд", true);
    public static final Module NO_RENDER = new Module("NoRender", "Helper", "Убирает тошноту, слепоту и темноту с экрана", true);
    public static final Module VIEW_MODEL = new Module("ViewModel", "Helper", "Изменяет положение рук в кадре", false);
    public static final Module ASPECT_RATIO = new Module("Aspect Ratio", "Helper", "Меняет соотношение сторон экрана", false);
    public static final Module ITEM_PHYSICS = new Module("ItemPhysics", "Helper", "Физика предметов на земле", false);

    // Вкладка Other (оформление меню)
    public static final Module SNOW_EFFECT = new Module("MenuSnow", "Other", "Плавный снегопад внутри меню", true);
    public static final Module GLOW_ACCENT = new Module("NeonGlow", "Other", "Неоновая подсветка рамок и виджетов", true);

    public static final List<Module> ALL = List.of(
            UI_MODULE, WATERMARK, TARGET_HUD, ARRAY_LIST, SPOTIFY_HUD,
            LYRICS, ARMOR_HUD, POTIONS_HUD, KEYSTROKES, CROSSHAIR,
            TARGET_ESP, JUMP_CIRCLE, TRAILS, HIT_PARTICLES, CHINA_HAT, CUSTOM_HITBOX,
            FULLBRIGHT, AUTO_SPRINT, NO_RENDER, VIEW_MODEL, ASPECT_RATIO, ITEM_PHYSICS,
            SNOW_EFFECT, GLOW_ACCENT
    );

    public static float snowDensity = 90f;
    public static float ringSpeed = 1.2f;
    public static float aspectValue = 1.33f;
    public static int accentColor = 0xFF3B66FF;

    private Modules() {}
}
