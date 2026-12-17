package com.archos.mediacenter.video.leanback.search;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.squareup.picasso.Picasso;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * R207 (owner, 17 Dec; a Search video measured frame by frame): the page opened with empty genre and people boxes
 * and the pictures arrived 0.2–0.4 s later. The landing (genres, people) and their pictures are prepared once the
 * library is read, as Home's rows are, and kept in memory, so Search opens with every picture already in place.
 */
public final class SearchLandingCache
{
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "search-landing");
        thread.setPriority(Thread.MIN_PRIORITY);
        return thread;
    });
    private static final AtomicBoolean PENDING = new AtomicBoolean();
    private static volatile SearchLanding landing;
    /** The pictures of the cards the landing shows, by artwork address; replaced whole on each preparation. */
    private static volatile Map<String, Bitmap> pictures = new HashMap<>();

    private SearchLandingCache()
    {
    }

    /** From the library read: prepare the landing and its pictures on a quiet worker (at most one waiting). */
    public static void prepare(Context context)
    {
        if (context == null || !PENDING.compareAndSet(false, true))
            return;
        Context app = context.getApplicationContext();
        WORKER.execute(() -> {
            PENDING.set(false);
            try
            {
                prepareNow(app);
            }
            catch (RuntimeException unavailable)
            {
                // The page reads the library itself when it opens, as before.
            }
        });
    }

    private static void prepareNow(Context app)
    {
        SearchLanding found = SearchLanding.load(app);
        Map<String, Bitmap> ready = new HashMap<>();
        int genres = Math.min(found.genres.size(), SearchLanding.GENRES_ACROSS * 2);
        for (int i = 0; i < genres; i++)
            fetch(found.genres.get(i).artwork, genreWidth(app), genreHeight(app), ready);
        int people = Math.min(found.people.size(), SearchLanding.PEOPLE);
        for (int i = 0; i < people; i++)
            fetch(found.people.get(i).artwork, personWidth(app), personHeight(app), ready);
        pictures = ready;
        landing = found;
    }

    private static void fetch(String artwork, int width, int height, Map<String, Bitmap> into)
    {
        if (artwork == null || artwork.isEmpty() || into.containsKey(artwork))
            return;
        Bitmap old = pictures.get(artwork);
        if (old != null && old.getWidth() == width && old.getHeight() == height)
        {
            into.put(artwork, old);
            return;
        }
        try
        {
            Bitmap picture = Picasso.get().load(Uri.parse(artwork)).resize(width, height).centerCrop().get();
            if (picture != null)
                into.put(artwork, picture);
        }
        catch (Exception | OutOfMemoryError unavailable)
        {
            // Missing now: the card fades its picture in when it opens.
        }
    }

    /** The prepared landing, or null before the first library read. */
    static SearchLanding landing()
    {
        return landing;
    }

    /** The prepared picture for a card's artwork, or null. */
    static Bitmap picture(String artwork)
    {
        return artwork == null ? null : pictures.get(artwork);
    }

    /** Tests: a landing and its pictures as if prepared. */
    static void put(SearchLanding prepared, Map<String, Bitmap> ready)
    {
        landing = prepared;
        pictures = new HashMap<>(ready);
    }

    static int genreWidth(Context c)
    {
        return PreviewDialog.dp(c, 214);
    }

    static int genreHeight(Context c)
    {
        return PreviewDialog.dp(c, 120);
    }

    static int personWidth(Context c)
    {
        return PreviewDialog.dp(c, 112);
    }

    static int personHeight(Context c)
    {
        return PreviewDialog.dp(c, 168);
    }
}
