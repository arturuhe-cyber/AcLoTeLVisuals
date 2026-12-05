package dev.aclotel.gui;

import dev.aclotel.Module;
import dev.aclotel.util.Anim;
import dev.aclotel.util.Theme;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

/** Строка-тумблер модуля внутри ClickGUI со свечением при наведении и анимированным переключателем. */
public final class ToggleRow extends ClickableWidget {
    private final Module module;
    private final Anim anim = new Anim(10f);
    private float hover = 0f;

    public ToggleRow(int x, int y, int w, int h, Module module) {
        super(x, y, w, h, Text.literal(module.name));
        this.module = module;
        anim.set(module.enabled);
    }

    @Override
    protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
        boolean hovered = isMouseOver(mouseX, mouseY);
        hover += ((hovered ? 1f : 0f) - hover) * Math.min(1f, 10f * delta);
        float sw = anim.tick(delta);

        int bg = Theme.withAlpha(0xFFFFFF, (int) (14 + hover * 20));
        ctx.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), bg);
        if (hover > 0.02f) {
            ctx.fill(getX(), getY(), getX() + (int) (getWidth() * hover), getY() + 1, Theme.withAlpha(0x9fdcff, (int) (180 * hover)));
        }

        int textColor = sw > 0.5f ? 0xFFFFFFFF : Theme.TEXT_DIM;
        ctx.drawText(net.minecraft.client.MinecraftClient.getInstance().textRenderer, getMessage(),
                getX() + 8, getY() + getHeight() / 2 - 4, textColor, false);

        int swW = 26, swH = 13, swX = getX() + getWidth() - swW - 8, swY = getY() + getHeight() / 2 - swH / 2;
        int track = Theme.lerpColor(0x33FFFFFF, Theme.ICE, sw);
        ctx.fill(swX, swY, swX + swW, swY + swH, track);
        int knobX = (int) (swX + 2 + (swW - swH + 2) * sw);
        ctx.fill(knobX, swY + 2, knobX + swH - 4, swY + swH - 2, 0xFFFFFFFF);
    }

    @Override
    public void onClick(Click click, boolean doubled) {
        module.enabled = !module.enabled;
        anim.set(module.enabled);
        net.minecraft.client.MinecraftClient.getInstance().getSoundManager()
                .play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK.value(), 1.4f, 0.6f));
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) {
        appendDefaultNarrations(builder);
    }
}
