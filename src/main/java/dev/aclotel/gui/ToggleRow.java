package dev.aclotel.gui;

import dev.aclotel.Module;
import dev.aclotel.Modules;
import dev.aclotel.util.Anim;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.function.Consumer;

public final class ToggleRow extends ClickableWidget {
    private final Module module;
    private final Anim anim = new Anim(12f);
    private final Consumer<Module> onRightClick;
    private final Consumer<Module> onMiddleClick;
    private float hover = 0f;
    public boolean binding = false;

    public ToggleRow(int x, int y, int w, int h, Module module,
                     Consumer<Module> onRightClick, Consumer<Module> onMiddleClick) {
        super(x, y, w, h, Text.literal(module.name));
        this.module = module;
        this.onRightClick = onRightClick;
        this.onMiddleClick = onMiddleClick;
        anim.set(module.enabled);
    }

    public Module getModule() {
        return module;
    }

    @Override
    protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
        boolean hovered = isMouseOver(mouseX, mouseY);
        hover += ((hovered ? 1f : 0f) - hover) * Math.min(1f, 12f * delta);
        float sw = anim.tick(delta);

        int baseBg = hovered ? 0xD91A162E : 0xBF120F22;
        ctx.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), baseBg);

        int borderCol = hovered ? 0x665878FF : 0x22FFFFFF;
        ctx.fill(getX(), getY(), getX() + getWidth(), getY() + 1, borderCol);
        ctx.fill(getX(), getY() + getHeight() - 1, getX() + getWidth(), getY() + getHeight(), borderCol);
        ctx.fill(getX(), getY(), getX() + 1, getY() + getHeight(), borderCol);
        ctx.fill(getX() + getWidth() - 1, getY(), getX() + getWidth(), getY() + getHeight(), borderCol);

        var tr = MinecraftClient.getInstance().textRenderer;
        String bindText = binding ? "..." : module.getBindName();
        boolean hasBind = !bindText.isEmpty();

        int textY = hasBind ? getY() + 5 : getY() + (getHeight() - 8) / 2;
        int nameColor = module.enabled ? 0xFFFFFFFF : 0xFFD8D8E8;
        ctx.drawText(tr, Text.literal(module.name), getX() + 10, textY, nameColor, false);

        if (hasBind) {
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(getX() + 10, getY() + 16);
            ctx.getMatrices().scale(0.75f, 0.75f);
            ctx.drawText(tr, Text.literal(bindText), 0, 0, binding ? 0xFF70A5FF : 0xFF8C8CA6, false);
            ctx.getMatrices().popMatrix();
        }

        int swW = 24, swH = 12;
        int swX = getX() + getWidth() - swW - 10;
        int swY = getY() + (getHeight() - swH) / 2;

        int trackOff = 0xFF0A0814;
        int trackOn = Modules.accentColor;
        int trackColor = lerpColor(trackOff, trackOn, sw);
        ctx.fill(swX, swY, swX + swW, swY + swH, trackColor);

        int knobSize = 8;
        int knobX = (int) (swX + 2 + (swW - knobSize - 4) * sw);
        int knobY = swY + (swH - knobSize) / 2;
        ctx.fill(knobX, knobY, knobX + knobSize, knobY + knobSize, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (!this.active || !this.visible) return false;
        if (this.isMouseOver(click.x(), click.y())) {
            int btn = click.button();
            if (btn == 0) {
                module.enabled = !module.enabled;
                anim.set(module.enabled);
                playClickSound(1.35f);
                return true;
            } else if (btn == 1) {
                playClickSound(1.1f);
                if (onRightClick != null) onRightClick.accept(module);
                return true;
            } else if (btn == 2) {
                playClickSound(1.5f);
                if (onMiddleClick != null) onMiddleClick.accept(module);
                return true;
            }
        }
        return false;
    }

    private void playClickSound(float pitch) {
        MinecraftClient.getInstance().getSoundManager()
                .play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK.value(), pitch, 0.5f));
    }

    private static int lerpColor(int c1, int c2, float t) {
        int a1 = (c1 >> 24) & 0xFF, r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int a2 = (c2 >> 24) & 0xFF, r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        int a = (int) (a1 + (a2 - a1) * t);
        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) {
        appendDefaultNarrations(builder);
    }
}
