package dev.aclotel.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.aclotel.Module;
import dev.aclotel.Modules;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public final class ConfigManager {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("aclotel_visual.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static int wmX = 8, wmY = 8;
    public static int targetX = -1, targetY = -1;
    public static int spotifyX = 8, spotifyY = -1;
    public static int armorX = -1, armorY = -1;
    public static int potionsX = 8, potionsY = 120;
    public static int keystrokesX = 8, keystrokesY = 40;

    public static void save() {
        try {
            JsonObject root = new JsonObject();
            root.addProperty("accentColor", Modules.accentColor);
            root.addProperty("wmX", wmX); root.addProperty("wmY", wmY);
            root.addProperty("targetX", targetX); root.addProperty("targetY", targetY);
            root.addProperty("spotifyX", spotifyX); root.addProperty("spotifyY", spotifyY);
            root.addProperty("armorX", armorX); root.addProperty("armorY", armorY);
            root.addProperty("potionsX", potionsX); root.addProperty("potionsY", potionsY);
            root.addProperty("keystrokesX", keystrokesX); root.addProperty("keystrokesY", keystrokesY);

            JsonObject mods = new JsonObject();
            for (Module m : Modules.ALL) {
                JsonObject mObj = new JsonObject();
                mObj.addProperty("enabled", m.enabled);
                mObj.addProperty("bind", m.bindKey);
                mods.add(m.name, mObj);
            }
            root.add("modules", mods);
            Files.writeString(FILE, GSON.toJson(root));
        } catch (Exception ignored) {}
    }

    public static void load() {
        try {
            if (!Files.exists(FILE)) return;
            JsonObject root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            if (root.has("accentColor")) Modules.accentColor = root.get("accentColor").getAsInt();
            if (root.has("wmX")) wmX = root.get("wmX").getAsInt();
            if (root.has("wmY")) wmY = root.get("wmY").getAsInt();
            if (root.has("targetX")) targetX = root.get("targetX").getAsInt();
            if (root.has("targetY")) targetY = root.get("targetY").getAsInt();
            if (root.has("spotifyX")) spotifyX = root.get("spotifyX").getAsInt();
            if (root.has("spotifyY")) spotifyY = root.get("spotifyY").getAsInt();
            if (root.has("armorX")) armorX = root.get("armorX").getAsInt();
            if (root.has("armorY")) armorY = root.get("armorY").getAsInt();
            if (root.has("potionsX")) potionsX = root.get("potionsX").getAsInt();
            if (root.has("potionsY")) potionsY = root.get("potionsY").getAsInt();
            if (root.has("keystrokesX")) keystrokesX = root.get("keystrokesX").getAsInt();
            if (root.has("keystrokesY")) keystrokesY = root.get("keystrokesY").getAsInt();

            if (root.has("modules")) {
                JsonObject mods = root.getAsJsonObject("modules");
                for (Module m : Modules.ALL) {
                    if (mods.has(m.name)) {
                        JsonObject mObj = mods.getAsJsonObject(m.name);
                        if (mObj.has("enabled")) m.enabled = mObj.get("enabled").getAsBoolean();
                        if (mObj.has("bind")) m.bindKey = mObj.get("bind").getAsInt();
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    private ConfigManager() {}
}
