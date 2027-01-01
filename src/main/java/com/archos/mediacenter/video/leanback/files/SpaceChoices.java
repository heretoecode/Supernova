package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * #365: what was answered about watched titles: those to keep for good, those to ask about again, and those that went by
 * themselves. In a file of its own; titles are known by {@link com.archos.mediacenter.video.people.Titles}.
 */
public final class SpaceChoices
{
    private static final String STORE = "supernova_space_saver_choices";
    private static final String KEPT = "kept";
    private static final String ASK = "ask:";
    private static final String WENT = "went";
    private static final String LOOKED = "looked";
    private static final int WENT_KEPT = 50;
    static final long A_WEEK_MS = TimeUnit.DAYS.toMillis(7);

    /** A title that went by itself. */
    public record Went(String name, long bytes, long atMs)
    {
    }

    private SpaceChoices()
    {
    }

    private static SharedPreferences store(Context context)
    {
        return context.getApplicationContext().getSharedPreferences(STORE, Context.MODE_PRIVATE);
    }

    public static Set<String> kept(Context context)
    {
        return new HashSet<>(store(context).getStringSet(KEPT, Set.of()));
    }

    public static synchronized void keep(Context context, String title, boolean on)
    {
        Set<String> kept = kept(context);
        if (on)
        {
            kept.add(title);
        }
        else
        {
            kept.remove(title);
        }
        store(context).edit().putStringSet(KEPT, kept).remove(ASK + title).apply();
    }

    public static void askInAWeek(Context context, String title, long now)
    {
        store(context).edit().putLong(ASK + title, now + A_WEEK_MS).apply();
    }

    /** Nothing more to ask about it, unless a new week was begun meanwhile. */
    public static void answered(Context context, String title)
    {
        if (store(context).getLong(ASK + title, 0) <= System.currentTimeMillis())
        {
            store(context).edit().remove(ASK + title).apply();
        }
    }

    /** Its week isn't over, or nobody has answered since. */
    static boolean asking(Context context, String title)
    {
        return store(context).contains(ASK + title);
    }

    static long looked(Context context)
    {
        return store(context).getLong(LOOKED, 0);
    }

    static void looked(Context context, long now)
    {
        store(context).edit().putLong(LOOKED, now).apply();
    }

    /** Those whose week is over. */
    public static Set<String> toAsk(Context context, long now)
    {
        Set<String> due = new HashSet<>();
        store(context).getAll().forEach((key, at) -> {
            if (key.startsWith(ASK) && at instanceof Long && (Long) at <= now)
            {
                due.add(key.substring(ASK.length()));
            }
        });
        return due;
    }

    public static synchronized void went(Context context, String name, long bytes, long now)
    {
        JSONArray kept = new JSONArray();
        try
        {
            kept.put(new JSONObject().put("name", name).put("bytes", bytes).put("at", now));
            for (Went before : went(context))
            {
                if (kept.length() < WENT_KEPT)
                {
                    kept.put(new JSONObject().put("name", before.name()).put("bytes", before.bytes())
                                 .put("at", before.atMs()));
                }
            }
        }
        catch (JSONException never)
        {
            throw new IllegalStateException(never);
        }
        store(context).edit().putString(WENT, kept.toString()).apply();
    }

    /** Newest first. */
    public static List<Went> went(Context context)
    {
        List<Went> went = new ArrayList<>();
        try
        {
            JSONArray kept = new JSONArray(store(context).getString(WENT, "[]"));
            for (int i = 0; i < kept.length(); i++)
            {
                JSONObject one = kept.getJSONObject(i);
                went.add(new Went(one.optString("name"), one.optLong("bytes"), one.optLong("at")));
            }
        }
        catch (JSONException spoilt)
        {
            return went;
        }
        return went;
    }
}
