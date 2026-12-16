package com.archos.mediacenter.video.leanback;

import android.content.Context;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;
import java.util.function.IntConsumer;

/**
 * The library pages' filters (page sheet LIBRARY.md; mock-ups `library-pages/23`, `24`): Watched, Year (quick
 * choices that hold titles, then your own range) with counts, shared by the Filters menu and Customise page.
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

    /**
     * Quick choices (mock-up `24`): Any year, This year, Last 5 years, then each decade that holds titles. Adds a
     * label (with its year span) and a range {from, to} for each; only ranges that hold titles.
     */
    /**
     * R190 (owner, 14 Dec; RULES §15 note): in a list of values icons go only where they tell items apart: Any year
     * (no limit) and the recent years (clock); This year, the decades and From / To have none.
     */
    static String yearIcon(String label)
    {
        if (label == null || label.startsWith("— "))
            return null;
        if (label.startsWith("Any year"))
            return "infinity";
        if (label.startsWith("Last 5 years"))
            return "time";
        return NO_ICON;
    }

    /** R87: Genre › Match's two chips. */
    static final String[] MATCH = {"Any", "All"};

    /** A row with no icon in {@link PreviewDialog}'s menus. */
    static final String NO_ICON = "";

    /**
     * R88 (owner, 11 Dec; `library-filters-0158-25/tv/01`, picture 2): the Year list, the same on Filters and on an
     * own page. Your Own Range first (From, To), then Quick Choices with their counts, only those that hold titles in
     * {@code pool}. Returns the rows of From and To.
     */
    static int[] yearRows(List<Entry> pool, int from, int to, List<String> labels, List<int[]> ranges)
    {
        labels.add("— Your own range");
        ranges.add(null);
        labels.add("From · " + (from > 0 ? from : "Any"));
        ranges.add(new int[] {-1, 0});
        labels.add("To · " + (to > 0 ? to : "Any"));
        ranges.add(new int[] {0, -1});
        List<String> quick = new ArrayList<>();
        List<int[]> spans = new ArrayList<>();
        quickYears(years(pool), quick, spans);
        for (int i = 0; i < quick.size(); i++)
        {
            int[] span = spans.get(i);
            String label = quick.get(i);
            if (span != null && (span[0] > 0 || span[1] > 0))
            {
                int count = count(pool, span[0], span[1]);
                if (count == 0)
                {
                    continue;
                }
                label = label + " · " + count + (count == 1 ? " title" : " titles");
            }
            labels.add(label);
            ranges.add(span);
        }
        return new int[] {1, 2};
    }

    static void quickYears(List<Integer> present, List<String> labels, List<int[]> ranges)
    {
        labels.add("— Quick choices");
        ranges.add(null);
        labels.add("Any year");
        ranges.add(new int[] {0, 0});
        int now = Calendar.getInstance().get(Calendar.YEAR);
        if (present.contains(now))
        {
            labels.add("This year · " + now);
            ranges.add(new int[] {now, now});
        }
        boolean recent = false;
        for (int year : present)
        {
            recent |= year >= now - 4 && year <= now;
        }
        if (recent)
        {
            labels.add("Last 5 years · " + (now - 4) + " – " + now);
            ranges.add(new int[] {now - 4, now});
        }
        TreeSet<Integer> decades = new TreeSet<>(Collections.reverseOrder());
        for (int year : present)
        {
            decades.add(year / 10 * 10);
        }
        for (int decade : decades)
        {
            labels.add(decade + "s");
            ranges.add(new int[] {decade, decade + 9});
        }
    }

    /**
     * Left / Right on From or To (sheet: "Left / Right steps"): the next year that holds titles, earlier or later;
     * stepping past the oldest (From) or newest (To) year gives Any (0).
     */
    static int stepYear(List<Integer> present, int current, int direction, boolean from)
    {
        List<Integer> ascending = new ArrayList<>(present);
        Collections.sort(ascending);
        if (ascending.isEmpty())
        {
            return 0;
        }
        if (current <= 0)
        {
            if (from && direction > 0)
            {
                return ascending.get(0);
            }
            if (!from && direction < 0)
            {
                return ascending.get(ascending.size() - 1);
            }
            return 0;
        }
        int at = ascending.indexOf(current);
        if (at < 0)
        {
            at = 0;
            while (at < ascending.size() && ascending.get(at) < current)
            {
                at++;
            }
            at = direction > 0 ? at : at - 1;
        }
        else
        {
            at += direction;
        }
        return at < 0 || at >= ascending.size() ? 0 : ascending.get(at);
    }

    /** One year from those that hold titles (newest first), or Any. */
    static void chooseYear(Context context, List<Integer> present, String title, int current, IntConsumer chosen)
    {
        List<String> labels = new ArrayList<>();
        labels.add("Any");
        for (int year : present)
        {
            labels.add(String.valueOf(year));
        }
        int at = current <= 0 ? 0 : Math.max(0, present.indexOf(current) + 1);
        String[] icons = new String[labels.size()];
        java.util.Arrays.fill(icons, "year");
        icons[0] = "close";
        PreviewDialog.menuBelow(context, null, title, labels.toArray(new String[0]), icons,
                                Collections.singleton(at), at, true, true,
                                n -> chosen.accept(n == 0 ? 0 : present.get(n - 1)));
    }
}
