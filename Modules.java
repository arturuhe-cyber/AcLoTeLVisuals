package dev.aclotel;

import java.util.ArrayList;
import java.util.List;

public final class Modules {
    public static final List<Module> ALL = new ArrayList<>();

    public static final Module WATERMARK    = add("Watermark", "HUD");
    public static final Module TARGET_HUD   = add("TargetHUD", "HUD");
    public static final Module ARRAY_LIST   = add("ArrayList", "HUD");
    public static final Module BETTER_CHAT  = add("BetterChat", "HUD");
    public static final Module TARGET_ESP   = add("TargetESP", "Visuals");
    public static final Module JUMP_CIRCLES = add("JumpCircles", "Visuals");
    public static final Module TRAILS       = add("Trails", "Particles");
    public static final Module HIT_PARTICLES= add("HitParticles", "Particles");
    public static final Module CUSTOM_SKY   = add("CustomSky", "World");
    public static final Module SNOWFALL     = add("Snowfall", "World");
    public static final Module SPOTIFY_HUD  = add("SpotifyHUD", "Music");
    public static final Module LYRICS       = add("Lyrics", "Music");

    // Слайдеры
    public static float snowDensity = 90f;   // кол-во снежинок
    public static float ringSpeed   = 1.0f;  // скорость кольца TargetESP
    public static float trailAmount = 3f;    // частиц шлейфа за тик

    private static Module add(String n, String c) {
        Module m = new Module(n, c, true);
        ALL.add(m);
        return m;
    }

    private Modules() {}
}
