package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.net.Uri;
import android.preference.PreferenceManager;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.people.PeopleFilter;
import com.archos.mediacenter.video.streaming.StreamingRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * Which titles a library page shows and in what order. All that decides it is written down on the screen's thread; from
 * then on nothing here changes, so a big library is gone through on a thread of its own: 10,000 films held the screen
 * for seconds (R442, #343).
 */
final class LibraryArrangement
{
    /** Up to so many titles take no longer than drawing the page does: they are there with its first picture. */
    static final int AT_ONCE = 1_000;
    /** A page somebody is waiting for: behind no other work, and at the usual priority. */
    static final ExecutorService THREAD = Executors.newSingleThreadExecutor(work -> {
        Thread thread = new Thread(work, "Library-page");
        thread.setDaemon(true);
        return thread;
    });

    /** The titles in order, each with its {@link LibraryMark}, and what the page says about the ones left out. */
    static final class Page
    {
        final List<Entry> titles;
        final long[] marks;
        /** Nothing here for any filter to leave out. */
        final boolean bare;
        /** How many the present user's view hides. */
        final int hidden;
        /** Library Care's own choice of titles, not the page's. */
        final boolean asked;

        private Page(List<Entry> titles, boolean bare, int hidden, boolean asked)
        {
            this.titles = titles;
            this.bare = bare;
            this.hidden = hidden;
            this.asked = asked;
            marks = new long[titles.size()];
            for (int at = 0; at < marks.length; at++)
            {
                marks[at] = LibraryMark.of(titles.get(at));
            }
        }
    }

    Context context;
    Snapshot library;
    boolean films;
    /** Somebody's own page, as it is set up now; null on Movies and TV Shows. */
    CustomLibraryPage own;
    /** Only what has no match yet. */
    boolean unmatched;
    /** Library Care's titles; null for the page's own. */
    List<Entry> asked;
    /** The library with what the Users filter brings back. */
    Snapshot pool;
    PeopleFilter people;
    Predicate<Entry> theirs;
    int watched;
    int yearFrom;
    int yearTo;
    Set<String> years;
    Set<String> genres;
    boolean everyGenre;
    Set<String> services;
    int sort;
    boolean ascending;
    PreviewDiscovery discovery;
    UnaryOperator<List<Entry>> columns;

    boolean big()
    {
        return (asked != null ? asked.size() : library.movies.size() + library.shows.size()
            + library.unmatched.size() + library.hidden.size()) > AT_ONCE;
    }

    Page arrange()
    {
        // The ones left out first: your own page keeps its last answer, and that is to be the one it shows.
        int hidden = library.hidden.isEmpty() ? 0 : titles(people.left(library)).size();
        List<Entry> all = asked != null ? asked : titles(pool);
        return new Page(ordered(chosen(all)), all.isEmpty(), hidden, asked != null);
    }

    /** The page's titles before any of its filters. */
    List<Entry> titles(Snapshot from)
    {
        if (own != null)
        {
            return own.entries(from);
        }
        if (!unmatched)
        {
            return films ? from.movies : from.shows;
        }
        Map<Uri, PreviewMediaClassification.Kind> hints =
            PreviewMediaClassification.hints(PreferenceManager.getDefaultSharedPreferences(context));
        PreviewMediaClassification.Kind here =
            films ? PreviewMediaClassification.Kind.MOVIE : PreviewMediaClassification.Kind.TV;
        List<Entry> found = new ArrayList<>();
        for (Entry entry : from.unmatched)
        {
            Video video = (Video) entry.media;
            PreviewMediaClassification.Kind kind =
                PreviewMediaClassification.classify(video.getFilenameNonCryptic(), video.getFileUri(), hints);
            if (kind == PreviewMediaClassification.Kind.UNKNOWN || kind == here)
            {
                found.add(entry);
            }
        }
        return found;
    }

    private List<Entry> chosen(List<Entry> all)
    {
        if (asked != null)
        {
            return all;
        }
        List<Entry> chosen = new ArrayList<>();
        Set<String> mine = services.isEmpty() ? services : StreamingRepository.selected(context);
        for (Entry title : all)
        {
            if (Departures.here(title, library) && LibraryFilters.watchedMatches(title, watched) && theirs.test(title)
                && LibraryFilters.yearMatches(title, yearFrom, yearTo)
                && PreviewGenres.matches(title.genres, genres, everyGenre)
                && (years.isEmpty() || years.contains(String.valueOf(title.year())))
                && (services.isEmpty() || on(title, mine)))
            {
                chosen.add(title);
            }
        }
        return chosen;
    }

    private boolean on(Entry title, Set<String> mine)
    {
        String kind = title.media instanceof Movie ? "movie" : "tv";
        return services.stream().anyMatch(
            service -> mine.contains(service) && StreamingRepository.knownOn(context, kind, title.onlineId, service));
    }

    private List<Entry> ordered(List<Entry> chosen)
    {
        List<Entry> titles = sortEntries(chosen, sort, ascending, discovery);
        if (sort == 1)
        {
            Comparator<Entry> words =
                Comparator.comparing(PreviewPages.titlesForSort(context), String.CASE_INSENSITIVE_ORDER);
            titles.sort(ascending ? words : words.reversed());
        }
        return columns.apply(titles);
    }

    /** The titles by when they were added (0), name (1), release (2), or their place on Trakt's charts (3, 4). */
    static List<Entry> sortEntries(List<Entry> input, int sort, boolean ascending, PreviewDiscovery discovery)
    {
        Comparator<Entry> byName = Comparator.comparing(PreviewPages::displayName, String.CASE_INSENSITIVE_ORDER);
        Comparator<Entry> order;
        if (sort >= 3)
        {
            Map<String, Integer> ranks = sort == 3 ? discovery.trending : discovery.popular;
            Comparator<Integer> places = ascending ? Comparator.reverseOrder() : Comparator.naturalOrder();
            order = Comparator.comparing(entry -> ranks.get(PreviewDiscovery.key(entry)), Comparator.nullsLast(places));
        }
        else if (sort == 2)
        {
            order = PreviewReleaseOrder.comparator(ascending);
        }
        else
        {
            order = sort == 1 ? byName : Comparator.comparingLong(entry -> entry.added);
            order = ascending ? order : order.reversed();
        }
        List<Entry> entries = new ArrayList<>(input);
        entries.sort(order.thenComparing(byName));
        return entries;
    }
}
