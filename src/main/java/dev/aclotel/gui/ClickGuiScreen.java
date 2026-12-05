package dev.aclotel.gui;

import dev.aclotel.Module;
import dev.aclotel.Modules;
import dev.aclotel.util.ConfigManager;
import dev.aclotel.util.Snow;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public final class ClickGuiScreen extends Screen {

    private static final String[] CATEGORIES = {"Interface", "Visuals", "Helper", "Other"};
    private static String activeCategory = "Interface";
    private static final ItemStack AXOLOTL_ICON = new ItemStack(Items.AXOLOTL_BUCKET);

    private final Snow snow = new Snow();
    private final List<ToggleRow> moduleRows = new ArrayList<>();
    private Module bindingModule = null;
    private Module settingsModule = null;

    // Перетаскивание элементов HUD мышкой при открытом меню
    private int draggingElement = 0; // 1=wm, 2=target, 3=spotify, 4=armor, 5=potions, 6=keystrokes
    private int dragOffsetX, dragOffsetY;

    private int panelX, panelY;
    private final int panelW = 360;
    private final int panelH = 230;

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

        int tabW = 56, tabH = 18, gap = 6;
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

        addDrawableChild(ButtonWidget.builder(Text.literal("Цвет: Синий неон"), b -> {
            Modules.accentColor = 0xFF3B66FF;
            ConfigManager.save();
        }).dimensions(panelX + 14, panelY + 70, 155, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Цвет: Фиолетовый"), b -> {
            Modules.accentColor = 0xFF8A4FFF;
            ConfigManager.save();
        }).dimensions(panelX + 185, panelY + 70, 155, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Цвет: Ледяной голубой"), b -> {
            Modules.accentColor = 0xFF38BDF8;
            ConfigManager.save();
        }).dimensions(panelX + 14, panelY + 96, 155, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Сбросить позиции HUD"), b -> {
            ConfigManager.wmX = 8; ConfigManager.wmY = 8;
            ConfigManager.targetX = width / 2 + 55; ConfigManager.targetY = height / 2 - 65;
            ConfigManager.spotifyX = 8; ConfigManager.spotifyY = height - 100;
            ConfigManager.armorX = width / 2 + 95; ConfigManager.armorY = height - 24;
            ConfigManager.potionsX = 8; ConfigManager.potionsY = 120;
            ConfigManager.keystrokesX = 8; ConfigManager.keystrokesY = 40;
            ConfigManager.save();
        }).dimensions(panelX + 185, panelY + 96, 155, 20).build());
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            int mx = (int) click.x(), my = (int) click.y();
            // Проверяем, не схватил ли игрок какой-то элемент HUD за пределами главного окна
            if (!(mx >= panelX && mx <= panelX + panelW && my >= panelY && my <= panelY + panelH)) {
                if (inBox(mx, my, ConfigManager.wmX, ConfigManager.wmY, 150, 22)) {
                    startDrag(1, mx, my, ConfigManager.wmX, ConfigManager.wmY); return true;
                }
                if (inBox(mx, my, ConfigManager.targetX, ConfigManager.targetY, 150, 34)) {
                    startDrag(2, mx, my, ConfigManager.targetX, ConfigManager.targetY); return true;
                }
                if (inBox(mx, my, ConfigManager.spotifyX, ConfigManager.spotifyY, 175, 70)) {
                    startDrag(3, mx, my, ConfigManager.spotifyX, ConfigManager.spotifyY); return true;
                }
                if (inBox(mx, my, ConfigManager.armorX, ConfigManager.armorY, 74, 20)) {
                    startDrag(4, mx, my, ConfigManager.armorX, ConfigManager.armorY); return true;
                }
                if (inBox(mx, my, ConfigManager.potionsX, ConfigManager.potionsY, 115, 45)) {
                    startDrag(5, mx, my, ConfigManager.potionsX, ConfigManager.potionsY); return true;
                }
                if (inBox(mx, my, ConfigManager.keystrokesX, ConfigManager.keystrokesY, 64, 60)) {
                    startDrag(6, mx, my, ConfigManager.keystrokesX, ConfigManager.keystrokesY); return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (draggingElement != 0 && click.button() == 0) {
            int nx = Math.max(2, Math.min(width - 40, (int) click.x() - dragOffsetX));
            int ny = Math.max(2, Math.min(height - 20, (int) click.y() - dragOffsetY));
            switch (draggingElement) {
                case 1 -> { ConfigManager.wmX = nx; ConfigManager.wmY = ny; }
                case 2 -> { ConfigManager.targetX = nx; ConfigManager.targetY = ny; }
                case 3 -> { ConfigManager.spotifyX = nx; ConfigManager.spotifyY = ny; }
                case 4 -> { ConfigManager.armorX = nx; ConfigManager.armorY = ny; }
                case 5 -> { ConfigManager.potionsX = nx; ConfigManager.potionsY = ny; }
                case 6 -> { ConfigManager.keystrokesX = nx; ConfigManager.keystrokesY = ny; }
            }
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (draggingElement != 0) {
            draggingElement = 0;
            ConfigManager.save();
            return true;
        }
        return super.mouseReleased(click);
    }

    private void startDrag(int id, int mx, int my, int bx, int by) {
        draggingElement = id;
        dragOffsetX = mx - bx;
        dragOffsetY = my - by;
    }

    private static boolean inBox(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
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
            ConfigManager.save();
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

        // Иконка аксолотля в левом верхнем углу окна меню
ctx.drawItem(AXOLOTL_ICON, panelX + 12, panelY + 13);
String topHint = "Перетаскивайте элементы HUD мышкой прямо по экрану";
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
ctx.drawText(textRenderer, Text.literal(topHint), (width - textRenderer.getWidth(topHint)) / 2, panelY - 16, 0xFFEAEAF5, true);
String bot1 = "Средняя кнопка мыши - бинд | ПКМ по модулю - настройки";
ctx.drawText(textRenderer, Text.literal(bot1), (width - textRenderer.getWidth(bot1)) / 2, panelY + panelH + 8, 0xFFB0B0C8, true);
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
ConfigManager.save();
if (client != null) client.setScreen(null);
}
}
