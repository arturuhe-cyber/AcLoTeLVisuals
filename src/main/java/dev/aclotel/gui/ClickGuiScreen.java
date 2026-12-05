package dev.aclotel.gui;

import dev.aclotel.Module;
import dev.aclotel.Modules;
import dev.aclotel.util.Snow;
import dev.aclotel.util.Theme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Центральная панель-столб: категории Visuals/HUD/Particles/World/Music, тумблеры и слайдеры, падающий снег внутри. */
public final class ClickGuiScreen extends Screen {

    private static final String[] CATEGORIES = {"Visuals", "HUD", "Particles", "World", "Music"};
    private static String activeCategory = "Visuals";

    private final Snow snow = new Snow();
    private int panelX, panelY, panelW = 210, panelH = 270;
    private final List<ClickableWidgetHolder> rows = new ArrayList<>();

    protected ClickGuiScreen() { super(Text.literal("AcLoTeL")); }

    private record ClickableWidgetHolder(net.minecraft.client.gui.widget.ClickableWidget widget) {}

    @Override
    protected void init() {
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;

        addDrawableChild(ButtonWidget.builder(Text.literal("👤 Alt"), b ->
                        client.setScreen(new AltManagerScreen(this)))
                .dimensions(panelX + panelW - 54, panelY + 6, 48, 16).build());

        int ty = panelY + 30;
        for (String cat : CATEGORIES) {
            addDrawableChild(ButtonWidget.builder(Text.literal(cat), b -> {
                        activeCategory = cat;
                        rebuildRows();
                    }).dimensions(panelX + 6 + indexOf(cat) * (panelW - 12) / CATEGORIES.length, ty, (panelW - 12) / CATEGORIES.length, 16)
                    .build());
        }
        rebuildRows();
    }

    private int indexOf(String cat) {
        for (int i = 0; i < CATEGORIES.length; i++) if (CATEGORIES[i].equals(cat)) return i;
        return 0;
    }

    private void rebuildRows() {
        // убрать старые ряды (пересобираем динамический список модулей под категорию)
        children().removeIf(c -> c instanceof ToggleRow || c instanceof SliderRow);
        int y = panelY + 52;
        for (Module m : Modules.ALL) {
            if (!m.category.equals(activeCategory)) continue;
            addDrawableChild(new ToggleRow(panelX + 6, y, panelW - 12, 18, m));
            y += 21;
        }
        if (activeCategory.equals("Particles")) {
            addDrawableChild(new SliderRow(panelX + 6, y, panelW - 12, 16, "Snow density", 20, 220, Modules.snowDensity,
                    v -> Modules.snowDensity = v, v -> Integer.toString(v.intValue())));
            y += 20;
            addDrawableChild(new SliderRow(panelX + 6, y, panelW - 12, 16, "Trail amount", 1, 8, Modules.trailAmount,
                    v -> Modules.trailAmount = v, v -> Integer.toString(v.intValue())));
        }
        if (activeCategory.equals("Visuals")) {
            addDrawableChild(new SliderRow(panelX + 6, y, panelW - 12, 16, "Ring speed", 0.5f, 3f, Modules.ringSpeed,
                    v -> Modules.ringSpeed = v, v -> String.format("%.1fx", v)));
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // полупрозрачная тёмно-синяя подложка на весь экран (не затемняем ваниль полностью — зимняя ночь)
        ctx.fill(0, 0, width, height, 0x8005071a);

        ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, Theme.BG);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + 2, Theme.BORDER);
        ctx.fill(panelX, panelY, panelX + 2, panelY + panelH, Theme.withAlpha(Theme.ICE, 120));
        ctx.fill(panelX + panelW - 2, panelY, panelX + panelW, panelY + panelH, Theme.withAlpha(Theme.VIOLET, 120));

        ctx.drawText(textRenderer, Text.literal("❄ AcLoTeL"), panelX + 10, panelY + 9, 0xFFFFFFFF, true);

        super.render(ctx, mouseX, mouseY, delta);

        // снег поверх панели, но под текстом тумблеров — рисуем после виджетов с небольшой прозрачностью
        snow.render(ctx, panelX, panelY, panelW, panelH, (int) (Modules.snowDensity / 3));
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void close() {
        if (client != null) client.setScreen(null);
    }
}
