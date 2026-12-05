package dev.aclotel;

import dev.aclotel.gui.ClickGuiScreen;
import dev.aclotel.render.HudRenderer;
import dev.aclotel.render.WorldVisuals;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class AcLoTeLClient implements ClientModInitializer {

    public static KeyBinding openGuiKey;
    public static final WorldVisuals WORLD_VISUALS = new WorldVisuals();
    private boolean wasGuiKeyDown = false;

    @Override
    public void onInitializeClient() {
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aclotel.gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "key.category.aclotel.main"
        ));

        HudLayerRegistrationCallback.EVENT.register(layeredDrawer ->
                layeredDrawer.attachLayerAfter(IdentifiedLayer.CHAT,
                        Identifier.of("aclotel", "hud"),
                        HudRenderer::render));

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        ClientPreAttackCallback.EVENT.register((player, hand) -> {
            WORLD_VISUALS.onPlayerAttack();
            return net.minecraft.util.ActionResult.PASS;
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

        if (client.player != null && client.player.isOnGround() && client.player.jumping) {
            WORLD_VISUALS.onJump(client.player);
        }
    }
}
