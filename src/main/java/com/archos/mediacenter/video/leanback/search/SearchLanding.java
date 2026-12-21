package com.archos.mediacenter.video.leanback.search;

import android.content.Context;
import android.database.Cursor;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.LibraryLists;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediaprovider.video.VideoStore;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * What Search's landing shows before typing (page sheet SEARCH.md, owner 25 Nov 2026; `search-v6/tv/09`, `10`):
 * **Genres in your library**, most titles first, each with a backdrop from a library title of that genre; and
 * **People in your library**, the six people with the most titles. Counted per title (a show counts once, not per
 * episode). Read from the library database only: no network.
 */
public final class SearchLanding
{
    /** R145 (owner, 12 Dec): seven people across, the same width as the four genres. */
    static final int PEOPLE = 7;
    /** R188: people come from the titles watched or added most recently (this many of them). */
    static final int RECENT_TITLES = 40;
    /** Four across: one row with recent searches, two rows without. */
    static final int GENRES_ACROSS = 4;

    /** A genre or a person and how many library titles have them. */
    public static final class Card
    {
        public final String name;
        public final int titles;
        /** A backdrop from one of those titles (genres), or a known photo (people); empty when none. */
        public final String artwork;

        Card(String name, int titles, String artwork)
        {
            this.name = name;
            this.titles = titles;
            this.artwork = artwork == null ? "" : artwork;
        }

        /** "42 titles" / "1 title". */
        public String count()
        {
            return titles + (titles == 1 ? " title" : " titles");
        }
    }

    /** One library title, as the landing needs it. */
    static final class Title
    {
        final String key;
        final String genres;
        final String people;
        final String backdrop;
        /** When it was last watched or added, whichever is later; 0 when unknown. */
        long recent;

        Title(String key, String genres, String people, String backdrop)
        {
            this.key = key;
            this.genres = genres;
            this.people = people;
            this.backdrop = backdrop;
        }
    }

    public final List<Card> genres;
    public final List<Card> people;

    SearchLanding(List<Card> genres, List<Card> people)
    {
        this.genres = genres;
        this.people = people;
    }

    /**
     * Genres most titles first (ties by name); every genre with at least one title. R187 (owner, 14 Dec): each genre
     * gets a backdrop no genre above it already shows, so no picture appears twice on the landing.
     */
    static List<Card> genres(List<Title> titles)
    {
        return genres(titles, null);
    }

    /**
     * R261 (owner, 19 Dec): {@code counts} is the one genre count (LibraryLists), from the library read every other
     * list uses, so Search never disagrees with Filters or Customise; null counts the titles given.
     */
    static List<Card> genres(List<Title> titles, Map<String, Integer> counts)
    {
        Map<String, Set<String>> keys = new LinkedHashMap<>();
        Map<String, String> names = new HashMap<>();
        Map<String, List<String>> art = new HashMap<>();
        for (Title title : titles)
        {
            for (String genre : com.archos.mediacenter.video.leanback.PreviewGenres.parseJoined(title.genres))
            {
                String key = genre.toLowerCase(Locale.ROOT);
                names.putIfAbsent(key, genre);
                keys.computeIfAbsent(key, k -> new LinkedHashSet<>()).add(title.key);
                if (title.backdrop != null && !title.backdrop.isEmpty())
                {
                    art.computeIfAbsent(key, k -> new ArrayList<>()).add(title.backdrop);
                }
            }
        }
        List<Card> ranked = counts == null ? ranked(keys, names, new HashMap<>(), Integer.MAX_VALUE) : ranked(counts);
        Set<String> used = new HashSet<>();
        List<Card> cards = new ArrayList<>();
        for (Card card : ranked)
        {
            String picture = "";
            for (String candidate : art.getOrDefault(card.name.toLowerCase(Locale.ROOT), new ArrayList<>()))
            {
                if (used.add(candidate))
                {
                    picture = candidate;
                    break;
                }
            }
            cards.add(new Card(card.name, card.titles, picture));
        }
        return cards;
    }

