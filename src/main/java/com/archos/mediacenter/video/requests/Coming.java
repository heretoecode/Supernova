package com.archos.mediacenter.video.requests;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * #364: Home › Coming to Your Library (DISCOVER_REQUEST.md, `tv/09`): what is downloading, then upcoming episodes
 * (Sonarr's calendar) and films (Radarr's) and what was requested and isn't out, soonest first.
 */
public final class Coming
{
    /** {@link SeerrTitle#FILM} or {@link SeerrTitle#SHOW}. */
    public final String kind;
    /** TMDB's number; 0 where an older Sonarr doesn't give it. */
    public final long id;
    public final String name;
    public final String artwork;
    /** "Arriving now · Season 1 · 43%", "Tonight · S3 E5", "Out 14 Feb · requested". */
    public final String line;
    /** How much of it has come, in hundredths; -1 when none of it is on its way yet. */
    public final int percent;
    final LocalDate day;

    Coming(String kind, long id, String name, String artwork, String line, int percent, LocalDate day)
    {
        this.kind = kind;
        this.id = id;
        this.name = name;
        this.artwork = artwork;
        this.line = line;
        this.percent = percent;
        this.day = day;
    }

    public String key()
    {
        return id > 0 ? kind + ":" + id : kind + ":" + name;
    }

    /** All that its card shows. */
    @Override
    public String toString()
    {
        return key() + '|' + name + '|' + artwork + '|' + line + '|' + percent;
    }

    /** TMDB's own path of the picture; empty for one from elsewhere. */
    public String backdrop()
    {
        return artwork.startsWith("https://image.tmdb.org/") ? artwork.substring(artwork.lastIndexOf('/')) : "";
    }

    public boolean arriving()
    {
        return percent >= 0;
    }

    /** Off the main thread. Null when not one of them answered; what one of them has is shown without the others. */
    public static List<Coming> read(Context context, int days)
    {
        Map<String, Coming> found = new LinkedHashMap<>();
        boolean answered = false;
        if (MediaServer.SEERR.connected(context))
        {
            List<RequestedTitles.Asked> asked = RequestedTitles.all(context);
            answered = asked != null;
            for (RequestedTitles.Asked one : asked == null ? new ArrayList<RequestedTitles.Asked>() : asked)
            {
                Coming coming = requested(one);
                if (coming != null)
                {
                    found.put(coming.key(), coming);
                }
            }
        }
        for (MediaServer server : new MediaServer[] {MediaServer.SONARR, MediaServer.RADARR})
        {
            if (server.connected(context))
            {
                ServerAnswer answer = calendar(context, server, days);
                answered |= answer.good();
                add(found, answer.list(), server == MediaServer.SONARR, LocalDateTime.now());
            }
        }
        if (!answered)
        {
            return null;
        }
        List<Coming> all = new ArrayList<>(found.values());
        all.sort(Comparator.comparing((Coming one) -> !one.arriving()).thenComparing(one -> -one.percent)
                     .thenComparing(one -> one.day == null ? LocalDate.MAX : one.day));
        return all;
    }

    /** "Season 3 · 2 Mar": the first episodes of later seasons, from Sonarr's calendar; empty without it. */
    static List<Coming> newSeasons(Context context, int days)
    {
        if (!MediaServer.SONARR.connected(context))
        {
            return new ArrayList<>();
        }
        return newSeasons(calendar(context, MediaServer.SONARR, days).list(), LocalDateTime.now());
    }

    static List<Coming> newSeasons(JSONArray calendar, LocalDateTime now)
    {
        List<Coming> seasons = new ArrayList<>();
        for (int i = 0; i < calendar.length(); i++)
        {
            JSONObject one = calendar.optJSONObject(i);
            Coming first = one == null || one.optInt("episodeNumber") != 1 || one.optInt("seasonNumber") < 2
                ? null : episode(one, now);
            if (first != null && first.id > 0)
            {
                String line = "Season " + one.optInt("seasonNumber") + " · "
                    + first.day.format(DateTimeFormatter.ofPattern("d MMM", Locale.UK));
                seasons.add(new Coming(first.kind, first.id, first.name, first.artwork, line, -1, first.day));
            }
        }
        seasons.sort(Comparator.comparing((Coming one) -> one.day));
        return seasons;
    }

    private static ServerAnswer calendar(Context context, MediaServer server, int days)
    {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        return ServerClient.get(context, server, "calendar?unmonitored=false&includeSeries=true&start=" + now
            + "&end=" + now.plus(days, ChronoUnit.DAYS));
    }

