package com.archos.mediacenter.video.leanback;

import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;

/**
 * The library pages' filters (page sheet LIBRARY.md; mock-ups `library-pages/23`, `24`): what matches Watched and Year,
 * with counts. The lists they are chosen from are {@link LibraryLists}.
 */
final class LibraryFilters
{
    static final int ALL = 0;
    static final int UNWATCHED = 1;
    static final int IN_PROGRESS = 2;
    static final int WATCHED = 3;
    static final String[] WATCHED_LABELS = {"All", "Unwatched", "In progress", "Watched"};
    /** The poster badge's marks (LIBRARY.md, tv/41): grid, empty ring, pie, tick. */
    static final String[] WATCHED_ICONS = {"grid", "badge.ring", "badge.pie", "check"};

    private LibraryFilters()
    {
    }

    static boolean watchedMatches(Entry e, int filter)
    {
        boolean watched = LibraryPageModel.watched(e);
        boolean started = LibraryPageModel.started(e);
        switch (filter)
        {
            case UNWATCHED:
                return !watched && !started;
            case IN_PROGRESS:
                return started && !watched;
            case WATCHED:
                return watched;
            default:
                return true;
        }
    }

    static boolean yearMatches(Entry e, int from, int to)
    {
        if (from <= 0 && to <= 0)
        {
            return true;
        }
        int year = e.year();
        return year > 0 && (from <= 0 || year >= from) && (to <= 0 || year <= to);
    }

    static int count(List<Entry> entries, int watchedFilter)
    {
        int count = 0;
        for (Entry e : entries)
        {
            if (watchedMatches(e, watchedFilter))
            {
                count++;
            }
        }
        return count;
    }

    static int count(List<Entry> entries, int from, int to)
    {
        int count = 0;
        for (Entry e : entries)
        {
            if (yearMatches(e, from, to))
            {
                count++;
            }
        }
        return count;
    }

    /** Every year that holds a title, newest first. */
    static List<Integer> years(Snapshot snapshot)
    {
        List<Entry> all = new ArrayList<>(snapshot.movies);
        all.addAll(snapshot.shows);
        return years(all);
    }

    static List<Integer> years(List<Entry> entries)
    {
        TreeSet<Integer> years = new TreeSet<>(Collections.reverseOrder());
        for (Entry e : entries)
        {
            if (e.year() > 0)
            {
                years.add(e.year());
            }
        }
        return new ArrayList<>(years);
    }

    /** R87: Genre › Match's two chips. */
    static final String[] MATCH = {"Any", "All"};
}
