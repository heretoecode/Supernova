package com.archos.mediacenter.video.people;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewGenres;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.PreviewMetadataCache;
import com.archos.mediacenter.video.leanback.PreviewPages;
import com.archos.mediacenter.video.metadata.AgeCertificates;
import com.archos.mediaprovider.video.VideoStore;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Gathers what {@link Suggestions} needs, all from this device: the library, the scraper's directors and cast, and the
 * TMDB keywords the page details already keep. Worked out when a page asks, off the screen's thread, and kept until the
 * library, the users or the tags change, or Android asks for memory back.
 */
public final class SuggestionReader
{
    private static final int LEADS = 3;
    /** Behind the page that asked, never beside it: a large library takes a while. */
    private static final Executor WORK = Executors.newSingleThreadExecutor(run -> new Thread(() -> {
        Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
        run.run();
    }, "SupernovaSuggestions"));
    private static final Map<String, List<String>> KEYWORDS = new ConcurrentHashMap<>();
    private static Snapshot forLibrary;
    private static int forVersion = -1;
    private static Suggestions last;

    private SuggestionReader()
    {
    }

    /** The suggestions worked out last, if they still hold; null while they don't. */
    public static synchronized Suggestions ready(Context context, Snapshot library)
    {
        return library != null && whole(library) == forLibrary && People.of(context).version() == forVersion ? last
                                                                                                             : null;
    }

    /** Works them out if need be, then answers on the screen's thread. */
    public static void read(Context context, Snapshot library, Consumer<Suggestions> then)
    {
        Suggestions ready = ready(context, library);
        if (ready != null)
        {
            then.accept(ready);
            return;
        }
        Context app = context.getApplicationContext();
        Handler screen = new Handler(Looper.getMainLooper());
        WORK.execute(() -> {
            Suggestions found = orNone(app, whole(library));
            screen.post(() -> then.accept(found));
        });
    }

    /** Whatever goes wrong, whoever asked gets an answer: nothing to suggest until the library or a tag changes. */
    private static Suggestions orNone(Context context, Snapshot library)
    {
        int version = People.of(context).version();
        try
        {
            return now(context, library);
        }
        catch (RuntimeException failure)
        {
            Diagnostics.error("tag_suggestions_failed", failure);
            Suggestions none = Suggestions.of(People.of(context), Collections.emptyList(), Collections.emptyMap(), 0);
            keep(none, library, version);
            return none;
        }
    }

    /** Android asks for memory back: it is worked out again when a page next asks. */
    public static synchronized void release()
    {
        last = null;
        forLibrary = null;
        KEYWORDS.clear();
    }

    private static synchronized void keep(Suggestions found, Snapshot library, int version)
    {
        last = found;
        forLibrary = library;
        forVersion = version;
    }

    private static Snapshot whole(Snapshot library)
    {
        return library.whole == null ? library : library.whole;
    }

    static Suggestions now(Context context, Snapshot library)
    {
        long started = android.os.SystemClock.elapsedRealtime();
        People people = People.of(context);
        int version = people.version();
        List<TitleFacts> facts = facts(context, library);
        Suggestions found = Suggestions.of(people, facts, people.whoWatched(), Viewer.firstId(context));
        keep(found, library, version);
        Diagnostics.event("tag_suggestions", "titles", facts.size(), "suggested", found.byTitle.size(), "new_tags",
                          found.newTags.size(), "elapsed_ms", android.os.SystemClock.elapsedRealtime() - started);
        return found;
    }

    private static List<TitleFacts> facts(Context context, Snapshot library)
    {
        Map<String, TitleFacts> found = new HashMap<>();
        Map<Long, TitleFacts> byFile = new HashMap<>();
        List<TitleFacts> all = new ArrayList<>();
        for (Entry entry : UserViews.everything(library))
        {
            String title = Titles.of(entry);
            if (title == null || found.containsKey(title))
            {
                continue;
            }
            TitleFacts one = facts(context, entry, title);
            found.put(title, one);
            all.add(one);
            if (entry.media instanceof Movie)
            {
                byFile.put(((Movie) entry.media).getId(), one);
            }
        }
        for (Entry file : library.technical)
        {
            TitleFacts one = found.get(Titles.of(file));
            if (one != null)
            {
                folders(file.path, one.folders);
            }
        }
        people(context, byFile);
        return all;
    }

    private static TitleFacts facts(Context context, Entry entry, String title)
    {
        boolean show = entry.media instanceof Tvshow;
        TitleFacts one = new TitleFacts(title, PreviewPages.displayName(entry), show);
        one.year = entry.year();
        one.rating = show ? ((Tvshow) entry.media).getRating()
            : entry.media instanceof Movie ? ((Movie) entry.media).getRating() : 0;
        one.collection = entry.collection == null ? "" : entry.collection.trim();
        TitleFacts.add(one.genres, PreviewGenres.parseJoined(entry.genres));
        TitleFacts.add(one.studios, PreviewGenres.parse(entry.studio));
        if (entry.onlineId > 0)
        {
            String kind = show ? "tv" : "movie";
            AgeCertificates.Certificate age = AgeCertificates.read(context, kind, entry.onlineId, -1, -1);
            one.forChildren = age != null && (age.rating().equals("U") || age.rating().equals("PG"));
            one.keywords.addAll(keywords(context, kind, entry.onlineId));
        }
        return one;
    }

    /** The folders above a file, the drive or server itself left out: they are places, not subjects. */
    static void folders(String path, List<String> into)
    {
        List<String> parts = path == null ? Collections.<String>emptyList() : Uri.parse(path).getPathSegments();
        if (parts.size() > 2)
        {
            TitleFacts.add(into, parts.subList(1, parts.size() - 1));
        }
    }

    private static void people(Context context, Map<Long, TitleFacts> films)
    {
        String[] columns = {VideoStore.Video.VideoColumns._ID, VideoStore.Video.VideoColumns.SCRAPER_M_DIRECTORS,
                            VideoStore.Video.VideoColumns.SCRAPER_M_ACTORS};
        try (Cursor rows = films.isEmpty() ? null : context.getContentResolver().query(
                 VideoStore.Video.Media.EXTERNAL_CONTENT_URI, columns,
                 VideoStore.Video.VideoColumns.SCRAPER_M_DIRECTORS + " IS NOT NULL", null, null))
        {
            while (rows != null && rows.moveToNext())
            {
                TitleFacts one = films.get(rows.getLong(0));
                if (one != null)
                {
                    TitleFacts.add(one.directors, TitleFacts.people(rows.getString(1), LEADS));
                    TitleFacts.add(one.leads, TitleFacts.people(rows.getString(2), LEADS));
                }
            }
        }
    }

    /** TMDB's keywords for a title, as kept with its details; none until they have been fetched. */
    private static List<String> keywords(Context context, String kind, long id)
    {
        List<String> known = KEYWORDS.get(kind + id);
        if (known != null)
        {
            return known;
        }
        JSONObject kept = PreviewMetadataCache.read(context, kind, id, "keywords");
        JSONObject data = kept == null ? null : kept.optJSONObject("data");
        if (data == null)
        {
            return Collections.emptyList();
        }
        Set<String> words = new LinkedHashSet<>();
        JSONArray list = data.optJSONArray(kind.equals("tv") ? "results" : "keywords");
        for (int at = 0; list != null && at < list.length(); at++)
        {
            JSONObject word = list.optJSONObject(at);
            if (word != null && !word.optString("name").isEmpty())
            {
                words.add(word.optString("name").intern());
            }
        }
        known = new ArrayList<>(words);
        KEYWORDS.put(kind + id, known);
        return known;
    }
}
