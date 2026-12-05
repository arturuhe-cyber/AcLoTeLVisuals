package dev.aclotel.util;

/** Простая пружинная анимация 0..1 для плавных появлений/тумблеров. */
public final class Anim {
    private float value;
    private float target;
    private final float speed;

    public Anim(float speed) { this.speed = speed; }

    public void set(boolean on) { target = on ? 1f : 0f; }

    public float tick(float delta) {
        value += (target - value) * Math.min(1f, speed * delta);
        if (Math.abs(target - value) < 0.001f) value = target;
        return value;
    }

    public float get() { return value; }
}
