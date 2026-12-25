package com.archos.mediacenter.video.transfers;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Environment;
import androidx.preference.PreferenceManager;

import java.io.File;

/** The choices on Files › Transfers: How copies run and Where copies go. */
public final class TransferSettings
{
    public static final String KEEP_FREE = "supernova_copy_keep_free";
    public static final String WHILE_WATCHING = "supernova_copy_while_watching";
    public static final String FULL_SPEED = "supernova_copy_full_speed";
    public static final String AT_ONCE = "supernova_copies_at_once";
    public static final String MOVIES = "supernova_copy_folder_movies";
    public static final String SHOWS = "supernova_copy_folder_shows";
    public static final String REMOVE_SOURCE = "supernova_copy_remove_source";
    public static final String CLEAR_AFTER = "supernova_copy_clear_after";
    public static final int MOST_AT_ONCE = 3;

    private final SharedPreferences preferences;

    public TransferSettings(Context context)
    {
        preferences = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());
    }

    /** One of {@link TransferRules#KEEP_FREE}. */
    public int keepFree()
    {
        return oneOf(TransferRules.KEEP_FREE, KEEP_FREE, TransferRules.KEEP_FREE_DEFAULT);
    }

    public String whileWatching()
    {
        String kept = preferences.getString(WHILE_WATCHING, TransferRules.SLOW_DOWN);
        boolean known = TransferRules.PAUSE.equals(kept) || TransferRules.CARRY_ON.equals(kept);
        return known ? kept : TransferRules.SLOW_DOWN;
    }

    /** The hour full speed starts, or -1 for Off. */
    public int fullSpeedFrom()
    {
        return oneOf(TransferRules.FULL_SPEED_FROM, FULL_SPEED, TransferRules.FULL_SPEED_DEFAULT);
    }

    public int atOnce()
    {
        return Math.max(1, Math.min(MOST_AT_ONCE, number(AT_ONCE, 1)));
    }

    /** After how many days a finished copy leaves the list; 0 for Never. */
    public int clearAfter()
    {
        return oneOf(TransferRules.CLEAR_AFTER, CLEAR_AFTER, TransferRules.CLEAR_AFTER_DEFAULT);
    }

    public boolean removesSource()
    {
        return preferences.getBoolean(REMOVE_SOURCE, false);
    }

    /** Where films or episodes go: the folder chosen, else Movies or TV Shows on this device. */
    public File folder(boolean episodes)
    {
        String kept = preferences.getString(episodes ? SHOWS : MOVIES, "");
        if (!kept.isEmpty())
        {
            return new File(kept);
        }
        return new File(Environment.getExternalStorageDirectory(), episodes ? "TV Shows" : "Movies");
    }

    public void folder(boolean episodes, File folder)
    {
        preferences.edit().putString(episodes ? SHOWS : MOVIES, folder.getPath()).apply();
    }

    public void set(String key, String value)
    {
        preferences.edit().putString(key, value).apply();
    }

    public void removesSource(boolean remove)
    {
        preferences.edit().putBoolean(REMOVE_SOURCE, remove).apply();
    }

    private int oneOf(int[] choices, String key, int usual)
    {
        int kept = number(key, usual);
        for (int choice : choices)
        {
            if (choice == kept)
            {
                return kept;
            }
        }
        return usual;
    }

    private int number(String key, int usual)
    {
        try
        {
            return Integer.parseInt(preferences.getString(key, String.valueOf(usual)));
        }
        catch (NumberFormatException damaged)
        {
            return usual;
        }
    }
}
