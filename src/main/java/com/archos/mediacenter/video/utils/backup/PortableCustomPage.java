package com.archos.mediacenter.video.utils.backup;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.leanback.CustomLibraryPage;
import java.util.*;
import org.json.*;

/** Your own library pages, as they are set up, only. The franchise filter is unrelated to legacy user Collections. */
public final class PortableCustomPage {
    private static void text(String value, int limit, boolean blank) throws JSONException {
        if (value.length() > limit || !blank && value.trim().isEmpty() || value.contains("://")
            || value.trim().startsWith("/") || value.trim().startsWith("\\")
            || value.matches("(?is)\\s*(?:[a-z]:|file:|content:)[/\\\\].*")
            || value.matches("(?is).*(?:password|passwd|token|credential|authorization|secret|cookie)\\s*[:=].*"))
            throw new JSONException("Custom Library text needs privacy review before backup");
    }

    public static JSONObject export(Context context) throws JSONException {
        String saved = PreferenceManager.getDefaultSharedPreferences(context).getString(CustomLibraryPage.KEY, null);
        JSONObject payload = new JSONObject().put("schema", 1);
        if (saved == null)
            return payload.put("page", JSONObject.NULL);
        List<CustomLibraryPage> pages = CustomLibraryPage.all(context);
        if (pages.isEmpty())
            throw new JSONException("Saved Library page needs review");
        payload.put("page", definition(pages.get(0)));
        if (pages.size() > 1) {
            JSONArray more = new JSONArray();
            for (CustomLibraryPage page : pages.subList(1, pages.size()))
                more.put(definition(page));
            payload.put("more", more);
        }
        validate(payload);
        return payload;
    }

    private static JSONObject definition(CustomLibraryPage page) throws JSONException {
        JSONObject definition = new JSONObject(page.encode());
        definition.put("name", BackupNames.plain(page.name, 40, "Library"));
        definition.put("studio", BackupNames.plain(page.studio, 256, ""));
        definition.put("franchise", BackupNames.plain(page.collection, 256, ""));
        definition.remove("collection");
        JSONArray folders = definition.getJSONArray("folders");
        for (int i = folders.length() - 1; i >= 0; i--)
            if (!address(folders.getJSONObject(i)))
                folders.remove(i);
        return definition;
    }

    /** A folder as Users and tags keeps it in a backup too: where it is, never with a sign-in in it. */
    private static boolean address(JSONObject folder) throws JSONException {
        String address = folder.getString("address");
        String place = address.replaceFirst("(?s)^[a-zA-Z][a-zA-Z0-9+.-]*://", "");
        return address.length() <= 2048 && !address.trim().isEmpty() && place.split("/", 2)[0].indexOf('@') < 0
            && folder.getString("name").length() <= 256 && folder.getString("where").length() <= 512;
    }

    /** What pages have had since #370; a backup made before has none of it. */
    private static void extras(JSONObject page, Set<String> actual) throws JSONException {
        if (actual.remove("id") && !page.getString("id").matches("[1-4]"))
            throw new JSONException("Unknown Library page");
        for (String key : new String[] {
            "topBar", "home"
        })
            if (actual.remove(key) && !(page.get(key) instanceof Boolean))
                throw new JSONException("Invalid Library page place");
        if (actual.remove("folders")) {
            JSONArray folders = page.getJSONArray("folders");
            for (int i = 0; i < folders.length(); i++)
                if (folders.getJSONObject(i).length() != 3 || !address(folders.getJSONObject(i)))
                    throw new JSONException("Invalid Library page folder");
        }
        if (actual.remove("tags")) {
            JSONArray tags = page.getJSONArray("tags");
            for (int i = 0; i < tags.length(); i++)
                if (!(tags.get(i) instanceof Integer || tags.get(i) instanceof Long))
                    throw new JSONException("Invalid Library page tag");
        }
    }

    public static void validate(JSONObject payload) throws JSONException {
        if (payload.length() != (payload.has("more") ? 3 : 2) || !payload.has("page")
            || !(payload.get("schema") instanceof Integer || payload.get("schema") instanceof Long)
            || payload.getLong("schema") != 1)
            throw new JSONException("Unsupported Library page schema");
        List<JSONObject> pages = pages(payload);
        Set<String> ids = new HashSet<>();
        for (JSONObject page : pages) {
            validatePage(page);
            if (!ids.add(page.optString("id", "1")))
                throw new JSONException("Two Library pages in one place");
        }
        if (pages.size() > CustomLibraryPage.MOST)
            throw new JSONException("Too many Library pages");
    }

