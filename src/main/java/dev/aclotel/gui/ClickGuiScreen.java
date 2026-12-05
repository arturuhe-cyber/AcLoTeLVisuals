package dev.aclotel.gui;

import dev.aclotel.Module;
import dev.aclotel.Modules;
import dev.aclotel.util.Snow;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public final class ClickGuiScreen extends Screen {

    private static final String[] CATEGORIES = {"Render", "Hud", "Utility", "Theme"};
    private static String activeCategory = "Render";

    private final Snow snow = new Snow();
    private final List<ToggleRow> moduleRows = new ArrayList<>();
    private Module bindingModule = null;
    private Module settingsModule = null;

    private int panelX, panelY;
    private final int panelW = 360;
    private final int panelH = 225;

    public ClickGuiScreen() {
        super(Text.literal("AcLoTeL Visual"));
    }

    @Override
    protected void init() {
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;
        rebuildUI();
    }

    private void rebuildUI() {
        clearChildren();
        moduleRows.clear();

        addDrawableChild(ButtonWidget.builder(Text.literal("Alt"), b -> {
            if (client != null) client.setScreen(new AltManagerScreen(this));
        }).dimensions(panelX + panelW - 36, panelY + 12, 26, 18).build());

        int tabW = 54, tabH = 18, gap = 6;
        int totalTabsW = CATEGORIES.length * tabW + (CATEGORIES.length - 1) * gap;
        int startTabX = panelX + (panelW - totalTabsW) / 2;
        int tabY = panelY + 12;

        for (int i = 0; i < CATEGORIES.length; i++) {
            String cat = CATEGORIES[i];
            addDrawableChild(new CategoryTab(
                    startTabX + i * (tabW + gap), tabY, tabW, tabH,
                    cat,
                    () -> activeCategory.equals(cat),
                    () -> {
                        activeCategory = cat;
                        settingsModule = null;
                        bindingModule = null;
                        rebuildUI();
                    }
            ));
        }

        if (settingsModule != null) {
            buildSettingsView();
            return;
        }

        List<Module> list = new ArrayList<>();
        for (Module m : Modules.ALL) {
            if (m.category.equals(activeCategory)) list.add(m);
        }

        int colW = (panelW - 36) / 2;
        int rowH = 26;
        int startX = panelX + 14;
        int startY = panelY + 42;

        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int col = i % 2;
            int row = i / 2;
            int rx = startX + col * (colW + 8);
            int ry = startY + row * (rowH + 7);

            ToggleRow widget = new ToggleRow(rx, ry, colW, rowH, m,
                    mod -> {
                        settingsModule = mod;
                        rebuildUI();
                    },
                    mod -> {
                        bindingModule = mod;
                        for (ToggleRow r : moduleRows) r.binding = (r.getModule() == mod);
                    }
            );
            widget.binding = (bindingModule == m);
            moduleRows.add(widget);
            addDrawableChild(widget);
        }
    }

    private void buildSettingsView() {
        addDrawableChild(ButtonWidget.builder(Text.literal("← Назад к модулям"), b -> {
            settingsModule = null;
            rebuildUI();
        }).dimensions(panelX + 14, panelY + 42, 120, 18).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Цвет: Синий неон"), b -> Modules.accentColor = 0xFF3B66FF)
                .dimensions(panelX + 14, panelY + 70, 155, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Цвет: Фиолетовый"), b -> Modules.accentColor = 0xFF8A4FFF)
                .dimensions(panelX + 185, panelY + 70, 155, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Цвет: Ледяной голубой"), b -> Modules.accentColor = 0xFF38BDF8)
                .dimensions(panelX + 14, panelY + 96, 155, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Сбросить бинд"), b -> {
            if (settingsModule != null) settingsModule.bindKey = GLFW.GLFW_KEY_UNKNOWN;
        }).dimensions(panelX + 185, panelY + 96, 155, 20).build());
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (bindingModule != null) {
            int keyCode = input.key();
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_DELETE) {
                bindingModule.bindKey = GLFW.GLFW_KEY_UNKNOWN;
            } else {
                bindingModule.bindKey = keyCode;
            }
            bindingModule = null;
            for (ToggleRow r : moduleRows) r.binding = false;
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x66060510);

        ctx.fillGradient(panelX, panelY, panelX + panelW, panelY + panelH, 0xEB1B1533, 0xEB0E0B1C);

        ctx.fill(panelX, panelY, panelX + panelW, panelY + 1, 0x557C6BFF);
        ctx.fill(panelX, panelY + panelH - 1, panelX + panelW, panelY + panelH, 0x337C6BFF);

        String topHint = "AcLoTeL Visual — наведите на модуль для описания";
        if (bindingModule != null) {
            topHint = "Нажмите любую клавишу для бинда " + bindingModule.name + " (ESC — очистить)";
        } else if (settingsModule != null) {
            topHint = "Настройки модуля: " + settingsModule.name;
        } else {
            for (ToggleRow row : moduleRows) {
                if (row.isMouseOver(mouseX, mouseY)) {
                    topHint = row.getModule().description;
                    break;
                }
            }
        }
        int hintW = textRenderer.getWidth(topHint);
        ctx.drawText(textRenderer, Text.literal(topHint), (width - hintW) / 2, panelY - 16, 0xFFEAEAF5, true);

        String bot1 = "Средняя кнопка мыши - бинд";
        String bot2 = "ПКМ по модулю - настройки";
        ctx.drawText(textRenderer, Text.literal(bot1), (width - textRenderer.getWidth(bot1)) / 2, panelY + panelH + 8, 0xFFB0B0C8, true);
        ctx.drawText(textRenderer, Text.literal(bot2), (width - textRenderer.getWidth(bot2)) / 2, panelY + panelH + 20, 0xFF8E8EA8, true);

        super.render(ctx, mouseX, mouseY, delta);

        if (Modules.SNOW_EFFECT.enabled) {
            snow.render(ctx, panelX, panelY, panelW, panelH, (int) (Modules.snowDensity / 3));
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        bindingModule = null;
        if (client != null) client.setScreen(null);
    }
}
