package com.archos.mediacenter.video.people;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

/** Who is watching now, and whom this device opens as (USERS_TAGS.md › Default user). */
public final class Viewer
{
    static final String NOW = "supernova_viewer";
    static final String DEFAULT = "supernova_default_viewer";
    private static final String NETWORK_PLACES = "network_bookmarks";
    private static final String NUMBERS = "supernova_viewer_numbers";
    private static final String TAG_NUMBERS = "supernova_tag_numbers";

    private Viewer()
    {
    }

    /** While Android is still making the app (an interrupted restore is finished then), there is no app to ask yet. */
    private static SharedPreferences prefs(Context context)
    {
        Context app = context.getApplicationContext();
        return PreferenceManager.getDefaultSharedPreferences(app == null ? context : app);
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

    /** Somebody was deleted: when this device opened as them, it opens as the first one there is. */
    static void stillFirst(Context context)
    {
        if (People.of(context).user(firstId(context)) == null)
        {
            setFirst(context, first(context).id);
        }
    }

    public static boolean guest(Context context)
    {
        return now(context).guest();
    }

    /** After a backup is put back: no number is used twice, and a default user who isn't in it is the first one. */
    static void restored(Context context, People people)
    {
        long most = prefs(context).getLong(NUMBERS, 2);
        for (Person user : people.users())
        {
            most = Math.max(most, user.id);
        }
        long mostTag = prefs(context).getLong(TAG_NUMBERS, 0);
        for (Tag tag : people.tags())
        {
            mostTag = Math.max(mostTag, tag.id);
        }
        SharedPreferences.Editor edit = prefs(context).edit().putLong(NUMBERS, most).putLong(TAG_NUMBERS, mostTag);
        if (people.user(firstId(context)) == null)
        {
            edit.remove(DEFAULT);
        }
        edit.apply();
    }

    /**
     * The place kept beside a network file, for other devices, is this device's default user's alone: anybody else
     * would find someone else's place there, or leave theirs.
     */
    public static boolean keepsNetworkPlaces(Context context)
    {
        return prefs(context).getBoolean(NETWORK_PLACES, true) && id(context) == firstId(context);
    }

    static long nextUser(Context context)
    {
        return prefs(context).getLong(NUMBERS, 2) + 1;
    }

    static void usedUser(Context context, long id)
    {
        prefs(context).edit().putLong(NUMBERS, id).apply();
    }

    static long nextTag(Context context)
    {
        return prefs(context).getLong(TAG_NUMBERS, 0) + 1;
    }

    static void usedTag(Context context, long id)
    {
        if (id >= nextTag(context))
        {
            prefs(context).edit().putLong(TAG_NUMBERS, id).apply();
        }
    }
}
