package com.archos.mediacenter.video.requests;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Collection;
import java.util.Locale;

/**
 * #365: tells Radarr that a film, or Sonarr that a show's episodes, went on purpose, so they aren't fetched again. They
 * are only no longer watched for: nothing is taken out of either server, and neither is ever asked to delete a file.
 * Off the main thread.
 */
public final class StopLooking
{
    /** An episode by its numbers. */
    public record Episode(int season, int number)
    {
    }

    private StopLooking()
    {
    }

    /** Null when Radarr has stopped, or never looked for it; else why it may fetch it again, in plain words. */
    public static String film(Context context, long tmdb, String name, int year)
    {
        ServerAnswer all = ServerClient.get(context, MediaServer.RADARR, tmdb > 0 ? "movie?tmdbId=" + tmdb : "movie");
        if (!all.good())
        {
            return all.problem;
        }
        JSONObject film = named(all.list(), tmdb, name, year);
        if (film == null || !film.optBoolean("monitored", true))
        {
            return null;
        }
        return put(context, MediaServer.RADARR, "movie/editor", "movieIds", new JSONArray().put(film.optInt("id")));
    }

    /**
     * As {@link #film}, for these episodes of a show.
     *
     * @param whole the whole show went: episodes that are still to come aren't fetched either
     */
    public static String show(Context context, long tmdb, String name, int year, Collection<Episode> gone,
                              boolean whole)
    {
        ServerAnswer all = ServerClient.get(context, MediaServer.SONARR, "series");
        if (!all.good())
        {
            return all.problem;
        }
        JSONObject show = named(all.list(), tmdb, name, year);
        if (show == null)
        {
            return null;
        }
        int id = show.optInt("id");
        ServerAnswer episodes = ServerClient.get(context, MediaServer.SONARR, "episode?seriesId=" + id);
        if (!episodes.good())
        {
            return episodes.problem;
        }
        JSONArray numbers = new JSONArray();
        for (int i = 0; i < episodes.list().length(); i++)
        {
            JSONObject episode = episodes.list().optJSONObject(i);
            if (episode != null && episode.optBoolean("monitored", true)
                && gone.contains(new Episode(episode.optInt("seasonNumber"), episode.optInt("episodeNumber"))))
            {
                numbers.put(episode.optInt("id"));
            }
        }
        String problem = numbers.length() == 0 ? null
            : put(context, MediaServer.SONARR, "episode/monitor", "episodeIds", numbers);
        return problem != null || !whole ? problem
            : put(context, MediaServer.SONARR, "series/editor", "seriesIds", new JSONArray().put(id));
    }

    private static String put(Context context, MediaServer server, String path, String what, JSONArray which)
    {
        try
        {
            String body = new JSONObject().put(what, which).put("monitored", false).toString();
            return ServerClient.ask(context, server, "PUT", path, body).problem;
        }
        catch (JSONException never)
        {
            throw new IllegalStateException(never);
        }
    }

    /** By TMDB's number where both know it, else by its name and year; null when it isn't there. */
    static JSONObject named(JSONArray titles, long tmdb, String name, int year)
    {
        JSONObject same = null;
        for (int i = 0; i < titles.length(); i++)
        {
            JSONObject title = titles.optJSONObject(i);
            long number = title == null ? 0 : title.optLong("tmdbId");
            if (title == null || tmdb > 0 && number > 0 && number != tmdb)
            {
                continue;
            }
            if (tmdb > 0 && number == tmdb)
            {
                return title;
            }
            if (plain(title.optString("title")).equals(plain(name))
                && (year <= 0 || title.optInt("year") <= 0 || title.optInt("year") == year))
            {
                same = title;
            }
        }
        return same;
    }

    private static String plain(String name)
    {
        return name == null ? "" : name.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", "");
    }
}
