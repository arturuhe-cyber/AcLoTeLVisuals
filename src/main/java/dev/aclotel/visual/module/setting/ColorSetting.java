package dev.aclotel.visual.module.setting;

public final class ColorSetting extends Setting<Integer> {
    public ColorSetting(String id, String name, int defaultRgb) {
        super(id, name, defaultRgb & 0xFFFFFF);
    }
}
