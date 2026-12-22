package com.archos.mediacenter.video.leanback.screensaver;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.provider.Settings;

import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewOperationDialog;
import com.archos.mediacenter.video.people.UserViews;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The Supernova screensaver's settings and its order of pictures (SETTINGS.md › System › Screensaver,
 * `screensaver-v2/tv/01`–`02`): the library's backdrops, one at a time, every title once before any comes again.
 */
public final class Screensaver
{
    /** The row that opens Android's own chooser; it holds no setting. */
    public static final String OPEN = "supernova_screensaver_open";
    public static final String SHOWS = "supernova_screensaver_shows";
    public static final String EVERY = "supernova_screensaver_every";
    public static final String WORDS = "supernova_screensaver_words";

    public static final String FILMS = "films";
    public static final String TV = "tv";
    public static final String BOTH = "both";
    public static final String[] SHOWS_LABELS = {"Films", "TV shows", "Both"};
    public static final String[] SHOWS_VALUES = {FILMS, TV, BOTH};
    public static final String[] EVERY_LABELS = {"10 s", "20 s", "30 s"};
    public static final String[] EVERY_VALUES = {"10", "20", "30"};
    public static final String EVERY_DEFAULT = "20";

    static final String NO_CHOOSER_TITLE = "Android's screensaver settings didn't open";
    static final String NO_CHOOSER = "Choose Supernova in the TV's own Settings › Device Preferences › Screen saver.";

    private Screensaver()
    {
    }

    /** One title's picture, with what is said about it. */
    static final class Title
    {
        final Base media;
        final Uri picture;
        final String name;
        final String facts;

        Title(Base media, Uri picture, String name, String facts)
        {
            this.media = media;
            this.picture = picture;
            this.name = name == null ? "" : name;
            this.facts = facts;
        }
    }

    static String shows(SharedPreferences prefs)
    {
        String stored = prefs.getString(SHOWS, BOTH);
        return FILMS.equals(stored) || TV.equals(stored) ? stored : BOTH;
    }

    static long everyMs(SharedPreferences prefs)
    {
        String stored = prefs.getString(EVERY, EVERY_DEFAULT);
        for (String value : EVERY_VALUES)
        {
            if (value.equals(stored))
            {
                return Long.parseLong(value) * 1000;
            }
        }
        return Long.parseLong(EVERY_DEFAULT) * 1000;
    }

    static boolean words(SharedPreferences prefs)
    {
        return prefs.getBoolean(WORDS, true);
    }

    /** "TV show · 2022", "Movie · 2019", or the kind alone while the year isn't known. */
    static String facts(boolean show, int year)
    {
        return (show ? "TV show" : "Movie") + (year > 0 ? " · " + year : "");
    }

    /** The library as it was last read, so nothing waits for a new read. Off the screen's own thread. */
    static List<Title> titles(Context context, String shows)
    {
        return titles(UserViews.of(context, PreviewLibraryLoader.readCache(context)), shows);
    }

    /** The titles with a backdrop of their own; a poster would be cut to a strip across the TV. */
    static List<Title> titles(PreviewLibraryLoader.Snapshot library, String shows)
    {
        List<Title> found = new ArrayList<>();
        if (library == null)
        {
            return found;
        }
        if (!TV.equals(shows))
        {
            add(found, library.movies);
        }
        if (!FILMS.equals(shows))
        {
            add(found, library.shows);
        }
        return found;
    }

    private static void add(List<Title> found, List<Entry> entries)
    {
        for (Entry entry : entries)
        {
            if (entry.backdrop == null)
            {
                continue;
            }
            boolean show = entry.media instanceof Tvshow;
            int year = show ? ((Tvshow) entry.media).getYear()
                : entry.media instanceof Movie ? ((Movie) entry.media).getYear() : 0;
            found.add(new Title(entry.media, entry.backdrop, entry.media.getName(), facts(show, year)));
        }
    }

    /** Every title once in a mixed order, then all of them again; never the same one twice running. */
    static final class Order
    {
        private final List<Title> titles;
        private final Random random;
        private int at;

        Order(List<Title> titles, Random random)
        {
            this.titles = new ArrayList<>(titles);
            this.random = random;
            Collections.shuffle(this.titles, random);
        }

        int size()
        {
            return titles.size();
        }

        /** The next title, or null when there are none. */
        Title next()
        {
            if (titles.isEmpty())
            {
                return null;
            }
            if (at == titles.size())
            {
                Title last = titles.get(at - 1);
                Collections.shuffle(titles, random);
                if (titles.get(0) == last && titles.size() > 1)
                {
                    Collections.swap(titles, 0, 1 + random.nextInt(titles.size() - 1));
                }
                at = 0;
            }
            return titles.get(at++);
        }
    }

    /** "Open Android settings ›": Android's own chooser, which is not ours to draw. */
    public static void openAndroidSettings(Context context)
    {
        try
        {
            context.startActivity(new Intent(Settings.ACTION_DREAM_SETTINGS));
            Diagnostics.event("screensaver_settings_opened", "opened", true);
        }
        catch (ActivityNotFoundException | SecurityException none)
        {
            Diagnostics.event("screensaver_settings_opened", "opened", false);
            PreviewOperationDialog.notice(context, NO_CHOOSER_TITLE, NO_CHOOSER, null);
        }
    }
}
