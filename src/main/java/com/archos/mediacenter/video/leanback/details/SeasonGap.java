package com.archos.mediacenter.video.leanback.details;

import com.archos.mediacenter.video.requests.RequestedTitles;
import com.archos.mediacenter.video.requests.SeerrTitle;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * #364: what a season of a show lacks here (DISCOVER_REQUEST.md, `tv/06`): the episodes that are out and aren't in the
 * library. None for a season Seerr says is all there: it only has to be scanned.
 */
final class SeasonGap
{
    /** An episode that isn't here. */
    static final class Missing
    {
        final int number;
        final String line;

        Missing(int number, String line)
        {
            this.number = number;
            this.line = line;
        }
    }

    final int season;
    final int held;
    /** How many are out. */
    final int out;
    final int year;
    final List<Missing> missing = new ArrayList<>();
    /** "Requested", "Waiting for approval", "Downloading"; empty when nobody asked. */
    final String state;

    private SeasonGap(int season, int held, int out, int year, String state)
    {
        this.season = season;
        this.held = held;
        this.out = out;
        this.year = year;
        this.state = state;
    }

    /** By season; {@code listed} is TMDB's episodes of each, {@code here} the numbers in the library. Pure. */
    static SortedMap<Integer, SeasonGap> of(SeerrTitle show, Map<Integer, JSONArray> listed,
                                            Map<Integer, Set<Integer>> here, LocalDate today)
    {
        SortedMap<Integer, SeasonGap> gaps = new TreeMap<>();
        for (SeerrTitle.Season season : show == null ? new ArrayList<SeerrTitle.Season>() : show.seasons)
        {
            JSONArray episodes = listed.get(season.number);
            if (episodes == null || season.there())
            {
                continue;
            }
            Set<Integer> held = here.getOrDefault(season.number, java.util.Collections.emptySet());
            List<Missing> missing = new ArrayList<>();
            int out = 0;
            for (int i = 0; i < episodes.length(); i++)
            {
                JSONObject episode = episodes.optJSONObject(i);
                LocalDate aired = episode == null ? null : day(episode.optString("air_date"));
                if (aired == null || aired.isAfter(today))
                {
                    continue;
                }
                out++;
                int number = episode.optInt("episode_number");
                if (!held.contains(number))
                {
                    missing.add(new Missing(number, aired(aired, today)));
                }
            }
            if (missing.isEmpty())
            {
                continue;
            }
            String state = show.arriving.contains(season.number) ? "Downloading · " + show.state.percent + "%"
                                                                 : season.asked();
            SeasonGap gap = new SeasonGap(season.number, out - missing.size(), out,
                                          season.aired == null ? 0 : season.aired.getYear(), state);
            gap.missing.addAll(missing);
            gaps.put(season.number, gap);
        }
        return gaps;
    }

    private static LocalDate day(String date)
    {
        try
        {
            return LocalDate.parse(date);
        }
        catch (DateTimeParseException none)
        {
            return null;
        }
    }

    /** "Aired 14 Nov", or "Aired 2025" once that is half a year ago. */
    private static String aired(LocalDate date, LocalDate today)
    {
        return "Aired " + (date.isBefore(today.minusMonths(6)) ? String.valueOf(date.getYear())
                                                                : date.format(DateTimeFormatter.ofPattern("d MMM", Locale.UK)));
    }

    boolean whole()
    {
        return held == 0;
    }

    /** Beside the season's name. */
    String heading()
    {
        return whole() ? "not in your library" : held + " of " + out + " episodes in your library";
    }

    String title()
    {
        return whole() ? "Request Season " + season : "Request the rest of Season " + season;
    }

    String line()
    {
        if (whole())
        {
            return (out == 1 ? "1 episode" : out + " episodes") + (year > 0 ? " · " + year : "");
        }
        return RequestedTitles.counted("Episode", numbers()) + " · Seerr asks Sonarr for what's missing";
    }

    List<Integer> numbers()
    {
        List<Integer> numbers = new ArrayList<>();
        for (Missing one : missing)
        {
            numbers.add(one.number);
        }
        return numbers;
    }

    /** The same on the page: nothing to draw again. */
    boolean same(SeasonGap other)
    {
        return other != null && heading().equals(other.heading()) && state.equals(other.state)
            && numbers().equals(other.numbers());
    }
}