    /**
     * R188 (owner, 14 Dec): only people with a photo, never an initials card. They come from the cast of the titles
     * watched or added most recently (titles arrive newest first), people in several of them first, then the
     * earliest seen; if that gives fewer than seven, the rest of the library fills in, most titles first.
     */
    static List<Card> people(List<Title> titles, Map<String, String> photos)
    {
        Map<String, String> art = new HashMap<>();
        for (Map.Entry<String, String> photo : photos.entrySet())
        {
            if (photo.getValue() != null && !photo.getValue().isEmpty())
            {
                art.put(photo.getKey().toLowerCase(Locale.ROOT), photo.getValue());
            }
        }
        List<Title> recent = titles.subList(0, Math.min(RECENT_TITLES, titles.size()));
        List<Card> cards = new ArrayList<>();
        Set<String> taken = new HashSet<>();
        for (Card card : counted(recent, art, true))
        {
            if (cards.size() < PEOPLE && taken.add(card.name.toLowerCase(Locale.ROOT)))
            {
                cards.add(card);
            }
        }
        for (Card card : counted(titles, art, false))
        {
            if (cards.size() < PEOPLE && taken.add(card.name.toLowerCase(Locale.ROOT)))
            {
                cards.add(card);
            }
        }
        return cards;
    }

    /** People with a photo in these titles: most titles first, then (keepOrder) first seen, else by name. */
    private static List<Card> counted(List<Title> titles, Map<String, String> art, boolean keepOrder)
    {
        Map<String, Set<String>> keys = new LinkedHashMap<>();
        Map<String, String> names = new HashMap<>();
        for (Title title : titles)
        {
            for (String person : names(title.people))
            {
                String key = person.toLowerCase(Locale.ROOT);
                if (!art.containsKey(key))
                {
                    continue;
                }
                names.putIfAbsent(key, person);
                keys.computeIfAbsent(key, k -> new LinkedHashSet<>()).add(title.key);
            }
        }
        List<Card> cards = new ArrayList<>();
        for (Map.Entry<String, Set<String>> entry : keys.entrySet())
        {
            cards.add(new Card(names.get(entry.getKey()), entry.getValue().size(), art.get(entry.getKey())));
        }
        if (keepOrder)
        {
            // A stable sort keeps the first-seen (most recent) order among people with as many titles.
            cards.sort(Comparator.comparingInt((Card card) -> card.titles).reversed());
        }
        else
        {
            cards.sort(Comparator.comparingInt((Card card) -> card.titles)
                           .reversed()
                           .thenComparing(card -> card.name, String.CASE_INSENSITIVE_ORDER));
        }
        return cards;
    }

    /** "Ada Lovelace (Herself), Mara Ellison" → [Ada Lovelace, Mara Ellison]; roles in brackets dropped. */
    static List<String> names(String value)
    {
        List<String> result = new ArrayList<>();
        if (value == null)
        {
            return result;
        }
        // R186 (owner, 14 Dec: a person called "Jr.)"): roles go first, whole, even with a comma inside them, so a
        // split never lands inside brackets; stray brackets are dropped; "Jr." and the like stay with their name.
        String plain = value.replaceAll("\\([^()]*\\)", "").replaceAll("[()]", "");
        for (String part : plain.split("[,|]"))
        {
            String name = part.trim();
            if (name.isEmpty())
            {
                continue;
            }
            if (SUFFIX.matcher(name).matches() && !result.isEmpty())
            {
                int last = result.size() - 1;
                result.set(last, result.get(last) + " " + name);
                continue;
            }
            if (!result.contains(name))
            {
                result.add(name);
            }
        }
        return result;
    }

    /** Name endings that follow a comma but belong to the name before it ("Robert Downey, Jr."). */
    private static final java.util.regex.Pattern SUFFIX =
        java.util.regex.Pattern.compile("(?i)(jr|sr|jnr|snr)\\.?|i{2,3}|iv|v|vi");

    private static List<Card> ranked(Map<String, Integer> counts)
    {
        List<Card> cards = new ArrayList<>();
        for (Map.Entry<String, Integer> genre : counts.entrySet())
        {
            cards.add(new Card(genre.getKey(), genre.getValue(), ""));
        }
        cards.sort(Comparator.comparingInt((Card card) -> card.titles)
                       .reversed()
                       .thenComparing(card -> card.name, String.CASE_INSENSITIVE_ORDER));
        return cards;
    }

