package dev.aclotel.visual.module.setting;

import java.util.List;

public final class ModeSetting extends Setting<String> {
    private final List<String> modes;

    public ModeSetting(String id, String name, String defaultValue, String... modes) {
        super(id, name, defaultValue);
        this.modes = List.of(modes);
    }

    public List<String> modes() { return modes; }

    public void cycle() {
        int idx = modes.indexOf(get());
        set(modes.get((idx + 1) % modes.size()));
    }
}
