package dev.aclotel;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.aclotel.mixin.MinecraftClientAccessor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;
import net.minecraft.text.Text;
import net.minecraft.util.Uuids;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/** Alt Manager: хранит аккаунты в config/aclotel_alts.json и меняет сессию клиента (Cracked / offline). */
public final class Alts {
    public static final class Account {
        public String name;
        public String type; // "Cracked" | "Microsoft"
        public Account(String name, String type) { this.name = name; this.type = type; }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String[] P1 = {"Frost", "Snow", "Ice", "Night", "Aurora", "Polar", "Winter", "Luna", "Blizzard", "Shadow"};
    private static final String[] P2 = {"Walker", "Wolf", "Byte", "Fox", "Rider", "Storm", "Lord", "King", "Hunter", "Owl"};

    public static List<Account> list = new ArrayList<>();
    public static int active = 0;
    private static Session originalSession;

    public static void init(MinecraftClient mc) {
        originalSession = mc.getSession();
        load();
        if (list.isEmpty()) {
            list.add(new Account(originalSession.getUsername(), "Microsoft"));
            active = 0;
            save();
        }
    }

    public static String randomName() {
        Random r = new Random();
        return P1[r.nextInt(P1.length)] + P2[r.nextInt(P2.length)] + r.nextInt(99);
    }

    public static void add(String name, String type) {
        name = name.trim();
        if (name.isEmpty() || name.length() > 16) return;
        list.add(new Account(name, type));
        save();
    }

    public static void remove(int i) {
        if (i < 0 || i >= list.size()) return;
        list.remove(i);
        if (active == i) active = 0;
        else if (active > i) active--;
        save();
    }

    public static void activate(int i) {
        if (i < 0 || i >= list.size()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        Account a = list.get(i);
        if ("Cracked".equals(a.type)) {
            Session s = new Session(a.name, Uuids.getOfflinePlayerUuid(a.name), "", Optional.empty(), Optional.empty());
            ((MinecraftClientAccessor) mc).aclotel$setSession(s);
        } else if (a.name.equals(originalSession.getUsername())) {
            ((MinecraftClientAccessor) mc).aclotel$setSession(originalSession);
        } else {
            if (mc.player != null) mc.player.sendMessage(Text.literal("§b[AcLoTeL]§r Microsoft-вход для чужих аккаунтов не поддерживается (нужен токен)."), false);
            return;
        }
        active = i;
        save();
    }

    public static String currentName() {
        return MinecraftClient.getInstance().getSession().getUsername();
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("aclotel_alts.json");
    }

    private static void load() {
        try {
            Path f = file();
            if (Files.exists(f)) {
                List<Account> l = GSON.fromJson(Files.readString(f), new TypeToken<List<Account>>() {}.getType());
                if (l != null) list = l;
            }
        } catch (Exception ignored) {}
    }

    private static void save() {
        try { Files.writeString(file(), GSON.toJson(list)); } catch (Exception ignored) {}
    }

    private Alts() {}
}
