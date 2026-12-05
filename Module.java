package dev.aclotel;

public final class Module {
    public final String name;
    public final String category;
    public boolean enabled;

    public Module(String name, String category, boolean enabled) {
        this.name = name;
        this.category = category;
        this.enabled = enabled;
    }
}
