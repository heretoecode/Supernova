package com.archos.mediacenter.video.requests;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.Instant;
import java.time.format.DateTimeParseException;

/**
 * #366 (AI_PICKS.md `05`, `06`): Radarr or Sonarr looks for a better copy of what it has, and how far that has come.
 * Nothing is deleted here or asked to be: the server puts the new file in the old one's place once it has arrived. Off
 * the main thread.
 */
public final class BetterCopy
{
    /** How a search went: {@code id} is the server's own number for the title; {@code problem} null when it is looking. */
    public record Asked(int id, String problem)
    {
    }

    /** What is on its way: in hundredths, and "1080p"; {@code percent} -1 when nothing is, {@link #HERE} once it came. */
    public record Arriving(int percent, String quality)
    {
        public static final int HERE = 101;
        static final Arriving NOTHING = new Arriving(-1, "");
    }

    private BetterCopy()
    {
    }

    public static Asked film(Context context, long tmdb, String name, int year)
    {
        ServerAnswer answer = ServerClient.get(context, MediaServer.RADARR, "movie?tmdbId=" + tmdb);
        JSONObject film = answer.good() ? StopLooking.named(answer.list(), tmdb, name, year) : null;
        if (film == null)
        {
            return new Asked(0, answer.good() ? "Radarr doesn't look after " + name : answer.problem);
        }
        JSONObject file = film.optJSONObject("movieFile");
        if (file != null && !file.optBoolean("qualityCutoffNotMet", true))
        {
            return new Asked(0, "This copy is as good as Radarr has been told to get");
        }
        int id = film.optInt("id");
        return new Asked(id, look(context, MediaServer.RADARR, "MoviesSearch", "movieIds", new JSONArray().put(id), 0));
    }

    public static Asked season(Context context, long tmdb, String name, int year, int season)
    {
        ServerAnswer answer = ServerClient.get(context, MediaServer.SONARR, "series");
        JSONObject show = answer.good() ? StopLooking.named(answer.list(), tmdb, name, year) : null;
        if (show == null)
        {
            return new Asked(0, answer.good() ? "Sonarr doesn't look after " + name : answer.problem);
        }
        int id = show.optInt("id");
        ServerAnswer files = ServerClient.get(context, MediaServer.SONARR, "episodefile?seriesId=" + id);
        int better = 0;
        int here = 0;
        for (int i = 0; i < files.list().length(); i++)
        {
            JSONObject file = files.list().optJSONObject(i);
            if (file != null && file.optInt("seasonNumber") == season)
            {
                here++;
                better += file.optBoolean("qualityCutoffNotMet", true) ? 1 : 0;
            }
        }
        if (here > 0 && better == 0)
        {
            return new Asked(0, "These copies are as good as Sonarr has been told to get");
        }
        return new Asked(id, look(context, MediaServer.SONARR, "SeasonSearch", "seriesId", id, season));
    }

    private static String look(Context context, MediaServer server, String command, String what, Object which, int season)
    {
        try
        {
            JSONObject body = new JSONObject().put("name", command).put(what, which);
            if (server == MediaServer.SONARR)
            {
                body.put("seasonNumber", season);
            }
            return ServerClient.ask(context, server, "POST", "command", body.toString()).problem;
        }
        catch (JSONException never)
        {
            throw new IllegalStateException(never);
        }
    }

    /** {@code season}: -1 for a film; {@code since}: when it was asked for. Null when the server didn't answer. */
    public static Arriving arriving(Context context, int id, int season, long since)
    {
        boolean film = season < 0;
        ServerAnswer answer = film
            ? ServerClient.get(context, MediaServer.RADARR, "queue/details?movieId=" + id)
            : ServerClient.get(context, MediaServer.SONARR, "queue/details?includeEpisode=true&seriesId=" + id);
        Arriving arriving = answer.good() ? arriving(answer.list(), season) : null;
        if (arriving == null || arriving.percent >= 0)
        {
            return arriving;
        }
        JSONArray files = new JSONArray();
        if (film)
        {
            files.put(ServerClient.get(context, MediaServer.RADARR, "movie/" + id).object().optJSONObject("movieFile"));
        }
        else
        {
            files = ServerClient.get(context, MediaServer.SONARR, "episodefile?seriesId=" + id).list();
        }
        return came(files, season, since) ? new Arriving(Arriving.HERE, "") : arriving;
    }

    /** One of these files was put in its place after that. Pure. */
    static boolean came(JSONArray files, int season, long since)
    {
        for (int i = 0; i < files.length(); i++)
        {
            JSONObject file = files.optJSONObject(i);
            if (file == null || season >= 0 && file.optInt("seasonNumber") != season)
            {
                continue;
            }
            try
            {
                if (Instant.parse(file.optString("dateAdded")).toEpochMilli() > since)
                {
                    return true;
                }
            }
            catch (DateTimeParseException unsaid)
            {
                // It doesn't say when
                continue;
            }
        }
        return false;
    }

    /** Pure. */
    static Arriving arriving(JSONArray queue, int season)
    {
        double size = 0;
        double left = 0;
        String quality = "";
        for (int i = 0; i < queue.length(); i++)
        {
            JSONObject one = queue.optJSONObject(i);
            if (one == null || season >= 0 && season(one) != season)
            {
                continue;
            }
            size += one.optDouble("size", 0);
            left += one.optDouble("sizeleft", 0);
            quality = quality.isEmpty() ? picture(one) : quality;
        }
        return size <= 0 ? Arriving.NOTHING
                         : new Arriving((int) Math.max(0, Math.min(100, Math.round(100 * (size - left) / size))), quality);
    }

    private static int season(JSONObject one)
    {
        JSONObject episode = one.optJSONObject("episode");
        return one.optInt("seasonNumber", episode == null ? -1 : episode.optInt("seasonNumber", -1));
    }

    /** "1080p", from "WEBDL-1080p". */
    private static String picture(JSONObject one)
    {
        JSONObject quality = one.optJSONObject("quality");
        JSONObject named = quality == null ? null : quality.optJSONObject("quality");
        int lines = named == null ? 0 : named.optInt("resolution");
        return lines <= 0 ? "" : lines >= 2160 ? "4K" : lines + "p";
    }
}
