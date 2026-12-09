package com.archos.mediacenter.video.leanback.search;

import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;

import com.archos.mediaprovider.video.ScraperStore;
import com.archos.mediaprovider.video.VideoStore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * R11 (0.158.22): Search's prepared library. Every title's search text (titles, original titles, episode names,
 * people, studios, file name) is cleaned once, when the index is built, and kept in memory; a search only ranks the
 * prepared text. The index is built on the first search and again only after the library changes (a scan, a match,
 * a hide), never once per keystroke. "dune" took 33 s in 0.158.20 because every search re-read and re-cleaned the
 * whole library with patterns compiled per field.
 */
public final class SearchIndex<T>
{
    /** One title or series: what to show for it, and its prepared search text. */
    public static final class Entry<T>
    {
        public final T item;
        public final PreviewSearchText.Fields fields;
        /** The people columns and their values, for a person match's reason ("Taylor Sheridan · director"). */
        public final List<String> peopleColumns;
        public final List<String> peopleValues;

        public Entry(T item, PreviewSearchText.Fields fields, List<String> peopleColumns, List<String> peopleValues)
        {
            this.item = item;
            this.fields = fields;
            this.peopleColumns = peopleColumns;
            this.peopleValues = peopleValues;
        }
    }

    /** One match: the entry, its rank, and whether only a person (not a title) matched. */
    public static final class Hit<T>
    {
        public final Entry<T> entry;
        public final int rank;
        public final boolean people;

        Hit(Entry<T> entry, int rank, boolean people)
        {
            this.entry = entry;
            this.rank = rank;
            this.people = people;
        }
    }

    private static final Map<String, SearchIndex<?>> CACHE = new HashMap<>();
    private static volatile int libraryVersion;
    private static boolean watching;

    public final List<Entry<T>> entries;
    final int version;

    public SearchIndex(List<Entry<T>> entries, int version)
    {
        this.entries = Collections.unmodifiableList(new ArrayList<>(entries));
        this.version = version;
    }

    /** Every entry the search matches, unsorted; a blank search matches nothing. */
    public List<Hit<T>> search(String query)
    {
        String needle = PreviewSearchText.prepare(query);
        List<Hit<T>> hits = new ArrayList<>();
        if (needle.isEmpty())
            return hits;
        for (Entry<T> entry : entries)
        {
            int rank = entry.fields.rank(needle);
            if (rank == 0)
                continue;
            boolean people = entry.fields.titleRank(needle) == 0 && entry.fields.peopleRank(needle) > 0;
            hits.add(new Hit<>(entry, rank, people));
        }
        return hits;
    }

    /** The kept index for this key, or null when there is none or the library changed since it was built. */
    @SuppressWarnings("unchecked")
    public static synchronized <T> SearchIndex<T> kept(String key)
    {
        SearchIndex<?> index = CACHE.get(key);
        if (!watching || index == null || index.version != libraryVersion)
            return null;
        return (SearchIndex<T>) index;
    }

    /** Keeps a freshly built index; built from {@link #version()} taken before the read began. */
    public static synchronized void keep(String key, SearchIndex<?> index)
    {
        CACHE.put(key, index);
    }

    /** The library's change count: take it before reading, so a change during the read is not lost. */
    public static int version()
    {
        return libraryVersion;
    }

    /** The library changed: every kept index is rebuilt on its next search. */
    public static void libraryChanged()
    {
        libraryVersion++;
    }

    /** Kept indexes are used only while library changes are heard (tests stand in for the listener here). */
    static synchronized void listening()
    {
        watching = true;
    }

    /** Listens once for library changes (videos, matches, series), so the index is rebuilt only when needed. */
    public static synchronized void watch(Context context)
    {
        if (watching || context == null)
            return;
        ContentObserver observer = new ContentObserver(null) {
            @Override
            public void onChange(boolean selfChange)
            {
                libraryChanged();
            }
        };
        try
        {
            Context app = context.getApplicationContext();
            for (Uri uri : new Uri[] {VideoStore.Video.Media.EXTERNAL_CONTENT_URI, ScraperStore.Movie.URI.ALL,
                                      ScraperStore.Show.URI.ALL})
                app.getContentResolver().registerContentObserver(uri, true, observer);
            listening();
        }
        catch (RuntimeException unavailable)
        {
            // Without the listener the index is simply rebuilt for every search, as before.
            libraryChanged();
        }
    }
}
