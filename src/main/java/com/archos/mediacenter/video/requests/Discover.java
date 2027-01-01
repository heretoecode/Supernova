package com.archos.mediacenter.video.requests;

import android.content.Context;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.streaming.StreamingRepository;
import com.archos.mediacenter.utils.trakt.Trakt;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * #364: Search before anything is typed (DISCOVER_REQUEST.md, `tv/02`): Trending This Week, Popular and Coming Soon, four
 * of each and nothing twice.
 */
public final class Discover
{
    public static final int ACROSS = 4;
    private static final int SOON_DAYS = 90;
    /** Trakt's week changes slowly; asked again after this long. */
    private static final long TRAKT_KEPT_MS = 30 * 60_000;
    private static volatile Discover last;
    private static List<String> traktWeek;
    private static long traktAsked;

    /** A card: the title and the line under its name. */
    public static final class Card
    {
        public final SeerrTitle title;
        public final String line;

        Card(SeerrTitle title, String line)
        {
            this.title = title;
            this.line = line;
        }
    }

    public final List<Card> trending = new ArrayList<>();
    public final List<Card> popular = new ArrayList<>();
    public final List<Card> soon = new ArrayList<>();
    /** Whose trending it is. */
    public boolean trakt;

    private final Set<String> taken = new HashSet<>();

    Discover()
    {
    }

    /** What was there last, so the page opens with it in place; null at first. */
    public static Discover last()
    {
        return last;
    }

    public static void forget()
    {
        last = null;
    }

    /** Off the main thread; null when Seerr didn't answer. */
    public static Discover read(Context context)
    {
        Discover found = new Discover();
        List<SeerrTitle> week = trakt(context);
        found.trakt = week.size() == ACROSS;
        found.take(found.trending, found.trakt ? week : Seerr.trending(context));
        found.take(found.popular, inTurn(Seerr.popular(context, SeerrTitle.FILM),
                                         Seerr.popular(context, SeerrTitle.SHOW)));
        List<Card> dated = new ArrayList<>();
        for (Coming one : Coming.newSeasons(context, SOON_DAYS))
        {
            SeerrTitle title = Seerr.title(context, one.kind, one.id);
            if (title != null)
            {
                dated.add(new Card(title, one.line));
            }
        }
        found.soon(dated, Seerr.upcoming(context, SeerrTitle.FILM), Seerr.upcoming(context, SeerrTitle.SHOW),
                   LocalDate.now());
        if (found.empty())
        {
            return null;
        }
        last = found;
        return found;
    }

    public boolean empty()
    {
        return trending.isEmpty() && popular.isEmpty() && soon.isEmpty();
    }

    /** The first four with a picture that aren't on the page yet. */
    void take(List<Card> row, List<SeerrTitle> from)
    {
        for (SeerrTitle title : from)
        {
            if (row.size() < ACROSS && !title.artwork(500).isEmpty() && taken.add(title.key()))
            {
                String kind = title.show() ? "TV show" : "Movie";
                row.add(new Card(title, title.year() > 0 ? title.year() + " · " + kind : kind));
            }
        }
    }

    /** New seasons of what the owner follows first (two at most), then films and new shows; soonest first. */
    void soon(List<Card> seasons, List<SeerrTitle> films, List<SeerrTitle> shows, LocalDate today)
    {
        List<Card> all = new ArrayList<>();
        for (Card season : seasons)
        {
            if (all.size() < ACROSS / 2 && taken.add(season.title.key()))
            {
                all.add(season);
            }
        }
        List<SeerrTitle> ahead = inTurn(ahead(films, today), ahead(shows, today));
        for (SeerrTitle title : ahead)
        {
            if (all.size() < ACROSS && !title.artwork(500).isEmpty() && taken.add(title.key()))
            {
                String day = TitleState.out(title.date).substring("Out ".length());
                all.add(new Card(title, (title.show() ? "New show · " : "Film · ") + day));
            }
        }
        soon.addAll(all);
    }

    private static List<SeerrTitle> ahead(List<SeerrTitle> titles, LocalDate today)
    {
        List<SeerrTitle> ahead = new ArrayList<>(titles);
        ahead.removeIf(title -> title.date == null || !title.date.isAfter(today));
        ahead.sort(Comparator.comparing(title -> title.date));
        return ahead;
    }

    /** One of each in turn. */
    static List<SeerrTitle> inTurn(List<SeerrTitle> one, List<SeerrTitle> other)
    {
        List<SeerrTitle> all = new ArrayList<>();
        for (int i = 0; i < Math.max(one.size(), other.size()); i++)
        {
            if (i < one.size())
            {
                all.add(one.get(i));
            }
            if (i < other.size())
            {
                all.add(other.get(i));
            }
        }
        return all;
    }

    /** What Trakt's users watched most this week, when the owner is signed in to Trakt; empty otherwise. */
    private static List<SeerrTitle> trakt(Context context)
    {
        List<SeerrTitle> titles = new ArrayList<>();
        if (!Trakt.isTraktV2Enabled(context, PreferenceManager.getDefaultSharedPreferences(context)))
        {
            return titles;
        }
        for (String one : week(context))
        {
            int colon = one.indexOf(':');
            SeerrTitle title = titles.size() == ACROSS
                ? null : Seerr.title(context, one.substring(0, colon), Long.parseLong(one.substring(colon + 1)));
            if (title != null && !title.artwork(500).isEmpty())
            {
                titles.add(title);
            }
        }
        return titles;
    }

    private static synchronized List<String> week(Context context)
    {
        long now = android.os.SystemClock.elapsedRealtime();
        if (traktWeek != null && now - traktAsked < TRAKT_KEPT_MS)
        {
            return traktWeek;
        }
        List<String> films = new ArrayList<>();
        List<String> shows = new ArrayList<>();
        try
        {
            numbers(films, StreamingRepository.traktText(context, "movies/watched/weekly?limit=4"), "movie");
            numbers(shows, StreamingRepository.traktText(context, "shows/watched/weekly?limit=4"), "show");
        }
        catch (Exception unavailable)
        {
            return traktWeek == null ? new ArrayList<>() : traktWeek;
        }
        traktWeek = new ArrayList<>();
        for (int i = 0; i < Math.max(films.size(), shows.size()); i++)
        {
            traktWeek.addAll(i < films.size() ? films.subList(i, i + 1) : new ArrayList<>());
            traktWeek.addAll(i < shows.size() ? shows.subList(i, i + 1) : new ArrayList<>());
        }
        traktAsked = now;
        return traktWeek;
    }

    private static void numbers(List<String> into, String answer, String key) throws org.json.JSONException
    {
        JSONArray all = new JSONArray(answer);
        for (int i = 0; i < all.length(); i++)
        {
            JSONObject title = all.optJSONObject(i) == null ? null : all.optJSONObject(i).optJSONObject(key);
            JSONObject ids = title == null ? null : title.optJSONObject("ids");
            if (ids != null && ids.optLong("tmdb") > 0)
            {
                into.add(("show".equals(key) ? SeerrTitle.SHOW : SeerrTitle.FILM) + ":" + ids.optLong("tmdb"));
            }
        }
    }
}