    /** Of what was asked for: on its way, or not out yet. What has arrived is in Recently Added. */
    static Coming requested(RequestedTitles.Asked asked)
    {
        SeerrTitle title = asked.title;
        TitleState state = title.state;
        if (asked.arrived != null || !state.onItsWay())
        {
            return null;
        }
        String line;
        if (state.kind == TitleState.Kind.DOWNLOADING)
        {
            String season = title.show() && title.arriving.size() == 1 && title.arriving.get(0) > 0
                ? " · Season " + title.arriving.get(0) : "";
            line = "Arriving now" + season + " · " + state.percent + "%";
        }
        else
        {
            String words = state.kind == TitleState.Kind.WAITING ? "waiting for approval" : "requested";
            line = state.out != null ? TitleState.out(state.out) + " · " + words
                                     : words.substring(0, 1).toUpperCase(Locale.UK) + words.substring(1);
        }
        return new Coming(title.kind, title.id, title.name, title.artwork(500), line,
                          state.kind == TitleState.Kind.DOWNLOADING ? state.percent : -1, state.out);
    }

    /** A calendar's entries; a show once, with its next episode. What is being fetched already stands first. */
    static void add(Map<String, Coming> found, JSONArray calendar, boolean shows, LocalDateTime now)
    {
        List<Coming> upcoming = new ArrayList<>();
        for (int i = 0; i < calendar.length(); i++)
        {
            JSONObject one = calendar.optJSONObject(i);
            Coming coming = one == null || one.optBoolean("hasFile") ? null : shows ? episode(one, now) : film(one, now);
            if (coming != null)
            {
                upcoming.add(coming);
            }
        }
        upcoming.sort(Comparator.comparing((Coming one) -> one.day));
        for (Coming one : upcoming)
        {
            Coming there = found.get(one.key());
            // "Friday · S4 E1" tells more than "Requested".
            if (there == null || !there.arriving() && there.day == null)
            {
                found.put(one.key(), one);
            }
        }
    }

    private static Coming episode(JSONObject episode, LocalDateTime now)
    {
        JSONObject series = episode.optJSONObject("series");
        LocalDateTime airs = moment(SeerrTitle.text(episode, "airDateUtc"));
        if (series == null || airs == null || airs.isBefore(now))
        {
            return null;
        }
        int number = episode.optInt("episodeNumber");
        String line = day(airs, now) + " · S" + episode.optInt("seasonNumber") + " E" + number
            + (number == 1 ? episode.optInt("seasonNumber") == 1 ? " · new show" : " · new season" : "");
        return new Coming(SeerrTitle.SHOW, series.optLong("tmdbId"), SeerrTitle.text(series, "title"), fanart(series),
                          line, -1, airs.toLocalDate());
    }

    private static Coming film(JSONObject film, LocalDateTime now)
    {
        LocalDate day = null;
        for (String key : new String[] {"digitalRelease", "physicalRelease"})
        {
            LocalDateTime out = moment(SeerrTitle.text(film, key));
            if (out != null && !out.toLocalDate().isBefore(now.toLocalDate())
                && (day == null || out.toLocalDate().isBefore(day)))
            {
                day = out.toLocalDate();
            }
        }
        return day == null ? null : new Coming(SeerrTitle.FILM, film.optLong("tmdbId"), SeerrTitle.text(film, "title"),
                                               fanart(film), TitleState.out(day), -1, day);
    }

    private static LocalDateTime moment(String words)
    {
        try
        {
            return Instant.parse(words).atZone(ZoneId.systemDefault()).toLocalDateTime();
        }
        catch (DateTimeParseException none)
        {
            return null;
        }
    }

    /** "Today", "Tonight" from five, "Tomorrow", "Friday" within the week, then "14 Feb". */
    static String day(LocalDateTime when, LocalDateTime now)
    {
        long days = ChronoUnit.DAYS.between(now.toLocalDate(), when.toLocalDate());
        if (days == 0)
        {
            return when.getHour() >= 17 ? "Tonight" : "Today";
        }
        if (days == 1)
        {
            return "Tomorrow";
        }
        return when.format(DateTimeFormatter.ofPattern(days < 7 ? "EEEE" : "d MMM", Locale.UK));
    }

    /** Only a picture from the open internet: one on the server itself would need its key. */
    private static String fanart(JSONObject of)
    {
        JSONArray pictures = of.optJSONArray("images");
        for (int i = 0; pictures != null && i < pictures.length(); i++)
        {
            JSONObject picture = pictures.optJSONObject(i);
            String address = picture == null ? "" : SeerrTitle.text(picture, "remoteUrl");
            if (picture != null && "fanart".equals(picture.optString("coverType")) && address.startsWith("https://"))
            {
                return address;
            }
        }
        return "";
    }
}
