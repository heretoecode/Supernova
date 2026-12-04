package com.archos.mediacenter.video.scanning;

import android.content.SharedPreferences;

/**
 * Settings › Library › Look for new videos (owner, 26 Nov 2026; SETTINGS.md): Every 3 hours · 6 hours (default) ·
 * 12 hours · Daily · Only when I ask. It sets the background scan and the "opened after longer than this" check (D14).
 * Plugging in a drive and the Scan buttons always scan, whatever the choice.
 */
public final class LookForNewVideos
{
    public static final String KEY = "supernova_look_for_new";
    public static final String DEFAULT = "6";
    public static final String[] LABELS = {"Every 3 hours", "Every 6 hours", "Every 12 hours", "Daily",
                                           "Only when I ask"};
    public static final String[] VALUES = {"3", "6", "12", "24", "0"};

    private LookForNewVideos()
    {
    }

    /** The chosen hours between looks; 0 is "Only when I ask". Anything unknown is the default, 6. */
    public static int hours(String stored)
    {
        for (String value : VALUES)
        {
            if (value.equals(stored))
            {
                return Integer.parseInt(value);
            }
        }
        return Integer.parseInt(DEFAULT);
    }

    public static int hours(SharedPreferences preferences)
    {
        return hours(preferences.getString(KEY, DEFAULT));
    }

    /** The scheduler's period in milliseconds; 0 turns the scheduled scan off. */
    public static int period(String stored)
    {
        return hours(stored) * AutomaticScanChoices.HOUR;
    }

    /** How old the last scan must be before opening Supernova looks again; never with "Only when I ask". */
    public static long scanAgainAfterMs(SharedPreferences preferences)
    {
        int hours = hours(preferences);
        return hours == 0 ? Long.MAX_VALUE : hours * (long) AutomaticScanChoices.HOUR;
    }
}
