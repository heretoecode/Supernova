package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.net.Uri;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.browser.adapters.object.Video;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * J2 Play Which Copy (owner, 6 Dec 2026; mock-ups versions-and-folders/tv/01, 02, approved as drawn). Play on a title
 * with two or more copies lists them: the technical facts on the first line ("4K · HDR10 · Dolby Atmos"), where it
 * is on the second ("Seedbox · /media/Films · 18.4 GB"), the last played first and marked so, then "Always play the
 * one I choose". With that on, Play plays the chosen copy straight away; if its file can't be found, the best other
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

    /** The last played copy first, then the rest best first (the order Play has always used). */
    public static List<Video> order(List<Video> copies, Comparator<Video> bestFirst)
    {
        List<Video> ordered = new ArrayList<>(copies);
        ordered.sort(bestFirst);
        Video last = lastPlayed(ordered);
        if (last != null)
        {
            ordered.remove(last);
            ordered.add(0, last);
        }
        return ordered;
    }

    /** The copy played most recently, or null if none has been played. */
    public static Video lastPlayed(List<Video> copies)
    {
        Video last = null;
        for (Video copy : copies)
        {
            if (copy.getLastPlayed() > 0 && (last == null || copy.getLastPlayed() > last.getLastPlayed()))
                last = copy;
        }
        return last;
    }

    /** A row of the list: facts, then where it is, then "Last played" on the one played last. */
    public static String label(String facts, String place, boolean lastPlayed)
    {
        return facts + "\n" + place + (lastPlayed ? "\tLast played" : "");
    }

    /** "4K · HDR10 · Dolby Atmos": resolution, picture range and the best sound; unknown parts left out. */
    public static String facts(int height, String range, String sound)
    {
        List<String> parts = new ArrayList<>();
        if (height >= 2000)
            parts.add("4K");
        else if (height >= 1000)
            parts.add("1080p");
        else if (height >= 700)
            parts.add("720p");
        else if (height > 0)
            parts.add("SD");
        String shown = rangeName(range);
        if (!shown.isEmpty())
            parts.add(shown);
        else if (height > 0)
            parts.add("SDR");
        if (sound != null && !sound.isEmpty())
            parts.add(sound);
        return parts.isEmpty() ? "Unknown" : String.join(" · ", parts);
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

    /** "Seedbox · /media/Films · 18.4 GB" or "This device · Movies · 6.1 GB". */
    public static String place(String where, Uri file, long bytes)
    {
        List<String> parts = new ArrayList<>();
        parts.add(where);
        String folder = folder(file);
        if (!folder.isEmpty())
            parts.add(folder);
        if (bytes > 0)
            parts.add(String.format(Locale.UK, "%.1f GB", bytes / 1e9));
        return String.join(" · ", parts);
    }

    /** A network copy shows its folder's path; a copy on this device its folder's name. */
    static String folder(Uri file)
    {
        if (file == null || file.getPath() == null)
            return "";
        String path = file.getPath();
        int cut = path.lastIndexOf('/');
        String parent = cut <= 0 ? "" : path.substring(0, cut);
        if (parent.isEmpty())
            return "";
        boolean local = file.getScheme() == null || "file".equalsIgnoreCase(file.getScheme());
        return local ? parent.substring(parent.lastIndexOf('/') + 1) : parent;
    }

    /** Where a copy lives: "This device", a connection's given name, else its server. */
    public static String where(Context context, Uri file)
    {
        if (file == null)
            return "Unknown";
        String scheme = file.getScheme();
        if (scheme == null || "file".equalsIgnoreCase(scheme))
            return "This device";
        String given = null;
        try
        {
            given = com.archos.mediacenter.video.leanback.files.FilesPageData.givenName(context, file);
        }
        catch (RuntimeException unavailable)
        {
            given = null;
        }
        if (given != null && !given.isEmpty())
            return given;
        return file.getHost() == null ? "Unknown" : file.getHost();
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
