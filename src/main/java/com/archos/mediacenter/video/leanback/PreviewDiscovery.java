package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.preference.PreferenceManager;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;
import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.json.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import okhttp3.*;
import okhttp3.ResponseBody;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.*;
import com.archos.mediacenter.video.browser.adapters.object.*;

/** Public Trakt charts only: never uploads library contents or touches account tokens. */
public final class PreviewDiscovery {
    private static final long TTL = 6 * 60 * 60 * 1000L;
    public final Map<String, Integer> trending = new HashMap<>(), popular = new HashMap<>();
    public boolean available;
    public static String key(Entry e) {
        return (e.media instanceof Movie ? "movie:" : "show:") + e.onlineId;
    }
    public static void parse(JSONArray array, String kind, Map<String, Integer> ranks, int offset)
        throws JSONException {
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.getJSONObject(i);
            JSONObject title = item.optJSONObject(kind);
            if (title == null)
                title = item;
            JSONObject ids = title.optJSONObject("ids");
            long id = ids == null ? 0 : ids.optLong("tmdb", 0);
            if (id > 0)
                ranks.putIfAbsent(kind + ":" + id, offset + i);
        }
    }
    public static PreviewDiscovery load(Context context) {
        PreviewDiscovery out = new PreviewDiscovery();
        if (!PreferenceManager.getDefaultSharedPreferences(context).getBoolean("supernova_integration_trakt", true)
            || !SupernovaLibraryPolicy.configured(context))
            return out;
        SharedPreferences cache = context.getSharedPreferences("preview_discovery", Context.MODE_PRIVATE);
        String raw = cache.getString("charts", null);
        if (raw == null || System.currentTimeMillis() - cache.getLong("time", 0) > TTL) {
            try {
                int resource =
                    context.getResources().getIdentifier("trakt_api_key", "string", context.getPackageName());
                if (resource == 0)
                    return out;
                String key = context.getString(resource);
                if (key.trim().isEmpty())
                    return out;
                OkHttpClient client = new OkHttpClient.Builder()
                                          .addInterceptor(com.archos.medialib.ServiceCalls.watch())
                                          .connectTimeout(5, TimeUnit.SECONDS)
                                          .readTimeout(8, TimeUnit.SECONDS)
                                          .callTimeout(12, TimeUnit.SECONDS)
                                          .build();
                JSONObject charts = new JSONObject();
                for (String kind : new String[] {"movie", "show"})
                    for (String chart : new String[] {"trending", "popular"}) {
                        JSONArray all = new JSONArray();
                        for (int page = 1; page <= 2; page++) {
                            if (Thread.currentThread().isInterrupted())
                                return out;
                            Request request =
                                new Request.Builder()
                                    .url("https://api.trakt.tv/" + kind + "s/" + chart + "?page=" + page + "&limit=100")
                                    .header("trakt-api-version", "2")
                                    .header("trakt-api-key", key)
                                    .build();
                            try (Response response = client.newCall(request).execute()) {
                                if (!response.isSuccessful() || response.body() == null)
                                    throw new IOException("Chart unavailable");
                                String body = readBody(response.body());
                                JSONArray a = new JSONArray(body);
                                for (int i = 0; i < a.length(); i++)
                                    all.put(a.get(i));
                                if (a.length() < 100)
                                    break;
                            }
                        }
                        charts.put(kind + chart, all);
                    }
                raw = charts.toString();
                cache.edit().putString("charts", raw).putLong("time", System.currentTimeMillis()).apply();
            } catch (Exception ignored) { /* Last successful charts remain usable offline. */
            }
        }
        if (raw != null)
            try {
                JSONObject charts = new JSONObject(raw);
                for (String kind : new String[] {"movie", "show"}) {
                    parse(charts.getJSONArray(kind + "trending"), kind, out.trending, 0);
                    parse(charts.getJSONArray(kind + "popular"), kind, out.popular, 0);
                }
                out.available = true;
            } catch (JSONException ignored) {
            }
        return out;
    }
    public List<Entry> matches(Snapshot snapshot, boolean trend) {
        Map<String, Integer> ranks = trend ? trending : popular;
        List<Entry> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (List<Entry> entries : Arrays.asList(snapshot.movies, snapshot.shows))
            for (Entry e : entries)
                if (e.onlineId > 0 && ranks.containsKey(key(e)) && seen.add(key(e)))
                    result.add(e);
        result.sort(Comparator.comparingInt(e -> ranks.get(key(e))));
        return result;
    }
    static String readBody(ResponseBody body) throws IOException {
        final int limit = 2_000_000;
        if (body.contentLength() > limit)
            throw new IOException("Chart too large");
        try (InputStream input = body.byteStream(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                if (Thread.currentThread().isInterrupted())
                    throw new IOException("Chart cancelled");
                if (output.size() > limit - count)
                    throw new IOException("Chart too large");
                output.write(buffer, 0, count);
            }
            return new String(output.toByteArray(), StandardCharsets.UTF_8);
        }
    }
    public static List<Entry> similar(Entry selected, Snapshot snapshot) {
        List<Entry> result = new ArrayList<>();
        if (selected == null || selected.genres.isEmpty())
            return result;
        Set<String> genres = new HashSet<>();
        for (String genre : selected.genres.split("[|,;/]")) {
            String normal = genre.trim().toLowerCase(Locale.ROOT);
            if (!normal.isEmpty())
                genres.add(normal);
        }
        // Thousands of titles, and a few dozen different lines of genres between them: each line is taken apart once.
        Map<String, Boolean> alike = new HashMap<>();
        String own = selected.key();
        for (List<Entry> entries : Arrays.asList(snapshot.movies, snapshot.shows))
            for (Entry e : entries) {
                if (alike.computeIfAbsent(e.genres, line -> shares(line, genres)) && !e.key().equals(own))
                    result.add(e);
            }
        result.sort(Comparator.comparingLong((Entry e) -> e.added).reversed());
        return result;
    }

    private static boolean shares(String line, Set<String> genres) {
        for (String genre : line.split("[|,;/]"))
            if (genres.contains(genre.trim().toLowerCase(Locale.ROOT)))
                return true;
        return false;
    }
}
