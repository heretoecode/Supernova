package com.archos.mediacenter.video.people;

import android.content.Context;

import com.archos.mediacenter.video.leanback.PortableViewingState;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.ViewingHistory;
import com.archos.mediacenter.video.utils.backup.BackupCategory;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * Users and tags in a backup (USERS_TAGS.md): the users, groups and tags, which title is whose, and what everyone but
 * the user watching has seen (theirs is the backup's own Viewing history). No sign-ins: each Trakt account connects
 * again. Folder rules name folders, so they go only where the backup may name them.
 */
public final class PeopleBackup
{
    private static final int SCHEMA = 1;
    private static final String HERE = "here";
    private static final String PEOPLE = "people";
    private static final String VIEWING = "viewing";
    private static final String HISTORY = "history";
    private static final String POSITIONS = "positions";
    private static final int MOST_USERS = 1000;

    private PeopleBackup()
    {
    }

    public static JSONObject export(Context context, Set<BackupCategory> chosen) throws JSONException
    {
        People people = People.of(context);
        long here = Viewer.id(context);
        JSONObject all = people.export();
        if (!chosen.contains(BackupCategory.LOCATIONS))
        {
            all.put("folder_rules", new JSONArray());
            all.put("rule_titles", new JSONArray());
        }
        JSONObject viewing = new JSONObject();
        for (Person user : people.users())
        {
            if (user.id != here && chosen.contains(BackupCategory.HISTORY))
            {
                viewing.put(Long.toString(user.id), viewing(context, user.id, chosen));
            }
        }
        return new JSONObject().put("schema", SCHEMA).put(HERE, here).put(PEOPLE, all).put(VIEWING, viewing);
    }

    private static JSONObject viewing(Context context, long user, Set<BackupCategory> chosen) throws JSONException
    {
        Map<String, ViewingHistory.Record> seen = ViewingHistory.read(context, user);
        JSONObject one = new JSONObject();
        one.put(HISTORY, PortableViewingState.export(seen, PortableViewingState.Kind.HISTORY));
        if (chosen.contains(BackupCategory.POSITIONS))
        {
            one.put(POSITIONS, PortableViewingState.export(seen, PortableViewingState.Kind.POSITIONS));
        }
        return one;
    }

    public static void validate(JSONObject payload) throws JSONException
    {
        if (payload.length() != 4 || payload.getInt("schema") != SCHEMA)
        {
            throw new JSONException("Unsupported users and tags");
        }
        Set<Long> known = new HashSet<>();
        JSONArray users = payload.getJSONObject(PEOPLE).getJSONArray("users");
        for (int at = 0; at < users.length(); at++)
        {
            known.add(users.getJSONObject(at).getLong("id"));
        }
        JSONObject viewing = payload.getJSONObject(VIEWING);
        if (known.size() > MOST_USERS || !known.contains(payload.getLong(HERE)))
        {
            throw new JSONException("Users in the backup don't add up");
        }
        for (Iterator<String> keys = viewing.keys(); keys.hasNext();)
        {
            String key = keys.next();
            if (!known.contains(number(key)))
            {
                throw new JSONException("Viewing history of somebody who isn't in the backup");
            }
            JSONObject one = viewing.getJSONObject(key);
            PortableViewingState.validate(one.getJSONObject(HISTORY), PortableViewingState.Kind.HISTORY);
            if (one.has(POSITIONS))
            {
                PortableViewingState.validate(one.getJSONObject(POSITIONS), PortableViewingState.Kind.POSITIONS);
            }
        }
    }

    private static long number(String key) throws JSONException
    {
        try
        {
            return Long.parseLong(key);
        }
        catch (NumberFormatException words)
        {
            throw new JSONException("A user without a number");
        }
    }

    /**
     * After the rest of the backup is back. {@code viewing}: the Viewing history came with it, so what is in the
     * library now belongs to the user who made the backup, and everyone's own history follows; without it, whoever is
     * still a user keeps what they have here.
     */
    public static void restore(Context context, JSONObject payload, boolean viewing) throws IOException
    {
        Context app = context.getApplicationContext();
        try
        {
            validate(payload);
            Set<Long> before = new HashSet<>();
            for (Person user : People.of(app).users())
            {
                before.add(user.id);
            }
            People.restore(app, payload.getJSONObject(PEOPLE));
            People people = People.of(app);
            Viewer.restored(app, people);
            if (viewing)
            {
                bringBack(app, payload, before);
            }
            else
            {
                leave(app, people, before);
            }
        }
        catch (JSONException | RuntimeException unreadable)
        {
            throw new IOException("Users and tags could not be put back", unreadable);
        }
        PreviewLibraryLoader.invalidateHistoryCache(app);
        People.viewerChanged();
    }

    private static void bringBack(Context app, JSONObject payload, Set<Long> before) throws IOException, JSONException
    {
        long here = payload.getLong(HERE);
        long now = Viewer.id(app);
        for (long user : before)
        {
            if (user != now)
            {
                ViewingHistory.forget(app, user);
            }
        }
        JSONObject viewing = payload.getJSONObject(VIEWING);
        Map<Long, JSONObject> others = new HashMap<>();
        for (Iterator<String> keys = viewing.keys(); keys.hasNext();)
        {
            String key = keys.next();
            long user = number(key);
            others.put(user, UserSwitch.restored());
        }
        UserSwitch.became(app, here, others);
        for (long user : others.keySet())
        {
            JSONObject one = viewing.getJSONObject(Long.toString(user));
            ViewingHistory.replacePortable(app, user, one.getJSONObject(HISTORY), one.optJSONObject(POSITIONS),
                                           () -> false);
        }
    }

    private static void leave(Context app, People people, Set<Long> before)
    {
        for (long user : before)
        {
            if (people.user(user) == null)
            {
                UserSwitch.gone(app, user, Viewer.first(app).id);
            }
        }
    }
}
