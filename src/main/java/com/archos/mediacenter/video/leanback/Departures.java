package com.archos.mediacenter.video.leanback;

import android.os.SystemClock;

import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * Titles that were just removed or deleted. The library is read in the background, some moments later; until a page
 * shows a reading made since, it leaves these out, so a poster goes the moment it is asked to (LIBRARY.md, R100).
 */
public final class Departures
{
    /** A title still on its way out after this long is where it was: its server never answered. */
    private static final long LONGEST_MS = 10 * 60_000;
    /** Each title, with the moment until which a reading of the library may still hold it. */
    private static final Map<String, Long> UNTIL = new ConcurrentHashMap<>();
    private static final Set<Runnable> PAGES = new CopyOnWriteArraySet<>();

    private Departures()
    {
    }

    /** {@code page} draws itself again, on the screen's thread, as a title goes or comes back. */
    public static void listen(Runnable page)
    {
        PAGES.add(page);
    }

    public static void unlisten(Runnable page)
    {
        PAGES.remove(page);
    }

    /** It is being removed or deleted. On the screen's thread. */
    static void leaving(Object title)
    {
        UNTIL.put(key(title), SystemClock.elapsedRealtime() + LONGEST_MS);
        tell();
    }

    /** It is gone: every reading begun from now on knows. */
    static void left(Object title)
    {
        UNTIL.replace(key(title), SystemClock.elapsedRealtime());
    }

    /** It stays after all: Undo, or a file that couldn't be deleted. On the screen's thread. */
    static void stays(Object title)
    {
        UNTIL.remove(key(title));
        tell();
    }

    private static void tell()
    {
        for (Runnable page : PAGES)
        {
            page.run();
        }
    }

    /** These titles without the ones that went since {@code shown} was read. */
    static List<Entry> here(List<Entry> titles, Snapshot shown)
    {
        List<Entry> here = new ArrayList<>(titles);
        here.removeIf(title -> !here(title, shown));
        return here;
    }

    static boolean here(Entry title, Snapshot shown)
    {
        return here(title.media, title.show, shown.whole == null ? shown.readAt : shown.whole.readAt);
    }

    /** Whether what was read at this moment may still show this title, an episode's with its show's number. */
    public static boolean here(Object title, long show, long readAt)
    {
        return UNTIL.isEmpty() || readAt > until(key(title)) && readAt > until("s" + show);
    }

    private static long until(String key)
    {
        Long until = UNTIL.get(key);
        return until == null ? -1 : until;
    }

    private static String key(Object title)
    {
        return title instanceof Tvshow ? "s" + ((Tvshow) title).getTvshowId() : "v" + ((Video) title).getId();
    }

    static void clearForTest()
    {
        UNTIL.clear();
        PAGES.clear();
    }
}
