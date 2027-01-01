package com.archos.mediacenter.video.player;

import android.content.SharedPreferences;

/**
 * Settings › Subtitles › Show subtitles (#367, F14): Off, Forced only (signs and lines in another language) or Always.
 * Not Always is the player's own "hide subtitles" setting, which still shows the forced ones; Off leaves them out too.
 */
public final class ShowSubtitles
{
    /** The row; what it shows is kept in the two settings below. */
    public static final String ROW = "preview_subtitles_by_default";
    public static final String HIDE = "subtitles_hide_default";
    public static final String NO_FORCED = "supernova_hide_forced_subtitles";

    public static final String OFF = "off";
    public static final String FORCED = "forced";
    public static final String ALWAYS = "always";

    private ShowSubtitles()
    {
    }

    public static String of(SharedPreferences prefs)
    {
        if (!prefs.getBoolean(HIDE, false))
        {
            return ALWAYS;
        }
        return prefs.getBoolean(NO_FORCED, false) ? OFF : FORCED;
    }

    public static void set(SharedPreferences prefs, String choice)
    {
        prefs.edit().putBoolean(HIDE, !ALWAYS.equals(choice)).putBoolean(NO_FORCED, OFF.equals(choice)).apply();
    }

    static boolean none(SharedPreferences prefs)
    {
        return OFF.equals(of(prefs));
    }
}