    private static List<Card> ranked(Map<String, Set<String>> keys, Map<String, String> names,
                                     Map<String, String> art, int most)
    {
        List<Card> cards = new ArrayList<>();
        for (Map.Entry<String, Set<String>> entry : keys.entrySet())
        {
            cards.add(new Card(names.get(entry.getKey()), entry.getValue().size(), art.get(entry.getKey())));
        }
        cards.sort(Comparator.comparingInt((Card card) -> card.titles)
                       .reversed()
                       .thenComparing(card -> card.name, String.CASE_INSENSITIVE_ORDER));
        return cards.size() > most ? new ArrayList<>(cards.subList(0, most)) : cards;
    }

    /** Reads the library (worker thread). */
    static SearchLanding load(Context context)
    {
        String[] columns = {
            VideoStore.Video.VideoColumns.SCRAPER_MOVIE_ID,  VideoStore.Video.VideoColumns.SCRAPER_SHOW_ID,
            VideoStore.Video.VideoColumns.SCRAPER_M_GENRES,  VideoStore.Video.VideoColumns.SCRAPER_S_GENRES,
            VideoStore.Video.VideoColumns.SCRAPER_M_ACTORS,  VideoStore.Video.VideoColumns.SCRAPER_S_ACTORS,
            VideoStore.Video.VideoColumns.SCRAPER_M_DIRECTORS, VideoStore.Video.VideoColumns.SCRAPER_BACKDROP_URL,
            VideoStore.Video.VideoColumns.DATE_ADDED, VideoStore.Video.VideoColumns.ARCHOS_LAST_TIME_PLAYED};
        Map<String, Title> titles = new LinkedHashMap<>();
        String visible = VideoStore.Video.VideoColumns.ARCHOS_HIDDEN_BY_USER + "=0";
        try (Cursor cursor = context.getContentResolver().query(
                 VideoStore.Video.Media.EXTERNAL_CONTENT_URI, columns, visible, null, null))
        {
            while (cursor != null && cursor.moveToNext())
            {
                long movie = cursor.isNull(0) ? 0 : cursor.getLong(0);
                long show = cursor.isNull(1) ? 0 : cursor.getLong(1);
                if (movie <= 0 && show <= 0)
                {
                    continue;
                }
                String key = movie > 0 ? "m" + movie : "s" + show;
                long added = cursor.isNull(8) ? 0 : cursor.getLong(8);
                long played = cursor.isNull(9) ? 0 : cursor.getLong(9);
                long when = Math.max(added, played);
                if (titles.containsKey(key))
                {
                    Title seen = titles.get(key);
                    seen.recent = Math.max(seen.recent, when);
                    continue;
                }
                String genres = text(cursor, movie > 0 ? 2 : 3);
                String people = movie > 0 ? text(cursor, 4) + "," + text(cursor, 6) : text(cursor, 5);
                Title title = new Title(key, genres, people, text(cursor, 7));
                title.recent = when;
                titles.put(key, title);
            }
        }
        catch (RuntimeException unavailable)
        {
            Diagnostics.error("search_landing_unavailable", unavailable);
        }
        List<Title> list = new ArrayList<>(titles.values());
        // R188: newest watched or added first, so People start from what you have been watching lately.
        list.sort(Comparator.comparingLong((Title title) -> title.recent).reversed());
        return new SearchLanding(genres(list, libraryCounts()), people(list, PersonPhotos.all(context)));
    }

    /** The counts from the one library read; null before the library was first read. */
    private static Map<String, Integer> libraryCounts()
    {
        PreviewLibraryLoader.Snapshot snapshot = PreviewLibraryLoader.memoryCache();
        return snapshot == null ? null : LibraryLists.genreCounts(LibraryLists.everything(snapshot));
    }

    private static String text(Cursor cursor, int index)
    {
        return cursor.isNull(index) ? "" : cursor.getString(index);
    }
}
