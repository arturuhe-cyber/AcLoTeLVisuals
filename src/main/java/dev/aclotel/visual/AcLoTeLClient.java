package dev.aclotel.visual;

import dev.aclotel.visual.config.ConfigManager;
import dev.aclotel.visual.gui.ClickGuiScreen;
import dev.aclotel.visual.hud.HudRenderer;
import dev.aclotel.visual.hud.SpotifyService;
import dev.aclotel.visual.module.KeybindHandler;
import dev.aclotel.visual.module.ModuleManager;
import dev.aclotel.visual.util.AcLotelUsers;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Function;

public final class AcLotelClient implements ClientModInitializer {
    public static final String MOD_ID = "aclotel";
    public static final String NAME = "AcLoTeL Visual";
    public static final Logger LOGGER = LoggerFactory.getLogger(NAME);

    private static ModuleManager modules;
    private static ConfigManager config;

    /** Фабрика экрана Alt Manager; регистрируется в следующей порции: setAltManagerFactory(AltManagerScreen::new). */
    private static Function<Screen, Screen> altManagerFactory;

    private static KeyBinding openGuiKey;

    @Override
    public void onInitializeClient() {
        modules = new ModuleManager();
        config = new ConfigManager(FabricLoader.getInstance().getConfigDir().resolve("aclotel_visual.json"), modules);
        config.load();
        modules.setChangeListener(config::markDirty);

        AcLotelUsers.load();

        // Right Shift -> ClickGUI
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aclotel.open_gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                category
        ));

        HudRenderer.init();

        KeybindHandler binds = new KeybindHandler(modules);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if (client.player != null && client.currentScreen == null) {
                    client.setScreen(new ClickGuiScreen());
                }
            }
            binds.tick(client);
            modules.tick(client);
            config.tick();
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            config.save();
            SpotifyService.INSTANCE.shutdown();
        });

        LOGGER.info("{}: загружено модулей: {}", NAME, modules.all().size());
    }

    public static ModuleManager modules() {
        return modules;
    }

    public static ConfigManager config() {
        return config;
    }

    public static void setAltManagerFactory(Function<Screen, Screen> factory) {
        altManagerFactory = factory;
    }

    /** Создаёт экран Alt Manager или возвращает null, если он ещё не подключён. */
    public static Screen createAltManager(Screen parent) {
        return altManagerFactory == null ? null : altManagerFactory.apply(parent);
    }

    public static MinecraftClient mc() {
        return MinecraftClient.getInstance();
    }
}
