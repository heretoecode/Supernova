package com.archos.mediacenter.video.leanback.search;

import android.app.Activity;
import android.content.Context;

import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.requests.EveryMinute;
import com.archos.mediacenter.video.requests.InLibrary;
import com.archos.mediacenter.video.requests.Requests;
import com.archos.mediacenter.video.requests.Seerr;
import com.archos.mediacenter.video.requests.SeerrTitle;
import com.archos.mediacenter.video.requests.TitleState;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * #364 (DISCOVER_REQUEST.md, `tv/01`): what Seerr finds for the words in the field that isn't in the library, and the
 * seasons missing of the shows that are. Asked once the library's own results stand, and every minute while they do.
 */
final class OutsideResults
{
    static final String HEADING = "Not in Your Library";
    private static final int MOST = 10;
    /** How many of the library's shows are looked up for missing seasons. */
    private static final int SHOWS = 3;

    static final class Found
    {
        final String words;
        final List<SeerrTitle> titles = new ArrayList<>();
        /** By TMDB's number. */
        final Map<Long, SeerrTitle> shows = new HashMap<>();

        Found(String words)
        {
            this.words = words;
        }
    }

    private final Context context;
    private final EveryMinute<Found> clock;
    private volatile String words = "";
    private volatile List<Long> shows = new ArrayList<>();
    private boolean there;

    OutsideResults(Activity activity, Consumer<Found> told)
    {
        context = activity.getApplicationContext();
        clock = new EveryMinute<>(this::read, found -> {
            if (found.words.equals(words))
            {
                told.accept(found);
            }
        });
    }

    static boolean on(Context context)
    {
        return Requests.on(context, Requests.IN_SEARCH);
    }

    /** {@code own}: the shows of the library that were found. */
    void look(String typed, List<Tvshow> own)
    {
        words = typed;
        List<Long> numbers = new ArrayList<>();
        InLibrary library = InLibrary.now();
        for (Tvshow show : own)
        {
            long number = numbers.size() < SHOWS ? library.number(show) : 0;
            if (number > 0)
            {
                numbers.add(number);
            }
        }
        shows = numbers;
        again();
    }

    /** Nothing is typed any more, or something else is. */
    void forget()
    {
        words = "";
        clock.stop();
    }

    void there(boolean shown)
    {
        there = shown;
        again();
    }

    private void again()
    {
        clock.stop();
        if (there && !words.isEmpty()
            && (on(context) || !shows.isEmpty() && Requests.on(context, Requests.MISSING_EPISODES)))
        {
            clock.start();
        }
    }

    private Found read()
    {
        Found found = new Found(words);
        if (on(context))
        {
            List<SeerrTitle> all = Seerr.search(context, found.words);
            found.titles.addAll(all.subList(0, Math.min(MOST, all.size())));
        }
        if (Requests.on(context, Requests.MISSING_EPISODES))
        {
            for (long show : shows)
            {
                SeerrTitle title = Seerr.title(context, SeerrTitle.SHOW, show);
                if (title != null)
                {
                    found.shows.put(show, title);
                }
            }
        }
        return found;
    }

    /** What is not in the library, without the titles whose page would only say they are here. */
    static List<SeerrTitle> outside(List<SeerrTitle> titles, InLibrary library)
    {
        List<SeerrTitle> outside = new ArrayList<>(titles);
        outside.removeIf(library::has);
        return outside;
    }

    /** "2024 · Movie · thriller · ★ 7.4"; one that isn't out yet says so instead. */
    static String line(SeerrTitle title, LocalDate today)
    {
        List<String> parts = new ArrayList<>();
        if (title.year() > 0)
        {
            parts.add(String.valueOf(title.year()));
        }
        parts.add(title.show() ? "TV show" : "Movie");
        if (title.date == null || title.date.isAfter(today))
        {
            parts.add("not released yet");
            return String.join(" · ", parts);
        }
        if (!title.genre.isEmpty())
        {
            parts.add(title.genre);
        }
        if (title.rating > 0)
        {
            parts.add(String.format(Locale.UK, "★ %.1f", title.rating));
        }
        return String.join(" · ", parts);
    }

    /** The pill in a row, a little shorter than elsewhere: "Downloading 43%". */
    static String pill(TitleState state)
    {
        return state.words().replace(" · ", " ");
    }

    /** "Season 3 not in library" for a show that is here with fewer seasons than are out; empty for none. */
    static String missing(SeerrTitle show, int held, LocalDate today)
    {
        List<Integer> missing = new ArrayList<>();
        int out = 0;
        for (SeerrTitle.Season season : show.seasons)
        {
            if (season.out(today))
            {
                out++;
                if (season.free())
                {
                    missing.add(season.number);
                }
            }
        }
        if (held >= out || missing.isEmpty())
        {
            return "";
        }
        return missing.size() == 1 ? "Season " + missing.get(0) + " not in library"
                                   : missing.size() + " seasons not in library";
    }

    /** "2 of 3 seasons" beside such a show. */
    static String seasons(SeerrTitle show, int held, LocalDate today)
    {
        long out = show.seasons.stream().filter(season -> season.out(today)).count();
        return held + " of " + out + " seasons";
    }
}
