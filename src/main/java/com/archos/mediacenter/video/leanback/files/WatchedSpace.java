package com.archos.mediacenter.video.leanback.files;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.Departures;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.PreviewSeriesJourney;
import com.archos.mediacenter.video.people.Titles;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

/**
 * #365, `ideas-v1/tv/01`: what has been watched and is still there, biggest first. A film counts once it was finished; a
 * show by its seasons, those of which every episode in the library was. Pure.
 */
public final class WatchedSpace
{
    /** A film, or the watched seasons of a show. */
    public static final class Item
    {
        /** As {@link Titles} knows it. */
        public final String title;
        /** The film, or the show itself. */
        public final Entry entry;
        /** The files that would go. */
        public final List<Entry> files;
        /** A show's watched seasons, in their order; empty for a film. */
        final TreeSet<Integer> seasons = new TreeSet<>();
        /** Nothing of it is unwatched. */
        boolean whole = true;
        /** "Season 1 watched, Season 2 not started"; "watched 12 Dec" for a film. */
        String words = "";
        public long bytes;

        private Item(String title, Entry entry, List<Entry> files)
        {
            this.title = title;
            this.entry = entry;
            this.files = files;
            files.forEach(file -> bytes += Math.max(0, file.bytes));
        }

        boolean show()
        {
            return !seasons.isEmpty();
        }

        /** "Film · watched 12 Dec · 58.2 GB · 4K". */
        String line()
        {
            String picture = show() ? "" : files.get(0).resolution;
            return (show() ? "TV show" : "Film") + " · " + words + (bytes > 0 ? " · " + TransferWords.size(bytes) : "")
                + (picture.equals("4K") ? " · 4K" : "");
        }
    }

    private WatchedSpace()
    {
    }

    /** {@code kept}: the titles that are never to be on the list. */
    public static List<Item> of(Snapshot library, Collection<String> kept)
    {
        List<Item> items = new ArrayList<>();
        if (library == null)
        {
            return items;
        }
        long readAt = library.whole == null ? library.readAt : library.whole.readAt;
        Map<String, List<Entry>> films = new LinkedHashMap<>();
        Map<Long, List<Entry>> shows = new LinkedHashMap<>();
        for (Entry file : library.technical)
        {
            if (!((Video) file.media).locationSupportsDelete() || !Departures.here(file.media, file.show, readAt))
            {
                continue;
            }
            if (file.media instanceof Movie)
            {
                films.computeIfAbsent(Titles.of(file), none -> new ArrayList<>()).add(file);
            }
            else if (file.media instanceof Episode && file.show > 0)
            {
                shows.computeIfAbsent(file.show, none -> new ArrayList<>()).add(file);
            }
        }
        films.forEach((title, files) -> film(items, title, files));
        for (Entry show : library.shows)
        {
            show(items, show, shows.getOrDefault(show.show, List.of()));
        }
        items.removeIf(item -> kept.contains(item.title));
        items.sort(Comparator.comparingLong((Item item) -> -item.bytes));
        return items;
    }

    private static boolean watched(Collection<Entry> copies)
    {
        return any(copies, PreviewSeriesJourney::completed) && !any(copies, PreviewSeriesJourney::resumable);
    }

    private static boolean any(Collection<Entry> copies, Predicate<Video> what)
    {
        return copies.stream().anyMatch(copy -> what.test((Video) copy.media));
    }

    private static void film(List<Item> items, String title, List<Entry> copies)
    {
        if (!watched(copies))
        {
            return;
        }
        List<Entry> biggestFirst = new ArrayList<>(copies);
        biggestFirst.sort(Comparator.comparingLong((Entry copy) -> -copy.bytes));
        Item film = new Item(title, biggestFirst.get(0), biggestFirst);
        long at = copies.stream().mapToLong(copy -> copy.playedAt).max().orElse(0);
        film.words = at <= 0 ? "watched" : "watched " + day(TimeUnit.SECONDS.toMillis(at));
        items.add(film);
    }

    /** "12 Dec", with its year when that is more than some ten months away. */
    static String day(long ms)
    {
        boolean near = Math.abs(System.currentTimeMillis() - ms) < TimeUnit.DAYS.toMillis(300);
        return new SimpleDateFormat(near ? "d MMM" : "d MMM yyyy", Locale.UK).format(new Date(ms));
    }

    private static void show(List<Item> items, Entry show, List<Entry> files)
    {
        Map<Integer, Map<Integer, List<Entry>>> seasons = new TreeMap<>();
        for (Entry file : files)
        {
            Episode episode = (Episode) file.media;
            seasons.computeIfAbsent(episode.getSeasonNumber(), none -> new TreeMap<>())
                .computeIfAbsent(episode.getEpisodeNumber(), none -> new ArrayList<>()).add(file);
        }
        List<Entry> going = new ArrayList<>();
        TreeSet<Integer> done = new TreeSet<>();
        TreeSet<Integer> begun = new TreeSet<>();
        TreeSet<Integer> waiting = new TreeSet<>();
        seasons.forEach((season, episodes) -> {
            if (episodes.values().stream().allMatch(WatchedSpace::watched))
            {
                done.add(season);
                episodes.values().forEach(going::addAll);
                return;
            }
            boolean any = episodes.values().stream().anyMatch(
                copies -> any(copies, PreviewSeriesJourney::completed) || any(copies, PreviewSeriesJourney::resumable));
            (any ? begun : waiting).add(season);
        });
        if (done.isEmpty())
        {
            return;
        }
        Item item = new Item(Titles.of(show), show, going);
        item.seasons.addAll(done);
        item.whole = begun.isEmpty() && waiting.isEmpty();
        item.words = names(done) + " watched" + (begun.isEmpty() ? "" : ", " + names(begun) + " under way")
            + (waiting.isEmpty() ? "" : ", " + names(waiting) + " not started");
        items.add(item);
    }

    /** "Season 2", "Seasons 1–3", "Seasons 1, 3 and 5", "Specials". */
    static String names(TreeSet<Integer> seasons)
    {
        TreeSet<Integer> numbered = new TreeSet<>(seasons);
        boolean specials = numbered.remove(0);
        if (numbered.isEmpty())
        {
            return "Specials";
        }
        boolean run = numbered.last() - numbered.first() == numbered.size() - 1;
        StringBuilder words = new StringBuilder(numbered.size() == 1 ? "Season " : "Seasons ");
        int left = numbered.size();
        if (run && left > 2)
        {
            words.append(numbered.first()).append('–').append(numbered.last());
        }
        else
        {
            for (int season : numbered)
            {
                left--;
                words.append(season).append(left == 0 ? "" : left == 1 ? " and " : ", ");
            }
        }
        return words + (specials ? " and Specials" : "");
    }
}
