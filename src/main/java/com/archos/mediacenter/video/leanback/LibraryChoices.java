package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;

import java.util.concurrent.TimeUnit;

/** Settings › Library, the finer choices (#367; `finer-settings-v1/tv/04`): F20, F21, F23 and F24. */
public final class LibraryChoices
{
    /** What OK does on a Continue Watching card: plays, or opens its Details. */
    public static final String CONTINUE_OPENS = "supernova_continue_ok";
    public static final String PLAYS = "plays";
    public static final String DETAILS = "details";
    /** An episode's own picture on its card, or the show's. */
    public static final String CONTINUE_PICTURE = "supernova_continue_picture";
    public static final String STILL = "still";
    public static final String SHOW = "show";
    /** In months; "0" for never. */
    public static final String CONTINUE_DROP = "supernova_continue_drop";
    /** As it has always been: a title leaves Recently Added once it is begun. Off keeps it there. */
    public static final String RECENT_UNWATCHED = "supernova_recent_unwatched";
    public static final String HIDE_RATINGS = "supernova_hide_ratings";
    public static final String AGE_RATINGS = "supernova_age_ratings";

    private static final long MONTH_DAYS = 30;

    private LibraryChoices()
    {
    }

    private static SharedPreferences prefs(Context context)
    {
        return PreferenceManager.getDefaultSharedPreferences(context);
    }

    static boolean continuePlays(Context context)
    {
        return PLAYS.equals(prefs(context).getString(CONTINUE_OPENS, PLAYS));
    }

    static boolean showArtwork(Context context)
    {
        return SHOW.equals(prefs(context).getString(CONTINUE_PICTURE, STILL));
    }

    /** Titles last played before this have left Continue Watching; 0 for none. */
    static long droppedBefore(SharedPreferences prefs, long now)
    {
        long months;
        try
        {
            months = Long.parseLong(prefs.getString(CONTINUE_DROP, "0"));
        }
        catch (NumberFormatException never)
        {
            months = 0;
        }
        return months <= 0 ? 0 : now - TimeUnit.DAYS.toMillis(months * MONTH_DAYS);
    }

    /** The library keeps seconds, the clock milliseconds. */
    public static long millis(long playedAt)
    {
        return playedAt > 100_000_000_000L ? playedAt : playedAt * 1000;
    }

    static boolean recentUnwatchedOnly(SharedPreferences prefs)
    {
        return prefs.getBoolean(RECENT_UNWATCHED, true);
    }

    public static boolean ageRatings(Context context)
    {
        return prefs(context).getBoolean(AGE_RATINGS, true);
    }

    /** F23: for a title of the library; one that isn't there can't have been watched, and its scores help to choose. */
    public static boolean hidesRatings(Context context, Object media)
    {
        if (!prefs(context).getBoolean(HIDE_RATINGS, false))
        {
            return false;
        }
        return media instanceof Tvshow ? !((Tvshow) media).isWatched()
            : media instanceof Video && !PreviewLibraryLoader.watched((Video) media);
    }
}
