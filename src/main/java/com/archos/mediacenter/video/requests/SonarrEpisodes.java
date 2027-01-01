package com.archos.mediacenter.video.requests;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Collection;

/**
 * #364: the rest of a season that is partly there. Seerr takes requests for whole seasons only, and none for a season it
 * counts as partly there, so these episodes are asked of Sonarr itself. Off the main thread.
 */
final class SonarrEpisodes
{
    private SonarrEpisodes()
    {
    }

    /** Null when Sonarr is looking for them; else why it isn't, in plain words. */
    static String look(Context context, SeerrTitle show, int season, Collection<Integer> episodes)
    {
        if (!MediaServer.SONARR.connected(context))
        {
            return "Seerr counts Season " + season + " as there already; connect Sonarr to ask for the rest";
        }
        ServerAnswer answer = ServerClient.get(context, MediaServer.SONARR, "series?tvdbId=" + show.tvdb);
        if (!answer.good())
        {
            return answer.problem;
        }
        JSONObject series = show.tvdb <= 0 ? null : answer.list().optJSONObject(0);
        if (series == null)
        {
            return "Sonarr doesn't look after " + show.name;
        }
        ServerAnswer all = ServerClient.get(context, MediaServer.SONARR, "episode?seriesId=" + series.optInt("id"));
        JSONArray wanted = new JSONArray();
        for (int i = 0; i < all.list().length(); i++)
        {
            JSONObject episode = all.list().optJSONObject(i);
            if (episode != null && !episode.optBoolean("hasFile") && episode.optInt("seasonNumber") == season
                && episodes.contains(episode.optInt("episodeNumber")))
            {
                wanted.put(episode.optInt("id"));
            }
        }
        if (!all.good() || wanted.length() == 0)
        {
            return all.good() ? "Sonarr has them already; they are on their way to your library" : all.problem;
        }
        try
        {
            ServerAnswer watched = ServerClient.ask(context, MediaServer.SONARR, "PUT", "episode/monitor",
                new JSONObject().put("episodeIds", wanted).put("monitored", true).toString());
            ServerAnswer looking = !watched.good() ? watched
                : ServerClient.ask(context, MediaServer.SONARR, "POST", "command",
                    new JSONObject().put("name", "EpisodeSearch").put("episodeIds", wanted).toString());
            return looking.problem;
        }
        catch (JSONException never)
        {
            throw new IllegalStateException(never);
        }
    }
}
