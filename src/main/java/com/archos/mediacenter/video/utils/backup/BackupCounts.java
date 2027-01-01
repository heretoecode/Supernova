package com.archos.mediacenter.video.utils.backup;

import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** How much of each thing a checked backup holds, for onboarding's In this backup ({@code onboarding-v5/tv/07}). */
public final class BackupCounts
{
    private static final Set<BackupCategory> TITLES_BY_HAND = EnumSet.of(
        BackupCategory.MATCHES, BackupCategory.HIDDEN, BackupCategory.PREFERRED, BackupCategory.REVIEW);

    public final int homeRows;
    public final int libraryPages;
    public final int titlesWatched;
    public final int matches;
    public final int hidden;
    public final int connections;
    private final Set<BackupCategory> held;

    private BackupCounts(Map<BackupCategory, JSONObject> payloads)
    {
        held = payloads.isEmpty() ? EnumSet.noneOf(BackupCategory.class) : EnumSet.copyOf(payloads.keySet());
        homeRows = rows(payloads.get(BackupCategory.HOME));
        JSONObject page = payloads.get(BackupCategory.CUSTOM_PAGES);
        libraryPages = page == null || page.isNull("page") ? 0
            : 1 + (page.has("more") ? page.optJSONArray("more").length() : 0);
        titlesWatched = rows(payloads.get(BackupCategory.HISTORY));
        matches = rows(payloads.get(BackupCategory.MATCHES));
        hidden = rows(payloads.get(BackupCategory.HIDDEN));
        connections = servers(payloads.get(BackupCategory.LOCATIONS));
    }

    public static BackupCounts of(Map<BackupCategory, JSONObject> payloads)
    {
        return new BackupCounts(payloads);
    }

    /** "9 rows · 1 page"; null when the backup holds neither. */
    public String rowsAndPages()
    {
        if (!held.contains(BackupCategory.HOME) && !held.contains(BackupCategory.CUSTOM_PAGES))
        {
            return null;
        }
        String rows = count(homeRows, "row", "rows");
        return libraryPages == 0 ? rows : rows + " · " + count(libraryPages, "page", "pages");
    }

    /** "1,206 titles"; null when the backup holds no history. */
    public String history()
    {
        return held.contains(BackupCategory.HISTORY) ? count(titlesWatched, "title", "titles") : null;
    }

    /** "38 · 46": titles matched by hand, then hidden ones; null when the backup holds neither. */
    public String matchesAndHidden()
    {
        for (BackupCategory category : TITLES_BY_HAND)
        {
            if (held.contains(category))
            {
                return number(matches) + " · " + number(hidden);
            }
        }
        return null;
    }

    /** "2, sign-in needed after"; "None" for a library on this device alone; null when it holds no places. */
    public String servers()
    {
        if (!held.contains(BackupCategory.SOURCES) && !held.contains(BackupCategory.LOCATIONS))
        {
            return null;
        }
        return connections == 0 ? "None" : number(connections) + ", sign-in needed after";
    }

    private static int rows(JSONObject payload)
    {
        JSONArray rows = payload == null ? null : payload.optJSONArray("rows");
        return rows == null ? 0 : rows.length();
    }

    /** One for each server, however many of its folders are in the library. */
    private static int servers(JSONObject locations)
    {
        JSONArray rows = locations == null ? null : locations.optJSONArray("rows");
        Set<String> servers = new LinkedHashSet<>();
        for (int i = 0; rows != null && i < rows.length(); i++)
        {
            JSONObject row = rows.optJSONObject(i);
            Uri place = row == null ? null : Uri.parse(row.optString("uri"));
            if (place != null && place.getHost() != null && !List.of("file", "content").contains(
                    String.valueOf(place.getScheme())))
            {
                servers.add((place.getScheme() + "://" + place.getAuthority()).toLowerCase(Locale.ROOT));
            }
        }
        return servers.size();
    }

    private static String count(int many, String one, String several)
    {
        return number(many) + " " + (many == 1 ? one : several);
    }

    private static String number(int many)
    {
        return String.format(Locale.UK, "%,d", many);
    }
}
