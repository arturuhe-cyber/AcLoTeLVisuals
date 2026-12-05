package dev.aclotel.gui;

import dev.aclotel.Alts;
import dev.aclotel.util.Snow;
import dev.aclotel.util.Theme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Экран управления аккаунтами: список карточек, добавление/удаление/случайный ник, активация (меняет Session). */
public final class AltManagerScreen extends Screen {
    private final Screen parent;
    private final Snow snow = new Snow();
    private TextFieldWidget nameField;
    private int boxX, boxY, boxW = 260, boxH = 220;

    public AltManagerScreen(Screen parent) {
        super(Text.literal("Alt Manager"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        boxX = (width - boxW) / 2;
        boxY = (height - boxH) / 2;

        nameField = new TextFieldWidget(textRenderer, boxX + 8, boxY + boxH - 46, boxW - 70, 16, Text.literal("Ник"));
        nameField.setMaxLength(16);
        addDrawableChild(nameField);

        addDrawableChild(ButtonWidget.builder(Text.literal("🎲"), b -> nameField.setText(Alts.randomName()))
                .dimensions(boxX + boxW - 58, boxY + boxH - 46, 20, 16).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
                    Alts.add(nameField.getText(), "Cracked");
                    nameField.setText("");
                    rebuild();
                })
                .dimensions(boxX + boxW - 34, boxY + boxH - 46, 26, 16).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Закрыть"), b -> close())
                .dimensions(boxX + boxW - 60, boxY + 6, 54, 16).build());

        rebuildAccountButtons();
    }

    private void rebuild() { clearAndInit(); }

    private void rebuildAccountButtons() {
        int y = boxY + 30;
        for (int i = 0; i < Alts.list.size(); i++) {
            int idx = i;
            Alts.Account a = Alts.list.get(i);
            addDrawableChild(ButtonWidget.builder(Text.literal(""), b -> {
                        Alts.activate(idx);
                        rebuild();
                    })
                    .dimensions(boxX + 8, y, boxW - 42, 26)
                    .build());
            addDrawableChild(ButtonWidget.builder(Text.literal("✕"), b -> {
                        Alts.remove(idx);
                        rebuild();
                    })
                    .dimensions(boxX + boxW - 30, y + 4, 18, 18).build());
            y += 30;
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xB0030517);
        ctx.fill(boxX, boxY, boxX + boxW, boxY + boxH, Theme.BG);
        ctx.fill(boxX, boxY, boxX + boxW, boxY + 2, Theme.BORDER);
        ctx.drawText(textRenderer, Text.literal("❄ Alt Manager"), boxX + 8, boxY + 9, 0xFFFFFFFF, true);

        super.render(ctx, mouseX, mouseY, delta);

        int y = boxY + 30;
        for (int i = 0; i < Alts.list.size(); i++) {
            Alts.Account a = Alts.list.get(i);
            boolean active = i == Alts.active;
            if (active) ctx.fill(boxX + 8, y, boxX + boxW - 42, y + 26, Theme.withAlpha(Theme.ICE, 40));
            ctx.drawText(textRenderer, Text.literal(a.name), boxX + 14, y + 4, 0xFFFFFFFF, false);
            String tag = a.type.equals("Cracked") ? "§6Cracked" : "§aMicrosoft";
            ctx.drawText(textRenderer, Text.literal((active ? "§b● Active " : "§7○ Offline ") + tag), boxX + 14, y + 14, 0xFFFFFFFF, false);
            y += 30;
        }

        snow.render(ctx, boxX, boxY, boxW, boxH, 24);
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }
}
