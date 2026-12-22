package com.archos.mediacenter.video.people;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

/** Who is watching now, and whom this device opens as (USERS_TAGS.md › Default user). */
public final class Viewer
{
    static final String NOW = "supernova_viewer";
    static final String DEFAULT = "supernova_default_viewer";
    private static final String NUMBERS = "supernova_viewer_numbers";
    /** Users exist, and everyone's things are kept apart, from the day this was first written. */
    private static final String SINCE = "supernova_viewers_since";

    private Viewer()
    {
    }

    private static SharedPreferences prefs(Context context)
    {
        return PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());
    }

    public static long id(Context context)
    {
        return prefs(context).getLong(NOW, Person.FIRST);
    }

    public static Person now(Context context)
    {
        return known(context, id(context));
    }

    /** Supernova opens as this user on this device. */
    public static Person first(Context context)
    {
        return known(context, firstId(context));
    }

    /** Their number alone, without reading who there is: for the app's start. */
    static long firstId(Context context)
    {
        return prefs(context).getLong(DEFAULT, Person.FIRST);
    }

    /** A user who is no longer there gives the first one who is. */
    private static Person known(Context context, long id)
    {
        People people = People.of(context);
        Person user = people.user(id);
        return user != null ? user : people.users().get(0);
    }

    public static void setFirst(Context context, long user)
    {
        prefs(context).edit().putLong(DEFAULT, user).apply();
    }

    public static boolean guest(Context context)
    {
        return now(context).guest();
    }

    static long nextUser(Context context)
    {
        return prefs(context).getLong(NUMBERS, 2) + 1;
    }

    static void usedUser(Context context, long id)
    {
        prefs(context).edit().putLong(NUMBERS, id).apply();
    }

    /** "Added since 26 Nov": new titles are looked at from here on; moved on when they have been given out. */
    public static long since(Context context)
    {
        long since = prefs(context).getLong(SINCE, 0);
        if (since == 0)
        {
            since = System.currentTimeMillis();
            setSince(context, since);
        }
        return since;
    }

    public static void setSince(Context context, long when)
    {
        prefs(context).edit().putLong(SINCE, when).apply();
    }
}
