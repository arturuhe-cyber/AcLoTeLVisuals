package dev.aclotel.render;

import dev.aclotel.Alts;
import dev.aclotel.Modules;
import dev.aclotel.util.SpotifyTracker;
import dev.aclotel.util.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

import java.util.ArrayList;
import java.util.List;

public final class HudRenderer {

    private static final ItemStack AXOLOTL_ICON = new ItemStack(Items.AXOLOTL_BUCKET);
    private static final ItemStack MUSIC_DISC_ICON = new ItemStack(Items.MUSIC_DISC_CAT);
    private static float hpDisplayed = -1f;

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden || !Modules.UI_MODULE.enabled) return;

        if (Modules.WATERMARK.enabled) renderWatermark(ctx, mc);
        if (Modules.ARRAY_LIST.enabled) renderArrayList(ctx, mc);
        if (Modules.TARGET_HUD.enabled) renderTargetHud(ctx, mc, tickCounter.getDynamicDeltaTicks());
        if (Modules.SPOTIFY_HUD.enabled) renderSpotify(ctx, mc);
        if (Modules.CROSSHAIR.enabled) renderCrosshair(ctx, mc);
    }

    private static void renderCrosshair(DrawContext ctx, MinecraftClient mc) {
        int cx = mc.getWindow().getScaledWidth() / 2;
        int cy = mc.getWindow().getScaledHeight() / 2;
        int gap = mc.player != null && mc.player.isSprinting() ? 5 : 3;
        int len = 5;
        int col = Modules.accentColor;

        ctx.fill(cx - gap - len, cy, cx - gap, cy + 1, col);
        ctx.fill(cx + gap + 1, cy, cx + gap + len + 1, cy + 1, col);
        ctx.fill(cx, cy - gap - len, cx + 1, cy - gap, col);
        ctx.fill(cx, cy + gap + 1, cx + 1, cy + gap + len + 1, col);
        ctx.fill(cx, cy, cx + 1, cy + 1, 0xFFFFFFFF);
    }

    private static void renderWatermark(DrawContext ctx, MinecraftClient mc) {
        String title = "AcLoTeL Visual";
        String nick = Alts.currentName();
        String sep = " | ";

        int textW = mc.textRenderer.getWidth(title + sep + nick);
        int x = 8, y = 8;
        int w = textW + 30;
        int h = 20;

        ctx.fillGradient(x, y, x + w, y + h, 0xDF1A1530, 0xDF100D20);
        ctx.fill(x, y, x + w, y + 1, Modules.accentColor);

        ctx.drawItem(AXOLOTL_ICON, x + 4, y + 2);

        int tx = x + 23;
        int ty = y + 6;
        ctx.drawText(mc.textRenderer, Text.literal(title), tx, ty, 0xFFFFFFFF, true);
        tx += mc.textRenderer.getWidth(title);
        ctx.drawText(mc.textRenderer, Text.literal(sep), tx, ty, 0xFF6E6E8A, false);
        tx += mc.textRenderer.getWidth(sep);
        ctx.drawText(mc.textRenderer, Text.literal(nick), tx, ty, 0xFF8FB8FF, true);
    }

    private static void renderArrayList(DrawContext ctx, MinecraftClient mc) {
        int sw = mc.getWindow().getScaledWidth();
        List<String> on = new ArrayList<>();
        for (dev.aclotel.Module m : Modules.ALL) {
            if (m.enabled && !m.name.equals("Watermark") && !m.name.equals("UI")) on.add(m.name);
        }
        on.sort((a, b) -> b.length() - a.length());
        int y = 8;
        for (String name : on) {
            int tw = mc.textRenderer.getWidth(name);
            int x = sw - tw - 10;
            ctx.fill(x - 4, y, sw - 6, y + 11, 0xCC120F22);
            ctx.fill(sw - 7, y, sw - 6, y + 11, Modules.accentColor);
            ctx.drawText(mc.textRenderer, Text.literal(name), x, y + 2, 0xFFEAEAF5, false);
            y += 12;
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
        hpDisplayed += (hp - hpDisplayed) * 0.15f;

        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        int x = sw / 2 + 55, y = sh / 2 - 65, w = 150, h = 34;

        ctx.fillGradient(x, y, x + w, y + h, 0xDF1A1530, 0xDF100D20);
        ctx.fill(x, y, x + w, y + 1, Modules.accentColor);

        if (target instanceof PlayerEntity playerEntity) {
            PlayerListEntry entry = mc.getNetworkHandler() != null ? mc.getNetworkHandler().getPlayerListEntry(playerEntity.getUuid()) : null;
            SkinTextures skin = entry != null ? entry.getSkinTextures() : getDefaultSkin(playerEntity);
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, skin.body().texturePath(), x + 5, y + 5, 8, 8, 8, 8, 64, 64);
        } else {
            ctx.drawItem(AXOLOTL_ICON, x + 6, y + 9);
        }

        String name = target.getName().getString();
        ctx.drawText(mc.textRenderer, Text.literal(name), x + 30, y + 5, 0xFFFFFFFF, false);

        int barX = x + 30, barY = y + 17, barW = w - 36, barH = 4;
        ctx.fill(barX, barY, barX + barW, barY + barH, 0x33FFFFFF);
        int filled = Math.round(barW * Math.max(0, Math.min(1, hpDisplayed / Math.max(1, maxHp))));
        int hpColor = Theme.lerpColor(Theme.HP_LOW, Theme.HP_GOOD, hpDisplayed / Math.max(1, maxHp));
        ctx.fill(barX, barY, barX + filled, barY + barH, hpColor);

        float dist = mc.player != null ? mc.player.distanceTo(target) : 0f;
        ctx.drawText(mc.textRenderer, Text.literal(String.format("❤ %.0f/%.0f  %.1fm", hpDisplayed, maxHp, dist)),
                x + 30, y + 23, 0xFFB0B0C8, false);
    }

    private static SkinTextures getDefaultSkin(PlayerEntity p) {
        return DefaultSkinHelper.getSkinTextures(p.getUuid());
    }

    private static void renderSpotify(DrawContext ctx, MinecraftClient mc) {
        SpotifyTracker.update();

        String title = trimText(mc, SpotifyTracker.currentTitle, 145);
        String artist = trimText(mc, SpotifyTracker.currentArtist, 145);
        String[] lines = Modules.LYRICS.enabled ? SpotifyTracker.getThreeLines() : new String[0];

        int maxLineW = Math.max(mc.textRenderer.getWidth(title), mc.textRenderer.getWidth(artist)) + 28;
        if (Modules.LYRICS.enabled) {
            for (String l : lines) {
                maxLineW = Math.max(maxLineW, mc.textRenderer.getWidth(trimText(mc, l, 175)) + 14);
            }
        }

        int sh = mc.getWindow().getScaledHeight();
        int w = Math.max(165, maxLineW);
        int h = Modules.LYRICS.enabled ? 70 : 30;
        int x = 8, y = sh - h - 30;

        ctx.fillGradient(x, y, x + w, y + h, 0xDF1A1530, 0xDF100D20);
        ctx.fill(x, y, x + w, y + 1, SpotifyTracker.isPlaying ? 0xFF1DB954 : Modules.accentColor);

        ctx.drawItem(MUSIC_DISC_ICON, x + 5, y + 6);

        ctx.drawText(mc.textRenderer, Text.literal(title), x + 24, y + 5, 0xFFFFFFFF, true);
        ctx.drawText(mc.textRenderer, Text.literal(artist), x + 24, y + 16, 0xFF9898B0, false);

        if (Modules.LYRICS.enabled) {
            ctx.fill(x + 6, y + 28, x + w - 6, y + 29, 0x22FFFFFF);
            int ly = y + 32;
            for (int i = 0; i < 3; i++) {
                String line = trimText(mc, lines[i], w - 14);
                int color = (i == 1) ? 0xFFFFFFFF : 0xFF7E7E9A;
                ctx.drawText(mc.textRenderer, Text.literal(line), x + 7, ly, color, i == 1);
                ly += 12;
            }
        }
    }

    private static String trimText(MinecraftClient mc, String text, int maxW) {
        if (text == null || text.isEmpty()) return "";
        if (mc.textRenderer.getWidth(text) <= maxW) return text;
        String trimmed = text;
        while (trimmed.length() > 3 && mc.textRenderer.getWidth(trimmed + "...") > maxW) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed + "...";
    }

    private HudRenderer() {}
}
