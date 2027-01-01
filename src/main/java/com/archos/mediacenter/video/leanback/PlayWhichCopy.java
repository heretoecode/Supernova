package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Video;

import java.util.List;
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

    /** #367, F8, Settings › Playback › Which version plays: ask each time, the best one, or as the show's last. */
    public static final String WHICH = "supernova_which_version";
    public static final String ASK = "ask";
    public static final String BEST = "best";
    public static final String PER_SHOW = "show";
    /** The kind of copy chosen for a show ("4K · Dolby Vision"), by the show's id. */
    public static final String SHOWS = "supernova_show_versions";

    private PlayWhichCopy()
    {
    }

    private static boolean chosen(Context context, String which)
    {
        return which.equals(PreferenceManager.getDefaultSharedPreferences(context).getString(WHICH, ASK));
    }

    /** "Best for this TV": what was once picked by hand doesn't count. */
    static boolean best(Context context)
    {
        return chosen(context, BEST);
    }

    private static SharedPreferences shows(Context context)
    {
        return context.getApplicationContext().getSharedPreferences(SHOWS, Context.MODE_PRIVATE);
    }

    private static String show(Video video)
    {
        long show = video instanceof Episode ? ((Episode) video).getOnlineId() : 0;
        return show > 0 ? String.valueOf(show) : null;
    }

    /** With "Remember per show": this is the kind of copy the show's episodes play in from now on. */
    public static void picked(Context context, Video video)
    {
        String show = show(video);
        if (show != null && chosen(context, PER_SHOW))
        {
            shows(context).edit().putString(show, PreviewVariants.fileBadge(context, video)).apply();
        }
    }

    /** The show has a kind of its own and this copy is of it. */
    static boolean asTheShows(Context context, Video video)
    {
        String show = show(video);
        String kind = show == null || !chosen(context, PER_SHOW) ? null : shows(context).getString(show, null);
        return kind != null && kind.equals(PreviewVariants.fileBadge(context, video));
    }

    /** The copy that plays without a question, or null where it is to be asked. */
    public static <T extends Video> T settled(Context context, List<T> copies)
    {
        PreviewVariants.initialize(context);
        T best = copies.stream().min(PreviewVariants.BEST_FIRST).orElse(null);
        if (best == null || best(context))
        {
            return best;
        }
        String show = show(best);
        if (show == null || !chosen(context, PER_SHOW) || !shows(context).contains(show))
        {
            return null;
        }
        return copies.stream()
            .filter(copy -> asTheShows(context, copy) && PreviewVariants.reachable(context, copy))
            .min(PreviewVariants.BEST_FIRST).orElse(best);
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

    public static String rangeName(String range)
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