    private static List<JSONObject> pages(JSONObject payload) throws JSONException {
        List<JSONObject> pages = new ArrayList<>();
        if (payload.isNull("page"))
            return pages;
        pages.add(payload.getJSONObject("page"));
        JSONArray more = payload.has("more") ? payload.getJSONArray("more") : new JSONArray();
        for (int i = 0; i < more.length(); i++)
            pages.add(more.getJSONObject(i));
        return pages;
    }

    private static void validatePage(JSONObject page) throws JSONException {
        Set<String> expected = new HashSet<>(Arrays.asList("name", "icon", "type", "view", "sort", "watched",
                        "allGenres", "descending", "year", "rating", "language", "studio", "franchise", "genres")),
                    actual = new HashSet<>();
        for (Iterator<String> keys = page.keys(); keys.hasNext();)
            actual.add(keys.next());
        // 0.156 year range: "yearTo" is optional so backups made before it still restore.
        if (actual.remove("yearTo")) {
            Object yearTo = page.get("yearTo");
            if (!(yearTo instanceof Integer || yearTo instanceof Long) || ((Number) yearTo).longValue() < 0
                || ((Number) yearTo).longValue() > 9999)
                throw new JSONException("Invalid Library page year range");
        }
        extras(page, actual);
        if (!actual.equals(expected))
            throw new JSONException("Unsupported Library definition fields");
        text(page.getString("name"), 40, false);
        text(page.getString("studio"), 256, true);
        text(page.getString("franchise"), 256, true);
        if (!CustomLibraryPage.knownIcon(page.getString("icon"))
            || !Arrays.asList("movies", "tv", "both").contains(page.getString("type"))
            || !Arrays.asList("grid", "list").contains(page.getString("view"))
            || !Arrays.asList("title", "year", "added").contains(page.getString("sort"))
            || !Arrays.asList("all", "watched", "unwatched", "progress").contains(page.getString("watched")))
            throw new JSONException("Unsupported Library page option");
        for (String key : new String[] {
            "allGenres", "descending"
        })
            if (!(page.get(key) instanceof Boolean))
                throw new JSONException("Invalid Library page Boolean");
        Object year = page.get("year"), rating = page.get("rating");
        if (!(year instanceof Integer || year instanceof Long) || ((Number) year).longValue() < 0
            || ((Number) year).longValue() > 9999 || !(rating instanceof Number)
            || !Double.isFinite(page.getDouble("rating")) || page.getDouble("rating") < 0
            || page.getDouble("rating") > 10)
            throw new JSONException("Invalid Library page year or rating");
        if (!page.getString("language").matches("(?:|[a-zA-Z]{2,3}(?:[-_][A-Za-z0-9]{2,8})*)"))
            throw new JSONException("Unsupported Library language");
        JSONArray genres = page.getJSONArray("genres");
        if (genres.length() > 500)
            throw new JSONException("Too many Library genres");
        Set<String> unique = new HashSet<>();
        for (int i = 0; i < genres.length(); i++) {
            if (!(genres.get(i) instanceof String))
                throw new JSONException("Library genre must be text");
            String genre = genres.getString(i);
            text(genre, 100, false);
            if (!unique.add(genre))
                throw new JSONException("Duplicate Library genre");
        }
    }

    /** Stages one owned key; present-empty removes the page, never media or other view preferences. */
    public static SharedPreferences.Editor replace(Context destination, JSONObject payload) throws JSONException {
        String pages = value(payload);
        SharedPreferences.Editor edit = PreferenceManager.getDefaultSharedPreferences(destination).edit();
        return pages == null ? edit.remove(CustomLibraryPage.KEY) : edit.putString(CustomLibraryPage.KEY, pages);
    }

    /** What {@link CustomLibraryPage#KEY} is to hold; null for no pages. */
    static String value(JSONObject payload) throws JSONException {
        validate(payload);
        List<CustomLibraryPage> pages = new ArrayList<>();
        for (JSONObject one : pages(payload)) {
            JSONObject page = new JSONObject(one.toString());
            page.put("collection", page.getString("franchise"));
            page.remove("franchise");
            pages.add(CustomLibraryPage.decode(page.toString()));
        }
        return pages.isEmpty() ? null : CustomLibraryPage.encode(pages);
    }

    private PortableCustomPage() {
    }
}
