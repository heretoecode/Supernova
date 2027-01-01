package com.archos.mediacenter.video.leanback;


import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Which titles each of Home's rows holds, in order: one answer for Home itself and for the same rows on the Shield's
 * own home screen (HOME_SCREEN_ROWS.md). A Trakt list row holds titles to stream, so it isn't answered here.
 */
public final class HomeRowTitles
{
    /** Recently Added never looks further back than this. */
    private static final int RECENT = 50;

    private final PreviewHomeRows home;
    private final Snapshot library;
    private final PreviewDiscovery discovery;
    private final List<Entry> continuing = new ArrayList<>();
    private final Set<String> continuingKeys = new HashSet<>();
    private final Entry seed;

    /** {@code library} is what the present user sees. */
    public HomeRowTitles(PreviewHomeRows home, Snapshot library, PreviewDiscovery discovery)
    {
        this.home = home;
        this.library = library;
        this.discovery = discovery;
        continuing.addAll(library.continuingMovies);
        continuing.addAll(library.continuingShows);
        continuing.sort(Comparator.comparingLong((Entry entry) -> entry.playedAt).reversed());
        for (Entry entry : continuing)
        {
            continuingKeys.add(entry.key());
        }
        continuing.removeIf(home::dismissed);
        long before = LibraryChoices.droppedBefore(home.prefs, System.currentTimeMillis());
        continuing.removeIf(entry -> entry.playedAt > 0 && LibraryChoices.millis(entry.playedAt) < before);
        home.supersedeWatchNext(continuingKeys);
        seed = library.played.isEmpty() ? null : library.played.get(0);
    }

    /** Continue Watching, the last one watched first, without those taken out of it. */
    public List<Entry> continuing()
    {
        return new ArrayList<>(continuing);
    }

    /** Every title of this row that is here; the caller shows as many as it has room for. */
    public List<Entry> of(PreviewHomeRows.Row row)
    {
        switch (row.id)
        {
            case "continue":
                return continuing();
            case "recent":
                return recent();
            case "trending":
                return discovery.matches(library, true);
            case "popular":
                return discovery.matches(library, false);
            case "watched":
                return new ArrayList<>(library.watched);
            case TonightRows.TONIGHT:
            case TonightRows.SHORT:
            case TonightRows.GEMS:
                return TonightRows.of(row.id, library, System.currentTimeMillis());
            case "similar":
                return seed == null ? new ArrayList<>() : PreviewDiscovery.similar(seed, library);
            default:
                return home.members(row, library);
        }
    }

    private List<Entry> recent()
    {
        List<Entry> recent = new ArrayList<>();
        for (Entry entry : library.recent)
        {
            if ((!entry.started || !LibraryChoices.recentUnwatchedOnly(home.prefs)) &&
                !continuingKeys.contains(entry.key()) && recent.size() < RECENT)
            {
                recent.add(entry);
            }
        }
        return recent;
    }

    /** The row's heading: "Because You Watched" names the title it goes by. */
    public String name(PreviewHomeRows.Row row)
    {
        return row.id.equals("similar") && seed != null
            ? "Because You Watched " + PreviewPages.displayName(seed) : row.name;
    }

    /** "S1 E6 · 38 min left", "42 min left", or what kind of title it is when nobody has started it. */
    public static String line(Entry entry)
    {
        boolean started = entry.media instanceof Video && LibraryPageModel.rowProgress(entry) > 0;
        return started || entry.media instanceof Episode ? LibraryPageModel.rowLine(entry) : kind(entry);
    }

    /** "TV show", "Film", or "Video" for a file without a match. */
    public static String kind(Entry entry)
    {
        if (entry.media instanceof Tvshow || entry.media instanceof Episode)
        {
            return "TV show";
        }
        return entry.media instanceof Movie ? "Film" : "Video";
    }
}
