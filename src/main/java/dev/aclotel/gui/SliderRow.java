package dev.aclotel.gui;

import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.Consumer;
import java.util.function.Function;

/** Слайдер настройки (скорость кольца, количество снега, длина шлейфа и т.д.) поверх ванильного SliderWidget. */
public final class SliderRow extends SliderWidget {
    private final String label;
    private final float min, max;
    private final Consumer<Float> onChange;
    private final Function<Float, String> format;

    public SliderRow(int x, int y, int w, int h, String label, float min, float max, float initial,
                      Consumer<Float> onChange, Function<Float, String> format) {
        super(x, y, w, h, Text.empty(), (initial - min) / (max - min));
        this.label = label;
        this.min = min;
        this.max = max;
        this.onChange = onChange;
        this.format = format;
        updateMessage();
    }

    @Override
    protected void updateMessage() {
        float val = min + (max - min) * (float) this.value;
        setMessage(Text.literal(label + ": " + format.apply(val)));
    }

    @Override
    protected void applyValue() {
        onChange.accept(min + (max - min) * (float) this.value);
    }
}
