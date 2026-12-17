package com.archos.mediacenter.video.leanback;

import com.archos.mediascraper.BaseTags;
import com.archos.mediascraper.MovieTags;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What a file or folder name says about its own match (REVIEW_0158_25 R107; FILES.md › Fix match page): a TMDB or
 * IMDb number fetches that exact title and makes it Best match; failing a number, a year in the name ranks the title
 * of that year first.
 */
public final class MatchHints
{
    private static final Pattern TMDB = Pattern.compile("(?i)tmdb(?:id)?[\\s._=:-]*(\\d{1,9})");
    private static final Pattern IMDB = Pattern.compile("(?i)\\b(tt\\d{7,9})\\b");
    private static final Pattern YEAR = Pattern.compile("(?<![0-9])(19\\d{2}|20\\d{2})(?![0-9])");

    /** Why the first match is first, shown on its row. */
    public static final String BY_NUMBER = "Matches the number in the file name";
    public static final String BY_YEAR = "Matches the year in the file name";

    public final long tmdb;
    public final String imdb;
    public final int year;

    private MatchHints(long tmdb, String imdb, int year)
    {
        this.tmdb = tmdb;
        this.imdb = imdb;
        this.year = year;
    }

    /** Reads the file name and, after it, the folder name; the first number or year found wins. */
    public static MatchHints of(String... names)
    {
        long tmdb = -1;
        String imdb = "";
        int year = 0;
        for (String name : names)
        {
            if (name == null)
            {
                continue;
            }
            Matcher number = TMDB.matcher(name);
            if (tmdb < 0 && number.find())
            {
                tmdb = Long.parseLong(number.group(1));
            }
            Matcher imdbNumber = IMDB.matcher(name);
            if (imdb.isEmpty() && imdbNumber.find())
            {
                imdb = imdbNumber.group(1).toLowerCase(Locale.ROOT);
            }
            if (year == 0)
            {
                year = lastYear(name.replaceAll("(?i)tmdb(?:id)?[\\s._=:-]*\\d+", " "));
            }
        }
        return new MatchHints(tmdb, imdb, year);
    }

    private static int lastYear(String name)
    {
        Matcher found = YEAR.matcher(name);
        int year = 0;
        while (found.find())
        {
            year = Integer.parseInt(found.group(1));
        }
        return year;
    }

    /** The number to fetch directly ("603", "tt0133093"), or null when the name holds none. */
    public String number()
    {
        if (tmdb > 0)
        {
            return String.valueOf(tmdb);
        }
        return imdb.isEmpty() ? null : imdb;
    }

    public boolean byNumber(BaseTags tags)
    {
        if (tags == null)
        {
            return false;
        }
        if (tmdb > 0 && tags.getOnlineId() == tmdb)
        {
            return true;
        }
        return !imdb.isEmpty() && imdb.equalsIgnoreCase(String.valueOf(tags.getImdbId()));
    }

    public boolean byYear(BaseTags tags)
    {
        return year > 0 && tags instanceof MovieTags && ((MovieTags) tags).getYear() == year;
    }

    /** The reason line for a row, or "" when the name says nothing about it. */
    public String reason(BaseTags tags)
    {
        if (byNumber(tags))
        {
            return BY_NUMBER;
        }
        return byYear(tags) ? BY_YEAR : "";
    }

    /** The matches with the numbered title first, then the titles of the name's year; otherwise TMDB's order. */
    public List<BaseTags> ranked(List<BaseTags> results)
    {
        List<BaseTags> numbered = new ArrayList<>();
        List<BaseTags> dated = new ArrayList<>();
        List<BaseTags> rest = new ArrayList<>();
        for (BaseTags tags : results)
        {
            if (byNumber(tags))
            {
                numbered.add(tags);
            }
            else if (byYear(tags))
            {
                dated.add(tags);
            }
            else
            {
                rest.add(tags);
            }
        }
        List<BaseTags> order = new ArrayList<>(numbered);
        order.addAll(dated);
        order.addAll(rest);
        return order;
    }
}
