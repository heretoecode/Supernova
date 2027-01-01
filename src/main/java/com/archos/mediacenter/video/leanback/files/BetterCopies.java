package com.archos.mediacenter.video.leanback.files;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.people.UserSwitch;
import com.archos.mediacenter.video.people.Viewer;
import com.archos.mediacenter.video.transfers.FileProgress;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * #366: the better copies that were asked for, until they come, and the copies to keep as they are. Radarr and Sonarr
 * put a new file in the old one's place, often under another name, and the library then knows nothing of how far the old
 * one was watched: that is kept here as long as the old one is there, and given to the new one. In a file of its own.
 */
public final class BetterCopies
{
    private static final String STORE = "supernova_better_copies";
    private static final String KEPT = "kept";
    private static final String ASKED = "asked:";
    private static final long GIVEN_UP_MS = TimeUnit.DAYS.toMillis(60);

    /** {@code id}: the server's own number for the title; {@code season}: -1 for a film. */
    record Asked(int id, int season, long atMs)
    {
    }

    private BetterCopies()
    {
    }

    private static SharedPreferences store(Context context)
    {
        return context.getApplicationContext().getSharedPreferences(STORE, Context.MODE_PRIVATE);
    }

    static Set<String> kept(Context context)
    {
        return new HashSet<>(store(context).getStringSet(KEPT, Set.of()));
    }

    static void keep(Context context, String key, boolean on)
    {
        Set<String> kept = kept(context);
        if (on)
        {
            kept.add(key);
        }
        else
        {
            kept.remove(key);
        }
        store(context).edit().putStringSet(KEPT, kept).apply();
    }

    /** The server is looking. Off the main thread: what was watched of each file is read from the library. */
    static synchronized void asked(Context context, WeakCopies.Item item, int id, long now)
    {
        try
        {
            JSONObject files = new JSONObject();
            for (Entry file : item.files)
            {
                String path = ((Video) file.media).getFilePath();
                files.put(path, known(context, path, number(file)));
            }
            JSONObject order = new JSONObject().put("id", id).put("season", item.season).put("at", now)
                                   .put("files", files);
            store(context).edit().putString(ASKED + item.key(), order.toString()).apply();
        }
        catch (JSONException never)
        {
            throw new IllegalStateException(never);
        }
    }

    static Map<String, Asked> asked(Context context)
    {
        Map<String, Asked> asked = new HashMap<>();
        orders(context).forEach((key, order) ->
            asked.put(key, new Asked(order.optInt("id"), order.optInt("season"), order.optLong("at"))));
        return asked;
    }

    private static Map<String, JSONObject> orders(Context context)
    {
        Map<String, JSONObject> orders = new HashMap<>();
        store(context).getAll().forEach((key, order) -> {
            if (!key.startsWith(ASKED))
            {
                return;
            }
            try
            {
                orders.put(key.substring(ASKED.length()), new JSONObject((String) order));
            }
            catch (JSONException spoilt)
            {
                store(context).edit().remove(key).apply();
            }
        });
        return orders;
    }

    private static int number(Entry file)
    {
        return file.media instanceof Episode ? ((Episode) file.media).getEpisodeNumber() : 0;
    }

    /** What the present viewer has watched of a file; null when the library no longer has it. */
    private static JSONObject known(Context context, String path, int number) throws JSONException
    {
        ContentValues progress = FileProgress.read(context, path);
        if (progress == null)
        {
            return null;
        }
        JSONObject values = new JSONObject();
        for (String column : progress.keySet())
        {
            values.put(column, progress.getAsString(column));
        }
        return new JSONObject().put("number", number).put("viewer", Viewer.now(context).id).put("progress", values);
    }

    /** The library was read again: what has come goes on from where the old copy was. On the library's own thread. */
    public static synchronized void arrived(Context context, Snapshot read)
    {
        Map<String, JSONObject> orders = orders(context);
        if (orders.isEmpty() || read == null)
        {
            return;
        }
        Snapshot library = read.whole == null ? read : read.whole;
        Map<String, List<Entry>> titles = new HashMap<>();
        for (Entry file : library.technical)
        {
            int season = file.media instanceof Episode ? ((Episode) file.media).getSeasonNumber() : -1;
            String title = Titles.of(file);
            String key = title == null ? null : WeakCopies.Item.key(title, season);
            if (orders.containsKey(key))
            {
                titles.computeIfAbsent(key, none -> new ArrayList<>()).add(file);
            }
        }
        orders.forEach((key, order) -> {
            try
            {
                look(context, key, order, titles.getOrDefault(key, List.of()));
            }
            catch (JSONException never)
            {
                throw new IllegalStateException(never);
            }
        });
    }

    private static void look(Context context, String key, JSONObject order, List<Entry> copies) throws JSONException
    {
        String before = order.toString();
        JSONObject files = order.getJSONObject("files");
        Set<String> old = new HashSet<>();
        files.keys().forEachRemaining(old::add);
        for (Iterator<String> each = files.keys(); each.hasNext();)
        {
            String path = each.next();
            JSONObject last = files.getJSONObject(path);
            JSONObject now = known(context, path, last.optInt("number"));
            if (now != null)
            {
                last.put("viewer", now.get("viewer")).put("progress", now.get("progress"));
            }
            for (Entry copy : copies)
            {
                String came = ((Video) copy.media).getFilePath();
                boolean same = !old.contains(came) && number(copy) == last.optInt("number");
                if (same && last.optLong("viewer") == Viewer.now(context).id)
                {
                    carry(context, path, came, last.getJSONObject("progress"));
                    each.remove();
                    break;
                }
            }
        }
        boolean over = files.length() == 0 || System.currentTimeMillis() - order.optLong("at") > GIVEN_UP_MS;
        if (over)
        {
            store(context).edit().remove(ASKED + key).apply();
        }
        else if (!order.toString().equals(before))
        {
            store(context).edit().putString(ASKED + key, order.toString()).apply();
        }
    }

    /** Unless the new one has been watched since. */
    private static void carry(Context context, String from, String to, JSONObject progress)
    {
        ContentValues values = new ContentValues();
        progress.keys().forEachRemaining(column -> values.put(column, progress.optString(column)));
        ContentValues there = FileProgress.read(context, to);
        if (there != null && FileProgress.played(values) > FileProgress.played(there))
        {
            FileProgress.write(context, to, values);
        }
        UserSwitch.copied(context, from, to);
        Diagnostics.event("better_copy_arrived", "watched", FileProgress.played(values) > 0);
    }
}
