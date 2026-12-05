package dev.aclotel.render;

import dev.aclotel.Alts;
import dev.aclotel.Modules;
import dev.aclotel.gui.ClickGuiScreen;
import dev.aclotel.util.ConfigManager;
import dev.aclotel.util.SpotifyTracker;
import dev.aclotel.util.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

import java.util.Arrays;
import java.util.Collection;

public final class HudRenderer {

    private static final ItemStack AXOLOTL_ICON = new ItemStack(Items.AXOLOTL_BUCKET);
    private static final ItemStack MUSIC_DISC_ICON = new ItemStack(Items.MUSIC_DISC_CAT);
    private static float hpDisplayed = -1f;

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden || !Modules.UI_MODULE.enabled) return;

        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();

        if (ConfigManager.targetX < 0) { ConfigManager.targetX = sw / 2 + 55; ConfigManager.targetY = sh / 2 - 65; }
        if (ConfigManager.spotifyY < 0) { ConfigManager.spotifyY = sh - 100; }
        if (ConfigManager.armorX < 0) { ConfigManager.armorX = sw / 2 + 95; ConfigManager.armorY = sh - 24; }

        if (Modules.WATERMARK.enabled) renderWatermark(ctx, mc);
        if (Modules.ARRAY_LIST.enabled) renderArrayList(ctx, mc);
        if (Modules.TARGET_HUD.enabled) renderTargetHud(ctx, mc);
        if (Modules.SPOTIFY_HUD.enabled) renderSpotify(ctx, mc);
        if (Modules.ARMOR_HUD.enabled) renderArmorHud(ctx, mc);
        if (Modules.POTIONS_HUD.enabled) renderPotionsHud(ctx, mc);
        if (Modules.KEYSTROKES.enabled) renderKeystrokes(ctx, mc);
        if (Modules.CROSSHAIR.enabled) renderCrosshair(ctx, mc);
    }

    private static void renderWatermark(DrawContext ctx, MinecraftClient mc) {
        String title = "AcLoTeL Visual";
        String nick = Alts.currentName();
        String sep = " | ";

        int textW = mc.textRenderer.getWidth(title + sep + nick);
        int x = ConfigManager.wmX, y = ConfigManager.wmY;
        int w = textW + 30, h = 20;

        drawBox(ctx, x, y, w, h, Modules.accentColor);
        ctx.drawItem(AXOLOTL_ICON, x + 4, y + 2);

        int tx = x + 23, ty = y + 6;
        ctx.drawText(mc.textRenderer, Text.literal(title), tx, ty, 0xFFFFFFFF, true);
        tx += mc.textRenderer.getWidth(title);
        ctx.drawText(mc.textRenderer, Text.literal(sep), tx, ty, 0xFF6E6E8A, false);
        tx += mc.textRenderer.getWidth(sep);
        ctx.drawText(mc.textRenderer, Text.literal(nick), tx, ty, 0xFF8FB8FF, true);
    }

    private static void renderTargetHud(DrawContext ctx, MinecraftClient mc) {
        boolean preview = mc.currentScreen instanceof ClickGuiScreen;
        LivingEntity target = null;
        if (mc.crosshairTarget != null && mc.crosshairTarget.getType() == HitResult.Type.ENTITY
                && ((EntityHitResult) mc.crosshairTarget).getEntity() instanceof LivingEntity le) {
            target = le;
        } else if (preview && mc.player != null) {
            target = mc.player;
        }

        if (target == null) {
            hpDisplayed = -1f;
            return;
        }

        float hp = target.getHealth();
        float maxHp = target.getMaxHealth();
        if (hpDisplayed < 0) hpDisplayed = hp;
        hpDisplayed += (hp - hpDisplayed) * 0.15f;

        int x = ConfigManager.targetX, y = ConfigManager.targetY, w = 150, h = 34;
        drawBox(ctx, x, y, w, h, Modules.accentColor);

        if (target instanceof PlayerEntity playerEntity) {
            PlayerListEntry entry = mc.getNetworkHandler() != null ? mc.getNetworkHandler().getPlayerListEntry(playerEntity.getUuid()) : null;
            SkinTextures skin = entry != null ? entry.getSkinTextures() : DefaultSkinHelper.getSkinTextures(playerEntity.getUuid());
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, skin.body().texturePath(), x + 5, y + 5, 8, 8, 8, 8, 64, 64);
        } else {
            ctx.drawItem(AXOLOTL_ICON, x + 6, y + 9);
        }

        ctx.drawText(mc.textRenderer, Text.literal(target.getName().getString()), x + 30, y + 5, 0xFFFFFFFF, false);

        int barX = x + 30, barY = y + 17, barW = w - 36, barH = 4;
        ctx.fill(barX, barY, barX + barW, barY + barH, 0x33FFFFFF);
        int filled = Math.round(barW * Math.max(0, Math.min(1, hpDisplayed / Math.max(1, maxHp))));
        int hpColor = Theme.lerpColor(Theme.HP_LOW, Theme.HP_GOOD, hpDisplayed / Math.max(1, maxHp));
        ctx.fill(barX, barY, barX + filled, barY + barH, hpColor);

        float dist = mc.player != null ? mc.player.distanceTo(target) : 0f;
        ctx.drawText(mc.textRenderer, Text.literal(String.format("❤ %.0f/%.0f  %.1fm", hpDisplayed, maxHp, dist)),
                x + 30, y + 23, 0xFFB0B0C8, false);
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

        int w = Math.max(165, maxLineW);
        int h = Modules.LYRICS.enabled ? 70 : 30;
        int x = ConfigManager.spotifyX, y = ConfigManager.spotifyY;

        drawBox(ctx, x, y, w, h, SpotifyTracker.isPlaying ? 0xFF1DB954 : Modules.accentColor);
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

    private static void renderArmorHud(DrawContext ctx, MinecraftClient mc) {
        if (mc.player == null) return;
        int x = ConfigManager.armorX, y = ConfigManager.armorY;
        int w = 74, h = 20;
        drawBox(ctx, x, y, w, h, Modules.accentColor);

        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int ix = x + 3;
        for (EquipmentSlot slot : slots) {
            ItemStack stack = mc.player.getEquippedStack(slot);
            if (!stack.isEmpty()) {
                ctx.drawItem(stack, ix, y + 2);
                ctx.drawStackOverlay(mc.textRenderer, stack, ix, y + 2);
            }
            ix += 17;
        }
    }

    private static void renderPotionsHud(DrawContext ctx, MinecraftClient mc) {
        if (mc.player == null) return;
        Collection effects = mc.player.getStatusEffects();
        boolean preview = mc.currentScreen instanceof ClickGuiScreen;
        if (effects.isEmpty() && !preview) return;

        int x = ConfigManager.potionsX, y = ConfigManager.potionsY;
        int w = 115;
        int count = effects.isEmpty() ? 1 : effects.size();
        int h = 16 + count * 12;

        drawBox(ctx, x, y, w, h, Modules.accentColor);
        ctx.drawText(mc.textRenderer, Text.literal("Potions"), x + 6, y + 4, 0xFF8FB8FF, true);

        int py = y + 16;
        if (effects.isEmpty()) {
            ctx.drawText(mc.textRenderer, Text.literal("Нет активных эффектов"), x + 6, py, 0xFF9898B0, false);
            return;
        }
        for (Object obj : effects) {
            StatusEffectInstance eff = (StatusEffectInstance) obj;
            String name = eff.getEffectType().value().getName().getString();
            int sec = eff.getDuration() / 20;
            String time = String.format("%d:%02d", sec / 60, sec % 60);
            ctx.drawText(mc.textRenderer, Text.literal(trimText(mc, name, 75)), x + 6, py, 0xFFFFFFFF, false);
            int tw = mc.textRenderer.getWidth(time);
            ctx.drawText(mc.textRenderer, Text.literal(time), x + w - tw - 6, py, 0xFF8FB8FF, false);
            py += 12;
        }
    }

    private static void renderKeystrokes(DrawContext ctx, MinecraftClient mc) {
        int x = ConfigManager.keystrokesX, y = ConfigManager.keystrokesY;
        int size = 20, gap = 2;

        boolean w = mc.options.forwardKey.isPressed();
        boolean a = mc.options.leftKey.isPressed();
        boolean s = mc.options.backKey.isPressed();
        boolean d = mc.options.rightKey.isPressed();
        boolean lmb = mc.options.attackKey.isPressed();
        boolean rmb = mc.options.useKey.isPressed();

        drawKey(ctx, mc, "W", x + size + gap, y, size, size, w);
        drawKey(ctx, mc, "A", x, y + size + gap, size, size, a);
        drawKey(ctx, mc, "S", x + size + gap, y + size + gap, size, size, s);
drawKey(ctx, mc, "D", x + (size + gap) * 2, y + size + gap, size, size, d);
int mouseW = (size * 3 + gap) / 2;
int mouseY = y + (size + gap) * 2;
drawKey(ctx, mc, "LMB", x, mouseY, mouseW, 16, lmb);
drawKey(ctx, mc, "RMB", x + mouseW + gap, mouseY, mouseW, 16, rmb);
}
private static void drawKey(DrawContext ctx, MinecraftClient mc, String label, int x, int y, int w, int h, boolean pressed) {
int bg = pressed ? Modules.accentColor : 0xCC120F22;
ctx.fill(x, y, x + w, y + h, bg);
ctx.fill(x, y, x + w, y + 1, pressed ? 0xFFFFFFFF : 0x33FFFFFF);
int tw = mc.textRenderer.getWidth(label);
ctx.drawText(mc.textRenderer, Text.literal(label), x + (w - tw) / 2, y + (h - 8) / 2, 0xFFFFFFFF, false);
}
private static void renderArrayList(DrawContext ctx, MinecraftClient mc) {
int sw = mc.getWindow().getScaledWidth();
int count = 0;
for (dev.aclotel.Module m : Modules.ALL) {
if (m.enabled && !m.name.equals("Watermark") && !m.name.equals("UI")) count++;
}
String[] on = new String[count];
int idx = 0;
for (dev.aclotel.Module m : Modules.ALL) {
if (m.enabled && !m.name.equals("Watermark") && !m.name.equals("UI")) on[idx++] = m.name;
}
Arrays.sort(on, (a, b) -> b.length() - a.length());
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
private static void drawBox(DrawContext ctx, int x, int y, int w, int h, int topAccent) {
ctx.fillGradient(x, y, x + w, y + h, 0xDF1A1530, 0xDF100D20);
ctx.fill(x, y, x + w, y + 1, topAccent);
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
