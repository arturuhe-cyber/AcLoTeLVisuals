package dev.aclotel.render;

import dev.aclotel.Alts;
import dev.aclotel.Modules;
import dev.aclotel.util.Snow;
import dev.aclotel.util.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.text.Text;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Рисует весь HUD: Watermark, TargetHUD, ArrayList, Spotify/Lyrics. Вызывается каждый кадр из HudLayerRegistrationCallback. */
public final class HudRenderer {

    private static final Snow SNOW_UNUSED = new Snow(); // снег в HUD не нужен, только в GUI/AltManager
    private static float hpDisplayed = -1f;
    private static final String[] DEMO_LYRICS = {
            "Под светом лунных фонарей", "Танцует тихий снег",
            "Мы растворяемся в огнях", "Холодных, как рассвет",
            "Горизонт зажигает лёд", "И сердце не замёрзнет",
            "Пока звенит над нами небо", "Я иду вперёд"
    };
    private static int lyricIndex = 0;
    private static long lastLyricSwitch = 0;

    public static void render(DrawContext ctx, net.minecraft.client.render.RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden) return;

        if (Modules.WATERMARK.enabled) renderWatermark(ctx, mc);
        if (Modules.ARRAY_LIST.enabled) renderArrayList(ctx, mc);
        if (Modules.TARGET_HUD.enabled) renderTargetHud(ctx, mc, tickCounter.getTickDelta(true));
        if (Modules.SPOTIFY_HUD.enabled) renderSpotify(ctx, mc);
    }

    private static void renderWatermark(DrawContext ctx, MinecraftClient mc) {
        int w = 190, h = 16, x = 6, y = 6;
        ctx.fill(x, y, x + w, y + h, Theme.BG);
        ctx.fill(x, y, x + w, y + 1, Theme.BORDER);
        int fps = mc.getCurrentFps();
        String time = new SimpleDateFormat("HH:mm").format(new Date());
        String line = "§b❄ AcLoTeL §f1.21.11 §7| §f" + Alts.currentName() + " §7| §f" + fps + " fps §7| §f" + time;
        ctx.drawText(mc.textRenderer, Text.literal(line), x + 4, y + 4, Theme.TEXT, false);
    }

    private static void renderArrayList(DrawContext ctx, MinecraftClient mc) {
        int sw = mc.getWindow().getScaledWidth();
        List<String> on = new ArrayList<>();
        for (dev.aclotel.Module m : Modules.ALL) if (m.enabled && !m.name.equals("Watermark")) on.add(m.name);
        on.sort((a, b) -> b.length() - a.length());
        int y = 6;
        for (int i = 0; i < on.size(); i++) {
            String name = on.get(i);
            int tw = mc.textRenderer.getWidth(name);
            int x = sw - tw - 10;
            float hue = (190 + i * 14) % 360 / 360f;
            int color = java.awt.Color.HSBtoRGB(hue, 0.55f, 0.95f) & 0xFFFFFF;
            ctx.fill(x - 4, y, sw - 4, y + 10, Theme.withAlpha(0x0b1030, 150));
            ctx.drawText(mc.textRenderer, Text.literal(name), x, y + 1, 0xFF000000 | color, false);
            y += 11;
        }
    }

    private static void renderTargetHud(DrawContext ctx, MinecraftClient mc, float partialTick) {
        if (mc.crosshairTarget == null || mc.crosshairTarget.getType() != HitResult.Type.ENTITY) {
            hpDisplayed = -1f;
            return;
        }
        if (!(((EntityHitResult) mc.crosshairTarget).getEntity() instanceof LivingEntity target)) return;

        float hp = target.getHealth();
        float maxHp = target.getMaxHealth();
        if (hpDisplayed < 0) hpDisplayed = hp;
        hpDisplayed += (hp - hpDisplayed) * 0.15f; // плавный lerp полоски HP

        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        int x = sw / 2 + 60, y = sh / 2 - 70, w = 150, h = 34;

        ctx.fill(x, y, x + w, y + h, Theme.BG);
        ctx.fill(x, y, x + w, y + 1, Theme.BORDER);

        if (target instanceof PlayerEntity playerEntity) {
            PlayerListEntry entry = mc.getNetworkHandler() != null ? mc.getNetworkHandler().getPlayerListEntry(playerEntity.getUuid()) : null;
            SkinTextures skin = entry != null ? entry.getSkinTextures() : DefaultSkinHelper(playerEntity);
            ctx.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, skin.texture(), x + 4, y + 4, 8, 8, 8, 8, 64, 64);
        }

        String name = target.getName().getString();
        ctx.drawText(mc.textRenderer, Text.literal(name), x + 30, y + 4, Theme.TEXT, false);

        int barX = x + 30, barY = y + 16, barW = w - 36, barH = 5;
        ctx.fill(barX, barY, barX + barW, barY + barH, 0x40FFFFFF);
        int filled = Math.round(barW * Math.max(0, Math.min(1, hpDisplayed / Math.max(1, maxHp))));
        int hpColor = Theme.lerpColor(Theme.HP_LOW, Theme.HP_GOOD, hpDisplayed / Math.max(1, maxHp));
        ctx.fill(barX, barY, barX + filled, barY + barH, hpColor);

        float dist = mc.player != null ? mc.player.distanceTo(target) : 0f;
        ctx.drawText(mc.textRenderer, Text.literal(String.format("❤ %.0f/%.0f  %.1fm", hpDisplayed, maxHp, dist)),
                x + 30, y + 23, Theme.TEXT_DIM, false);
    }

    private static SkinTextures DefaultSkinHelper(PlayerEntity p) {
        return net.minecraft.client.util.DefaultSkinHelper.getSkinTextures(p.getUuid());
    }

    private static void renderSpotify(DrawContext ctx, MinecraftClient mc) {
        int sw_ = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        int w = 150, h = Modules.LYRICS.enabled ? 70 : 34, x = 6, y = sh - h - 30;

        ctx.fill(x, y, x + w, y + h, Theme.BG);
        ctx.fill(x, y, x + w, y + 1, Theme.BORDER);
        ctx.drawText(mc.textRenderer, Text.literal("§bFrozen Skyline"), x + 6, y + 4, Theme.TEXT, false);
        ctx.drawText(mc.textRenderer, Text.literal("§7Aurora Dreams"), x + 6, y + 14, Theme.TEXT_DIM, false);

        if (Modules.LYRICS.enabled) {
            long now = System.currentTimeMillis();
            if (now - lastLyricSwitch > 2200) {
                lyricIndex = (lyricIndex + 1) % DEMO_LYRICS.length;
                lastLyricSwitch = now;
            }
            int ly = y + 28;
            for (int i = -1; i <= 1; i++) {
                int idx = Math.floorMod(lyricIndex + i, DEMO_LYRICS.length);
                String line = DEMO_LYRICS[idx];
                int color = i == 0 ? 0xFFFFFFFF : Theme.TEXT_DIM;
                ctx.drawText(mc.textRenderer, Text.literal(line), x + 6, ly, color, i == 0);
                ly += 13;
            }
        }
        // ПРИМЕЧАНИЕ: это демо-источник текста песни (DEMO_LYRICS).
        // Реальное чтение Spotify Web API / медиасессии Windows нужно подключать отдельно
        // через OAuth/SMTC — см. комментарий в README.
    }

    private HudRenderer() {}
}
