package dev.aclotel.visual.module;

public enum Category {
    INTERFACE("Interface"),
    VISUALS("Visuals"),
    WORLD("World"),
    HELPER("Helper");

    private final String title;

    Category(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }
}
