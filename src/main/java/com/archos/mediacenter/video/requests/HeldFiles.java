package com.archos.mediacenter.video.requests;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/**
 * #365: the files that Radarr or Sonarr have of a title. "Remove watched titles by themselves" touches nothing else, so
 * a file must be theirs by its title's TMDB number, its name and its size. Read only; off the main thread.
 */
public final class HeldFiles
{
    private final Map<String, Long> files = new HashMap<>();

    /** Empty when they don't hold it, or can't be asked. */
    public static HeldFiles film(Context context, long tmdb)
    {
        HeldFiles held = new HeldFiles();
        if (tmdb <= 0 || !MediaServer.RADARR.connected(context))
        {
            return held;
        }
        JSONArray films = ServerClient.get(context, MediaServer.RADARR, "movie?tmdbId=" + tmdb).list();
        for (int i = 0; i < films.length(); i++)
        {
            JSONObject film = films.optJSONObject(i);
            if (film != null && film.optLong("tmdbId") == tmdb)
            {
                held.add(film.optJSONObject("movieFile"));
            }
        }
        return held;
    }

    public static HeldFiles show(Context context, long tmdb)
    {
        HeldFiles held = new HeldFiles();
        if (tmdb <= 0 || !MediaServer.SONARR.connected(context))
        {
            return held;
        }
        JSONArray shows = ServerClient.get(context, MediaServer.SONARR, "series").list();
        for (int i = 0; i < shows.length(); i++)
        {
            JSONObject show = shows.optJSONObject(i);
            if (show != null && show.optLong("tmdbId") == tmdb)
            {
                JSONArray files = ServerClient.get(context, MediaServer.SONARR,
                                                   "episodefile?seriesId=" + show.optInt("id")).list();
                for (int file = 0; file < files.length(); file++)
                {
                    held.add(files.optJSONObject(file));
                }
            }
        }
        return held;
    }

    private void add(JSONObject file)
    {
        String path = file == null ? "" : file.optString("path", file.optString("relativePath"));
        String name = path.substring(Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\')) + 1);
        if (!name.isEmpty())
        {
            files.put(name, file.optLong("size"));
        }
    }

    /** This very file, as the library has it: an unknown size is no match. */
    public boolean has(String name, long size)
    {
        Long theirs = name == null ? null : files.get(name);
        return theirs != null && theirs > 0 && theirs == size;
    }
}
