package dev.aclotel.gui;

import dev.aclotel.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.function.Supplier;

public final class CategoryTab extends ClickableWidget {
    private final String category;
    private final Supplier<Boolean> isActive;
    private final Runnable onSelect;

    public CategoryTab(int x, int y, int w, int h, String category, Supplier<Boolean> isActive, Runnable onSelect) {
        super(x, y, w, h, Text.literal(category));
        this.category = category;
        this.isActive = isActive;
        this.onSelect = onSelect;
    }

    @Override
    protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
        boolean active = isActive.get();
        boolean hovered = isMouseOver(mouseX, mouseY);

        int bg = active ? Modules.accentColor : (hovered ? 0xAA25203D : 0x80181529);
        ctx.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), bg);

        var tr = MinecraftClient.getInstance().textRenderer;
        int tw = tr.getWidth(category);
        int tx = getX() + (getWidth() - tw) / 2;
        int ty = getY() + (getHeight() - 8) / 2;
        ctx.drawText(tr, Text.literal(category), tx, ty, active ? 0xFFFFFFFF : 0xFFB8B8CC, false);
    }

    @Override
    public void onClick(Click click, boolean doubled) {
        MinecraftClient.getInstance().getSoundManager()
                .play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK.value(), 1.2f, 0.5f));
        onSelect.run();
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) {
        appendDefaultNarrations(builder);
    }
}
