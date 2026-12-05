package dev.aclotel;

import dev.aclotel.gui.ClickGuiScreen;
import dev.aclotel.render.HudRenderer;
import dev.aclotel.render.WorldVisuals;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

public final class AcLoTeLClient implements ClientModInitializer {

    public static KeyBinding openGuiKey;
    public static final WorldVisuals WORLD_VISUALS = new WorldVisuals();
    private boolean wasGuiKeyDown = false;
    private final Map<Module, Boolean> keyStates = new HashMap<>();

    @Override
    public void onInitializeClient() {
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
                }
                keyStates.put(m, pressed);
            }
        }

        if (client.player != null && client.player.isOnGround() && client.options.jumpKey.isPressed()) {
            WORLD_VISUALS.onJump(client.player);
        }
    }
}
