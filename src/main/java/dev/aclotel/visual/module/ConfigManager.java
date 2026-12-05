package dev.aclotel.visual.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.aclotel.visual.AcLotelClient;
import dev.aclotel.visual.module.HudModule;
import dev.aclotel.visual.module.Module;
import dev.aclotel.visual.module.setting.*;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ConfigManager {
    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("aclotel_visual.json");
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public void save() {
        try {
            JsonObject root = new JsonObject();
            root.addProperty("accent", AcLotelClient.modules().theme().accent.get());
            root.addProperty("alpha", AcLotelClient.modules().theme().alpha.get());
            JsonObject mods = new JsonObject();
            for (Module m : AcLotelClient.modules().all()) {
                JsonObject o = new JsonObject();
                o.addProperty("active", m.isActive());
                o.addProperty("key", m.key());
                if (m instanceof HudModule hm) {
                    o.addProperty("rx", hm.relX());
                    o.addProperty("ry", hm.relY());
                }
                JsonObject sets = new JsonObject();
                for (Setting<?> s : m.settings()) {
                    if (s instanceof BooleanSetting b) sets.addProperty(s.id(), b.get());
                    else if (s instanceof NumberSetting n) sets.addProperty(s.id(), n.get());
                    else if (s instanceof ModeSetting ms) sets.addProperty(s.id(), ms.get());
                    else if (s instanceof ColorSetting c) sets.addProperty(s.id(), c.get());
                }
                o.add("settings", sets);
                mods.add(m.id(), o);
            }
            root.add("modules", mods);
            Files.writeString(file, gson.toJson(root));
        } catch (Exception ignored) {}
    }

    public void load() {
        try {
            if (!Files.exists(file)) return;
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            if (root.has("accent")) AcLotelClient.modules().theme().accent.set(root.get("accent").getAsInt());
            if (root.has("alpha")) AcLotelClient.modules().theme().alpha.set(root.get("alpha").getAsDouble());
            if (!root.has("modules")) return;
            JsonObject mods = root.getAsJsonObject("modules");
            for (Module m : AcLotelClient.modules().all()) {
                if (!mods.has(m.id())) continue;
                JsonObject o = mods.getAsJsonObject(m.id());
                if (o.has("active")) m.setActive(o.get("active").getAsBoolean());
                if (o.has("key")) m.setKey(o.get("key").getAsInt());
                if (m instanceof HudModule hm && o.has("rx") && o.has("ry")) {
                    hm.setRel(o.get("rx").getAsDouble(), o.get("ry").getAsDouble());
                }
                if (o.has("settings")) {
                    JsonObject sets = o.getAsJsonObject("settings");
                    for (Setting<?> s : m.settings()) {
                        if (!sets.has(s.id())) continue;
                        if (s instanceof BooleanSetting b) b.set(sets.get(s.id()).getAsBoolean());
                        else if (s instanceof NumberSetting n) n.set(sets.get(s.id()).getAsDouble());
                        else if (s instanceof ModeSetting ms) ms.set(sets.get(s.id()).getAsString());
                        else if (s instanceof ColorSetting c) c.set(sets.get(s.id()).getAsInt());
                    }
                }
            }
        } catch (Exception ignored) {}
    }
}
