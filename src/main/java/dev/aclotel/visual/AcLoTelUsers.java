package dev.aclotel.visual.util;

import dev.aclotel.visual.AcLotelClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Список ников пользователей AcLoTeL. Владелец мода (ник текущей сессии) считается всегда.
 * Остальные ники хранятся в config/aclotel_users.txt (по одному на строку, # — комментарий).
 */
public final class AcLotelUsers {
    private static final Set<String> NAMES = ConcurrentHashMap.newKeySet();
    private static Path file;

    private AcLotelUsers() {
    }

    public static void load() {
        file = FabricLoader.getInstance().getConfigDir().resolve("aclotel_users.txt");
        NAMES.clear();
        try {
            if (!Files.exists(file)) {
                Files.writeString(file,
                        "# Ники пользователей AcLoTeL (по одному на строку).\n"
                                + "# Рядом с ними в Tab рисуется иконка мода. Ваш собственный ник добавлять не нужно.\n",
                        StandardCharsets.UTF_8);
                return;
            }
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String s = line.trim();
                if (!s.isEmpty() && !s.startsWith("#")) {
                    NAMES.add(s.toLowerCase(Locale.ROOT));
                }
            }
        } catch (IOException e) {
            AcLotelClient.LOGGER.warn("Не удалось прочитать aclotel_users.txt", e);
        }
    }

    public static void save() {
        if (file == null) {
            return;
        }
        List<String> lines = new ArrayList<>();
        lines.add("# Ники пользователей AcLoTeL (по одному на строку).");
        List<String> sorted = new ArrayList<>(NAMES);
        Collections.sort(sorted);
        lines.addAll(sorted);
        try {
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            AcLotelClient.LOGGER.warn("Не удалось сохранить aclotel_users.txt", e);
        }
    }

    public static boolean add(String name) {
        boolean added = NAMES.add(name.trim().toLowerCase(Locale.ROOT));
        if (added) {
            save();
        }
        return added;
    }

    public static boolean remove(String name) {
        boolean removed = NAMES.remove(name.trim().toLowerCase(Locale.ROOT));
        if (removed) {
            save();
        }
        return removed;
    }

    public static Set<String> names() {
        return Collections.unmodifiableSet(NAMES);
    }

    /** Ник владельца — это ник текущей сессии (меняется вместе с Alt Manager). */
    public static String owner() {
        return MinecraftClient.getInstance().getSession().getUsername();
    }

    public static boolean isUser(String nick) {
        if (nick == null || nick.isEmpty()) {
            return false;
        }
        String low = nick.toLowerCase(Locale.ROOT);
        return low.equals(owner().toLowerCase(Locale.ROOT)) || NAMES.contains(low);
    }

    /**
     * Проверяет, относится ли отображаемая строка Tab-листа к пользователю мода.
     * Строка может содержать префиксы команды, скобки и т.п., поэтому разбиваем её на ники-токены.
     */
    public static boolean matches(String displayed) {
        if (displayed == null || displayed.isEmpty()) {
            return false;
        }
        for (String token : displayed.split("[^A-Za-z0-9_]+")) {
            if (token.length() >= 3 && isUser(token)) {
                return true;
            }
        }
        return false;
    }
}
