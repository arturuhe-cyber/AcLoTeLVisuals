package dev.aclotel.visual.hud;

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

public final class SpotifyService {
    public static final SpotifyService INSTANCE = new SpotifyService();
    public static final int STATE_NONE = 0;
    public static final int STATE_LOADING = 1;
    public static final int STATE_OK = 2;

    public record LyricLine(long timeMs, String text) {}

    public record Snapshot(boolean hasTrack, boolean playing, String title, String artist,
                           long positionMs, long durationMs, int lyricsState, List<LyricLine> lyrics) {
        public int lineIndex(long posMs) {
            int idx = -1;
            for (int i = 0; i < lyrics.size(); i++) {
                if (lyrics.get(i).timeMs() <= posMs) idx = i;
                else break;
            }
            return idx;
        }
    }

    private volatile Snapshot current = new Snapshot(false, false, "", "", 0, 0, STATE_NONE, List.of());
    private volatile long lastRequest;
    private volatile boolean polling;
    private String lastRaw = "";
    private long trackStartedAt;
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    private static final Pattern LRC = Pattern.compile("\\[(\\d+):(\\d+)\\.(\\d+)]\\s*(.*)");

    public static boolean isSupported() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    public Snapshot snapshot() {
        Snapshot s = current;
        if (s.hasTrack() && s.playing()) {
            long pos = System.currentTimeMillis() - trackStartedAt;
            return new Snapshot(true, true, s.title(), s.artist(), pos, s.durationMs(), s.lyricsState(), s.lyrics());
        }
        return s;
    }

    public void request() {
        long now = System.currentTimeMillis();
        if (polling || now - lastRequest < 1800) return;
        lastRequest = now;
        polling = true;
        new Thread(() -> {
            try {
                String raw = readTitle();
                if (raw == null || raw.isEmpty()) {
                    current = new Snapshot(false, false, "", "", 0, 0, STATE_NONE, List.of());
                    lastRaw = "";
                } else if (raw.equalsIgnoreCase("Spotify") || raw.equalsIgnoreCase("Spotify Free") || raw.equalsIgnoreCase("Spotify Premium")) {
                    Snapshot prev = current;
                    current = new Snapshot(prev.hasTrack(), false, prev.title(), prev.artist(), prev.positionMs(), prev.durationMs(), prev.lyricsState(), prev.lyrics());
                } else if (!raw.equals(lastRaw)) {
                    lastRaw = raw;
                    trackStartedAt = System.currentTimeMillis();
                    int dash = raw.indexOf(" - ");
                    String artist = dash > 0 ? raw.substring(0, dash).trim() : "Spotify";
                    String title = dash > 0 ? raw.substring(dash + 3).trim() : raw;
                    current = new Snapshot(true, true, title, artist, 0, 210_000L, STATE_LOADING, List.of());
                    List<LyricLine> lines = fetchLyrics(artist, title);
                    current = new Snapshot(true, true, title, artist, System.currentTimeMillis() - trackStartedAt, 210_000L, lines.isEmpty() ? STATE_NONE : STATE_OK, lines);
                }
            } catch (Exception ignored) {
            } finally {
                polling = false;
            }
        }, "AcLotel-Spotify").start();
    }

    private static String readTitle() {
        if (!isSupported()) return null;
        try {
            ProcessBuilder pb = new ProcessBuilder("powershell", "-NoProfile", "-Command",
                    "[Console]::OutputEncoding = [System.Text.Encoding]::UTF8; (Get-Process spotify -ErrorAction SilentlyContinue | Where-Object { $_.MainWindowTitle -ne '' } | Select-Object -First 1).MainWindowTitle");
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

    private static List<LyricLine> fetchLyrics(String artist, String title) {
        List<LyricLine> res = new ArrayList<>();
        try {
            String q = URLEncoder.encode(artist + " " + title, StandardCharsets.UTF_8);
            HttpRequest req = HttpRequest.newBuilder().uri(URI.create("https://lrclib.net" + q))
                    .header("User-Agent", "AcLotelVisual/1.0").timeout(Duration.ofSeconds(5)).GET().build();
            HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() != 200) return res;
            JsonArray arr = JsonParser.parseString(resp.body()).getAsJsonArray();
            if (arr.isEmpty()) return res;
            JsonObject first = arr.get(0).getAsJsonObject();
            if (first.has("syncedLyrics") && !first.get("syncedLyrics").isJsonNull()) {
                for (String line : first.get("syncedLyrics").getAsString().split("\n")) {
                    Matcher m = LRC.matcher(line.trim());
                    if (m.matches()) {
                        long ms = Long.parseLong(m.group(1)) * 60_000L + Long.parseLong(m.group(2)) * 1000L
                                + Long.parseLong(m.group(3)) * (m.group(3).length() == 2 ? 10 : 1);
                        String txt = m.group(4).trim();
                        if (!txt.isEmpty()) res.add(new LyricLine(ms, txt));
                    }
                }
            }
        } catch (Exception ignored) {}
        return res;
    }

    private SpotifyService() {}
}
