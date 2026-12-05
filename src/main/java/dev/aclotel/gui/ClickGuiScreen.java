package dev.aclotel.gui;

import dev.aclotel.Modules;
import dev.aclotel.util.Snow;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

public final class ClickGuiScreen extends Screen {

    private static final ItemStack AXOLOTL_ICON = new ItemStack(Items.AXOLOTL_BUCKET);
    private final Snow snow = new Snow();

    private int panelX, panelY;
    private final int panelW = 240;
    private final int panelH = 190;

    public ClickGuiScreen() {
        super(Text.literal("AcLoTeL Visual"));
    }

    @Override
    protected void init() {
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;

        // Аккуратная кнопка перехода в Alt Manager в правом верхнем углу окна
        addDrawableChild(ButtonWidget.builder(Text.literal("Alt"), b -> {
            if (client != null) client.setScreen(new AltManagerScreen(this));
        }).dimensions(panelX + panelW - 34, panelY + 10, 24, 16).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Лёгкое тёмное затемнение фона
        ctx.fill(0, 0, width, height, 0x7005040E);

        // Тёмно-фиолетовое окно в стиле HappyVisuals
        ctx.fillGradient(panelX, panelY, panelX + panelW, panelY + panelH, 0xF01A1432, 0xF00D0A1B);

        // Тонкая неоновая рамка по периметру карточки
        int border = Modules.accentColor;
        ctx.fill(panelX, panelY, panelX + panelW, panelY + 2, border);
        ctx.fill(panelX, panelY + panelH - 1, panelX + panelW, panelY + panelH, 0x447C6BFF);
        ctx.fill(panelX, panelY, panelX + 1, panelY + panelH, 0x337C6BFF);
        ctx.fill(panelX + panelW - 1, panelY, panelX + panelW, panelY + panelH, 0x337C6BFF);

        // Мягкая светящаяся подложка под аксолотлем в центре
        int boxSize = 72;
        int boxX = panelX + (panelW - boxSize) / 2;
        int boxY = panelY + 42;
        ctx.fillGradient(boxX, boxY, boxX + boxSize, boxY + boxSize, 0x662B2252, 0x4416112E);
        ctx.fill(boxX, boxY, boxX + boxSize, boxY + 1, 0x559FDCFF);

        // Крупная иконка аксолотля в ведре (увеличена в 3.5 раза)
        float scale = 3.5f;
        int itemSize = (int) (16 * scale);
        int itemX = boxX + (boxSize - itemSize) / 2;
        int itemY = boxY + (boxSize - itemSize) / 2;

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(itemX, itemY);
        ctx.getMatrices().scale(scale, scale);
        ctx.drawItem(AXOLOTL_ICON, 0, 0);
        ctx.getMatrices().popMatrix();

        // Название клиента и версия под аксолотлем
        String title = "AcLoTeL Visual";
        String sub = "Minecraft 1.21.11";
        ctx.drawText(textRenderer, Text.literal(title),
                panelX + (panelW - textRenderer.getWidth(title)) / 2,
                boxY + boxSize + 14, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, Text.literal(sub),
                panelX + (panelW - textRenderer.getWidth(sub)) / 2,
                boxY + boxSize + 27, 0xFF8FB8FF, false);

        super.render(ctx, mouseX, mouseY, delta);

        // Падающий снег внутри окна
        if (Modules.SNOW_EFFECT.enabled) {
            snow.render(ctx, panelX, panelY, panelW, panelH, 45);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(null);
    }
}
