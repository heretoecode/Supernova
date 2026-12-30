package com.archos.mediacenter.video.leanback;

import android.content.Context;

import androidx.preference.PreferenceManager;

import java.util.Locale;

/**
 * J2 Play Which Copy (owner, 6 Dec 2026; mock-ups versions-and-folders/tv/01, 02, approved as drawn). Play on a title
 * with two or more copies lists them (#315: the rows are {@link CopyRows}), then "Always play the one I choose". With that on, Play plays the chosen copy straight away; if its file can't be found, the best other
 * copy plays and a notice says so.
 */
public final class PlayWhichCopy
{
    /** "Always play the one I choose": off by default, so Play asks. */
    public static final String ALWAYS = "supernova_play_chosen_copy";
    static final String ALWAYS_LABEL = "Always play the one I choose";

    private PlayWhichCopy()
    {
    }

    public static String alwaysLabel()
    {
        return ALWAYS_LABEL;
    }

    public static boolean always(Context context)
    {
        return PreferenceManager.getDefaultSharedPreferences(context).getBoolean(ALWAYS, false);
    }

    public static void setAlways(Context context, boolean on)
    {
        PreferenceManager.getDefaultSharedPreferences(context).edit().putBoolean(ALWAYS, on).apply();
    }

    static String rangeName(String range)
    {
        if (range == null || range.isEmpty() || range.equalsIgnoreCase("SDR"))
            return "";
        if (range.toUpperCase(Locale.ROOT).contains("DOLBY"))
            return "Dolby Vision";
        if (range.contains("PQ"))
            return "HDR10";
        return range;
    }

    /** NOVA 6.6.10 (b8d59b7c): the notice when the copy that was opening couldn't be played and another plays. */
    public static String failedCopyNotice(String playingWhere, String failedWhere)
    {
        return "Playing the copy on " + playingWhere + ": the copy on " + failedWhere
            + " couldn't be played. Your place and history carry on.";
    }

    /** The copy notice's words (tv/02). */
    public static String fellBackNotice(String playingWhere, String missingWhere)
    {
        return "Playing the copy on " + playingWhere + ": the copy on " + missingWhere
            + " wasn't found. Your place and history carry on.";
    }
}
