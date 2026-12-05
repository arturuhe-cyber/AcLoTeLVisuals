package dev.aclotel.visual.module;

import dev.aclotel.visual.module.setting.ColorSetting;
import dev.aclotel.visual.module.setting.NumberSetting;
import dev.aclotel.visual.module.setting.Setting;
import java.util.List;

public final class Theme {
    public final ColorSetting accent = new ColorSetting("accent", "Цвет акцента", 0x3B66FF);
    public final NumberSetting alpha = new NumberSetting("alpha", "Прозрачность стекла", 0.85, 0.45, 1.0, 0.05);

    public int accent(int a) {
        return ((Math.max(0, Math.min(255, a))) << 24) | (accent.get() & 0xFFFFFF);
    }

    public int bgAlpha() {
        return (int) Math.round(alpha.get() * 165);
    }

    public List<Setting<?>> settings() {
        return List.of(accent, alpha);
    }
}
