package com.archos.mediacenter.video.leanback;

import android.content.Context;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/** Home's three rows for a free evening (#371; `ai-picks-v1/tv/03`): which titles each holds, and their cards' line. */
public final class TonightRows
{
    public static final String TONIGHT = "tonight";
    public static final String SHORT = "short";
    public static final String GEMS = "gems";

    /** "Highly rated". */
    static final double WELL_RATED = 7.0;
    private static final long TWO_HOURS = TimeUnit.HOURS.toMillis(2);
    private static final long NINETY_MINUTES = TimeUnit.MINUTES.toMillis(90);
    /** Anything shorter is a clip, a trailer or a sample, not an evening's film. */
    private static final long A_FILM = TimeUnit.MINUTES.toMillis(40);
    private static final long A_YEAR = TimeUnit.DAYS.toMillis(365);
    /** An evening runs on past midnight: its titles change at five in the morning. */
    private static final int MORNING = 5;

    private TonightRows()
    {
    }

    public static boolean is(String row)
    {
        return TONIGHT.equals(row) || SHORT.equals(row) || GEMS.equals(row);
    }

    /** Soft words beside the heading; "" for any other row. */
    static String note(String row)
    {
        switch (row)
        {
            case TONIGHT:
                return "unwatched, under 2 hours, highly rated";
            case SHORT:
                return "unwatched";
            case GEMS:
                return "rated highly, never opened, in your library over a year";
            default:
                return "";
        }
    }

    static List<Entry> of(String row, Snapshot library, long now)
    {
        switch (row)
        {
            case TONIGHT:
                return tonight(library, now);
            case SHORT:
                return shorter(library);
            default:
                return gems(library, now);
        }
    }

    private static List<Entry> tonight(Snapshot library, long now)
    {
        List<Entry> titles = new ArrayList<>();
        for (Entry entry : library.movies)
        {
            if (unopened(entry) && film(entry, TWO_HOURS) && rating(entry) >= WELL_RATED)
            {
                titles.add(entry);
            }
        }
        // From one order, so the day alone decides, not the order the library was read in.
        titles.sort(Comparator.comparing(Entry::key));
        Collections.shuffle(titles, new Random(evening(now)));
        return titles;
    }

    private static List<Entry> shorter(Snapshot library)
    {
        List<Entry> titles = new ArrayList<>();
        for (Entry entry : library.movies)
        {
            if (unopened(entry) && film(entry, NINETY_MINUTES))
            {
                titles.add(entry);
            }
        }
        titles.sort(Comparator.comparingLong((Entry entry) -> entry.added).reversed().thenComparing(Entry::key));
        return titles;
    }

    private static List<Entry> gems(Snapshot library, long now)
    {
        List<Entry> all = new ArrayList<>(library.movies);
        all.addAll(library.shows);
        List<Entry> titles = new ArrayList<>();
        for (Entry entry : all)
        {
            boolean settled = entry.added > 0 && LibraryChoices.millis(entry.added) < now - A_YEAR;
            if (settled && unopened(entry) && rating(entry) >= WELL_RATED)
            {
                titles.add(entry);
            }
        }
        titles.sort(Comparator.comparingDouble(TonightRows::rating).reversed().thenComparing(Entry::key));
        return titles;
    }

    /** Nobody has begun it, let alone finished it. */
    static boolean unopened(Entry entry)
    {
        return !entry.started && entry.playedAt <= 0 && !LibraryPageModel.started(entry)
            && !LibraryPageModel.watched(entry);
    }

    private static boolean film(Entry entry, long under)
    {
        return entry.media instanceof Movie && entry.runtime >= A_FILM && entry.runtime < under;
    }

    /** Out of ten; 0 when nobody has said. */
    static double rating(Entry entry)
    {
        return entry.media instanceof Movie ? ((Movie) entry.media).getRating()
            : entry.media instanceof Tvshow ? ((Tvshow) entry.media).getRating() : 0;
    }

    /** Which evening this is: the same from five in the morning until five the next. */
    static long evening(long now)
    {
        Calendar day = Calendar.getInstance();
        day.setTimeInMillis(now);
        day.add(Calendar.HOUR_OF_DAY, -MORNING);
        return day.get(Calendar.YEAR) * 1000L + day.get(Calendar.DAY_OF_YEAR);
    }

    /** "★ 7.6", or "" with no score or with the scores of unwatched titles hidden. */
    static String stars(Context context, Entry entry)
    {
        double rating = rating(entry);
        return rating <= 0 || LibraryChoices.hidesRatings(context, entry.media) ? ""
            : String.format(Locale.UK, "★ %.1f", rating);
    }

    /** "1 h 48 min · ★ 7.6", "1 h 25 min", "★ 7.9 · added 2023". */
    static String line(Context context, String row, Entry entry)
    {
        String stars = stars(context, entry);
        if (GEMS.equals(row))
        {
            Calendar added = Calendar.getInstance();
            added.setTimeInMillis(LibraryChoices.millis(entry.added));
            return join(stars, "added " + added.get(Calendar.YEAR));
        }
        String length = LibraryPageModel.duration(entry.runtime);
        return TONIGHT.equals(row) ? join(length, stars) : length;
    }

    private static String join(String first, String second)
    {
        return first.isEmpty() || second.isEmpty() ? first + second : first + " · " + second;
    }
}
