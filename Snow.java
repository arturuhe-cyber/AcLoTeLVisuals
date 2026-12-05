package dev.aclotel.util;

import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Простой снегопад в 2D с покачиванием от ветра. */
public final class Snow {
    private final List<float[]> flakes = new ArrayList<>(); // x, y, size, speed, phase, alpha
    private final Random rnd = new Random();
    private long last = System.nanoTime();

    public void render(DrawContext ctx, int x, int y, int w, int h, int count) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - last) / 1e9f);
        last = now;
        float time = now / 1e9f;
        float wind = (float) Math.sin(time * 0.4) * 12f;

        while (flakes.size() < count) {
            flakes.add(new float[]{x + rnd.nextFloat() * w, y + rnd.nextFloat() * h,
                    1f + rnd.nextFloat() * 2.2f, 15f + rnd.nextFloat() * 35f,
                    rnd.nextFloat() * 6.28f, 0.3f + rnd.nextFloat() * 0.6f});
        }
        while (flakes.size() > count) flakes.remove(flakes.size() - 1);

        for (float[] s : flakes) {
            s[1] += s[3] * dt;
            s[0] += ((float) Math.sin(time + s[4]) * 10f + wind) * dt;
            if (s[1] > y + h || s[0] > x + w + 4 || s[0] < x - 4) {
                s[0] = x + rnd.nextFloat() * w;
                s[1] = y - 4;
            }
            int sz = Math.max(1, Math.round(s[2]));
            int px = Math.round(s[0]), py = Math.round(s[1]);
            if (px < x || py < y || px + sz > x + w || py + sz > y + h) continue;
            int a = (int) (s[5] * 255f);
            ctx.fill(px, py, px + sz, py + sz, (a << 24) | 0xDCF0FF);
        }
    }
}
