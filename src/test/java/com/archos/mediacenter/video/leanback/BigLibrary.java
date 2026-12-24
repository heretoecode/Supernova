package com.archos.mediacenter.video.leanback;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;

import java.util.ArrayList;
import java.util.List;

/** A made-up library of any size, for what must stay quick with ten thousand titles (0.161.1, check 8). */
public final class BigLibrary
{
    public static final int FILMS = 10_000;
    public static final int SHOWS = 1_000;
    public static final int EPISODES = 50;
    private static final String[] GENRES = {"Drama", "Comedy, Family", "Science Fiction", "Crime, Drama", "Documentary"};
    private static final int LENGTH = 5_400_000;

    private BigLibrary()
    {
    }

    /** Every eighth film watched, every fortieth begun; every fifth show begun. */
    public static Snapshot of(int films, int shows, int episodes)
    {
        List<Entry> videos = new ArrayList<>();
        for (int film = 1; film <= films; film++)
        {
            int resume = film % 8 == 0 ? -2 : film % 40 == 1 ? LENGTH / 3 : 0;
            videos.add(new Entry(film(film, resume), 1_700_000_000L + film, 0, GENRES[film % GENRES.length]));
        }
        List<Entry> all = new ArrayList<>();
        for (int show = 1; show <= shows; show++)
        {
            for (int number = 1; number <= episodes; number++)
            {
                Entry episode = new Entry(episode(films, show, number, episodes), 1_700_000_000L + number, show,
                                          GENRES[show % GENRES.length]);
                episode.onlineId = 90_000 + show;
                videos.add(episode);
            }
            Entry whole = new Entry(new Tvshow(show, "Show " + show, null, episodes / 10 + 1, episodes, 0, null),
                                    1_700_000_000L + show, show, GENRES[show % GENRES.length]);
            whole.onlineId = 90_000 + show;
            all.add(whole);
        }
        Snapshot library = PreviewLibraryLoader.build(videos, all);
        for (List<Entry> titles : List.of(library.movies, library.shows))
        {
            for (Entry title : titles)
            {
                title.heroEligible = true;
            }
        }
        return library;
    }

    public static Movie film(int number, int resume)
    {
        String path = "/storage/ABCD-1234/Films/Film " + number + " (2001)/Film " + number + " (2001).mkv";
        return new Movie(number, path, "Film " + number, number, "A film.", 2001, 7, "", null, LENGTH, resume, 0, 0,
                         false, false, false, false, 50_000 + number, resume == 0 ? 0 : 1_700_000_000L + number, 1920,
                         1080, null, null, null, null, 0, 1, 1_000_000 + number, 0);
    }

    private static Episode episode(int films, int show, int number, int episodes)
    {
        int id = films + (show - 1) * episodes + number;
        int season = (number - 1) / 10 + 1;
        int resume = show % 5 == 0 && number == 1 ? -2 : 0;
        String path = "/storage/ABCD-1234/Shows/Show " + show + "/Season " + season + "/E" + number + ".mkv";
        return new Episode(id, id, season, number, "Episode " + number, 0, 0, "", "", "Show " + show, path, null, null,
                           LENGTH / 2, resume, 0, 0, false, false, false, false, 200_000 + id,
                           resume == 0 ? 0 : 1_700_000_000L, 1920, 1080, null, null, null, null, 0, 1, 500_000 + id);
    }

    /** What this thread has asked for in memory so far, given back since or not. By name: Android has no such class. */
    public static long asked() throws Exception
    {
        Object threads = Class.forName("java.lang.management.ManagementFactory").getMethod("getThreadMXBean")
            .invoke(null);
        return (long) Class.forName("com.sun.management.ThreadMXBean").getMethod("getThreadAllocatedBytes", long.class)
            .invoke(threads, Thread.currentThread().getId());
    }

    /** The shortest of a few turns, in milliseconds, said in the test's own output. */
    public static double timed(String what, Runnable work)
    {
        double best = Double.MAX_VALUE;
        for (int turn = 0; turn < 5; turn++)
        {
            long began = System.nanoTime();
            work.run();
            best = Math.min(best, (System.nanoTime() - began) / 1e6);
        }
        System.out.println("SPEED " + what + ": " + Math.round(best * 100) / 100.0 + " ms");
        return best;
    }
}
