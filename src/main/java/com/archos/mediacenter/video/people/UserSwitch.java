package com.archos.mediacenter.video.people;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.utils.videodb.IndexHelper;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.ViewingHistory;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreen;
import com.archos.mediaprovider.video.VideoStore;
import com.archos.mediaprovider.video.ViewerProgress;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Predicate;

/**
 * Another user takes over (docs/0.161/USERS_TAGS_PLAN.md). Everything Supernova reads (a file's progress, Continue
 * Watching's choices, the Trakt account) holds one user at a time. The settings change hands in one commit, which also
 * names the new user; the library follows in one transaction. Switched off in between, the library catches up before
 * its next read ({@link #settle}), so one user's progress is never shown or written as another's.
 */
public final class UserSwitch
{
    static final String KEPT = "supernova_viewer_kept:";
    private static final List<String> PERSONAL = Arrays.asList(
        "supernova_history_cleared", "supernova_history_migrated", "supernova_positions_replaced_v2",
        "PREFERENCE_LAST_TIME_VIDEO_PLAYED_UTC");
    private static final List<String> PERSONAL_STARTS = Arrays.asList(
        "preview_journey41:", "preview_cw_dismiss:", "supernova_viewed_", "trakt_");
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread worker = new Thread(r, "SupernovaUsers");
        worker.setDaemon(true);
        return worker;
    });
    private static final Object LOCK = new Object();
    /** Away longer than this (and nothing playing), Supernova opens as the default user again. */
    static final long AWAY_MS = 4L * 60 * 60 * 1000;
    private static volatile boolean settled;

    private UserSwitch()
    {
    }

    /** A setting that belongs to whoever is watching, not to the device. */
    static boolean personal(String key)
    {
        if (PERSONAL.contains(key))
        {
            return true;
        }
        for (String start : PERSONAL_STARTS)
        {
            if (key.startsWith(start))
            {
                return true;
            }
        }
        return false;
    }

    /** Listeners hear of the settings that changed hands a moment after the commit, on the screen's thread. */
    private static final long HEARD_MS = 5000;
    private static volatile long swappedAt = -HEARD_MS;

    /** True for a setting that is changing only because somebody else is watching now, or is kept for who isn't. */
    public static boolean swapped(String key)
    {
        return key.startsWith(KEPT) || personal(key) && SystemClock.elapsedRealtime() - swappedAt < HEARD_MS;
    }

    /** From a page: switches on a worker, then says so on the screen's thread. */
    public static void to(Context context, long user, Runnable done)
    {
        Context app = context.getApplicationContext();
        long asked = SystemClock.elapsedRealtime();
        WORKER.execute(() -> {
            boolean changed = now(app, user);
            if (done != null)
            {
                new Handler(Looper.getMainLooper()).post(done);
            }
            if (changed)
            {
                Person person = Viewer.now(app);
                Diagnostics.event("user_switched", "kind", person.kind, "users", People.of(app).users().size(),
                                  "elapsed_ms", SystemClock.elapsedRealtime() - asked);
            }
        });
    }

    /** Worker only. */
    static boolean now(Context app, long user)
    {
        if (Viewer.id(app) == user)
        {
            return false;
        }
        try
        {
            // What the player has just written belongs to whoever was watching.
            IndexHelper.awaitWrites();
            ViewingHistory.awaitWrites();
        }
        catch (Exception busy)
        {
            Diagnostics.error("user_switch_waited", busy);
        }
        synchronized (LOCK)
        {
            settings(app, user);
            settled = false;
            settle(app);
        }
        Trakt.makeReady(app);
        PreviewLibraryLoader.invalidateHistoryCache(app);
        People.viewerChanged();
        HomeScreen.userChanged(app);
        return true;
    }

    /**
     * One commit: the old user's things put away, the new one's brought out, and who it is now. Never while Trakt is
     * putting a renewed sign-in in its place: that would leave one user's in another's settings.
     */
    private static void settings(Context app, long user)
    {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(app);
        synchronized (Trakt.class)
        {
            long before = Viewer.id(app);
            SharedPreferences.Editor edit = prefs.edit();
            JSONObject old = new JSONObject();
            try
            {
                for (Map.Entry<String, ?> one : prefs.getAll().entrySet())
                {
                    if (personal(one.getKey()))
                    {
                        old.put(one.getKey(), kept(one.getValue()));
                        edit.remove(one.getKey());
                    }
                }
                String next = prefs.getString(KEPT + user, null);
                putBack(edit, next == null ? fresh() : new JSONObject(next));
            }
            catch (JSONException impossible)
            {
                throw new IllegalStateException(impossible);
            }
            edit.putString(KEPT + before, old.toString());
            edit.remove(KEPT + user);
            edit.putLong(Viewer.NOW, user);
            swappedAt = SystemClock.elapsedRealtime();
            // A full drive: they are watching all the same, and the next start is as before the switch.
            write(edit, "user_switch_unkept");
            Trakt.accountChanged();
        }
    }

    /**
     * Trakt renewed a sign-in just as its user stopped watching: the one it was renewed from is spent, so the new one
     * goes to wherever theirs is kept.
     */
    static void renewed(Context app, Predicate<String> spent, Map<String, Object> renewed)
    {
        synchronized (LOCK)
        {
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(app);
            synchronized (Trakt.class)
            {
                if (spent.test(prefs.getString(Trakt.KEY_TRAKT_REFRESH_TOKEN, null)))
                {
                    SharedPreferences.Editor edit = prefs.edit();
                    renewed.forEach((key, value) -> edit.putString(key, (String) value));
                    write(edit, "user_trakt_unkept");
                    Trakt.accountChanged();
                    return;
                }
            }
            for (Person user : People.of(app).users())
            {
                JSONObject kept = kept(app, user.id);
                if (spent.test(TraktAccounts.value(kept, Trakt.KEY_TRAKT_REFRESH_TOKEN)))
                {
                    try
                    {
                        put(kept, renewed);
                    }
                    catch (JSONException impossible)
                    {
                        throw new IllegalStateException(impossible);
                    }
                    keep(app, user.id, kept);
                    return;
                }
            }
        }
    }

    static JSONArray kept(Object value)
    {
        JSONArray kept = new JSONArray();
        kept.put(value instanceof Boolean ? "b" : value instanceof Integer ? "i" : value instanceof Long ? "l"
                 : value instanceof Float ? "f" : value instanceof Set ? "s" : "t");
        kept.put(value instanceof Set ? new JSONArray((Set<?>) value) : value instanceof Float
                 ? (Object) String.valueOf(value) : value);
        return kept;
    }

    private static void putBack(SharedPreferences.Editor edit, JSONObject from) throws JSONException
    {
        for (Iterator<String> keys = from.keys(); keys.hasNext();)
        {
            String key = keys.next();
            JSONArray value = from.getJSONArray(key);
            switch (value.getString(0))
            {
                case "b":
                    edit.putBoolean(key, value.getBoolean(1));
                    break;
                case "i":
                    edit.putInt(key, value.getInt(1));
                    break;
                case "l":
                    edit.putLong(key, value.getLong(1));
                    break;
                case "f":
                    edit.putFloat(key, Float.parseFloat(value.getString(1)));
                    break;
                case "s":
                    Set<String> all = new LinkedHashSet<>();
                    for (int at = 0; at < value.getJSONArray(1).length(); at++)
                    {
                        all.add(value.getJSONArray(1).getString(at));
                    }
                    edit.putStringSet(key, all);
                    break;
                default:
                    edit.putString(key, value.getString(1));
            }
        }
    }

    /**
     * Before the library is read: its progress is the present user's, and that is who this answers with. Worker only;
     * quick when nothing is owed.
     */
    public static long settle(Context context)
    {
        Context app = context.getApplicationContext();
        if (settled)
        {
            return Viewer.id(app);
        }
        synchronized (LOCK)
        {
            Bundle who = new Bundle();
            who.putLong(ViewerProgress.VIEWER, Viewer.id(app));
            library(app, who);
            settled = true;
            return Viewer.id(app);
        }
    }

    /** For tests: the app was closed and started again, whatever it was in the middle of. */
    static void startedAgain()
    {
        settled = false;
    }

    private static Bundle library(Context app, Bundle what)
    {
        try
        {
            return app.getContentResolver().call(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, ViewerProgress.CALL,
                                                 null, what);
        }
        catch (IllegalArgumentException noLibrary)
        {
            return null;
        }
    }

    /** As the app starts: this device's default user, before anything of anybody's is read. */
    public static void open(Context context)
    {
        Context app = context.getApplicationContext();
        People.readAhead(app);
        Trakt.keepRenewed((spent, renewed) -> renewed(app, spent, renewed));
        if (Viewer.id(app) == Viewer.firstId(app))
        {
            // Back to them may have been cut off after the settings: a film's page and the player read by themselves.
            WORKER.execute(() -> settle(app));
            return;
        }
        long first = Viewer.first(app).id;
        if (Viewer.id(app) == first)
        {
            // The default user is no longer there, and the one opened instead was watching already (check 14).
            Viewer.setFirst(app, first);
            WORKER.execute(() -> settle(app));
            return;
        }
        synchronized (LOCK)
        {
            settings(app, first);
            settled = false;
        }
        WORKER.execute(() -> {
            settle(app);
            PreviewLibraryLoader.invalidateHistoryCache(app);
        });
    }

    /** Back in front after a long while: the default user again, unless something is still playing. */
    public static void back(Context context, long awayMs, boolean playing)
    {
        if (awayMs >= AWAY_MS && !playing && Viewer.id(context) != Viewer.firstId(context))
        {
            to(context, Viewer.first(context).id, null);
        }
    }

    /**
     * A backup has been put back: the library, its history and the settings here are {@code user}'s from now on, and
     * the others start from what the backup holds of them.
     */
    static void became(Context context, long user, Map<Long, JSONObject> others) throws IOException, JSONException
    {
        Context app = context.getApplicationContext();
        synchronized (LOCK)
        {
            Bundle who = new Bundle();
            who.putLong(ViewerProgress.ONLY, user);
            library(app, who);
            ViewingHistory.handOver(app, Viewer.id(app), user);
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(app);
            SharedPreferences.Editor edit = prefs.edit();
            for (String key : prefs.getAll().keySet())
            {
                if (key.startsWith(KEPT))
                {
                    edit.remove(key);
                }
            }
            for (Map.Entry<Long, JSONObject> other : others.entrySet())
            {
                edit.putString(KEPT + other.getKey(), other.getValue().toString());
            }
            edit.putLong(Viewer.NOW, user);
            if (!edit.commit())
            {
                throw new IOException("The restored user could not be kept");
            }
            settled = true;
        }
    }

    /** Deletes what a user watched: their history, their place in every file and their settings. No file goes. */
    public static void forget(Context context, long user)
    {
        Context app = context.getApplicationContext();
        Bundle who = new Bundle();
        who.putLong(ViewerProgress.FORGET, user);
        library(app, who);
        ViewingHistory.forget(app, user);
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(app);
        SharedPreferences.Editor edit = prefs.edit().remove(KEPT + user);
        boolean watching = Viewer.id(app) == user;
        if (watching)
        {
            startAgain(prefs, edit);
        }
        write(edit, "user_forget_unkept");
        if (watching)
        {
            Trakt.accountChanged();
            PreviewLibraryLoader.invalidateHistoryCache(app);
        }
    }

    /** Guest cleared while watching: their settings are a new user's again. */
    private static void startAgain(SharedPreferences prefs, SharedPreferences.Editor edit)
    {
        for (String key : prefs.getAll().keySet())
        {
            if (personal(key))
            {
                edit.remove(key);
            }
        }
        try
        {
            putBack(edit, fresh());
        }
        catch (JSONException impossible)
        {
            throw new IllegalStateException(impossible);
        }
    }

    /** Guest starts again: nothing watched, nothing kept. On the worker. */
    public static void clear(Context context, long user)
    {
        gone(context, user, Viewer.first(context).id);
    }

    /** A user has been deleted (or cleared): if it was them watching, {@code next} is from now on. On the worker. */
    public static void gone(Context context, long user, long next)
    {
        Context app = context.getApplicationContext();
        Viewer.stillFirst(app);
        WORKER.execute(() -> {
            if (Viewer.id(app) == user && next != user)
            {
                now(app, next);
            }
            forget(app, user);
        });
    }

    /** Someone else's settings, put away until they watch again; empty when there are none yet. */
    static JSONObject kept(Context context, long user)
    {
        String kept = PreferenceManager.getDefaultSharedPreferences(context).getString(KEPT + user, null);
        try
        {
            return kept == null ? new JSONObject() : new JSONObject(kept);
        }
        catch (JSONException spoilt)
        {
            return new JSONObject();
        }
    }

    static void keep(Context context, long user, JSONObject settings)
    {
        write(PreferenceManager.getDefaultSharedPreferences(context).edit()
                  .putString(KEPT + user, settings.toString()), "user_settings_unkept");
    }

    /** On disk before anything else happens; when that can't be done the report says so. */
    private static void write(SharedPreferences.Editor edit, String unkept)
    {
        if (!edit.commit())
        {
            Diagnostics.event(unkept);
        }
    }

    /** What a new user starts with: nothing older to bring over, and nothing sent to Trakt until they say so. */
    static JSONObject fresh() throws JSONException
    {
        JSONObject fresh = new JSONObject();
        fresh.put("supernova_history_migrated", kept((Object) true));
        put(fresh, Trakt.switchesOff());
        return fresh;
    }

    /** Somebody a backup brought back: their places come from it, not from the library. */
    static JSONObject restored() throws JSONException
    {
        JSONObject back = fresh();
        back.put("supernova_positions_replaced_v2", kept((Object) true));
        return back;
    }

    static void put(JSONObject kept, Map<String, Object> settings) throws JSONException
    {
        for (Map.Entry<String, Object> one : settings.entrySet())
        {
            kept.put(one.getKey(), kept(one.getValue()));
        }
    }

    /** A group finished these files: they are watched for each of its members too. */
    public static void watchedBy(Context context, Set<Long> members, Set<Long> files)
    {
        Bundle what = new Bundle();
        what.putLongArray(ViewerProgress.WATCHED_BY, members.stream().mapToLong(Long::longValue).toArray());
        what.putLongArray(ViewerProgress.FILES, files.stream().mapToLong(Long::longValue).toArray());
        library(context.getApplicationContext(), what);
    }

    /** A file copied to this device brings along what the others had watched of it. */
    public static void copied(Context context, String from, String to)
    {
        Bundle what = new Bundle();
        what.putString(ViewerProgress.COPY_FROM, from);
        what.putString(ViewerProgress.COPY_TO, to);
        library(context.getApplicationContext(), what);
    }
}
