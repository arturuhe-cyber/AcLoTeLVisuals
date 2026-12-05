package dev.aclotel.visual.module;

public final class HudModule extends Module {
    private double relX;
    private double relY;
    private int width = 100;
    private int height = 24;

    public HudModule(String id, String name, String description, boolean defaultActive, double relX, double relY) {
        super(id, name, Category.INTERFACE, description, defaultActive);
        this.relX = relX;
        this.relY = relY;
    }

    public int x(int screenW) {
        return Math.max(2, Math.min(screenW - width - 2, (int) Math.round(relX * screenW)));
    }

    public int y(int screenH) {
        return Math.max(2, Math.min(screenH - height - 2, (int) Math.round(relY * screenH)));
    }

    public void moveTo(double px, double py, int screenW, int screenH) {
        if (screenW > 0) relX = Math.max(0.0, Math.min(1.0, px / screenW));
        if (screenH > 0) relY = Math.max(0.0, Math.min(1.0, py / screenH));
    }

    public double relX() { return relX; }
    public double relY() { return relY; }
    public void setRel(double rx, double ry) { this.relX = rx; this.relY = ry; }

    public int width() { return width; }
    public int height() { return height; }
    public void setSize(int w, int h) { this.width = w; this.height = h; }

    public boolean contains(double mx, double my, int screenW, int screenH) {
        int bx = x(screenW);
        int by = y(screenH);
        return mx >= bx && mx <= bx + width && my >= by && my <= by + height;
    }
}
