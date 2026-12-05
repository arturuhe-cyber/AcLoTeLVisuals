package dev.aclotel.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SpotifyTracker {

    public record LyricLine(long timeMs, String text) {}

    public static volatile String currentTitle = "Spotify не запущен";
    public static volatile String currentArtist = "Откройте приложение Spotify";
    public static volatile boolean isPlaying = false;

    private static volatile List<LyricLine> syncedLyrics = new ArrayList<>();
    private static volatile long trackStartTime = 0;
    private static String lastRawTrack = "";
    private static long lastPollTime = 0;
    private static boolean polling = false;

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .build();

    private static final Pattern LRC_PATTERN = Pattern.compile("\\[(\\d+):(\\d+)\\.(\\d+)]\\s*(.*)");

    public static void update() {
        long now = System.currentTimeMillis();
        if (polling || now - lastPollTime < 1500) return;
        lastPollTime = now;
        polling = true;

        new Thread(() -> {
            try {
                String windowTitle = readSpotifyWindowTitle();
                if (windowTitle == null || windowTitle.isEmpty()) {
                    isPlaying = false;
                    currentTitle = "Spotify не запущен";
                    currentArtist = "Откройте приложение Spotify";
                    syncedLyrics = List.of();
                    lastRawTrack = "";
                } else if (windowTitle.equalsIgnoreCase("Spotify") || windowTitle.equalsIgnoreCase("Spotify Free") || windowTitle.equalsIgnoreCase("Spotify Premium")) {
                    isPlaying = false;
                    currentTitle = "На паузе";
                    currentArtist = "Нажмите Play в Spotify";
                } else {
                    isPlaying = true;
                    if (!windowTitle.equals(lastRawTrack)) {
                        lastRawTrack = windowTitle;
                        trackStartTime = System.currentTimeMillis();
                        parseTrackAndFetchLyrics(windowTitle);
                    }
                }
            } catch (Exception ignored) {
            } finally {
                polling = false;
            }
        }, "AcLoTeL-Spotify-Poller").start();
    }

    private static String readSpotifyWindowTitle() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (!os.contains("win")) return null;
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "powershell", "-NoProfile", "-Command",
                    "[Console]::OutputEncoding = [System.Text.Encoding]::UTF8; " +
                    "(Get-Process spotify -ErrorAction SilentlyContinue | Where-Object { $_.MainWindowTitle -ne '' } | Select-Object -First 1).MainWindowTitle"
            );
            pb.redirectErrorStream(true);
            Process p = pb.start();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String line = br.readLine();
                p.waitFor();
                return line != null ? line.trim() : null;
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static void parseTrackAndFetchLyrics(String raw) {
        int dash = raw.indexOf(" - ");
        if (dash > 0) {
            currentArtist = raw.substring(0, dash).trim();
            currentTitle = raw.substring(dash + 3).trim();
        } else {
            currentTitle = raw;
            currentArtist = "Spotify";
        }
        syncedLyrics = fetchLyricsFromLrcLib(currentArtist, currentTitle);
    }

    private static List<LyricLine> fetchLyricsFromLrcLib(String artist, String title) {
        List<LyricLine> result = new ArrayList<>();
        try {
            String q = URLEncoder.encode(artist + " " + title, StandardCharsets.UTF_8);
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://lrclib.net" + q))
                    .header("User-Agent", "AcLoTeLVisual/1.0")
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();

            HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() != 200) return result;

            JsonArray arr = JsonParser.parseString(resp.body()).getAsJsonArray();
            if (arr.isEmpty()) return result;

            JsonObject first = arr.get(0).getAsJsonObject();
            if (first.has("syncedLyrics") && !first.get("syncedLyrics").isJsonNull()) {
                String lrc = first.get("syncedLyrics").getAsString();
                for (String line : lrc.split("\n")) {
                    Matcher m = LRC_PATTERN.matcher(line.trim());
                    if (m.matches()) {
                        long min = Long.parseLong(m.group(1));
                        long sec = Long.parseLong(m.group(2));
                        String msStr = m.group(3);
                        long ms = Long.parseLong(msStr) * (msStr.length() == 2 ? 10 : 1);
                        String text = m.group(4).trim();
                        if (!text.isEmpty()) {
                            result.add(new LyricLine(min * 60_000L + sec * 1000L + ms, text));
                        }
                    }
                }
            } else if (first.has("plainLyrics") && !first.get("plainLyrics").isJsonNull()) {
                String plain = first.get("plainLyrics").getAsString();
                long fakeTime = 0;
                for (String line : plain.split("\n")) {
                    if (!line.trim().isEmpty()) {
                        result.add(new LyricLine(fakeTime, line.trim()));
                        fakeTime += 3200L;
                    }
                }
            }
        } catch (Exception ignored) {}
        return result;
    }

    public static String[] getThreeLines() {
        List<LyricLine> list = syncedLyrics;
        if (!isPlaying) return new String[]{"", "Ожидание трека...", ""};
        if (list.isEmpty()) return new String[]{"", "Текст песни не найден", ""};

        long elapsed = System.currentTimeMillis() - trackStartTime;
        int active = 0;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).timeMs() <= elapsed) active = i;
            else break;
        }

        String prev = active > 0 ? list.get(active - 1).text() : "";
        String curr = list.get(active).text();
        String next = active + 1 < list.size() ? list.get(active + 1).text() : "";
        return new String[]{prev, curr, next};
    }

    private SpotifyTracker() {}
}
