package dev.aclotel;

import dev.aclotel.gui.ClickGuiScreen;
import dev.aclotel.render.HudRenderer;
import dev.aclotel.render.WorldVisuals;
import dev.aclotel.util.ConfigManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

public final class AcLoTeLClient implements ClientModInitializer {

    public static KeyBinding openGuiKey;
    public static final WorldVisuals WORLD_VISUALS = new WorldVisuals();
    private boolean wasGuiKeyDown = false;
    private boolean appliedNightVision = false;
    private final Map<Module, Boolean> keyStates = new HashMap<>();

    @Override
    public void onInitializeClient() {
        ConfigManager.load();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("aclotel", "main"));
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aclotel.gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                category
        ));

        HudElementRegistry.attachElementAfter(
                VanillaHudElements.CHAT,
                Identifier.of("aclotel", "hud"),
                HudRenderer::render
        );

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        ClientPreAttackCallback.EVENT.register((client, player, target) -> {
            WORLD_VISUALS.onPlayerAttack();
            return false;
        });

        AcLoTeLClient.WORLD_VISUALS.register();
    }

    private void onTick(MinecraftClient client) {
        if (Alts.list.isEmpty()) Alts.init(client);

        boolean down = openGuiKey.isPressed();
        if (down && !wasGuiKeyDown && client.currentScreen == null) {
            client.setScreen(new ClickGuiScreen());
        }
        wasGuiKeyDown = down;

        if (client.currentScreen == null && client.getWindow() != null) {
            var window = client.getWindow();
            for (Module m : Modules.ALL) {
                if (m.bindKey == GLFW.GLFW_KEY_UNKNOWN) continue;
                boolean pressed = InputUtil.isKeyPressed(window, m.bindKey);
                boolean prev = keyStates.getOrDefault(m, false);
                if (pressed && !prev) {
                    m.enabled = !m.enabled;
                    ConfigManager.save();
                }
                keyStates.put(m, pressed);
            }
        }

        if (client.player != null) {
            if (client.player.isOnGround() && client.options.jumpKey.isPressed()) {
                WORLD_VISUALS.onJump(client.player);
            }

            if (Modules.FULLBRIGHT.enabled) {
                client.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
                appliedNightVision = true;
            } else if (appliedNightVision) {
                client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
                appliedNightVision = false;
            }

            if (Modules.AUTO_SPRINT.enabled && client.options.forwardKey.isPressed() && !client.player.isSneaking()) {
                client.player.setSprinting(true);
            }

            if (Modules.NO_RENDER.enabled) {
                client.player.removeStatusEffect(StatusEffects.NAUSEA);
                client.player.removeStatusEffect(StatusEffects.BLINDNESS);
                client.player.removeStatusEffect(StatusEffects.DARKNESS);
            }
        }
    }
}
